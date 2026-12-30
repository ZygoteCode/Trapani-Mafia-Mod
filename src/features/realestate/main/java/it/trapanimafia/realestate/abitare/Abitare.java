package it.trapanimafia.realestate.abitare;

import com.mojang.serialization.Codec;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.core.Riparo;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.realestate.InServizio;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.PropertyRegistry.Ownership;
import it.trapanimafia.realestate.RealEstateService;
import it.trapanimafia.realestate.abitare.Abitazione.Fatto;
import it.trapanimafia.realestate.abitare.Abitazione.Rotto;
import it.trapanimafia.realestate.compra.Immobile;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.live.LotLife;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** The homes of the players as they live in them (phase 21): the bills in the morning, the plumber before the door, the meeting of the building. The rules are in {@link Abitazione}. Server thread. */
public final class Abitare {
	private static final String K = PaginaCasa.K;
	private static final DelMondo<Map<String, Contratti>> CONTRATTI = new DelMondo<>("contratti_casa", Codec.unboundedMap(Codec.STRING, Contratti.CODEC), Map.of());
	private static final DelMondo<Map<String, Abitazione>> CASE = new DelMondo<>("abitazioni", Codec.unboundedMap(Codec.STRING, Abitazione.CODEC), Map.of());
	/** How near the front door the meeting is, and how long a tradesman stays, in hours. */
	private static final double PORTONE = 14, RESTA = 1.5;
	/** Under how much money the town takes something off the refuse tax. */
	private static final long POCO = 60_000;

	private static MinecraftServer server;

	/** Other things of a home, kept by later features: what the button says, the kind of the page; the page is about the home. */
	private record Altro(String testo, String pagina) {
	}

	private static final List<Altro> ALTRI = new ArrayList<>();

	/** Adds a button to the page of every home. */
	public static void altro(String textKey, String page) {
		ALTRI.add(new Altro(textKey, page));
	}

	private Abitare() {
	}

	public static void register() {
		for (String kind : List.of("casa", "lavori")) {
			Pagine.register(kind, new Pagine.Libro() {
				@Override
				public Pagina pagina(ServerPlayer p, String about) {
					Pagina own = Abitare.pagina(p, about, kind.equals("lavori"));
					if (own == null || !own.id().equals("casa")) {
						return own;
					}
					List<Pagina.Voce> all = new ArrayList<>(own.voci());
					ALTRI.forEach(a -> all.add(new Pagina.Voce(Pagina.Tipo.TASTO, Component.translatable(a.testo), Component.empty(), "casa:altro:" + a.pagina)));
					return new Pagina(own.id(), List.copyOf(all.subList(0, Math.min(all.size(), Pagina.MASSIMO))));
				}

				@Override
				public void tasto(ServerPlayer p, String about, String action) {
					if (action.startsWith("altro:") && mia(p, about) && ALTRI.stream().anyMatch(a -> a.pagina.equals(action.substring(6)))) {
						Pagine.apri(p, action.substring(6) + ":" + about);
						return;
					}
					Abitare.tasto(p, about, action);
				}
			});
		}
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STARTED.register(s -> server = s);
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(s -> server = null);
		it.trapanimafia.world.live.SetUps.register((day, x0, z0, side) -> server == null ? null : AlPortone.intorno(server, day, x0, z0, side));
		Riparo.server(server -> {
			if (server.getTickCount() % 40 == 29) {
				passa(server);
			}
		});
	}

	private static double ora(MinecraftServer server) {
		long clock = server.overworld().getOverworldClockTime();
		return CityCalendar.day(clock) * 24 + CityCalendar.hour(clock);
	}

	private static void salva(MinecraftServer server, String key, Abitazione a) {
		Map<String, Abitazione> all = new HashMap<>(CASE.di(server));
		if (a == null) {
			all.remove(key);
		} else {
			all.put(key, a);
		}
		CASE.salva(server, Map.copyOf(all));
	}

	/** The state of a home of a player: made the first time from the building it is in. */
	private static Abitazione di(MinecraftServer server, String key, Ownership o, long day) {
		Abitazione known = CASE.di(server).get(key);
		boolean rented = o.kind().equals(RealEstateService.RENTED);
		if (known != null && known.affitto() == rented) {
			return known;
		}
		CityRepository.Loaded data = CityRepository.ready(o.x(), o.z());
		String[] w = key.split("/");
		if (data == null || w.length != 3) {
			return null;
		}
		long ref = Long.parseLong(w[1]);
		int lot = Integer.parseInt(w[2]);
		for (int bi : data.index().buildings(o.x() - 80, o.z() - 80, o.x() + 80, o.z() + 80)) {
			Building b = data.data().buildings().get(bi);
			if (b.osmRef() != ref) {
				continue;
			}
			int lots = Math.max(1, b.lots().size()), metres = (int) Math.max(30, b.shape().areaSquareMetres() / lots);
			boolean historic = b.hasFlag(it.trapanimafia.world.city.CityEnums.FLAG_HISTORIC_CENTRE), whole = LotLife.intera(b, Math.min(lot, lots - 1));
			int units = whole ? 1 : Math.clamp(Math.max(1, b.levels()) * 2L, 2, 24);
			ServerPlayer p = server.getPlayerList().getPlayer(UUID.fromString(o.owner()));
			int people = 1 + (p == null ? 0 : Math.min(3, FactionsFeature.profile(p).family().size()));
			Immobile sheet = Immobile.di(key, metres, 400_000, Math.max(1, b.levels()), historic, o.since());
			Abitazione made = Abitazione.nuova(metres, sheet.classe(), people, rented, units, Condominio.millesimi(metres, units, key), day - 1);
			if (known == null && !rented && day - o.since() <= 2) { // just bought: the contracts are of who was there before, or nobody's
				Contratti found = Contratti.trovati(key, day);
				contratti(server, key, found);
				for (Utenze u : Utenze.values()) {
					made = found.di(u) == Contratti.Come.CHIUSO ? made.stacca(u, true) : made;
				}
			}
			return made;
		}
		return null;
	}

	private static void contratti(MinecraftServer server, String key, Contratti c) {
		Map<String, Contratti> all = new HashMap<>(CONTRATTI.di(server));
		if (c == null || c.finiti()) {
			all.remove(key);
		} else {
			all.put(key, c);
		}
		CONTRATTI.salva(server, Map.copyOf(all));
	}

	/** The names on the contracts change, the technicians come. */
	private static Abitazione contratti(ServerLevel city, ServerPlayer p, String key, Ownership o, Abitazione a, long day, double hour) {
		MinecraftServer server = p.level().getServer();
		Contratti c = CONTRATTI.di(server).get(key);
		if (c == null) {
			return a;
		}
		if (city != null && c.tecnico(day, hour)) {
			InServizio.tiene(city, "tecnico/" + key, o.x() + 1, o.z(), Abito.MECCANICO, null);
		}
		Contratti.Passo step = c.passa(day, hour, alPortone(p, o));
		for (Utenze u : step.aperti()) {
			a = a.stacca(u, false);
			PhoneService.notify(p, Component.translatable(K + "tecnico"), "casa", Component.translatable(K + "sms.attivata." + u.key()));
		}
		for (Utenze u : step.chiusi()) {
			a = a.stacca(u, true);
			PhoneService.notify(p, Component.translatable(K + "mittente"), "casa", Component.translatable(K + "sms.contratto_chiuso", Component.translatable(K + "voce." + u.key())));
		}
		for (Utenze u : step.mancati()) {
			PhoneService.notify(p, Component.translatable(K + "tecnico"), "casa", Component.translatable(K + "sms.tecnico_a_vuoto", Component.translatable(K + "voce." + u.key())));
		}
		for (Utenze u : step.volturati()) {
			PhoneService.notify(p, Component.translatable(K + "mittente"), "casa", Component.translatable(K + "sms.volturata", Component.translatable(K + "voce." + u.key())));
		}
		if (!step.contratti().equals(c)) {
			contratti(server, key, step.contratti());
		}
		return a;
	}

	/** Whether something is missing at home because it has been cut off: the gas for the stove, the light for the fridge. Says so. */
	public static boolean manca(ServerPlayer p, BlockPos at, Utenze what) {
		MinecraftServer server = p.level().getServer();
		for (Map.Entry<String, Ownership> e : RealEstateService.holdings(server, p.getUUID())) {
			Abitazione a = CASE.di(server).get(e.getKey());
			if (a != null && !a.attiva(what) && e.getValue().equals(RealEstateService.casaIn(server, at.getX(), at.getZ()))) {
				p.sendOverlayMessage(Component.translatable(K + "staccata." + what.key()).withStyle(ChatFormatting.RED));
				return true;
			}
		}
		return false;
	}

	/** A home as it is known, or null. */
	static Abitazione nota(MinecraftServer server, String key) {
		return CASE.di(server).get(key);
	}

	/** The square metres of a home, and how many things are broken in it. */
	public static int metri(MinecraftServer server, String key) {
		Abitazione a = CASE.di(server).get(key);
		return a == null ? 60 : a.metri();
	}

	public static int guasti(MinecraftServer server, String key) {
		Abitazione a = CASE.di(server).get(key);
		return a == null ? 0 : a.rotti().size();
	}

	/** What the works have added to the price of a home. */
	public static long valore(MinecraftServer server, String key) {
		Abitazione a = CASE.di(server).get(key);
		return a == null ? 0 : a.valore();
	}

	/** Leaves a home: what was still to be paid is paid now, as far as the money goes. */
	public static void lascia(ServerPlayer p, String key, String label) {
		MinecraftServer server = p.level().getServer();
		Abitazione a = CASE.di(server).get(key);
		if (a == null) {
			return;
		}
		long all = 0;
		for (int k = 0; k < a.bollette().size(); k++) {
			all += a.dovuto(k);
		}
		if (all > 0 && EconomyService.pay(p, all, "trapani_mafia.ledger.casa_bollette", label)) {
			dice(p, ChatFormatting.GRAY, "saldate", Money.format(all));
		}
		salva(server, key, null);
		contratti(server, key, null);
		it.trapanimafia.realestate.arredo.Mobiliere.lascia(server, key);
		it.trapanimafia.realestate.vicini.Vicini.lascia(server, key);
		it.trapanimafia.realestate.palazzo.Palazzi.lascia(server, key);
	}

	/** What the neighbours of a home think of who lives there, and how many homes the building has. */
	public static int stimaDi(MinecraftServer server, String key) {
		Abitazione a = CASE.di(server).get(key);
		return a == null ? 50 : a.condominio().stima();
	}

	public static int unita(MinecraftServer server, String key) {
		Abitazione a = CASE.di(server).get(key);
		return a == null ? 1 : a.unita();
	}

	/** What the neighbours think goes up or down. */
	public static void stima(MinecraftServer server, String key, int d) {
		Abitazione a = CASE.di(server).get(key);
		if (a != null) {
			salva(server, key, a.conCondominio(a.condominio().stimaPiu(d)));
		}
	}

	private static boolean mia(ServerPlayer p, String key) {
		Ownership o = RealEstateService.proprieta(p.level().getServer(), key);
		return o != null && o.ownedBy(p.getUUID()) && RealEstateService.casa(o);
	}

	private static Pagina pagina(ServerPlayer p, String key, boolean works) {
		MinecraftServer server = p.level().getServer();
		if (!mia(p, key)) {
			return null;
		}
		Ownership o = RealEstateService.proprieta(server, key);
		double now = ora(server);
		Abitazione a = di(server, key, o, (long) Math.floor(now / 24));
		return a == null ? null : works && a.cantiere() == null && !a.affitto() ? PaginaCasa.lavori(a, o.label(), prima(p, key))
				: PaginaCasa.di(a, key, o.label(), now, prima(p, key), alPortone(p, o), it.trapanimafia.realestate.palazzo.Palazzi.gestione(server, key), p.getUUID().toString(),
						CONTRATTI.di(server).get(key), trasloco.test(p, key), it.trapanimafia.realestate.vicini.Convivenza.di(server, key));
	}

	/** By how many hundredths the light and the water cost less for a player: who works out the figures of the households comes later and says so (phase 32 [AD-13]). */
	public static volatile java.util.function.ToIntFunction<ServerPlayer> sociale = p -> 0;

	/** Whether a removal can still be arranged for a home; who does the removals comes later and says so. */
	public static volatile java.util.function.BiPredicate<ServerPlayer, String> trasloco = (p, key) -> false;

	/** What has gone into the furniture gives something back with the taxes, when there are works that give something back ([CI-12]). */
	public static boolean bonus(MinecraftServer server, String key, long cents, long day) {
		Abitazione a = CASE.di(server).get(key);
		if (a == null || a.quote().isEmpty()) {
			return false;
		}
		salva(server, key, a.conQuota(cents / 2 / Lavoro.QUOTE, Lavoro.QUOTE, day + Lavoro.OGNI));
		return true;
	}

	private static boolean alPortone(ServerPlayer p, Ownership o) {
		return p.level().dimension() == TrapaniWorld.LEVEL && Math.hypot(p.getX() - o.x(), p.getZ() - o.z()) < PORTONE;
	}

	/** Whether a home is the first a player has bought. */
	private static boolean prima(ServerPlayer p, String key) {
		return RealEstateService.holdings(p.level().getServer(), p.getUUID()).stream().filter(e -> RealEstateService.posseduta(e.getValue()))
				.min(java.util.Comparator.comparingLong(e -> e.getValue().since())).map(e -> e.getKey().equals(key)).orElse(true);
	}

	private static void dice(ServerPlayer p, ChatFormatting colour, String key, Object... args) {
		p.sendSystemMessage(Component.translatable(K + key, args).withStyle(colour));
	}

	private static boolean paga(ServerPlayer p, long cents, String ledger, String label) {
		if (cents <= 0 || EconomyService.pay(p, cents, ledger, label)) {
			return true;
		}
		p.sendSystemMessage(Component.translatable("trapani_mafia.home.no_money", Money.format(cents)).withStyle(ChatFormatting.RED));
		return false;
	}

	private static <E extends Enum<E>> E uno(Class<E> type, String name) {
		for (E e : type.getEnumConstants()) {
			if (e.name().equals(name)) {
				return e;
			}
		}
		return null;
	}

	private static void tasto(ServerPlayer p, String key, String action) {
		MinecraftServer server = p.level().getServer();
		if (!mia(p, key)) {
			return;
		}
		Ownership o = RealEstateService.proprieta(server, key);
		double now = ora(server);
		long day = (long) Math.floor(now / 24);
		Abitazione a = di(server, key, o, day);
		if (a == null) {
			return;
		}
		String[] w = action.split(":");
		String what = w.length > 1 ? w[1] : "";
		switch (w[0]) {
			case "paga" -> {
				int n = what.matches("\\d{1,2}") ? Integer.parseInt(what) : -1;
				if (n >= 0 && n < a.bollette().size() && paga(p, a.dovuto(n), "trapani_mafia.ledger.casa_bollette", o.label())) {
					it.trapanimafia.realestate.vicini.Convivenza.spesa(server, key, a.dovuto(n));
					a = a.pagata(n);
					suona(p, SoundEvents.BOOK_PAGE_TURN.value());
				}
			}
			case "paga_tutto" -> {
				while (!a.bollette().isEmpty() && paga(p, a.dovuto(0), "trapani_mafia.ledger.casa_bollette", o.label())) {
					it.trapanimafia.realestate.vicini.Convivenza.spesa(server, key, a.dovuto(0));
					a = a.pagata(0);
				}
				suona(p, SoundEvents.BOOK_PAGE_TURN.value());
			}
			case "chiama" -> {
				Guasto g = uno(Guasto.class, what);
				if (g != null && a.rotto(g)) {
					a = a.chiama(g, now);
					for (Rotto r : a.rotti()) {
						if (r.che() == g) {
							dice(p, ChatFormatting.YELLOW, "chiamato", Component.translatable(K + "artigiano." + g.chi.key()), PaginaCasa.quando(r.viene()));
						}
					}
				}
			}
			case "faida" -> { // the kit of the hardware shop: four times in five it works (phase 22 [CO-27])
				Guasto g = uno(Guasto.class, what);
				var kit = g == null || g.kit == null || !a.rotto(g) ? null : net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(it.trapanimafia.core.TrapaniIds.id(g.kit));
				if (kit != null && p.getInventory().clearOrCountMatchingItems(s -> s.is(kit), false, 1, p.inventoryMenu.getCraftSlots()) > 0) {
					boolean works = Math.floorMod(it.trapanimafia.world.gen.CityHash.mix(key.hashCode() * 31L + (long) (now * 4)), 5L) != 0;
					a = works ? a.aggiustato(g) : a;
					suona(p, works ? SoundEvents.IRON_TRAPDOOR_CLOSE : SoundEvents.NOTE_BLOCK_BASS.value());
					dice(p, works ? ChatFormatting.GREEN : ChatFormatting.GOLD, works ? "fatto_da_solo" : "peggio_di_prima", Component.translatable(K + "rotto." + g.key()));
				} else if (kit != null) {
					dice(p, ChatFormatting.GRAY, "manca_kit", new net.minecraft.world.item.ItemStack(kit).getHoverName());
				}
			}
			case "lavoro", "nascosto" -> {
				Lavoro job = uno(Lavoro.class, what);
				boolean papers = w[0].equals("lavoro");
				if (job != null && a.puo(job) && paga(p, job.costo(a.metri()) + (papers ? job.titolo.geometra : 0), "trapani_mafia.ledger.casa_lavori", o.label())) {
					a = a.comincia(job, papers, day);
					Pagine.apri(p, "casa:" + key);
					dice(p, ChatFormatting.GREEN, "lavori_ordinati", Component.translatable(K + "lavoro." + job.key()), PaginaCasa.tra(a.cantiere().comincia(), day));
				}
			}
			case "lavori" -> Pagine.apri(p, "lavori:" + key);
			case "uso" -> Pagine.apri(p, "uso:" + key);
			case "vicini" -> Pagine.apri(p, "vicini:" + key);
			case "palazzo" -> Pagine.apri(p, "palazzo:" + key);
			case "trasloco" -> Pagine.apri(p, "trasloco:" + key);
			case "esce" -> {
				var together = it.trapanimafia.realestate.vicini.Convivenza.di(server, key);
				if (together != null) {
					together.parti().keySet().stream().sorted().skip(what.matches("[0-2]") ? Integer.parseInt(what) : 9).findFirst().ifPresent(who -> it.trapanimafia.realestate.vicini.Convivenza.esce(server, key, UUID.fromString(who)));
				}
			}
			case "arreda" -> Pagine.apri(p, "arredo:" + key);
			case "contratto" -> {
				Contratti c = CONTRATTI.di(server).get(key);
				Utenze u = uno(Utenze.class, what);
				if (c != null && u != null && c.puo(u) && paga(p, c.costo(u), "trapani_mafia.ledger.casa_contratti", o.label())) {
					contratti(server, key, c.chiede(u, day));
					dice(p, ChatFormatting.GREEN, c.di(u) == Contratti.Come.VOLTURA ? "voltura_chiesta" : "attivazione_chiesta", Component.translatable(K + "voce." + u.key()));
				}
			}
			case "candido" -> {
				if (Condominio.assemblea(key, day) && now - day * 24 >= Condominio.DALLE && now - day * 24 < Condominio.ALLE && alPortone(p, o) && !a.affitto()) {
					it.trapanimafia.realestate.palazzo.Palazzi.candida(p, key, a.unita(), a.millesimi(), a.condominio().stima());
				}
			}
			case "torna" -> Pagine.apri(p, "casa:" + key);
			case "voto" -> {
				int v = what.equals("1") ? 1 : what.equals("2") ? 2 : 3;
				double hour = now - day * 24;
				long when = Condominio.prossima(key, day);
				boolean there = when == day && hour >= Condominio.DALLE && hour < Condominio.ALLE && alPortone(p, o);
				if (a.unita() > 1 && !a.affitto() && a.condominio().voto() == 0 && (v == 3 ? when <= day + Condominio.AVVISO && !(when == day && hour >= Condominio.DALLE) : there)) {
					a = a.conCondominio(a.condominio().vota(v));
					dice(p, ChatFormatting.GREEN, "votato." + v);
				}
			}
			default -> {
			}
		}
		salva(server, key, a);
	}

	/** A bill of a home of a player still to be paid, for who takes them at a counter (phase 22 [CO-43]). */
	public record DaPagare(String casa, String dove, int n, String voce, long cents) {
	}

	public static List<DaPagare> daPagare(ServerPlayer p) {
		MinecraftServer server = p.level().getServer();
		List<DaPagare> out = new ArrayList<>();
		for (Map.Entry<String, Ownership> e : RealEstateService.holdings(server, p.getUUID())) {
			Abitazione a = CASE.di(server).get(e.getKey());
			for (int n = 0; a != null && n < a.bollette().size(); n++) {
				out.add(new DaPagare(e.getKey(), e.getValue().label(), n, a.bollette().get(n).voce(), a.dovuto(n)));
			}
		}
		return out;
	}

	/** Pays one of them, with something for who does it. */
	public static boolean paga(ServerPlayer p, DaPagare bill, long fee) {
		MinecraftServer server = p.level().getServer();
		Abitazione a = CASE.di(server).get(bill.casa);
		if (a == null || bill.n >= a.bollette().size() || a.dovuto(bill.n) != bill.cents || !paga(p, bill.cents + fee, "trapani_mafia.ledger.casa_bollette", bill.dove)) {
			return false;
		}
		it.trapanimafia.realestate.vicini.Convivenza.spesa(server, bill.casa, bill.cents);
		salva(server, bill.casa, a.pagata(bill.n));
		return true;
	}

	/** A bill that somebody else has paid for a player (phase 23 [CC-14]): the money does not go through their hands. */
	public static boolean saldata(ServerPlayer p, DaPagare bill) {
		MinecraftServer server = p.level().getServer();
		Abitazione a = CASE.di(server).get(bill.casa);
		if (a == null || bill.n >= a.bollette().size() || a.dovuto(bill.n) != bill.cents) {
			return false;
		}
		salva(server, bill.casa, a.pagata(bill.n));
		return true;
	}

	private static void suona(ServerPlayer p, net.minecraft.sounds.SoundEvent sound) {
		p.level().playSound(null, p.blockPosition(), sound, SoundSource.PLAYERS, 0.8f, 1);
	}

	// ------------------------------------------------------------------ the time goes by

	private static void passa(MinecraftServer server) {
		double now = ora(server), hour = now - Math.floor(now / 24) * 24;
		long day = (long) Math.floor(now / 24);
		ServerLevel city = TrapaniWorld.level(server);
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			for (Map.Entry<String, Ownership> e : RealEstateService.holdings(server, p.getUUID())) {
				Ownership o = e.getValue();
				if (!RealEstateService.casa(o) || o.kind().equals(RealEstateService.EURO)) {
					continue;
				}
				String key = e.getKey();
				Abitazione a = di(server, key, o, day), was = CASE.di(server).get(key);
				if (a == null) {
					continue;
				}
				if (hour >= 7 && a.pagatoFinoA() < day) {
					Abitazione.Passo step = a.fino(key, day, prima(p, key), EconomyService.wallet(p).total() < POCO, sociale.applyAsInt(p));
					a = step.casa();
					if (it.trapanimafia.realestate.uso.UsoCase.di(server, key).affitto() != null) { // the bills are in the name of who lives there
						a = a.conBollette(a.bollette().stream().filter(b -> b.voce().equals("condominio") || b.voce().equals("straordinaria") || b.voce().equals("multa")).toList());
						step = new Abitazione.Passo(a, step.fatti().stream().filter(f -> !f.che().equals("bollette") && !f.che().startsWith("tari")).toList());
					}
					salva(server, key, a); // written before anything is paid
					racconta(p, key, o, step.fatti(), day);
				}
				a = contratti(city, p, key, o, a, day, hour);
				a = artigiani(city, p, key, o, a, now);
				if (city != null && !a.affitto() && a.unita() > 1 && Condominio.assemblea(key, day) && hour >= Condominio.DALLE - 0.3 && hour < Condominio.ALLE) {
					riuniti(city, p, key, o, a, day);
				}
				if (!a.equals(was)) {
					salva(server, key, a);
				}
			}
		}
	}

	private static void racconta(ServerPlayer p, String key, Ownership o, List<Fatto> facts, long day) {
		int told = 0;
		for (Fatto f : facts) {
			if (f.che().equals("diffida") || f.che().equals("cantiere_aperto")) {
				it.trapanimafia.realestate.palazzo.Palazzi.voce(p.level().getServer(), key, f.che().equals("diffida") ? it.trapanimafia.realestate.palazzo.Voci.Fatto.MOROSO : it.trapanimafia.realestate.palazzo.Voci.Fatto.LAVORI);
			}
			if (f.entrano() > 0) {
				EconomyService.earn(p, f.entrano(), true, "trapani_mafia.ledger.casa_detrazione", o.label());
			}
			if (told++ > 7) {
				continue; // after a long time away one reads the rest on the page of the home
			}
			List<Object> pieces = new ArrayList<>();
			for (Object q : f.pezzi()) {
				pieces.add(switch (f.che()) {
					case "bollette", "tari", "tari_bonus", "quota_condominio", "decreto" -> Money.format((Long) q);
					case "sollecito" -> Component.translatable(K + "voce." + q);
					case "cantiere_aperto", "cantiere_chiuso" -> Component.translatable(K + "lavoro." + q);
					case "multa_lavori" -> q instanceof Long c ? Money.format(c) : Component.translatable(K + "lavoro." + q);
					case "detrazione" -> q instanceof Long c ? Money.format(c) : q;
					case "convocazione" -> q instanceof Long d ? PaginaCasa.quando(d * 24 + Condominio.DALLE) : Component.translatable(K + "punto." + q);
					case "verbale_si", "verbale_no" -> q instanceof String s ? Component.translatable(K + "punto." + s) : q;
					default -> q;
				});
			}
			boolean building = List.of("quota_condominio", "convocazione", "fondo_corto", "diffida", "decreto").contains(f.che()) || f.che().startsWith("verbale");
			PhoneService.notify(p, building ? Component.literal(PaginaCasa.amministratore(key)) : Component.translatable(K + "mittente"), building ? "amministratore" : "casa",
					Component.translatable(K + "sms." + f.che(), pieces.toArray()));
		}
	}

	private static Abito divisa(Guasto g) {
		return g.chi == Guasto.Artigiano.MURATORE ? Abito.MURATORE : Abito.MECCANICO;
	}

	/** Who has been called comes: before the door while they are there, and when they go what was broken works again. */
	private static Abitazione artigiani(ServerLevel city, ServerPlayer p, String key, Ownership o, Abitazione a, double now) {
		for (Rotto r : a.rotti()) {
			if (r.viene() == 0 || now < r.viene()) {
				continue;
			}
			if (now < r.viene() + RESTA) {
				if (city != null) {
					CittadinoEntity e = InServizio.tiene(city, "artigiano/" + key + "/" + r.che(), o.x(), o.z(), divisa(r.che()), null);
					if (e != null && city.getRandom().nextInt(4) == 0) {
						e.gesture(Gesto.INDICA);
					}
				}
				continue;
			}
			long cost = a.mio(r);
			if (cost > 0 && !EconomyService.pay(p, cost, "trapani_mafia.ledger.casa_artigiano", o.label())) {
				a = a.conRotti(a.rotti().stream().map(q -> q.che() == r.che() ? new Rotto(q.che(), q.dal(), 0, 0) : q).toList());
				PhoneService.notify(p, Component.translatable(K + "artigiano." + r.che().chi.key()), "artigiano", Component.translatable(K + "sms.non_pagato", Money.format(cost)));
				return a;
			}
			a = a.aggiustato(r.che());
			PhoneService.notify(p, Component.translatable(K + "artigiano." + r.che().chi.key()), "artigiano", cost > 0 ? Component.translatable(K + "sms.aggiustato", Money.format(cost)) : Component.translatable(K + "sms.aggiustato_gratis"));
			return a;
		}
		return a;
	}

	/** The meeting before the front door: some of the neighbours, who talk with their hands. */
	private static void riuniti(ServerLevel city, ServerPlayer p, String key, Ownership o, Abitazione a, long day) {
		int n = 0;
		for (Condominio.Condomino c : Condominio.altri(key, a.millesimi(), a.unita(), day)) {
			if (!c.viene() || n >= 6) {
				continue;
			}
			double turn = n * 1.05;
			CittadinoEntity e = InServizio.tiene(city, "assemblea/" + Condominio.palazzo(key) + "/" + n, o.x() + (int) Math.round(Math.cos(turn) * 2.2), o.z() + (int) Math.round(Math.sin(turn) * 2.2), null, null);
			if (e != null && city.getRandom().nextInt(3) == 0) {
				e.gesture(city.getRandom().nextInt(4) == 0 ? Gesto.MANO_A_CARCIOFO : Gesto.CHIACCHIERA);
			}
			n++;
		}
	}
}
