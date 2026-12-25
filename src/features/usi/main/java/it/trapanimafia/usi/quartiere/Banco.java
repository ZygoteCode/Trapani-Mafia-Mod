package it.trapanimafia.usi.quartiere;

import com.mojang.serialization.Codec;
import it.trapanimafia.arredi.Tocco;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.Scelte;
import it.trapanimafia.core.ShopCommittee;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.core.TrapaniEvents;
import it.trapanimafia.core.TrapaniSounds;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.economy.EconomyFeature;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.economy.shop.ShopCatalog;
import it.trapanimafia.economy.shop.ShopStock;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.phone.NewsDesk;
import it.trapanimafia.realestate.InServizio;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.bottega.Botteghe;
import it.trapanimafia.realestate.bottega.Gestione;
import it.trapanimafia.realestate.bottega.Locali;
import it.trapanimafia.realestate.bottega.Ricambio.Stato;
import it.trapanimafia.realestate.bottega.Serrande;
import it.trapanimafia.realestate.bottega.Serrande.Chi;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.usi.quartiere.Abituali.Cliente;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.guide.Bottega;
import it.trapanimafia.world.guide.Facciate.Fronte;
import it.trapanimafia.world.guide.Orari;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * The shops nobody has a name for, as one uses them (phase 22): a touch on the windows opens the counter; before the door who keeps them sweeps, takes the goods in, counts the till ({@link Giornata}),
 * the regular customers come and go ({@link Abituali}); who takes something without paying is always seen; once a year it is the day of the free shops ({@link CommercioLibero}). Server thread.
 */
public final class Banco implements DialogueOptions.Provider {
	static final String K = "trapani_mafia.banco.";
	public static final SoundEvent SCOPA = TrapaniSounds.register("scopa_strada"), VARCO = TrapaniSounds.register("varco_allarme"), CASSA = TrapaniSounds.register("cassa_registratore");
	/** Until which day somebody may not come into a shop, by player and shop. */
	private static final DelMondo<Map<String, Long>> FUORI = new DelMondo<>("fuori_dalle_botteghe", Codec.unboundedMap(Codec.STRING, Codec.LONG), Map.of());
	private static final DelMondo<CommercioLibero> LIBERO = new DelMondo<>("commercio_libero", CommercioLibero.CODEC, CommercioLibero.NUOVO);
	/** How many shops about a player have somebody before the door at the same time, and how near one has to be. */
	private static final int INSIEME = 5;
	private static final double VEDE = 40;
	private static final Map<CittadinoEntity, Chi> BOTTEGAI = new WeakHashMap<>();
	private static final Map<CittadinoEntity, Cliente> CLIENTI = new WeakHashMap<>();
	private static final Map<Long, List<Cliente>> NOTI = new HashMap<>();
	/** The shops a player has brought the goods to this morning: a tenth less for them there, for the day. */
	static final Map<String, Long> RIFORNITI = new HashMap<>();
	private static volatile long andata = Long.MIN_VALUE;

	private Banco() {
	}

	public static void register() {
		DialogueOptions.register(new Banco());
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
			BOTTEGAI.clear();
			CLIENTI.clear();
			NOTI.clear();
			RIFORNITI.clear();
			andata = Long.MIN_VALUE;
		});
		NewsDesk.addSpecial(day -> CommercioLibero.oggi(day) ? "trapani_mafia.news.special.commercio_libero" : null);
		Tocco.on((p, city, pos, state) -> it.trapanimafia.usi.sera.Serate.pub(p, pos.getX(), pos.getZ()) || apre(p, pos.getX(), pos.getZ()), "bottega_aperta_*");
		Tocco.on((p, city, pos, state) -> {
			p.sendSystemMessage(t("giornata.locandina", LIBERO.di(p.level().getServer()).timbri(p.getUUID().toString(), giorno(p.level().getServer())), CommercioLibero.TIMBRI).withStyle(ChatFormatting.GREEN));
			return true;
		}, "locandina_botteghe");
		Pagine.register("banco", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Chi c = chi(p, about);
				return c == null ? null : scheda(p, c);
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Chi c = chi(p, about);
				if (c != null) {
					Banco.tasto(p, c, action);
				}
			}
		});
		Pagine.register("clienti", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				return clienti(p, about);
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
			}
		});
		Botteghe.altro(K + "tasto.clienti", "clienti");
		SetUps.register((SetUps.Around) (day, x0, z0, side) -> locandine(day, x0, z0, side));
		TrapaniEvents.PURCHASE_MADE.register((player, ref, cents) -> compera(player, ref));
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL && level.getGameTime() % 40 == 33) {
				passa(level);
			}
		});
	}

	static MutableComponent t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	private static long giorno(MinecraftServer server) {
		return CityCalendar.day(server.overworld().getOverworldClockTime());
	}

	private static double ora(MinecraftServer server) {
		return CityCalendar.hour(server.overworld().getOverworldClockTime());
	}

	// ------------------------------------------------------------------ which shop

	private static boolean apre(ServerPlayer p, int x, int z) {
		Pagine.mostra(p, "banco:" + x + "," + z);
		return true;
	}

	/** The shop whose windows are nearest to a place, "x,z"; null when there is none. */
	private static Chi chi(ServerPlayer p, String about) {
		String[] w = about.split(",");
		if (w.length != 2 || !w[0].matches("-?\\d{1,6}") || !w[1].matches("-?\\d{1,6}")) {
			return null;
		}
		int x = Integer.parseInt(w[0]), z = Integer.parseInt(w[1]);
		CityRepository.Loaded data = CityRepository.ready(x, z);
		if (data == null) {
			return null;
		}
		long day = giorno(p.level().getServer());
		return Serrande.vetrine(data, x - 16, z - 16, 32).stream().filter(f -> Math.hypot(f.davanti()[0] - x, f.davanti()[1] - z) < 5).min(Comparator.comparingDouble(f -> Math.hypot(f.davanti()[0] - x, f.davanti()[1] - z)))
				.map(f -> Serrande.chi(f, day)).orElse(null);
	}

	/** What it sells on a day: what the trade sells everywhere; the household goods are those of the market. */
	private static List<ShopCatalog.Offer> merce(Chi c, long day) {
		List<ShopCatalog.Offer> all = ShopCatalog.offers(c.mestiere(), c.ref(), day);
		return all.isEmpty() ? ShopCatalog.stall("casalinghi") : all;
	}

	private static long prezzo(ServerPlayer p, Chi c, ShopCatalog.Offer o, long day) {
		long price = o.priceCents();
		if (c.contratto() != null) {
			price = price * Botteghe.gestione(p.level().getServer(), c.contratto().chiave()).prezzi() / 100;
		} else if (c.stato() == Stato.LIQUIDA) {
			price = price * 6 / 10;
		}
		if (CommercioLibero.oggi(day) || RIFORNITI.getOrDefault(p.getUUID() + "/" + c.ref(), -1L) == day) {
			price = price * (100 - CommercioLibero.SCONTO) / 100;
		}
		return Math.max(5, price / 5 * 5);
	}

	private static String nome(Chi c) {
		if (c.contratto() != null) {
			return c.contratto().nome();
		}
		String trade = ModLang.text(ModLang.ITALIAN, "trapani_mafia.poi." + c.mestiere().name().toLowerCase(java.util.Locale.ROOT));
		return Character.toUpperCase(trade.charAt(0)) + trade.substring(1);
	}

	private static Component cosa(String id) {
		return new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(id))).getHoverName();
	}

	private static Pagina scheda(ServerPlayer p, Chi c) {
		MinecraftServer server = p.level().getServer();
		long day = giorno(server);
		Pagina.Penna w = new Pagina.Penna().titolo(Component.literal(nome(c))).piccolo(Component.literal(c.fronte().via()));
		Long out = FUORI.di(server).get(p.getUUID() + "/" + c.ref());
		if (out != null && out > day) {
			return w.male(t("fuori", out - day)).pagina("banco");
		}
		if (!c.aperta(day, ora(server))) {
			StringBuilder hours = new StringBuilder();
			double[] h = c.ore(day);
			for (int k = 0; k + 1 < h.length; k += 2) {
				hours.append(k == 0 ? "" : ", ").append(Orari.clock(h[k])).append("-").append(Orari.clock(h[k + 1]));
			}
			return w.avviso(hours.isEmpty() ? t("chiuso_oggi") : t("chiuso", hours.toString())).pagina("banco");
		}
		if (c.contratto() != null && c.contratto().chi().equals(p.getUUID().toString())) {
			return w.buono(t("tua")).tasto(t("tasto.registro"), "banco:registro").pagina("banco");
		}
		w.testo(t(c.stato() == Stato.LIQUIDA ? "liquida" : c.stato() == Stato.NUOVO ? "nuova" : "prego." + Math.floorMod(c.ref() + day, 5L)));
		if (CommercioLibero.oggi(day)) {
			w.buono(t("giornata.oggi", CommercioLibero.SCONTO, LIBERO.di(server).timbri(p.getUUID().toString(), day), CommercioLibero.TIMBRI));
		}
		w.riga();
		ShopStock.Shop stock = EconomyFeature.shops(server).open(c.ref(), merce(c, day), day);
		List<ShopCatalog.Offer> all = merce(c, day);
		for (int k = 0; k < all.size() && k < 14; k++) {
			ShopCatalog.Offer o = all.get(k);
			if (stock.stock.getOrDefault(o.itemId(), 0) > 0) {
				w.tasto(Component.translatable("trapani_mafia.quartiere.compra", cosa(o.itemId()), Money.format(prezzo(p, c, o, day))), "banco:compra:" + k);
			} else {
				w.piccolo(t("finito", cosa(o.itemId())));
			}
		}
		if (CommercioLibero.preparativi(day) && !LIBERO.di(server).esposta(c.ref(), false, day)) {
			w.riga().tasto(t("giornata.chiedi"), "banco:locandina");
		}
		if (!TrapaniConfig.get().gameplay.schoolMode) {
			w.riga().piccolo(t("tasca.nota")).tasto(t("tasca"), "banco:tasca");
		}
		return w.pagina("banco");
	}

	private static void dice(ServerPlayer p, ChatFormatting colour, String key, Object... args) {
		p.sendSystemMessage(t(key, args).withStyle(colour));
	}

	private static void tasto(ServerPlayer p, Chi c, String action) {
		MinecraftServer server = p.level().getServer();
		long day = giorno(server);
		int[] at = c.fronte().davanti();
		if (Math.hypot(p.getX() - at[0], p.getZ() - at[1]) > 12 || !c.aperta(day, ora(server)) || FUORI.di(server).getOrDefault(p.getUUID() + "/" + c.ref(), -1L) > day) {
			dice(p, ChatFormatting.GRAY, "vieni_qui");
			return;
		}
		String[] w = action.split(":");
		switch (w[0]) {
			case "registro" -> {
				if (c.contratto() != null) {
					Pagine.mostra(p, "bottega:" + c.contratto().chiave());
				}
			}
			case "compra" -> {
				List<ShopCatalog.Offer> all = merce(c, day);
				int k = w.length > 1 && w[1].matches("\\d{1,2}") ? Integer.parseInt(w[1]) : -1;
				ShopStock.Shop stock = EconomyFeature.shops(server).open(c.ref(), all, day);
				if (k < 0 || k >= all.size() || stock.stock.getOrDefault(all.get(k).itemId(), 0) <= 0) {
					return;
				}
				long price = prezzo(p, c, all.get(k), day);
				if (!EconomyService.pay(p, price, "trapani_mafia.ledger.bottega_quartiere", nome(c))) {
					p.sendSystemMessage(Component.translatable("trapani_mafia.home.no_money", Money.format(price)).withStyle(ChatFormatting.RED));
					return;
				}
				stock.stock.merge(all.get(k).itemId(), -1, Integer::sum);
				stock.till += price;
				stock.sold++;
				p.getInventory().placeItemBackInInventory(new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(all.get(k).itemId()))), Prediction.SERVER_ONLY);
				p.level().playSound(null, p.blockPosition(), CASSA, SoundSource.PLAYERS, 0.35f, 1);
				TrapaniEvents.PURCHASE_MADE.invoker().onPurchase(p, c.ref(), price);
			}
			case "locandina" -> {
				if (CommercioLibero.preparativi(day)) {
					boolean yes = CommercioLibero.convinto(c.ref(), day);
					if (yes) {
						LIBERO.salva(server, LIBERO.di(server).locandina(c.ref(), day));
						SetUps.again();
					}
					dice(p, yes ? ChatFormatting.GREEN : ChatFormatting.GOLD, yes ? "giornata.si" : "giornata.no");
				}
			}
			case "tasca" -> {
				if (!TrapaniConfig.get().gameplay.schoolMode) {
					tasca(p, c);
				}
			}
			default -> {
			}
		}
	}

	// ------------------------------------------------------------------ who does not pay [CO-54]

	/** Who keeps the shop has seen everything: one puts it back, or walks out with the gate ringing and nothing in the pocket. */
	private static void tasca(ServerPlayer p, Chi c) {
		p.level().playSound(null, p.blockPosition(), VARCO, SoundSource.BLOCKS, 0.7f, 1);
		Scelte.chiedi(p, Component.literal(nome(c)), t("tasca.visto." + p.getRandom().nextInt(3)), List.of(new Scelte.Opzione(t("tasca.scusa"), q -> {
			dice(q, ChatFormatting.YELLOW, "tasca.scusato");
			fuori(q, c, 2);
		}), new Scelte.Opzione(t("tasca.scappa"), q -> {
			dice(q, ChatFormatting.RED, "tasca.fuori");
			fuori(q, c, CityCalendar.CYCLE);
			BOTTEGAI.entrySet().stream().filter(e -> e.getValue().ref() == c.ref()).findFirst().ifPresentOrElse(e -> TrapaniEvents.CRIME_COMMITTED.invoker().onCrime(q, "taccheggio", 1, q.blockPosition(), e.getKey().residentId()),
					() -> TrapaniEvents.CRIME_COMMITTED.invoker().onCrime(q, "taccheggio", 1, q.blockPosition(), null));
		})));
	}

	private static void fuori(ServerPlayer p, Chi c, int days) {
		MinecraftServer server = p.level().getServer();
		Map<String, Long> all = new HashMap<>(FUORI.di(server));
		long day = giorno(server);
		all.values().removeIf(until -> until <= day);
		all.put(p.getUUID() + "/" + c.ref(), day + days);
		FUORI.salva(server, Map.copyOf(all));
	}

	// ------------------------------------------------------------------ the day of the free shops [CO-55]

	private static List<SetUps.SetUp> locandine(long day, int x0, int z0, int side) {
		if (!CommercioLibero.oggi(day) && !CommercioLibero.preparativi(day)) {
			return List.of();
		}
		List<SetUps.SetUp> out = new ArrayList<>();
		for (Fronte f : Locali.vicine(x0 + side / 2.0, z0 + side / 2.0, side)) {
			int x = f.ingresso().x(), z = f.ingresso().z();
			if (x < x0 || z < z0 || x >= x0 + side || z >= z0 + side) {
				continue;
			}
			Chi c = Serrande.chi(f, day);
			if (c != null && LIBERO.noto().esposta(c.ref(), false, day) && (CommercioLibero.oggi(day) || LIBERO.noto().locandine().contains(c.ref()))) {
				out.add(f.allestisce(SetUps.FAR + "libero/" + f.id(), 2, (at, y) -> new Pieces().add("locandina_botteghe", at.x(), y + 1, at.z(), f.verso())));
			}
		}
		return out;
	}

	private static void compera(ServerPlayer p, long ref) {
		MinecraftServer server = p.level().getServer();
		long day = giorno(server);
		if (!CommercioLibero.oggi(day) || ref > 0 && !ShopCommittee.member(ref)) {
			return;
		}
		String who = p.getUUID().toString();
		CommercioLibero before = LIBERO.di(server), after = before.acquisto(who, ref, day);
		if (after.timbri(who, day) == before.timbri(who, day)) {
			return;
		}
		LIBERO.salva(server, after);
		int n = after.timbri(who, day);
		dice(p, ChatFormatting.GREEN, n == CommercioLibero.TIMBRI ? "giornata.completa" : "giornata.timbro", n, CommercioLibero.TIMBRI);
		if (n == CommercioLibero.TIMBRI) {
			p.getInventory().placeItemBackInInventory(new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse("trapani_mafia:calia_simenza"))), Prediction.SERVER_ONLY);
		}
	}

	// ------------------------------------------------------------------ before the doors [CO-47, CO-44]

	private static Abito abito(PoiKind kind) {
		return switch (kind) {
			case BAR, CAFE -> Abito.BARISTA;
			case BAKERY, PASTRY -> Abito.PANETTIERE;
			case GREENGROCER -> Abito.FRUTTIVENDOLO;
			default -> null;
		};
	}

	private static List<Cliente> abituali(Chi c) {
		return NOTI.computeIfAbsent(c.ref(), k -> ResidentsFeature.census() == null ? List.of() : Abituali.di(ResidentsFeature.census().residents(), c.fronte().ingresso().x(), c.fronte().ingresso().z(), c.ref()));
	}

	private static void passa(ServerLevel city) {
		MinecraftServer server = city.getServer();
		long day = giorno(server), now = city.getGameTime();
		double hour = ora(server);
		if (CommercioLibero.oggi(day) && hour > 20.5 && andata != day) { // in the evening one counts how it went
			andata = day;
			int went = LIBERO.di(server).indice(ShopCommittee.quanti.getAsInt(), day);
			Locali.insieme(server, day, went);
			server.getPlayerList().getPlayers().forEach(p -> dice(p, ChatFormatting.GOLD, went >= 70 ? "giornata.andata.bene" : went >= 40 ? "giornata.andata.discreta" : "giornata.andata.piano", went));
		}
		int busy = 0;
		java.util.Set<String> seen = new java.util.HashSet<>();
		for (ServerPlayer p : city.players()) {
			for (Fronte f : Locali.vicine(p.getX(), p.getZ(), VEDE)) {
				Chi c = busy >= INSIEME * city.players().size() || !seen.add(f.id()) ? null : Serrande.chi(f, day);
				if (c == null) {
					continue;
				}
				Giornata g = Giornata.di(c.ore(day), day, hour, c.ref());
				int[] at = f.davanti();
				if (g != Giornata.DENTRO) {
					busy++;
					Accessorio hand = g == Giornata.SPAZZA ? Accessorio.SCOPA : g == Giornata.CONSEGNA ? Accessorio.SCATOLA_TRASLOCO : null;
					boolean step = g == Giornata.CONSEGNA && now / 40 % 6 < 3; // there and back with the boxes
					CittadinoEntity e = InServizio.tiene(city, "banco/" + f.id(), at[0] + (step ? f.dx() * 3 : 0), at[1] + (step ? f.dz() * 3 : 0), abito(c.mestiere()), hand);
					if (e != null) {
						BOTTEGAI.put(e, c);
						if (now / 40 % 3 == 0) {
							e.gesture(g == Giornata.SPAZZA ? Gesto.SPALA : g == Giornata.CONSEGNA ? Gesto.PORTA : g == Giornata.CASSA ? Gesto.SCRIVE : c.mestiere() == PoiKind.GREENGROCER ? Gesto.ABBANNIA : Gesto.BRACCIA_CONSERTE);
							if (g == Giornata.SPAZZA) {
								city.playSound(null, e.blockPosition(), SCOPA, SoundSource.NEUTRAL, 0.6f, 0.95f + city.getRandom().nextFloat() * 0.1f);
							} else if (g == Giornata.CASSA && now / 40 % 12 == 0) {
								city.playSound(null, e.blockPosition(), CASSA, SoundSource.NEUTRAL, 0.5f, 1);
							}
						}
					}
				}
				if (c.aperta(day, hour)) {
					for (Cliente k : abituali(c)) {
						if (k.qui(day, hour)) {
							CittadinoEntity e = InServizio.tiene(city, "cliente/" + f.id() + "/" + k.chi(), at[0] + (f.dx() == 0 ? 1 : f.dx()), at[1] + (f.dz() == 0 ? 1 : f.dz()), null, c.mestiere() == PoiKind.CLOTHES || c.mestiere() == PoiKind.SHOES
									? Accessorio.BUSTA_NEGOZIO : Accessorio.BORSA_SPESA, r -> r.id().equals(k.chi()));
							if (e != null) {
								CLIENTI.put(e, k);
							}
						}
					}
				}
			}
		}
	}

	/** The regular customers of a shop of one's own, and how they take the prices. */
	private static Pagina clienti(ServerPlayer p, String key) {
		MinecraftServer server = p.level().getServer();
		var o = it.trapanimafia.realestate.RealEstateService.proprieta(server, key);
		if (o == null || !o.ownedBy(p.getUUID()) || ResidentsFeature.census() == null) {
			return null;
		}
		Gestione g = Botteghe.gestione(server, key);
		Pagina.Penna w = new Pagina.Penna().titolo(t("clienti")).testo(t("clienti.testo"));
		for (Cliente c : Abituali.di(ResidentsFeature.census().residents(), o.x(), o.z(), Long.parseLong(key.substring(5)))) {
			Abituali.Umore m = Abituali.umore(c, g.prezzi(), g.fedelta());
			w.dato(Component.literal(c.nome()), t("umore." + m.name().toLowerCase(java.util.Locale.ROOT)));
			w.piccolo(t("clienti.quando", Component.translatable("trapani_mafia.compra.giorno." + c.giorno()), Orari.clock(c.ora()), Money.format(c.spesa())));
		}
		return w.pagina("clienti");
	}

	// ------------------------------------------------------------------ a word with them

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (BOTTEGAI.containsKey(npc)) {
			out.add(new DialogueOptions.Option("banco_affari", t("opzione.affari"), 70));
		} else if (CLIENTI.containsKey(npc)) {
			out.add(new DialogueOptions.Option("banco_cliente", t("opzione.cliente"), 70));
		} else if (r.identity().age() >= 25 && r.home() != null && it.trapanimafia.residents.sim.Paesani.town(r.id()) == null) {
			out.add(new DialogueOptions.Option("banco_spesa", t("opzione.spesa"), 71));
		}
	}

	private static DialogueOptions.Reply dice(String key, Object... args) {
		return DialogueOptions.Reply.of(Spoken.of(ModLang.text(ModLang.SICILIAN, K + key, args), ModLang.text(ModLang.ITALIAN, K + key, args), ModLang.text(ModLang.ENGLISH, K + key, args), "bottega"));
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		switch (id) {
			case "banco_affari" -> {
				Chi c = BOTTEGAI.get(npc);
				if (c == null) {
					return null;
				}
				if (c.stato() == Stato.LIQUIDA || c.stato() == Stato.NUOVO) {
					return dice(c.stato() == Stato.LIQUIDA ? "affari.liquida" : "affari.nuovo");
				}
				List<Cliente> all = abituali(c);
				long pick = Math.floorMod(c.ref() + giorno(p.level().getServer()), 4L);
				if (pick < 2 && !all.isEmpty()) {
					Cliente k = all.get((int) Math.floorMod(c.ref(), (long) all.size()));
					return dice("affari.cliente." + pick, k.nome());
				}
				return dice("affari." + pick);
			}
			case "banco_cliente" -> {
				return dice("cliente." + Math.floorMod(r.id().getLeastSignificantBits(), 4L));
			}
			case "banco_spesa" -> {
				CityRepository.Loaded city = CityRepository.get();
				if (city == null) {
					return null;
				}
				String shops = Abituali.elenco(Abituali.fiducia(r, city.data().pois()), q -> city.data().string(q.name()));
				return shops.isEmpty() ? dice("spesa.niente", Money.format(Abituali.spesa(r))) : dice("spesa", shops, Money.format(Abituali.spesa(r)));
			}
			default -> {
				return null;
			}
		}
	}
}
