package it.trapanimafia.usi.quartiere;

import com.mojang.serialization.Codec;
import it.trapanimafia.TrapaniMafiaMod;
import it.trapanimafia.arredi.Tocco;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.Riparo;
import it.trapanimafia.core.Scelte;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.economy.shop.Articoli;
import it.trapanimafia.economy.shop.Aspetto;
import it.trapanimafia.economy.shop.Vestiti;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.phone.Schermo;
import it.trapanimafia.realestate.InServizio;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.usi.quartiere.Negozio.Servizio;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.guide.Facciate.Fronte;
import it.trapanimafia.world.live.SetUps;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.ChatFormatting;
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
import net.minecraft.util.Util;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * The shops of the quarter (phase 22 [CO-22...CO-42]): the dressmaker, the cobbler, the optician and the others, each with a sign that hangs over the street, something of the trade beside the door
 * and somebody in the doorway while it is open. A touch on the sign or a word with who keeps it opens the sheet: what there is to buy, what can be done to order, what is ready. What each job does is
 * in {@link #fatto}. Server thread, but for the search of the places.
 */
public final class Quartiere implements DialogueOptions.Provider {
	private static final String K = "trapani_mafia.quartiere.";
	private static final DelMondo<Map<String, List<Commessa>>> COMMESSE = new DelMondo<>("commesse_quartiere", Codec.unboundedMap(Codec.STRING, Commessa.CODEC.listOf()), Map.of());
	private static final double VICINO = 9;
	/** The most things one may have being done at the same time. */
	private static final int INSIEME = 6;
	/** Who has been told their glasses would do them good, until they order them. */
	private static final Map<UUID, Boolean> VISITATI = new HashMap<>();
	private static volatile List<Fronte> dove;
	private static volatile boolean chieste;
	private static final CittadinoEntity[] CHI = new CittadinoEntity[32];

	private Quartiere() {
	}

	public static void register() {
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
			VISITATI.clear();
			java.util.Arrays.fill(CHI, null);
		});
		DialogueOptions.register(new Quartiere());
		SetUps.register(day -> {
			List<SetUps.SetUp> out = new ArrayList<>();
			List<Fronte> at = dove();
			for (int k = 0; k < at.size(); k++) {
				out.addAll(Negozio.tutti().get(k).cose(at.get(k), day));
			}
			return out;
		});
		List<String> touch = new ArrayList<>(List.of("macchina_cucire", "tabella_ottica", "banco_scarpe", "barattoli_erbe", "fondale_foto", "banco_orologi"));
		Negozio.tutti().forEach(n -> touch.addAll(List.of("insegna_bandiera_" + n.id(), "bottega_aperta_" + n.id())));
		Tocco.on((p, city, pos, state) -> apre(p, pos.getX(), pos.getZ()), touch.toArray(String[]::new));
		Pagine.register("quartiere", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Negozio n = Negozio.di(about);
				return n == null ? null : scheda(p, n);
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Negozio n = Negozio.di(about);
				if (n != null) {
					Quartiere.tasto(p, n, action);
				}
			}
		});
		// needle and thread in one hand, the garment in the other: two times in three it fits, in the end
		UseItemCallback.EVENT.register((player, level, hand) -> {
			if (!(player instanceof ServerPlayer p) || hand != InteractionHand.MAIN_HAND || !is(p.getMainHandItem(), "ago_filo") || !capo(p.getOffhandItem())) {
				return InteractionResult.PASS;
			}
			boolean good = p.getRandom().nextInt(3) != 0 && !Aspetto.suMisura(p.getOffhandItem());
			p.getMainHandItem().shrink(1);
			if (good) {
				p.setItemInHand(InteractionHand.OFF_HAND, Aspetto.adatta(p.getOffhandItem()));
			}
			suona(p, good ? SoundEvents.ARMOR_EQUIP_LEATHER.value() : SoundEvents.SHEEP_SHEAR);
			p.sendOverlayMessage(t(good ? "cucito" : "cucito_male").withStyle(good ? ChatFormatting.GREEN : ChatFormatting.GOLD));
			return InteractionResult.SUCCESS_SERVER;
		});
		Riparo.mondo(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL && level.getGameTime() % 40 == 25) {
				passa(level);
			}
		});
	}

	// ------------------------------------------------------------------ where they are

	private static List<Fronte> dove() {
		List<Fronte> known = dove;
		CityRepository.Loaded city = CityRepository.get();
		if (known == null && city != null && !chieste) {
			chieste = true;
			Util.backgroundExecutor().execute(() -> {
				try {
					List<Fronte> at = Negozio.cerca(city);
					Map<String, it.trapanimafia.realestate.bottega.Serrande.Ore> open = new HashMap<>();
					for (int k = 0; k < at.size(); k++) {
						open.put(at.get(k).id(), Negozio.tutti().get(k)::aperto);
					}
					it.trapanimafia.realestate.bottega.Serrande.occupa(open);
					dove = at;
				} catch (RuntimeException e) {
					TrapaniMafiaMod.LOGGER.warn("Botteghe di quartiere", e);
				}
			});
		}
		return known == null ? List.of() : known;
	}

	private static int indice(int x, int z) {
		List<Fronte> at = dove();
		int best = -1;
		double near = VICINO;
		for (int k = 0; k < at.size(); k++) {
			double d = Math.min(Math.hypot(at.get(k).ingresso().x() - x, at.get(k).ingresso().z() - z), Math.hypot(at.get(k).davanti()[0] - x, at.get(k).davanti()[1] - z));
			if (d < near) {
				near = d;
				best = k;
			}
		}
		return best;
	}

	private static boolean apre(ServerPlayer p, int x, int z) {
		int k = indice(x, z);
		if (k >= 0) {
			Pagine.mostra(p, "quartiere:" + Negozio.tutti().get(k).id());
		}
		return k >= 0;
	}

	private static long giorno(MinecraftServer server) {
		return CityCalendar.day(server.overworld().getOverworldClockTime());
	}

	private static double ora(MinecraftServer server) {
		return CityCalendar.hour(server.overworld().getOverworldClockTime());
	}

	private static void passa(ServerLevel city) {
		MinecraftServer server = city.getServer();
		long day = giorno(server);
		double hour = ora(server);
		List<Fronte> at = dove();
		java.util.Arrays.fill(CHI, null);
		for (int k = 0; k < at.size(); k++) {
			if (Negozio.tutti().get(k).aperto(day, hour)) {
				int[] before = at.get(k).davanti();
				CHI[k] = InServizio.tiene(city, "quartiere/" + Negozio.tutti().get(k).id(), before[0], before[1], null, null);
				if (Negozio.tutti().get(k).id().equals("cartoleria") && Scolastica.rientro(day) && hour >= 16) { // the pupils, one behind the other
					for (int n = 0; n < 6; n++) {
						Fronte f = at.get(k);
						CittadinoEntity e = InServizio.tiene(city, "quartiere/coda" + n, before[0] + f.dx() + (f.dx() == 0 ? 2 + n : 0), before[1] + f.dz() + (f.dz() == 0 ? 2 + n : 0), null, n % 3 == 0 ? it.trapanimafia.personaggi.Accessorio.LIBRO : null,
								r -> r.identity().age() >= 11 && r.identity().age() <= 17);
						if (e != null && (city.getGameTime() / 40 + n) % 5 == 0) {
							e.gesture(n % 2 == 0 ? it.trapanimafia.residents.model.Gesto.GUARDA_OROLOGIO : it.trapanimafia.residents.model.Gesto.RIDE);
						}
					}
				}
			}
		}
		if (hour >= 9) {
			for (ServerPlayer p : server.getPlayerList().getPlayers()) {
				List<Commessa> mine = COMMESSE.di(server).getOrDefault(p.getUUID().toString(), List.of());
				for (int k = 0; k < mine.size(); k++) {
					Commessa c = mine.get(k);
					Negozio n = Negozio.di(c.negozio());
					if (n != null && !c.detto() && c.pronta(day)) {
						mette(p, k, c.avvisata());
						PhoneService.notify(p, Component.literal(n.nome()), "bottega", t("sms.pronta", t("servizio." + c.servizio())));
					}
				}
			}
		}
	}

	// ------------------------------------------------------------------ the sheet

	private static MutableComponent t(String what, Object... args) {
		return Component.translatable(K + what, args);
	}

	private static Item item(String id) {
		return BuiltInRegistries.ITEM.getValue(Identifier.parse(id));
	}

	private static Component nome(String id) {
		return new ItemStack(item(id)).getHoverName();
	}

	private static Pagina scheda(ServerPlayer p, Negozio n) {
		MinecraftServer server = p.level().getServer();
		long day = giorno(server);
		Pagina.Penna w = new Pagina.Penna().titolo(Component.literal(n.nome())).testo(t(n.id() + ".chi", n.chi()));
		if (!n.aperto(day, ora(server))) {
			return w.avviso(t("chiuso", Component.translatable("trapani_mafia.compra.giorno." + n.riposo()))).pagina("quartiere");
		}
		List<Commessa> mine = COMMESSE.di(server).getOrDefault(p.getUUID().toString(), List.of());
		boolean any = false;
		for (int k = 0; k < mine.size(); k++) {
			Commessa c = mine.get(k);
			if (!c.negozio().equals(n.id())) {
				continue;
			}
			if (!any) {
				w.riga().titolo(t("le_tue"));
				any = true;
			}
			Component what = t("servizio." + c.servizio());
			if (c.pronta(day)) {
				w.tasto(t("ritira", what), "quartiere:ritira:" + k);
			} else if (c.daProvare(day)) {
				w.tasto(t("prova", what, c.prove()), "quartiere:prova:" + k);
			} else if (c.prove() > 0) {
				w.testo(t("prova_domani", what));
			} else {
				w.testo(t("in_lavorazione", what, c.pronta() - day));
			}
		}
		if (!n.servizi().isEmpty()) {
			w.riga().titolo(t("su_ordinazione"));
			for (Servizio s : n.servizi()) {
				if (s.id().equals("montatura") && !VISITATI.containsKey(p.getUUID())) {
					w.piccolo(t("prima_la_visita"));
					continue;
				}
				w.testo(t("servizio." + s.id() + ".come"));
				Component price = Component.literal(s.cent() == 0 ? "" : " · " + Money.format(s.cent()));
				w.tasto(t("servizio." + s.id()).append(price).append(s.giorni() == 0 ? Component.empty() : t("giorni", s.giorni())), "quartiere:ordina:" + s.id());
			}
		}
		if (n.id().equals("usato")) {
			w.riga().titolo(t("questa_settimana"));
			List<Rigattiere.Pezzo> week = Rigattiere.settimana(Math.floorDiv(day, 7L));
			for (int k = 0; k < week.size(); k++) {
				w.tasto(t("compra", nome(week.get(k).cosa()), Money.format(week.get(k).cent())), "quartiere:usato:" + k);
				w.piccolo(t("origine." + week.get(k).origine()));
			}
		}
		if (n.id().equals("cartoleria") && Scolastica.rientro(day)) {
			w.riga().titolo(t("rientro")).testo(t("rientro.testo")).tasto(t("rientro.aiuta", Scolastica.CLIENTI), "quartiere:liste");
		}
		if (!n.vende().isEmpty()) {
			w.riga().titolo(t("in_vendita"));
			for (int k = 0; k < n.vende().size(); k++) {
				w.tasto(t("compra", nome(n.vende().get(k).cosa()), Money.format(n.vende().get(k).cent())), "quartiere:compra:" + k);
			}
		}
		return w.pagina("quartiere");
	}

	private static void salva(ServerPlayer p, List<Commessa> mine) {
		MinecraftServer server = p.level().getServer();
		Map<String, List<Commessa>> all = new HashMap<>(COMMESSE.di(server));
		if (mine.isEmpty()) {
			all.remove(p.getUUID().toString());
		} else {
			all.put(p.getUUID().toString(), List.copyOf(mine));
		}
		COMMESSE.salva(server, Map.copyOf(all));
	}

	private static void mette(ServerPlayer p, int k, Commessa c) {
		List<Commessa> mine = new ArrayList<>(COMMESSE.di(p.level().getServer()).getOrDefault(p.getUUID().toString(), List.of()));
		if (c == null) {
			mine.remove(k);
		} else {
			mine.set(k, c);
		}
		salva(p, mine);
	}

	private static void suona(ServerPlayer p, SoundEvent sound) {
		p.level().playSound(null, p.blockPosition(), sound, SoundSource.PLAYERS, 0.8f, 1);
	}

	private static void dice(ServerPlayer p, ChatFormatting colour, String what, Object... args) {
		p.sendSystemMessage(t(what, args).withStyle(colour));
	}

	private static boolean paga(ServerPlayer p, long cents, String to) {
		if (cents <= 0 || EconomyService.pay(p, cents, "trapani_mafia.ledger.bottega_quartiere", to)) {
			return true;
		}
		p.sendSystemMessage(Component.translatable("trapani_mafia.home.no_money", Money.format(cents)).withStyle(ChatFormatting.RED));
		return false;
	}

	private static void da(ServerPlayer p, ItemStack s) {
		p.getInventory().placeItemBackInInventory(s, Prediction.SERVER_ONLY);
	}

	// ------------------------------------------------------------------ what one has to bring

	private static String id(ItemStack s) {
		return BuiltInRegistries.ITEM.getKey(s.getItem()).toString();
	}

	private static boolean is(ItemStack s, String name) {
		return !s.isEmpty() && BuiltInRegistries.ITEM.getKey(s.getItem()).equals(TrapaniIds.id(name));
	}

	private static boolean capo(ItemStack s) {
		return !s.isEmpty() && Vestiti.CAPI.containsKey(BuiltInRegistries.ITEM.getKey(s.getItem()).getPath());
	}

	private static Predicate<ItemStack> cosa(String brings) {
		return switch (brings) {
			case "capo" -> s -> capo(s) && Vestiti.CAPI.get(BuiltInRegistries.ITEM.getKey(s.getItem()).getPath()).dove() != EquipmentSlot.FEET;
			case "scarpe" -> s -> capo(s) && Vestiti.CAPI.get(BuiltInRegistries.ITEM.getKey(s.getItem()).getPath()).dove() == EquipmentSlot.FEET;
			case "orologio" -> s -> is(s, "orologio_polso");
			case "cartolina" -> s -> id(s).startsWith("trapani_mafia:cartolina_") || is(s, "foto_tessera");
			case "poltrona" -> s -> id(s).startsWith("trapani_mafia:poltrona_") && !is(s, "poltrona_barbiere");
			default -> s -> false;
		};
	}

	/** Takes what has to be brought from the hand first, then from the bag, then from the feet of who has nothing else on them; empty when there is none. */
	private static ItemStack prende(ServerPlayer p, String brings) {
		Predicate<ItemStack> good = cosa(brings);
		if (good.test(p.getMainHandItem())) {
			return p.getMainHandItem().split(1);
		}
		for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
			if (good.test(p.getInventory().getItem(i))) {
				return p.getInventory().getItem(i).split(1);
			}
		}
		return ItemStack.EMPTY;
	}

	// ------------------------------------------------------------------ the buttons

	private static void tasto(ServerPlayer p, Negozio n, String action) {
		MinecraftServer server = p.level().getServer();
		long day = giorno(server);
		int here = indice(p.getBlockX(), p.getBlockZ());
		if (!n.aperto(day, ora(server)) || here < 0 || !Negozio.tutti().get(here).id().equals(n.id())) {
			dice(p, ChatFormatting.GRAY, "vieni_in_bottega");
			return;
		}
		String[] w = action.split(":");
		int k = w.length > 1 && w[1].matches("\\d{1,2}") ? Integer.parseInt(w[1]) : -1;
		List<Commessa> mine = COMMESSE.di(server).getOrDefault(p.getUUID().toString(), List.of());
		switch (w[0]) {
			case "compra" -> {
				if (k >= 0 && k < n.vende().size() && paga(p, n.vende().get(k).cent(), n.nome())) {
					da(p, new ItemStack(item(n.vende().get(k).cosa())));
					suona(p, SoundEvents.ITEM_PICKUP);
				}
			}
			case "usato" -> {
				List<Rigattiere.Pezzo> week = Rigattiere.settimana(Math.floorDiv(day, 7L));
				if (n.id().equals("usato") && k >= 0 && k < week.size() && paga(p, week.get(k).cent(), n.nome())) {
					da(p, new ItemStack(item(week.get(k).cosa())));
					suona(p, SoundEvents.ITEM_PICKUP);
				}
			}
			case "liste" -> {
				if (n.id().equals("cartoleria") && Scolastica.rientro(day)) {
					if (LISTE.getOrDefault(p.getUUID(), Long.MIN_VALUE) == day) {
						dice(p, ChatFormatting.GRAY, "rientro.gia");
					} else {
						LISTE.put(p.getUUID(), day);
						lista(p, n, 0, 0);
					}
				}
			}
			case "ordina" -> {
				Servizio s = w.length > 1 ? n.servizio(w[1]) : null;
				if (s != null) {
					ordina(p, n, s, day, mine);
				}
			}
			case "prova" -> {
				if (k >= 0 && k < mine.size() && mine.get(k).negozio().equals(n.id()) && mine.get(k).daProvare(day)) {
					mette(p, k, mine.get(k).provata(day));
					suona(p, SoundEvents.ARMOR_EQUIP_LEATHER.value());
					dice(p, ChatFormatting.YELLOW, "provato." + mine.get(k).prove() % 2);
				}
			}
			case "ritira" -> {
				if (k >= 0 && k < mine.size() && mine.get(k).negozio().equals(n.id()) && mine.get(k).pronta(day) && paga(p, mine.get(k).giacenza(day), n.nome())) {
					Commessa c = mine.get(k);
					mette(p, k, null);
					fatto(p, c.servizio(), c.oggetto(), c.scelta());
				}
			}
			default -> {
			}
		}
	}

	private static final it.trapanimafia.core.Oggi LISTE = new it.trapanimafia.core.Oggi("liste_scuola");
	private static final long PER_LISTA = 250;

	private static MutableComponent pila(Scolastica.Pila q) {
		return t("rientro.pila", q.classe(), t("libro." + Scolastica.LIBRI.get(q.primo())), t("libro." + Scolastica.LIBRI.get(q.secondo())), t("quaderno." + Scolastica.QUADERNI.get(q.quaderno())), t("altro." + Scolastica.ALTRO.get(q.altro())));
	}

	/** One pupil after the other: which of the three piles is theirs. */
	private static void lista(ServerPlayer p, Negozio n, int k, int right) {
		if (k >= Scolastica.CLIENTI) {
			long pay = right * PER_LISTA + (right == Scolastica.CLIENTI ? 2 * PER_LISTA : 0);
			if (pay > 0) {
				EconomyService.earn(p, pay, false, "trapani_mafia.ledger.bottega_quartiere", n.nome());
			}
			dice(p, right == Scolastica.CLIENTI ? ChatFormatting.GREEN : ChatFormatting.GOLD, right == Scolastica.CLIENTI ? "rientro.perfetto" : right > 2 ? "rientro.bene" : "rientro.male", right, Scolastica.CLIENTI, Money.format(pay));
			return;
		}
		java.util.Random r = new java.util.Random(p.getRandom().nextLong());
		List<Scolastica.Pila> three = new ArrayList<>(Scolastica.lista(r));
		Scolastica.Pila good = three.getFirst();
		java.util.Collections.shuffle(three, r);
		List<Scelte.Opzione> options = new ArrayList<>();
		for (Scolastica.Pila one : three) {
			options.add(new Scelte.Opzione(pila(one), q -> {
				q.level().playSound(null, q.blockPosition(), one == good ? SoundEvents.EXPERIENCE_ORB_PICKUP : SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, 0.5f, 1);
				lista(q, n, k + 1, right + (one == good ? 1 : 0));
			}));
		}
		options.add(Scelte.Opzione.basta(q -> lista(q, n, Scolastica.CLIENTI, right)));
		// said as a pupil says it: not in the order of the pile
		Scelte.chiedi(p, t("rientro.cliente", k + 1, Scolastica.CLIENTI), t("rientro.chiede." + r.nextInt(3), good.classe(), t("libro." + Scolastica.LIBRI.get(good.secondo())), t("libro." + Scolastica.LIBRI.get(good.primo())),
				t("altro." + Scolastica.ALTRO.get(good.altro())), t("quaderno." + Scolastica.QUADERNI.get(good.quaderno()))), options);
	}

	private static void ordina(ServerPlayer p, Negozio n, Servizio s, long day, List<Commessa> mine) {
		if (s.id().equals("visita")) {
			visita(p, Vista.visita(p.getUUID().getLeastSignificantBits() ^ day), 0, 0);
			return;
		}
		if (s.id().equals("rivendi")) {
			rivende(p, n);
			return;
		}
		if (s.id().equals("vetro") && !Schermo.crepato(p) || s.id().equals("montatura") && !VISITATI.containsKey(p.getUUID())) {
			dice(p, ChatFormatting.GRAY, s.id().equals("vetro") ? "vetro_sano" : "prima_la_visita");
			return;
		}
		if (s.giorni() > 0 && mine.size() >= INSIEME) {
			dice(p, ChatFormatting.GOLD, "troppe");
			return;
		}
		if (!s.porta().isEmpty() && java.util.stream.IntStream.range(0, p.getInventory().getContainerSize()).noneMatch(i -> cosa(s.porta()).test(p.getInventory().getItem(i)))) {
			dice(p, ChatFormatting.GOLD, "porta." + s.porta());
			return;
		}
		int choices = s.id().equals("cornice") || s.id().equals("poltrona") ? 4 : 0;
		if (choices > 0) { // which picture, which cloth
			List<Scelte.Opzione> options = new ArrayList<>();
			for (int c = 0; c < choices; c++) {
				int choice = c;
				options.add(new Scelte.Opzione(t(s.id() + "." + c), q -> comincia(q, n, s, choice)));
			}
			Scelte.chiedi(p, Component.literal(n.nome()), t(s.id() + ".quale"), options);
			return;
		}
		comincia(p, n, s, 0);
	}

	private static void comincia(ServerPlayer p, Negozio n, Servizio s, int choice) {
		long day = giorno(p.level().getServer());
		if (!paga(p, s.cent(), n.nome())) {
			return;
		}
		ItemStack given = s.porta().isEmpty() || s.id().equals("pila") ? ItemStack.EMPTY : prende(p, s.porta());
		if (!s.porta().isEmpty() && !s.id().equals("pila") && given.isEmpty()) {
			EconomyService.earn(p, s.cent(), true, "trapani_mafia.ledger.bottega_quartiere", n.nome());
			return;
		}
		String thing = given.isEmpty() ? "" : id(given) + (Aspetto.suMisura(given) ? "*" : "");
		if (s.giorni() == 0) {
			fatto(p, s.id(), thing, choice);
			return;
		}
		List<Commessa> mine = new ArrayList<>(COMMESSE.di(p.level().getServer()).getOrDefault(p.getUUID().toString(), List.of()));
		mine.add(new Commessa(n.id(), s.id(), n.pronta(s, day), s.prove(), day, thing, choice, false));
		salva(p, mine);
		VISITATI.remove(p.getUUID());
		suona(p, SoundEvents.BOOK_PAGE_TURN.value());
		dice(p, ChatFormatting.GREEN, "ordinato", t("servizio." + s.id()), mine.getLast().pronta() - day);
	}

	private static ItemStack resa(String thing) {
		boolean fits = thing.endsWith("*");
		ItemStack s = new ItemStack(item(fits ? thing.substring(0, thing.length() - 1) : thing));
		return fits ? Aspetto.adatta(s) : s;
	}

	private static final List<String> QUADRI = List.of("quadro_saline", "quadro_barca", "quadro_erice", "quadro_egadi"), STOFFE = List.of("verde", "bordeaux", "grigio", "beige");

	/** What a job gives back when it is done. */
	private static void fatto(ServerPlayer p, String job, String thing, int choice) {
		switch (job) {
			case "completo" -> List.of("giacca_velluto", "pantaloni_velluto").forEach(c -> da(p, Aspetto.adatta(new ItemStack(item("trapani_mafia:" + c)))));
			case "vestito" -> List.of("camicetta_fiori", "gonna_fiori").forEach(c -> da(p, Aspetto.adatta(new ItemStack(item("trapani_mafia:" + c)))));
			case "stringere" -> da(p, Aspetto.adatta(new ItemStack(item(thing.replace("*", "")))));
			case "risuolatura" -> {
				da(p, resa(thing));
				Aspetto.risuola(p);
				Aspetto.cura(p, Aspetto.Cura.SCARPE);
			}
			case "lucido" -> Aspetto.cura(p, Aspetto.Cura.SCARPE);
			case "montatura" -> da(p, new ItemStack(item("trapani_mafia:occhiali_vista")));
			case "pila" -> {
				// a new battery, and it is set by eye
			}
			case "regolazione" -> {
				da(p, resa(thing));
				Articoli.regola(p, giorno(p.level().getServer()));
			}
			case "copertine" -> da(p, new ItemStack(net.minecraft.world.item.Items.WRITABLE_BOOK));
			case "vetro" -> Schermo.ripara(p);
			case "fototessera" -> da(p, new ItemStack(item("trapani_mafia:foto_tessera")));
			case "ritratto" -> da(p, new ItemStack(item("trapani_mafia:foto_famiglia")));
			case "lavaggio", "gettoni" -> {
				da(p, resa(thing));
				Aspetto.cura(p, Aspetto.Cura.BUCATO);
			}
			case "cornice" -> da(p, new ItemStack(item("trapani_mafia:" + QUADRI.get(choice))));
			case "poltrona" -> da(p, new ItemStack(item("trapani_mafia:poltrona_" + STOFFE.get(choice))));
			default -> {
			}
		}
		suona(p, SoundEvents.VILLAGER_YES);
		dice(p, ChatFormatting.GREEN, "servizio." + job + ".fatto");
	}

	// ------------------------------------------------------------------ the optician, the second-hand dealer

	private static void visita(ServerPlayer p, List<Vista.Domanda> all, int n, int right) {
		if (n >= all.size()) {
			VISITATI.put(p.getUUID(), true);
			dice(p, right == all.size() ? ChatFormatting.GREEN : ChatFormatting.GOLD, right == all.size() ? "visita.bene" : right >= 2 ? "visita.cosi" : "visita.male", right, all.size());
			return;
		}
		Vista.Domanda d = all.get(n);
		List<Scelte.Opzione> options = new ArrayList<>();
		for (int k = 0; k < 3; k++) {
			boolean good = k == d.giusta();
			options.add(new Scelte.Opzione(Component.literal(d.lettere().get(k)), q -> visita(q, all, n + 1, right + (good ? 1 : 0))));
		}
		Scelte.chiedi(p, t("visita.titolo", n + 1, all.size()), t("visita.leggi", d.riga(), d.posto()), options);
	}

	private static void rivende(ServerPlayer p, Negozio n) {
		ItemStack s = p.getMainHandItem();
		long worth = s.isEmpty() ? 0 : Rigattiere.vale(id(s));
		if (worth <= 0) {
			dice(p, ChatFormatting.GRAY, s.isEmpty() ? "rivendi.niente" : "rivendi.no");
			return;
		}
		Component what = s.getHoverName();
		Scelte.chiedi(p, Component.literal(n.nome()), t("rivendi.offerta", what, Money.format(worth)), List.of(new Scelte.Opzione(t("rivendi.si"), q -> {
			if (q.getMainHandItem() == s && !s.isEmpty()) {
				s.shrink(1);
				EconomyService.earn(q, worth, false, "trapani_mafia.ledger.bottega_quartiere", n.nome());
				suona(q, SoundEvents.EXPERIENCE_ORB_PICKUP);
				dice(q, ChatFormatting.GREEN, "rivendi.fatto", what);
			}
		}), Scelte.Opzione.esce(t("rivendi.tengo"), q -> {
		})));
	}

	// ------------------------------------------------------------------ who keeps them

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (quale(npc) >= 0) {
			out.add(new DialogueOptions.Option("quartiere_apri", t("opzione.apri"), 70));
			out.add(new DialogueOptions.Option("quartiere_voce", t("opzione.voce"), 69));
		}
	}

	private static int quale(CittadinoEntity npc) {
		for (int k = 0; k < CHI.length; k++) {
			if (CHI[k] != null && CHI[k] == npc) {
				return k;
			}
		}
		return -1;
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		int k = quale(npc);
		if (k < 0 || !id.equals("quartiere_apri") && !id.equals("quartiere_voce")) {
			return null;
		}
		Negozio n = Negozio.tutti().get(k);
		if (id.equals("quartiere_apri")) {
			Pagine.mostra(p, "quartiere:" + n.id());
		}
		String key = K + n.id() + (id.equals("quartiere_apri") ? ".prego" : ".voce");
		return DialogueOptions.Reply.of(Spoken.of(ModLang.text(ModLang.SICILIAN, key), ModLang.text(ModLang.ITALIAN, key), ModLang.text(ModLang.ENGLISH, key), "bottega"));
	}
}
