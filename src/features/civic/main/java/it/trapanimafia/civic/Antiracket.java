package it.trapanimafia.civic;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.economy.shop.ShopCatalog;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.personaggi.vita.Sportello;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.RoutinePlanner;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.geo.TrapaniGrid;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Accompanying those who report (docs/studi/MAFIA_E_ANTIMAFIA.md, idea 8). A shopkeeper who refused the envelope and
 * reported it is followed by an antiracket association and by the players who want to: they shop there, they drop
 * by to say the town is with them, and on the day of the hearing they walk with them to the courthouse. With enough
 * support the report is confirmed; without it the shop loses its customers and the report is withdrawn (the shop
 * leaves the committee). In the Trapani area reports remain rare and whoever reports risks being left alone, so the
 * game shows both outcomes. The association is fictional; the news never names the shop or the people.
 */
final class Antiracket {
	static final String ASSOCIATION = "Associazione antiracket «Spalla a Spalla»";
	/** Days from the report to the hearing at the courthouse. */
	static final int HEARING_AFTER = 3;
	/** Support (purchases, visits, the association itself) needed to confirm the report without an escort. */
	static final int SUPPORT_NEEDED = 3;
	/**
	 * The day of the cycle when, from the second cycle of a world on, the organisations try a shop on their own and
	 * the shopkeeper reports it.
	 */
	static final int ATTEMPT_DAY = 10;
	static final double HEARING_FROM = 8, HEARING_UNTIL = 13;
	/** How close to the courthouse door the shopkeeper must arrive, in blocks. */
	static final double AT_COURT = 8;

	/** A report: the shop, who reported, where, when; the support so far (keys "player:day:kind") and the outcome. */
	record Case(int id, long shop, String keeper, String street, String kind, long opened, long hearing, int support,
				List<String> supporters, boolean escorted, String outcome, long protectedUntil) {
		/** A report as it is opened: nobody has had to leave. */
		Case(int id, long shop, String keeper, String street, String kind, long opened, long hearing, int support,
			 List<String> supporters, boolean escorted, String outcome) {
			this(id, shop, keeper, street, kind, opened, hearing, support, supporters, escorted, outcome, Long.MIN_VALUE);
		}

		/** The family of the shopkeeper is under protection until that day (after it: -1, they are back). */
		Case protectedUntil(long day) {
			return new Case(id, shop, keeper, street, kind, opened, hearing, support, supporters, escorted, outcome, day);
		}

		static final Codec<Case> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.INT.fieldOf("id").forGetter(Case::id),
				Codec.LONG.fieldOf("shop").forGetter(Case::shop),
				Codec.STRING.fieldOf("keeper").forGetter(Case::keeper),
				Codec.STRING.fieldOf("street").forGetter(Case::street),
				Codec.STRING.fieldOf("kind").forGetter(Case::kind),
				Codec.LONG.fieldOf("opened").forGetter(Case::opened),
				Codec.LONG.fieldOf("hearing").forGetter(Case::hearing),
				Codec.INT.fieldOf("support").forGetter(Case::support),
				Codec.STRING.listOf().fieldOf("supporters").forGetter(Case::supporters),
				Codec.BOOL.fieldOf("escorted").forGetter(Case::escorted),
				Codec.STRING.fieldOf("outcome").forGetter(Case::outcome),
				Codec.LONG.optionalFieldOf("protected_until", Long.MIN_VALUE).forGetter(Case::protectedUntil)
		).apply(i, Case::new));

		boolean open() {
			return outcome.isEmpty();
		}

		Case supported(String key) {
			List<String> s = new ArrayList<>(supporters);
			s.add(key);
			return new Case(id, shop, keeper, street, kind, opened, hearing, support + 1, List.copyOf(s), escorted, outcome, protectedUntil);
		}

		Case closed(String how, boolean escort) {
			return new Case(id, shop, keeper, street, kind, opened, hearing, support, supporters, escort, how, protectedUntil);
		}
	}

	record Data(List<Case> cases, int next, long lastAttempt) {
		static final Data EMPTY = new Data(List.of(), 1, Long.MIN_VALUE);
		static final Codec<Data> CODEC = RecordCodecBuilder.create(i -> i.group(
				Case.CODEC.listOf().optionalFieldOf("cases", List.of()).forGetter(Data::cases),
				Codec.INT.optionalFieldOf("next", 1).forGetter(Data::next),
				Codec.LONG.optionalFieldOf("last_attempt", Long.MIN_VALUE).forGetter(Data::lastAttempt)
		).apply(i, Data::new));

		Data with(Case c) {
			List<Case> out = new ArrayList<>();
			boolean found = false;
			for (Case k : cases) {
				if (k.id() == c.id()) {
					out.add(c);
					found = true;
				} else {
					out.add(k);
				}
			}
			if (!found) {
				out.add(c);
			}
			// the register keeps the last twenty reports
			while (out.size() > 20) {
				out.removeFirst();
			}
			return new Data(List.copyOf(out), found ? next : Math.max(next, c.id() + 1), lastAttempt);
		}
	}

	/** Who is walking whom to the courthouse: case id -> {player, citizen entity id, game time since nobody finds the citizen or -1}. */
	private record Escort(UUID player, int entity, long missing) {
	}

	/** How long a shopkeeper out of the loaded chunks is waited for before the walk is over, in ticks. */
	private static final int ESCORT_PATIENCE = 20 * 15;

	private static final Map<Integer, Escort> ESCORTS = new HashMap<>();
	/** Days of the news: a report, a confirmation, a withdrawal. */
	static volatile long lastOpenDay = Long.MIN_VALUE, lastConfirmDay = Long.MIN_VALUE, lastWithdrawDay = Long.MIN_VALUE;
	private static final Map<Integer, Long> REMINDED = new HashMap<>();

	private Antiracket() {
	}

	/** Forgets what is not saved (walks in progress, reminders, the days of the news) when the server stops. */
	static void reset() {
		ESCORTS.clear();
		REMINDED.clear();
		lastOpenDay = lastConfirmDay = lastWithdrawDay = Long.MIN_VALUE;
	}

	static Data data(MinecraftServer server) {
		Data d = server.overworld().getAttached(CivicFeature.ANTIRACKET);
		return d == null ? Data.EMPTY : d;
	}

	private static void save(MinecraftServer server, Data d) {
		server.overworld().setAttached(CivicFeature.ANTIRACKET, d);
	}

	private static long day(MinecraftServer server) {
		return RoutinePlanner.day(server.overworld().getOverworldClockTime());
	}

	private static double hour(MinecraftServer server) {
		return RoutinePlanner.hour(server.overworld().getOverworldClockTime());
	}

	static Case openCase(MinecraftServer server, long shop) {
		for (Case c : data(server).cases()) {
			if (c.open() && c.shop() == shop) {
				return c;
			}
		}
		return null;
	}

	private static Case caseOfKeeper(MinecraftServer server, UUID keeper) {
		for (Case c : data(server).cases()) {
			if (c.open() && c.keeper().equals(keeper.toString())) {
				return c;
			}
		}
		return null;
	}

	private static Poi poi(long ref) {
		CityRepository.Loaded city = CityRepository.get();
		if (city != null) {
			for (Poi p : city.data().pois()) {
				if (p.osmRef() == ref) {
					return p;
				}
			}
		}
		return null;
	}

	/** The courthouse nearest to (x, z) and the door its visitors use: {x, z}, or null. */
	static int[] courtDoor(int x, int z) {
		CityRepository.Loaded city = CityRepository.get();
		if (city == null) {
			return null;
		}
		Poi best = courthouse(x, z);
		if (best == null) {
			return null;
		}
		int[] door = ConfiscationPlanner.nearestDoor(city.data(), city.index(), best.blockX(), best.blockZ(), 40);
		return door != null ? door : new int[]{best.blockX(), best.blockZ()};
	}

	private static Poi courthouse(int x, int z) {
		CityRepository.Loaded city = CityRepository.get();
		Poi best = null;
		double bestD = Double.MAX_VALUE;
		if (city != null) {
			for (Poi p : city.data().pois()) {
				double d = Math.hypot(p.blockX() - x, p.blockZ() - z);
				if (p.kind() == PoiKind.COURTHOUSE && d < bestD) {
					bestD = d;
					best = p;
				}
			}
		}
		return best;
	}

	/** The courthouse by name, or the generic name in the reader's language. */
	private static Component courtName(Case c) {
		Poi shop = poi(c.shop());
		Poi court = shop == null ? null : courthouse(shop.blockX(), shop.blockZ());
		String name = court == null || court.name() < 0 ? "" : CityRepository.get().data().string(court.name());
		return name == null || name.isBlank() ? Component.translatable("trapani_mafia.civic.antiracket.courthouse") : Component.literal(name);
	}

	/** The kind of shop, translated for each reader. */
	private static Component kindName(Case c) {
		return Component.translatable(c.kind());
	}

	/**
	 * A report: the case opens for the shop of {@code keeper} (if it has none open). Every player online hears from
	 * the association, except {@code offender}. @return the case, or null
	 */
	static Case open(MinecraftServer server, Resident keeper, ServerPlayer offender) {
		if (keeper == null || !keeper.alive || keeper.work().poiRef() == 0 || openCase(server, keeper.work().poiRef()) != null) {
			return null;
		}
		Poi shop = poi(keeper.work().poiRef());
		CityRepository.Loaded city = CityRepository.get();
		if (shop == null || city == null) {
			return null;
		}
		CityLocator.StreetHit street = CityLocator.nearestStreet(city, shop.blockX() + 0.5, shop.blockZ() + 0.5, 40);
		long day = day(server);
		Data d = data(server);
		Case c = new Case(d.next(), shop.osmRef(), keeper.id().toString(), street == null ? "" : street.name(),
				"trapani_mafia.poi." + shop.kind().name().toLowerCase(Locale.ROOT), day, day + HEARING_AFTER,
				// the association stands by them from the start
				1, List.of(), false, "");
		save(server, d.with(c));
		lastOpenDay = day;
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			if (p != offender) {
				PhoneService.notify(p, Component.literal(ASSOCIATION), "antiracket", Component.translatable("trapani_mafia.civic.antiracket.opened",
						kindName(c), c.street(), courtName(c), HEARING_AFTER));
			}
		}
		return c;
	}

	/**
	 * An attempted extortion by a player: the case opens only when someone else is online to stand by the shopkeeper
	 * (alone, the offender gets no call for help, and the shop simply joins the committee as before).
	 */
	static void onExtortion(ServerPlayer offender, UUID victim) {
		MinecraftServer server = offender.level().getServer();
		if (server.getPlayerList().getPlayers().size() > 1) {
			// fear first: the report comes in one to three days, or at once if someone gives the shopkeeper courage (Paura)
			Paura.threatened(server, victim, offender);
		}
	}

	/**
	 * The organisations try a shop on their own and the shopkeeper says no and reports it: the street answers as
	 * after any attempt (sheets on the balconies, the shop in the committee) and the case opens. @return the case
	 */
	static Case attempt(MinecraftServer server) {
		if (ResidentsFeature.census() == null) {
			return null;
		}
		Map<Long, Resident> staffed = Committee.staffedShops();
		List<Long> refs = new ArrayList<>();
		for (Map.Entry<Long, Resident> e : staffed.entrySet()) {
			Poi p = poi(e.getKey());
			if (!Committee.member(e.getKey()) && p != null && ShopCatalog.sells(p.kind()) && openCase(server, e.getKey()) == null) {
				refs.add(e.getKey());
			}
		}
		if (refs.isEmpty()) {
			return null;
		}
		refs.sort(Long::compare);
		long day = day(server);
		long ref = refs.get((int) Math.floorMod(it.trapanimafia.world.gen.CityHash.mix(day * 31 + refs.size()), (long) refs.size()));
		Resident keeper = staffed.get(ref);
		Poi poi = poi(ref);
		Committee.onExtortion(server, keeper.id(), new BlockPos(poi.blockX(), it.trapanimafia.world.CityTerrain.standY(poi.blockX(), poi.blockZ()), poi.blockZ()));
		return open(server, keeper, null);
	}

	/** A purchase in the shop of an open case supports it (once per player and day). */
	static void onPurchase(ServerPlayer p, long ref) {
		MinecraftServer server = p.level().getServer();
		Case c = openCase(server, ref);
		if (c != null) {
			support(server, p, c, "acquisto");
		}
	}

	/** One point of support per player, day and kind of help. @return true if it counted */
	private static boolean support(MinecraftServer server, ServerPlayer p, Case c, String kind) {
		String key = p.getUUID() + ":" + day(server) + ":" + kind;
		if (c.supporters().contains(key)) {
			return false;
		}
		save(server, data(server).with(c.supported(key)));
		FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 1));
		return true;
	}

	static void tick(MinecraftServer server) {
		long day = day(server);
		double hour = hour(server);
		Data d = data(server);
		// who testified and had to leave: away for a cycle, then back
		for (Case c : d.cases()) {
			if (c.protectedUntil() > 0 && c.protectedUntil() <= day) {
				save(server, d = d.with(c.protectedUntil(-1)));
				Protezione.back(server, c, day);
			}
		}
		Protezione.refresh(d, day);
		// once a cycle, from the second one on, the organisations try a shop and the shopkeeper reports it
		if (day >= CityCalendar.CYCLE && CityCalendar.cycleDay(day) == ATTEMPT_DAY && hour >= 9 && d.lastAttempt() != day
				&& d.cases().stream().noneMatch(Case::open)) {
			save(server, new Data(d.cases(), d.next(), day));
			attempt(server);
		}
		for (Case c : List.copyOf(data(server).cases())) {
			if (!c.open()) {
				continue;
			}
			if (c.hearing() == day && hour >= HEARING_FROM && REMINDED.getOrDefault(c.id(), Long.MIN_VALUE) != day) {
				REMINDED.put(c.id(), day);
				for (ServerPlayer p : server.getPlayerList().getPlayers()) {
					PhoneService.notify(p, Component.literal(ASSOCIATION), "antiracket", Component.translatable("trapani_mafia.civic.antiracket.hearing",
							kindName(c), c.street(), courtName(c)));
				}
			}
			Escort e = ESCORTS.get(c.id());
			if (e != null && escortArrived(server, c, e)) {
				continue;
			}
			if (e == null && c.hearing() == day && hour >= HEARING_FROM && hour < HEARING_UNTIL) {
				waitAtShop(server, c);
			}
			if (day > c.hearing() || (day == c.hearing() && hour >= HEARING_UNTIL)) {
				if (c.support() >= SUPPORT_NEEDED) {
					confirm(server, c, false);
				} else {
					withdraw(server, c);
				}
			}
		}
	}

	/** On the morning of the hearing whoever reported waits by the shop door for someone to walk with, if a player is near. */
	private static void waitAtShop(MinecraftServer server, Case c) {
		ServerLevel city = TrapaniWorld.level(server);
		Poi poi = poi(c.shop());
		Resident keeper = resident(c.keeper());
		CityRepository.Loaded loaded = CityRepository.get();
		if (city == null || poi == null || keeper == null || !keeper.alive || loaded == null || ResidentsFeature.director() == null) {
			return;
		}
		boolean near = false;
		for (ServerPlayer p : city.players()) {
			near |= p.distanceToSqr(poi.blockX() + 0.5, p.getY(), poi.blockZ() + 0.5) < 48 * 48;
		}
		if (!near) {
			return;
		}
		int[] door = ConfiscationPlanner.nearestDoor(loaded.data(), loaded.index(), poi.blockX(), poi.blockZ(), 16);
		BlockPos at = door == null ? new BlockPos(poi.blockX(), it.trapanimafia.world.CityTerrain.standY(poi.blockX(), poi.blockZ()), poi.blockZ())
				: new BlockPos(door[0], it.trapanimafia.world.CityTerrain.standY(door[0], door[1]), door[1]);
		ResidentsFeature.director().materializeAt(city, keeper, at, 400);
	}

	/** While a player walks the shopkeeper to the courthouse: at the door the report is confirmed. */
	private static boolean escortArrived(MinecraftServer server, Case c, Escort e) {
		ServerLevel city = TrapaniWorld.level(server);
		ServerPlayer p = server.getPlayerList().getPlayer(e.player());
		if (city == null || p == null) {
			ESCORTS.remove(c.id());
			return false;
		}
		Resident keeper = resident(c.keeper());
		CittadinoEntity npc = city.getEntity(e.entity()) instanceof CittadinoEntity seen ? seen
				: keeper == null ? null : ResidentsFeature.director().entityOf(keeper.id());
		if (npc == null) {
			// for a moment the two can be in chunks not loaded yet (they crossed the city fast): the walk is over only when
			// the shopkeeper stays away
			if (e.missing() < 0) {
				ESCORTS.put(c.id(), new Escort(e.player(), e.entity(), city.getGameTime()));
			} else if (city.getGameTime() - e.missing() > ESCORT_PATIENCE) {
				ESCORTS.remove(c.id());
			}
			return false;
		}
		if (e.missing() >= 0 || npc.getId() != e.entity()) {
			ESCORTS.put(c.id(), new Escort(e.player(), npc.getId(), -1));
		}
		int[] door = courtDoor(npc.getBlockX(), npc.getBlockZ());
		if (door != null && npc.distanceToSqr(door[0] + 0.5, npc.getY(), door[1] + 0.5) <= AT_COURT * AT_COURT) {
			npc.stopFollowing();
			ESCORTS.remove(c.id());
			Dialogue.say(npc, npc.resident(), p, "antiracket_procura", null);
			confirm(server, c, true);
			return true;
		}
		if (npc.following() == null) {
			// the walk was interrupted: they wait to be asked again
			ESCORTS.remove(c.id());
		} else {
			npc.follow(p, 1.0, 600);
		}
		return false;
	}

	static void confirm(MinecraftServer server, Case c, boolean escorted) {
		Case done = c.closed("confermata", escorted || c.escorted());
		if (Protezione.needed(done)) {
			done = Protezione.start(server, done, day(server));
		} else {
			// who stays keeps the shop open under escort; the Fondo di solidarietà makes good what the report cost
			for (ServerPlayer p : server.getPlayerList().getPlayers()) {
				PhoneService.notify(p, Component.literal(ASSOCIATION), "antiracket", Component.translatable("trapani_mafia.civic.antiracket.scorta", kindName(c), c.street()));
			}
		}
		save(server, data(server).with(done));
		lastConfirmDay = day(server);
		Resident keeper = resident(c.keeper());
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			boolean helped = c.supporters().stream().anyMatch(k -> k.startsWith(p.getUUID() + ":")) || escorted;
			if (helped && keeper != null) {
				keeper.relation(p.getUUID()).changeAffinity(10);
				keeper.relation(p.getUUID()).remember("accompagnato");
				FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 3));
			}
			PhoneService.notify(p, Component.literal(ASSOCIATION), "antiracket", Component.translatable("trapani_mafia.civic.antiracket.confirmed",
					kindName(c), c.street()));
			p.sendSystemMessage(Component.translatable("trapani_mafia.civic.antiracket.confirmed_chat").withStyle(ChatFormatting.GREEN));
		}
		ResidentsFeature.markDirty();
	}

	static void withdraw(MinecraftServer server, Case c) {
		save(server, data(server).with(c.closed("ritirata", false)));
		lastWithdrawDay = day(server);
		Committee.leave(server, c.shop());
		Resident keeper = resident(c.keeper());
		if (keeper != null) {
			for (ServerPlayer p : server.getPlayerList().getPlayers()) {
				keeper.relation(p.getUUID()).remember("ritirata");
			}
			ResidentsFeature.markDirty();
		}
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			PhoneService.notify(p, Component.literal(ASSOCIATION), "antiracket", Component.translatable("trapani_mafia.civic.antiracket.withdrawn",
					kindName(c), c.street()));
		}
	}

	private static Resident resident(String id) {
		try {
			return ResidentsFeature.resident(UUID.fromString(id));
		} catch (IllegalArgumentException e) {
			return null;
		}
	}

	static String newsKey(long day) {
		return day == lastConfirmDay ? "trapani_mafia.news.special.denuncia_confermata"
				: day == lastWithdrawDay ? "trapani_mafia.news.special.denuncia_ritirata"
				: day == lastOpenDay ? "trapani_mafia.news.special.denuncia" : null;
	}

	/** The conversation with a shopkeeper who reported: the town is with them; on the day, the walk to the courthouse. */
	static final class Options implements DialogueOptions.Provider {
		@Override
		public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
			if (Sportello.serves(npc)) {
				out.add(new DialogueOptions.Option("antiracket_sportello", Component.translatable("trapani_mafia.civic.option.desk"), 4));
			}
			MinecraftServer server = p.level().getServer();
			Case c = caseOfKeeper(server, r.id());
			if (c == null || npc.distanceTo(p) > 8) {
				return;
			}
			long day = day(server);
			if (!c.supporters().contains(p.getUUID() + ":" + day + ":visita")) {
				out.add(new DialogueOptions.Option("antiracket_visita", Component.translatable("trapani_mafia.civic.option.not_alone"), 6));
			}
			double hour = hour(server);
			if (c.hearing() == day && hour >= HEARING_FROM && hour < HEARING_UNTIL && !ESCORTS.containsKey(c.id())) {
				out.add(new DialogueOptions.Option("antiracket_accompagna",
						Component.translatable("trapani_mafia.civic.option.escort", courtName(c)), 5));
			}
		}

		@Override
		public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
			if (id.equals("antiracket_sportello")) {
				return Sportello.serves(npc) ? DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "sportello", null).orElse(null)) : null;
			}
			MinecraftServer server = p.level().getServer();
			Case c = caseOfKeeper(server, r.id());
			if (c == null || !(id.equals("antiracket_visita") || id.equals("antiracket_accompagna"))) {
				return null;
			}
			if (id.equals("antiracket_visita")) {
				if (support(server, p, c, "visita")) {
					r.relation(p.getUUID()).changeAffinity(2);
					ResidentsFeature.markDirty();
				}
				return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "antiracket_grazie", null).orElse(null));
			}
			ESCORTS.put(c.id(), new Escort(p.getUUID(), npc.getId(), -1));
			npc.follow(p, 1.0, 600);
			p.sendOverlayMessage(Component.translatable("trapani_mafia.civic.antiracket.escorting", courtName(c)).withStyle(ChatFormatting.GREEN));
			return new DialogueOptions.Reply(Dialogue.say(npc, r, p, "antiracket_andiamo", null).orElse(null), true);
		}
	}
}
