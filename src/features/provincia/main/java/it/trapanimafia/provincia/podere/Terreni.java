package it.trapanimafia.provincia.podere;

import com.google.gson.Gson;
import com.mojang.serialization.Codec;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.core.Riparo;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.events.autisti.Autisti;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.provincia.Conferimento;
import it.trapanimafia.provincia.Filiera;
import it.trapanimafia.provincia.Tabella;
import it.trapanimafia.provincia.Piazze;
import it.trapanimafia.provincia.impresa.Imprese;
import it.trapanimafia.provincia.prevenzione.Divieto;
import it.trapanimafia.provincia.prevenzione.Pulizia;
import it.trapanimafia.realestate.InServizio;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.RealEstateService;
import it.trapanimafia.realestate.compra.Acquisto;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Paesani;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.usi.Usi;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.ColturaBlock;
import it.trapanimafia.world.Colture;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.provincia.attrezzi.Attrezzi;
import it.trapanimafia.provincia.attrezzi.Attrezzo;
import it.trapanimafia.world.Verde;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.Polygon2;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.guide.Luoghi;
import it.trapanimafia.world.live.SetUps;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The land of the province in the hands of who plays (phase 25 [IT-9 to IT-18]): bought before a notary once the neighbour has had his say, let by who has grown too old, given by the Comune because nobody went
 * there any more. One prunes, hoes, opens the water, picks by hand or takes on people for the day, always with their papers in order, and takes the load to the winery or to the mill. Server thread.
 */
public final class Terreni implements DialogueOptions.Provider {
	private static final String K = PaginaTerre.K;
	/** How many farms one can have. */
	public static final int MASSIMO = 3;
	private static final int ANNO = CityCalendar.CYCLE;
	private static final DelMondo<Map<String, String>> DATI = new DelMondo<>("poderi", Codec.unboundedMap(Codec.STRING, Codec.STRING), Map.of());
	private static final DelMondo<Map<String, String>> AFFARI = new DelMondo<>("poderi_affari", Codec.unboundedMap(Codec.STRING, Codec.STRING), Map.of());
	private static final Gson GSON = new Gson();
	private static final Map<String, Podere> PODERI = new HashMap<>();
	/** What each is after, by player. */
	private static final Map<String, Affare> TRATTATIVE = new HashMap<>();
	/** The plants already pruned this year, already picked today: "farm/day" or "farm/year" and where. */
	private static final Set<String> FATTE = new HashSet<>();

	private Terreni() {
	}

	public static void register() {
		DialogueOptions.register(new Terreni());
		SetUps.register(Terreni::intorno);
		Programme.register(Terreni::duty);
		Paesani.register(Terreni::duty);
		Usi.on(Terreni::cartello, "cartello_terra_*", "cassette_podere_*", "cancello_podere");
		Usi.on(Terreni::casotto, "casotto_attrezzi");
		Attrezzi.diChi("podere", (p, id) -> PODERI.containsKey(id) && PODERI.get(id).chi.equals(chi(p)));
		Usi.on(Terreni::pompa, "pozzo_podere");
		Usi.on(Terreni::paratoia, "paratoia_consorzio");
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer p && level instanceof ServerLevel city && city.dimension() == TrapaniWorld.LEVEL && !PODERI.isEmpty()
				? lavora(p, city, hit.getBlockPos()) : InteractionResult.PASS);
		Pagine.register("terre", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				String town = Comuni.IDS.contains(about) ? about : comune(p);
				return PaginaTerre.lista(town, PODERI, chi(p), TRATTATIVE.get(chi(p)), giorno(p));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				if (action.startsWith("apri:") && Particella.di(action.substring(5)) != null) {
					Pagine.apri(p, "podere:" + action.substring(5));
				}
			}
		});
		registraVendita();
		Campagna.register();
		Raccolti.register();
		Cantine.register();
		Frantoi.register();
		Dispense.register();
		Frutteti.register();
		Erbe.register();
		Pagine.register("podere", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Particella q = Particella.di(about);
				if (q == null) {
					return null;
				}
				Podere o = PODERI.get(about);
				if (o != null) {
					o.acconto = it.trapanimafia.provincia.vendita.Cooperative.acconto(p);
				}
				return PaginaTerre.scheda(q, o, TRATTATIVE.get(chi(p)), o != null && o.chi.equals(chi(p)), quanti(p) >= MASSIMO, coltivatore(p), notaio(q), giorno(p), ora(p), it.trapanimafia.provincia.fuoco.DopoIncendio.vincolo(q.cx(), q.cz(), Math.sqrt(q.mq()) / 2, giorno(p)), estratto(q, o != null && o.chi.equals(chi(p))));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Particella q = Particella.di(about);
				if (q != null) {
					Terreni.tasto(p, q, action.split(":"));
				}
			}
		});
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			pulisce();
			DATI.di(server).forEach((k, v) -> {
				if (Particella.di(k) != null) {
					PODERI.put(k, GSON.fromJson(v, Podere.class));
				}
			});
			AFFARI.di(server).forEach((k, v) -> TRATTATIVE.put(k, GSON.fromJson(v, Affare.class)));
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> pulisce());
		Riparo.server(server -> {
			if (server.getTickCount() % 100 == 61 && !(PODERI.isEmpty() && TRATTATIVE.isEmpty())) {
				vive(server);
			}
		});
	}

	private static void pulisce() {
		PODERI.clear();
		TRATTATIVE.clear();
		FATTE.clear();
	}

	private static String chi(ServerPlayer p) {
		return p.getUUID().toString();
	}

	private static long giorno(ServerPlayer p) {
		return CityCalendar.day(p.level().getServer().overworld().getOverworldClockTime());
	}

	private static double ora(ServerPlayer p) {
		return CityCalendar.hour(p.level().getServer().overworld().getOverworldClockTime());
	}

	private static String comune(ServerPlayer p) {
		Comuni.Profilo c = Comuni.at(p.getX(), p.getZ());
		return c == null ? "trapani" : c.id();
	}

	private static long quanti(ServerPlayer p) {
		return PODERI.values().stream().filter(o -> o.chi.equals(chi(p))).count();
	}

	/** Who has already taken a harvest somewhere works the land: the tax on more of it is another. */
	private static boolean coltivatore(ServerPlayer p) {
		return PODERI.values().stream().anyMatch(o -> o.chi.equals(chi(p)) && o.consegne > 0);
	}

	/** The extract of the land register, as soon as the map of the place is there. */
	private static it.trapanimafia.realestate.compra.Disegno estratto(Particella q, boolean mine) {
		CityRepository.Loaded data = CityRepository.ready(q.x(), q.z());
		return data == null ? null : Mappale.estratto(data, q, mine);
	}

	/** The farms of a player, for the pages of the country. */
	static List<Podere> di(ServerPlayer p) {
		return PODERI.values().stream().filter(o -> o.chi.equals(chi(p)) && !o.titolo.equals(Podere.VICINO)).sorted(java.util.Comparator.comparing(o -> o.id)).toList();
	}

	/** Where the notaries sign, by town, once found. */
	private static final Map<String, int[]> NOTAI = new HashMap<>();

	/** Where the notary of a town signs: at its bank, or at the town hall; null while the map of the town is not there [NC3-324]. */
	private static int[] notaio(Particella q) {
		int[] known = NOTAI.get(q.comune());
		int[] mid = Piazze.centro(q.comune());
		if (known != null || CityRepository.ready(mid[0], mid[1]) == null) {
			return known;
		}
		int[] at = Luoghi.vicini(mid[0], mid[1], 6_000, k -> k == PoiKind.BANK).stream().findFirst().or(() -> Luoghi.vicini(mid[0], mid[1], 6_000, k -> k == PoiKind.TOWNHALL).stream().findFirst()).map(b -> Luoghi.davanti(b, mid[0], mid[1])).orElse(mid);
		NOTAI.put(q.comune(), at);
		return at;
	}

	/** A farm when it is of who plays; else null. */
	static Podere mio(ServerPlayer p, String id) {
		Podere o = PODERI.get(id);
		return o != null && o.chi.equals(chi(p)) ? o : null;
	}

	/** What a player has, counted: farms, barrels of their cellars, olive groves, mills, square metres. */
	public static int[] riassunto(ServerPlayer p) {
		int[] out = new int[5];
		for (Podere o : di(p)) {
			out[0]++;
			out[1] += o.cantina == null ? 0 : Math.max(1, o.cantina.botti.size());
			out[2] += o.coltura() == Coltura.OLIVO ? 1 : 0;
			out[3] += o.frantoio == null ? 0 : 1;
			out[4] += o.dove().mq();
		}
		return out;
	}

	/** How many barrels of a player have the name of the zone. */
	public static int denominazioni(ServerPlayer p) {
		return (int) di(p).stream().filter(o -> o.cantina != null).flatMap(o -> o.cantina.botti.stream()).filter(b -> b.denominazione).count();
	}

	/** Whether a player has any. */
	public static boolean ne(ServerPlayer p) {
		return !di(p).isEmpty();
	}

	/** Whether somebody has a farm: theirs, or let to them. */
	public static boolean tiene(String who, String id) {
		Podere o = PODERI.get(id);
		return o != null && o.chi.equals(who);
	}

	/** Whether a farm is somebody's own, and not only let to them. */
	public static boolean proprio(String who, String id) {
		return tiene(who, id) && PODERI.get(id).titolo.equals(Podere.PROPRIETA);
	}

	static void salva(MinecraftServer server) {
		Map<String, String> all = new HashMap<>(), deals = new HashMap<>();
		PODERI.forEach((k, o) -> all.put(k, GSON.toJson(o)));
		TRATTATIVE.forEach((k, a) -> deals.put(k, GSON.toJson(a)));
		DATI.salva(server, Map.copyOf(all));
		AFFARI.salva(server, Map.copyOf(deals));
	}

	/** On which day each piece of land was given up. */
	private static final DelMondo<Map<String, Long>> LASCIATI = new DelMondo<>("poderi_lasciati", Codec.unboundedMap(Codec.STRING, Codec.LONG), Map.of());

	private static void lascia(MinecraftServer server, String id, long day) {
		Map<String, Long> all = new HashMap<>(LASCIATI.di(server));
		all.put(id, day);
		LASCIATI.salva(server, Map.copyOf(all));
	}

	/** Somebody takes a piece of land, as it is: what was already picked this season does not grow again. */
	private static Podere prende(MinecraftServer server, String who, String name, Particella q, String title, long day) {
		Podere o = Podere.nuovo(who, name, q, title, day);
		if (Podere.spoglio(q.coltura(), LASCIATI.di(server).getOrDefault(q.id(), Long.MIN_VALUE / 2), day)) {
			o.attesi = 0;
		}
		return o;
	}

	/** Something at the edge of a farm is another now: it is put up again. */
	static void cambiato(MinecraftServer server) {
		salva(server);
		SetUps.again();
	}

	private static void sms(MinecraftServer server, String who, String from, String key, Object... args) {
		ServerPlayer p = server.getPlayerList().getPlayer(UUID.fromString(who));
		if (p != null) {
			PhoneService.notify(p, Component.translatable(K + "mittente." + from), "terreni", Component.translatable(K + "sms." + key, args));
		}
	}

	// ------------------------------------------------------------------ the days go by

	private static void vive(MinecraftServer server) {
		long clock = server.overworld().getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		boolean changed = false, looks = false;
		for (Map.Entry<String, Podere> e : new HashMap<>(PODERI).entrySet()) {
			Podere o = e.getValue();
			if (o.titolo.equals(Podere.VICINO)) {
				if (day >= o.fino) {
					PODERI.remove(e.getKey());
					looks = true;
				}
				continue;
			}
			String ill = o.malanno;
			int crates = o.cassette, still = o.attesi;
			boolean well = o.pozzo;
			if (o.giorno < day) {
				o.fino(day);
				ordinanza(server, o, day);
				looks |= minaccia(server, o, day);
				changed = true;
			}
			int got = o.sera(day, hour);
			if (got > 0) {
				sms(server, o.chi, "caposquadra", "squadra_fatto", PaginaTerre.numero(got), PaginaTerre.numero(o.attesi));
			} else if (got < 0) { // the season is over before a good day: the wages go back
				ServerPlayer p = server.getPlayerList().getPlayer(UUID.fromString(o.chi));
				if (p != null) {
					EconomyService.earn(p, PaginaTerre.giornata(), true, "trapani_mafia.ledger.podere_squadra", "");
				}
				sms(server, o.chi, "caposquadra", "squadra_niente");
			}
			if (still == 0 && o.attesi > 0) {
				sms(server, o.chi, "vicino", "raccolta." + o.coltura().id(), PaginaTerre.numero(o.attesi));
			}
			if (ill.isEmpty() && !o.malanno.isEmpty()) {
				sms(server, o.chi, "vicino", "malanno." + o.malanno);
			}
			if (o.pozzo != well) {
				sms(server, o.chi, "genio", "pozzo_fatto");
			}
			looks |= got != 0 || (crates > 0) != (o.cassette > 0) || o.pozzo != well || (still > 0) != (o.attesi > 0);
			if (day >= o.fino) {
				PODERI.remove(e.getKey());
				lascia(server, e.getKey(), day);
				looks = true;
				sms(server, o.chi, o.titolo.equals(Podere.BANDO) ? "comune" : "vicino", "scaduto");
			}
		}
		for (Map.Entry<String, Affare> e : new HashMap<>(TRATTATIVE).entrySet()) {
			looks |= passo(server, e.getKey(), e.getValue(), day, hour);
		}
		if (looks) {
			cambiato(server);
		} else if (changed) {
			salva(server);
		}
	}

	/** Somebody has asked for money, or something has been broken in the night (phase 25 [IT-48]); only while who has the farm is there to do something about it. @return whether something looks different */
	private static boolean minaccia(MinecraftServer server, Podere o, long day) {
		ServerPlayer p = server.getPlayerList().getPlayer(UUID.fromString(o.chi));
		boolean ash = o.minaccia.cenere(day - 1) && !o.minaccia.cenere(day);
		String what = p == null ? null : o.minaccia.giorno(o.id, day, o.florido(), FactionsFeature.profile(p).flags().contains("white_list"));
		if (what == null) {
			return ash;
		}
		switch (what) {
			case Minaccia.ATTREZZO -> {
				Attrezzo gone = Attrezzi.sparisce(server, "podere/" + o.id);
				sms(server, o.chi, "vicino", gone == null ? "minaccia.casotto" : "minaccia.attrezzo", gone == null ? "" : Component.translatable("item.trapani_mafia." + gone.id));
			}
			case Minaccia.FUOCO -> {
				o.salute = Math.max(12, o.salute - 7);
				sms(server, o.chi, "pompieri", "minaccia.fuoco");
			}
			default -> sms(server, o.chi, "vicino", "minaccia.richiesta");
		}
		return true;
	}

	/** One reports it, with the association at one's side: what was lost comes back, and in all that town the neighbours keep watch in turns. */
	private static void denuncia(ServerPlayer p, Podere o, long day) {
		long back = o.minaccia.denuncia(day);
		if (back < 0) {
			return;
		}
		String town = o.dove().comune();
		PODERI.values().stream().filter(x -> x.chi.equals(o.chi) && x.dove().comune().equals(town)).forEach(x -> {
			x.minaccia.richiesta = -1;
			x.minaccia.protetta = Math.max(x.minaccia.protetta, o.minaccia.protetta);
		});
		if (back > 0) {
			EconomyService.earn(p, back, true, "trapani_mafia.ledger.fondo_solidarieta", "");
		}
		it.trapanimafia.provincia.Anticorpi.denuncia(p.level().getServer(), town);
		FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(it.trapanimafia.factions.Profile.CITY, 4));
		dice(p, ChatFormatting.GREEN, back > 0 ? "denuncia_fondo" : "denuncia", Money.format(back));
	}

	/** The order of the Comune before the summer (phase 26 [VF-34]): whoever has a field mows it, or pays for it. */
	private static void ordinanza(MinecraftServer server, Podere o, long day) {
		switch (Pulizia.giorno(o.erba, o.pulito, day)) {
			case AVVISO -> sms(server, o.chi, "comune", "pulizia.avviso", Pulizia.PRIMA, Pulizia.ERBA);
			case PULITO -> {
				o.pulito = true;
				sms(server, o.chi, "comune", "pulizia.bene");
			}
			case DIFFIDA -> sms(server, o.chi, "comune", "pulizia.diffida", Pulizia.DOPO, Pulizia.ERBA);
			case MULTA -> {
				o.pulito = true;
				o.erba = 12;
				long fine = Divieto.costo("multa_terreno"), work = Divieto.costo("pulizia_del_comune");
				ServerPlayer p = server.getPlayerList().getPlayer(UUID.fromString(o.chi));
				if (p != null) {
					EconomyService.pay(p, fine + work, "trapani_mafia.ledger.pulizia_terreno", "");
				}
				sms(server, o.chi, "comune", "pulizia.multa", Money.format(fine), Money.format(work));
			}
			case FINITA -> o.pulito = false;
			case NIENTE -> {
			}
		}
		spenti();
	}

	/** Tells the fires of the country which fields have nothing left to burn. */
	private static void spenti() {
		it.trapanimafia.provincia.fuoco.Terreno.puliti(PODERI.values().stream().filter(o -> o.pulito && !o.titolo.equals(Podere.VICINO)).map(o -> o.dove().bordi()).filter(java.util.Objects::nonNull).toList());
	}

	/** How the fields of a player are for the summer, by their name: "bene", "male", or "presto" when it is not the season. */
	public static Map<String, String> puliti(ServerPlayer p, long day) {
		Map<String, String> out = new java.util.LinkedHashMap<>();
		for (Podere o : PODERI.values()) {
			if (o.chi.equals(chi(p)) && !o.titolo.equals(Podere.VICINO)) {
				out.put(PaginaTerre.nome(o.dove()).getString(), o.pulito || o.erba <= Pulizia.ERBA ? "bene" : Divieto.mancano(day) > Pulizia.PRIMA ? "presto" : "male");
			}
		}
		return out;
	}

	/** A deal goes on by itself: the neighbour answers, the list comes out, the days to sign go by. */
	private static boolean passo(MinecraftServer server, String who, Affare a, long day, double hour) {
		Particella q = Particella.di(a.id);
		ServerPlayer p = server.getPlayerList().getPlayer(UUID.fromString(who));
		if (q == null || p == null) {
			return false;
		}
		if (a.tipo.equals(Affare.COMPRA) && PODERI.containsKey(a.id)) { // somebody else has signed first
			TRATTATIVE.remove(who);
			EconomyService.earn(p, a.caparra, true, "trapani_mafia.ledger.podere_caparra", "");
			sms(server, who, "notaio", "gia_venduto", Money.format(a.caparra));
			return true;
		}
		if (a.libero) {
			if (day > a.da + Affare.ROGITO) {
				TRATTATIVE.remove(who);
				sms(server, who, "notaio", "rogito_scaduto", Money.format(a.caparra));
				return true;
			}
			ServerLevel city = TrapaniWorld.level(server);
			int[] at = notaio(q);
			if (city != null && at != null && Acquisto.notaio(day, hour) && Math.hypot(p.getX() - at[0], p.getZ() - at[1]) < 90) {
				InServizio.tiene(city, "notaio/" + at[0] + "/" + at[1], at[0], at[1], Abito.AVVOCATO, Accessorio.BORSA_AVVOCATO);
			}
			return false;
		}
		if (!a.scade(day) || hour < 9) {
			return false;
		}
		if (a.tipo.equals(Affare.BANDO)) {
			if (a.posto > 1) { // the list has come out already: one is waiting to have it looked at again
				return riesame(server, p, who, a, q, day);
			}
			int points = punti(p, a.piano, q.comune()), place = a.posto(points);
			if (place == 1 && !PODERI.containsKey(a.id) && quanti(p) < MASSIMO) {
				Podere o = prende(server, who, p.getGameProfile().name(), q, Podere.BANDO, day);
				o.fino = day + 3L * ANNO;
				PODERI.put(a.id, o);
				TRATTATIVE.remove(who);
				sms(server, who, "comune", "bando_vinto", points, PaginaTerre.nome(q));
			} else if (place == 1) {
				TRATTATIVE.remove(who);
				sms(server, who, "comune", "bando_perso", place, points, a.rivali()[0]);
			} else {
				a.perso(place, points, day);
				sms(server, who, "comune", "bando_perso", place, points, a.rivali()[0]);
			}
			return true;
		}
		if (a.prelazione()) {
			TRATTATIVE.remove(who);
			EconomyService.earn(p, a.caparra, true, "trapani_mafia.ledger.podere_caparra", "");
			Podere o = Podere.nuovo("", "", q, Podere.VICINO, day);
			o.fino = day + ANNO;
			PODERI.put(a.id, o);
			sms(server, who, "notaio", "prelazione_si", Money.format(a.caparra));
			return true;
		}
		a.libero = true;
		a.da = day;
		sms(server, who, "notaio", "prelazione_no", PaginaTerre.nome(q));
		return true;
	}

	/** What becomes of a lost call: nothing, when nobody asks; or the office counts again, and now and then it had been wrong. @return whether something has changed */
	private static boolean riesame(MinecraftServer server, ServerPlayer p, String who, Affare a, Particella q, long day) {
		if (!a.finito(day)) {
			return false;
		}
		TRATTATIVE.remove(who);
		if (a.riesame < 0) {
			return true;
		}
		if (a.sbagliata() && !PODERI.containsKey(a.id) && quanti(p) < MASSIMO) {
			Podere o = prende(server, who, p.getGameProfile().name(), q, Podere.BANDO, day);
			o.fino = day + 3L * ANNO;
			PODERI.put(a.id, o);
			sms(server, who, "comune", "riesame_si", PaginaTerre.nome(q));
		} else {
			sms(server, who, "comune", "riesame_no", a.posto, a.punti);
		}
		return true;
	}

	private static int punti(ServerPlayer p, String plan, String town) {
		boolean here = RealEstateService.holdings(p.level().getServer(), p.getUUID()).stream().anyMatch(e -> {
			Comuni.Profilo c = Comuni.at(e.getValue().x(), e.getValue().z());
			return c != null && c.id().equals(town);
		});
		return Affare.punti(plan, quanti(p) == 0, here);
	}

	// ------------------------------------------------------------------ the buttons

	private static boolean paga(ServerPlayer p, long cents, String ledger, Particella q) {
		if (EconomyService.pay(p, cents, ledger, Comuni.of(q.comune()).nome())) {
			return true;
		}
		p.sendSystemMessage(Component.translatable("trapani_mafia.home.no_money", Money.format(cents)).withStyle(ChatFormatting.RED));
		return false;
	}

	private static void dice(ServerPlayer p, ChatFormatting colour, String key, Object... args) {
		p.sendSystemMessage(Component.translatable(K + "msg." + key, args).withStyle(colour));
	}

	private static void tasto(ServerPlayer p, Particella q, String[] w) {
		MinecraftServer server = p.level().getServer();
		long day = giorno(p);
		String who = chi(p);
		Podere o = PODERI.get(q.id());
		Affare deal = TRATTATIVE.get(who);
		switch (w[0]) {
			case "lista" -> {
				Pagine.apri(p, "terre:" + q.comune());
				return;
			}
			case "portami" -> {
				if (ServerPlayNetworking.canSend(p, Autisti.Meta.TYPE)) {
					ServerPlayNetworking.send(p, new Autisti.Meta(q.cx(), q.cz(), K + "meta", 0xFF6E8E3C));
				}
				return;
			}
			default -> {
			}
		}
		if (o != null && o.chi.equals(who)) {
			o.fino(day);
			String before = aspetto(o);
			gestisce(p, q, o, w, day);
			if (before.equals(aspetto(o))) {
				salva(server);
			} else {
				cambiato(server);
			}
			return;
		}
		if (o != null) {
			return;
		}
		if (deal != null && deal.id.equals(q.id()) && deal.posto > 1) {
			if (w[0].equals("riesame") && deal.riesame < 0 && paga(p, Tabella.cents("terra.riesame"), "trapani_mafia.ledger.podere_riesame", q)) {
				deal.riesame = day;
				dice(p, ChatFormatting.GREEN, "riesame");
			} else if (w[0].equals("rinuncia")) {
				TRATTATIVE.remove(who);
			}
			salva(server);
			return;
		}
		if (w[0].equals("rogito")) {
			rogito(p, q, deal, day);
			return;
		}
		if (deal != null || quanti(p) >= MASSIMO) {
			return;
		}
		switch (w[0]) {
			case "proponi" -> {
				Affare a = Affare.compra(q, who, day);
				if (q.come() == Particella.Come.VENDITA && paga(p, a.caparra, "trapani_mafia.ledger.podere_caparra", q)) {
					TRATTATIVE.put(who, a);
				}
			}
			case "affitta" -> {
				if (q.come() == Particella.Come.AFFITTO && paga(p, q.canone(day), "trapani_mafia.ledger.podere_affitto", q)) {
					Podere n = prende(server, who, p.getGameProfile().name(), q, Podere.AFFITTO, day);
					n.fino = day + ANNO;
					PODERI.put(q.id(), n);
					dice(p, ChatFormatting.GREEN, "affittato");
				}
			}
			case "bando" -> {
				if (q.come() == Particella.Come.BANDO && w.length > 1 && List.of(Affare.PIANI).contains(w[1])) {
					TRATTATIVE.put(who, Affare.bando(q, who, w[1], day));
				}
			}
			default -> {
				return;
			}
		}
		cambiato(server);
	}

	/** What one sees of a farm from the road: when it is the same, nothing has to be put up again. */
	private static String aspetto(Podere o) {
		return o.cassette / 800 + "/" + (o.cassette > 0) + "/" + (o.attesi > 0) + "/" + (o.potate > 4) + "/" + o.pozzo + "/" + (o.pozzoScavo >= 0) + "/" + o.consorzio + "/" + (o.erba > 85) + "/" + (o.cantina != null);
	}

	private static void rogito(ServerPlayer p, Particella q, Affare a, long day) {
		if (a == null || !a.id.equals(q.id()) || !a.libero) {
			return;
		}
		int[] at = notaio(q);
		if (at == null) {
			return;
		}
		if (p.level().dimension() != TrapaniWorld.LEVEL || Math.hypot(p.getX() - at[0], p.getZ() - at[1]) > 20) {
			dice(p, ChatFormatting.GRAY, "dal_notaio", at[0], at[1]);
			return;
		}
		if (!Acquisto.notaio(day, ora(p))) {
			dice(p, ChatFormatting.GRAY, "notaio_chiuso");
			return;
		}
		if (!paga(p, a.conto(coltivatore(p)).totale(), "trapani_mafia.ledger.podere_rogito", q)) {
			return;
		}
		TRATTATIVE.remove(chi(p));
		PODERI.put(q.id(), prende(p.level().getServer(), chi(p), p.getGameProfile().name(), q, Podere.PROPRIETA, day));
		p.level().playSound(null, p.blockPosition(), SoundEvents.BOOK_PAGE_TURN.value(), SoundSource.PLAYERS, 1, 0.9f);
		dice(p, ChatFormatting.GREEN, "rogito", PaginaTerre.nome(q));
		cambiato(p.level().getServer());
	}

	private static void gestisce(ServerPlayer p, Particella q, Podere o, String[] w, long day) {
		int month = Tempo.mese(day);
		switch (w[0]) {
			case "tratta" -> {
				if (!o.malanno.isEmpty() && paga(p, PaginaTerre.cents("trattamento_euro"), "trapani_mafia.ledger.podere_lavori", q)) {
					o.malanno = "";
				}
			}
			case "fresa" -> {
				if (o.erba >= 20 && paga(p, PaginaTerre.cents("fresatura_euro"), "trapani_mafia.ledger.podere_lavori", q)) {
					o.erba = 0;
				}
			}
			case "potatore" -> {
				if (o.siPota(month) && paga(p, PaginaTerre.cents("potatore_euro"), "trapani_mafia.ledger.podere_lavori", q)) {
					o.potate = Podere.POTATE;
				}
			}
			case "squadra" -> {
				if (o.attesi > 0 && o.squadra < 0 && paga(p, PaginaTerre.giornata(), "trapani_mafia.ledger.podere_squadra", q)) {
					o.squadra = ora(p) < 8 ? day : day + 1;
					dice(p, ChatFormatting.GREEN, "squadra");
				}
			}
			case "porta" -> {
				if (o.cassette <= 0 || q.alCancello()) {
					return;
				}
				if (Math.hypot(p.getX() - q.cx(), p.getZ() - q.cz()) > 90) {
					dice(p, ChatFormatting.GRAY, "al_podere");
					return;
				}
				Conferimento.parte(p, q.coltura().opificio, new Mio(o, Math.min(CARICO, o.cassette), o.qualita(day), w.length > 1 && w[1].equals("olio")));
			}
			case "grossista" -> {
				if (q.alCancello() && o.cassette > 0) {
					long pay = PaginaTerre.grossista(o, day);
					if (q.coltura() == Coltura.AGRUMI) { // some for the house
						int home = Math.min(32, o.cassette / 20);
						Raccolti.miei(p, "arance", Math.max(1, home));
					}
					o.cassette = 0;
					o.consegne++;
					Imprese.vende(p, pay, "trapani_mafia.ledger.podere_raccolto", "Ortofrutta all'ingrosso");
					dice(p, ChatFormatting.GREEN, "grossista", Money.format(pay));
				}
			}
			case "pozzo" -> {
				if (!o.pozzo && o.pozzoScavo < 0 && o.pozzoChiesto < 0) {
					o.pozzoChiesto = day;
				} else if (!o.pozzo && o.pozzoScavo < 0 && o.autorizzato(day) && paga(p, PaginaTerre.cents("pozzo_euro"), "trapani_mafia.ledger.podere_lavori", q)) {
					o.pozzoScavo = day;
				}
			}
			case "consorzio" -> {
				if (!o.consorzio && paga(p, PaginaTerre.cents("consorzio_euro"), "trapani_mafia.ledger.podere_acqua", q)) {
					o.consorzio = true;
				}
			}
			case "rinnova" -> {
				if (!o.titolo.equals(Podere.AFFITTO) || o.fino - day > 7) {
					return;
				}
				if (o.salute < 25) { // who has let it does not want to see it die
					dice(p, ChatFormatting.RED, "non_rinnova");
				} else if (paga(p, q.canone(day), "trapani_mafia.ledger.podere_affitto", q)) {
					o.fino += ANNO;
				}
			}
			case "banchetto" -> Pagine.apri(p, "banchetto:podere/" + q.id());
			case "frantoio" -> {
				if (q.coltura() == Coltura.OLIVO) {
					Pagine.apri(p, "frantoio:" + q.id());
				}
			}
			case "denuncia" -> denuncia(p, o, day);
			case "agriturismo" -> Pagine.apri(p, "agriturismo:" + q.id());
			case "cooperativa" -> { // their lorry comes to the gate [IT-32]
				long worth = PaginaTerre.alla(o, day), now = o.cassette > 0 ? it.trapanimafia.provincia.vendita.Cooperative.raccolto(p, worth) : 0;
				if (now > 0) {
					o.cassette = 0;
					o.consegne++;
					dice(p, ChatFormatting.GREEN, "cooperativa", Money.format(worth), Money.format(now));
				}
			}
			case "cantina" -> {
				if (q.coltura() == Coltura.VITE) {
					Pagine.apri(p, "cantina:" + q.id());
				}
			}
			case "vendi" -> {
				if (o.titolo.equals(Podere.PROPRIETA)) {
					Pagine.apri(p, "podere_vendi:" + q.id());
				}
			}
			case "lascia" -> {
				if (!o.titolo.equals(Podere.PROPRIETA)) {
					Pagine.apri(p, "podere_vendi:" + q.id());
				}
			}
			default -> {
			}
		}
	}

	/** Are you sure: it cannot be taken back. */
	static void registraVendita() {
		Pagine.register("podere_vendi", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Podere o = PODERI.get(about);
				return o == null || !o.chi.equals(chi(p)) ? null : new Pagina.Penna().titolo(PaginaTerre.nome(o.dove())).testo(PaginaTerre.t(o.titolo.equals(Podere.PROPRIETA) ? "sicuro_vendi" : "sicuro_lascia", Money.format(o.dove().valore(giorno(p)) * 9 / 10)))
						.tasto(PaginaTerre.t("tasto.si"), "podere_vendi:si").tasto(PaginaTerre.t("tasto.no"), "podere_vendi:no").pagina("podere_vendi");
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Podere o = PODERI.get(about);
				if (o != null && o.chi.equals(chi(p)) && action.equals("si")) {
					PODERI.remove(about);
					lascia(p.level().getServer(), about, giorno(p));
					if (o.titolo.equals(Podere.PROPRIETA)) {
						EconomyService.earn(p, o.dove().valore(giorno(p)) * 9 / 10, true, "trapani_mafia.ledger.podere_venduto", Comuni.of(o.dove().comune()).nome());
					}
					cambiato(p.level().getServer());
				}
				Pagine.apri(p, "podere:" + about);
			}
		});
	}

	/** The most a trailer takes. */
	private static final int CARICO = 4_000;

	/** A load of one's own on its way: it leaves the crates only when it has been weighed. */
	private record Mio(Podere o, int chili, double qualita, boolean olio) implements Conferimento.Carico {
		/** What is still in the crates: what has gone to the co-operative or to the mill meanwhile is not weighed again. */
		@Override
		public int chili() {
			return Math.min(chili, o.cassette);
		}

		@Override
		public double pregio() {
			return o.dove().varieta().prezzo;
		}

		@Override
		public void arriva(ServerPlayer p, Conferimento.Bolletta b) {
			int went = chili();
			if (went <= 0) {
				dice(p, ChatFormatting.GRAY, "carico_vuoto");
				return;
			}
			o.cassette -= went;
			o.consegne++;
			if (olio) {
				int litres = (int) Math.round(b.netto() * Coltura.numero("resa_olio_percento") / 100 * (0.7 + 0.3 * Math.clamp(b.qualita() / 15.4, 0, 1.2)));
				long milling = Math.round(b.netto() / 100.0 * Coltura.numero("molitura_euro_quintale") * 100);
				int home = Math.clamp(litres, 1, 12);
				long pay = Math.max(0, (litres - home) * PaginaTerre.cents("olio_euro_litro") - milling);
				Raccolti.miei(p, "olio_nuovo", home);
				if (pay > 0) {
					Imprese.vende(p, pay, "trapani_mafia.ledger.podere_raccolto", "");
				}
				dice(p, ChatFormatting.GREEN, "olio", litres, home, Money.format(milling), Money.format(pay));
			} else {
				Imprese.vende(p, b.valore(), "trapani_mafia.ledger.podere_raccolto", "");
				dice(p, ChatFormatting.GREEN, "venduto", PaginaTerre.numero(b.netto()), Money.format(b.valore()));
			}
			cambiato(p.level().getServer());
		}
	}

	// ------------------------------------------------------------------ with one's own hands

	/** The farm of a player a place is in, or null. */
	private static Podere mio(ServerPlayer p, int x, int z) {
		for (Podere o : PODERI.values()) {
			Particella q = o.dove();
			if (o.chi.equals(chi(p)) && Math.abs(q.x() - x) < 700 && Math.abs(q.z() - z) < 700) { // a citrus garden is that large
				Polygon2 edge = q.bordi();
				if (edge != null && edge.containsBlock(x, z)) {
					return o;
				}
			}
		}
		return null;
	}

	private static boolean pianta(BlockState s, Coltura c) {
		return switch (c) {
			case VITE -> s.is(Colture.VITE) || s.is(Colture.ALBERELLO); // on the islands it grows low, as a bush
			case OLIVO -> s.is(Verde.FOGLIE_OLIVO);
			case AGRUMI -> s.is(Verde.FOGLIE_AGRUMI);
		};
	}

	private static InteractionResult lavora(ServerPlayer p, ServerLevel city, BlockPos at) {
		ItemStack hand = p.getMainHandItem();
		boolean own = Attrezzi.di(hand) != null, hoe = hand.is(ItemTags.HOES) || Attrezzi.in(hand, Attrezzo.ZAPPA), shears = hand.is(Items.SHEARS) || Attrezzi.in(hand, Attrezzo.FORBICI);
		BlockState s = city.getBlockState(at);
		if (!hoe && !shears && !(hand.isEmpty() && (s.getBlock() instanceof ColturaBlock || s.is(Verde.FOGLIE_OLIVO) || s.is(Verde.FOGLIE_AGRUMI)))) {
			return InteractionResult.PASS;
		}
		Podere o = mio(p, at.getX(), at.getZ());
		if (o == null) {
			return InteractionResult.PASS;
		}
		long day = CityCalendar.day(city.getOverworldClockTime());
		o.fino(day);
		Coltura c = o.coltura();
		if (hoe) {
			int worth = own ? o.erba < 4 ? 0 : Attrezzi.usa(p, hand) : 1;
			if (own && worth == 0 && o.erba >= 4) {
				return InteractionResult.SUCCESS;
			}
			if (o.zappa(5 * worth)) {
				if (!own) {
					hand.hurtAndBreak(1, p, InteractionHand.MAIN_HAND);
				}
				city.playSound(null, at, SoundEvents.HOE_TILL, SoundSource.PLAYERS, 1, 1);
			}
			p.sendOverlayMessage(Component.translatable(K + "msg.erba", Math.round(o.erba)));
			salva(city.getServer());
			return InteractionResult.SUCCESS;
		}
		if (!pianta(s, c)) {
			return InteractionResult.PASS;
		}
		// one plant once: a stretch of the row, a branch of the tree
		String plant = o.id + "/" + (shears ? "p" + day / ANNO : "r" + day) + "/" + (at.getX() >> 1) + "," + (c == Coltura.VITE ? 0 : at.getY() >> 1) + "," + (at.getZ() >> 1);
		if (shears) {
			if (!o.siPota(Tempo.mese(day))) {
				p.sendOverlayMessage(Component.translatable(K + (o.potate >= Podere.POTATE ? "msg.potato" : "msg.non_si_pota")));
			} else if (FATTE.contains(plant)) {
				p.sendOverlayMessage(Component.translatable(K + "msg.gia"));
			} else {
				int worth = own ? Attrezzi.usa(p, hand) : 1;
				if (worth == 0) {
					return InteractionResult.SUCCESS;
				}
				FATTE.add(plant);
				o.potate = Math.min(Podere.POTATE, o.potate + worth);
				if (!own) {
					hand.hurtAndBreak(1, p, InteractionHand.MAIN_HAND);
				}
				city.playSound(null, at, SoundEvents.CROP_BREAK.value(), SoundSource.PLAYERS, 1, 1.3f);
				p.sendOverlayMessage(Component.translatable(K + "msg.poti", o.potate, Podere.POTATE));
				salva(city.getServer());
			}
			return InteractionResult.SUCCESS;
		}
		if (o.attesi <= 0 || !Filiera.di(c.filiera).raccoglie(day)) {
			return InteractionResult.PASS;
		}
		if (!FATTE.add(plant)) {
			p.sendOverlayMessage(Component.translatable(K + "msg.gia"));
			return InteractionResult.SUCCESS;
		}
		boolean first = o.cassette == 0;
		ItemStack basket = Attrezzi.ha(p, Attrezzo.CESTO); // with a basket on the arm one picks a fifth more
		int got = o.coglie((c == Coltura.OLIVO ? 12 : 20) * (basket.isEmpty() ? 10 : 12) / 10, day);
		if (!basket.isEmpty()) {
			Attrezzi.usa(p, basket);
		}
		city.playSound(null, at, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.PLAYERS, 0.9f, 1);
		p.sendOverlayMessage(Component.translatable(K + "msg.cogli", got, PaginaTerre.numero(o.cassette)));
		if (first) {
			cambiato(city.getServer());
		} else {
			salva(city.getServer());
		}
		return InteractionResult.SUCCESS;
	}

	/** The land whose gate is near a block. */
	static Particella vicina(BlockPos at) {
		return Particella.tutte().stream().filter(q -> Math.hypot(q.cx() - at.getX(), q.cz() - at.getZ()) < 24).min(java.util.Comparator.comparingDouble(q -> Math.hypot(q.cx() - at.getX(), q.cz() - at.getZ()))).orElse(null);
	}

	public static boolean cartello(ServerPlayer p, ServerLevel city, BlockPos pos, BlockState state) {
		if (Frutteti.cartello(p, pos)) {
			return true;
		}
		Particella q = vicina(pos);
		if (q == null) {
			return false;
		}
		Pagine.mostra(p, "podere:" + q.id());
		return true;
	}

	/** The door of the shed: the tools for whom the farm is of, its sheet for everybody else. */
	public static boolean casotto(ServerPlayer p, ServerLevel city, BlockPos pos, BlockState state) {
		Particella q = vicina(pos);
		return q != null && Attrezzi.apre(p, "podere/" + q.id()) || cartello(p, city, pos, state);
	}

	public static boolean pompa(ServerPlayer p, ServerLevel city, BlockPos pos, BlockState state) {
		Particella q = vicina(pos);
		Podere o = q == null ? null : PODERI.get(q.id());
		if (o == null || !o.chi.equals(chi(p))) {
			return false;
		}
		if (o.acqua > 90) {
			p.sendOverlayMessage(Component.translatable(K + "msg.bagnato"));
		} else if (paga(p, PaginaTerre.cents("corrente_pozzo_euro"), "trapani_mafia.ledger.podere_acqua", q)) {
			o.acqua = 100;
			city.playSound(null, pos, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 1, 0.7f);
			p.sendOverlayMessage(Component.translatable(K + "msg.irrigato"));
			salva(city.getServer());
		}
		return true;
	}

	public static boolean paratoia(ServerPlayer p, ServerLevel city, BlockPos pos, BlockState state) {
		Particella q = vicina(pos);
		Podere o = q == null ? null : PODERI.get(q.id());
		if (o == null || !o.chi.equals(chi(p))) {
			return false;
		}
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		String how = o.apre(day, CityCalendar.weekday(day), CityCalendar.hour(clock));
		if (how.equals("multa")) {
			long fine = Math.min(PaginaTerre.cents("multa_acqua_euro"), EconomyService.wallet(p).cash());
			if (fine > 0) {
				EconomyService.pay(p, fine, "trapani_mafia.ledger.podere_acqua", "");
			}
		}
		city.playSound(null, pos, how.equals("si") ? SoundEvents.BUCKET_EMPTY : SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 1, 0.8f);
		p.sendSystemMessage(Component.translatable(K + "msg.paratoia." + how, Component.translatable("trapani_mafia.giorno." + o.turno()), CityCalendar.clock(o.turnoDalle())).withStyle(how.equals("si") ? ChatFormatting.GREEN : ChatFormatting.GOLD));
		salva(city.getServer());
		return true;
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (r.profession() == Profession.CONTADINO && quanti(p) > 0) {
			out.add(new DialogueOptions.Option("podere_consiglio", Component.translatable(K + "opzione.consiglio"), 27));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		return id.equals("podere_consiglio") ? DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "podere_consiglio", null).orElse(null)) : null;
	}

	// ------------------------------------------------------------------ what stands there, who works there

	private static List<SetUps.SetUp> intorno(long day, int x0, int z0, int side) {
		List<SetUps.SetUp> out = new ArrayList<>();
		for (Particella q : Particella.tutte()) {
			if (q.cx() >= x0 && q.cx() < x0 + side && q.cz() >= z0 && q.cz() < z0 + side) {
				List<SetUps.SetUp> here = Fondo.cose(q, PODERI.get(q.id()), day);
				if (here == null) {
					return null;
				}
				out.addAll(here);
			}
		}
		return out;
	}

	/** On the day of the team some of the town that work the land, or look for work, are in the field; grown up, all of them. */
	private static Programme.Duty duty(Resident r, long day, double hour) {
		if (hour < 7 || hour >= 15 || PODERI.isEmpty() || r.identity().age() < 18 || r.profession() != Profession.CONTADINO && r.profession() != Profession.DISOCCUPATO && r.profession() != Profession.OPERAIO) {
			return null;
		}
		for (Podere o : PODERI.values()) {
			Particella q = o.squadra == day ? o.dove() : null;
			if (q != null && Math.hypot(r.home().doorX() - q.x(), r.home().doorZ() - q.z()) < 5_000 && q.comune().equals(Paesani.town(r.id()))) {
				long h = CityHash.mix(r.id().getLeastSignificantBits() ^ day * 71);
				if (Math.floorMod(h, 100L) < 5) {
					return new Programme.Duty(Activity.CAMPI, q.x() + (int) Math.floorMod(h >>> 8, 11L) - 5, q.z() + (int) Math.floorMod(h >>> 16, 11L) - 5);
				}
			}
		}
		return null;
	}
}
