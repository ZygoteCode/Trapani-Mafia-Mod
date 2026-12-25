package it.trapanimafia.racket;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.core.TrapaniScheduler;
import it.trapanimafia.factions.Faction;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.factions.ProvinceWorld;
import it.trapanimafia.factions.ProvincialGroup;
import it.trapanimafia.missions.Mission;
import it.trapanimafia.missions.MissionsFeature;
import it.trapanimafia.missions.PizzinoItem;
import it.trapanimafia.personaggi.capi.Capi;
import it.trapanimafia.personaggi.capi.CapoEntity;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.residents.sim.RoutinePlanner;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.vehicles.VehicleType;
import it.trapanimafia.vehicles.VehiclesFeature;
import it.trapanimafia.world.CityExits;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityPlaces;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.Riguardo;
import it.trapanimafia.world.geo.TrapaniGrid;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * "Il messaggio per la provincia" (docs/FACTIONS.md): once a week the boss sends a sealed letter to a group of the
 * province through a member who is at least a referente. The group's car waits at the edge of the comune, on the
 * road towards its zone, never in a street named after a victim, a magistrate or a town of the province. The player
 * can deliver it sealed (the relation grows), open it on the way (the group notices the broken seal) or hand it to
 * an officer on duty: the end of the career, as with the first note, and an operation of the DDA against the group
 * or its network. Arrested with the letter in a pocket, the police seize it and the DDA acts all the same. What the
 * letters say is satire, never a method.
 */
public final class ProvinceMessage {
	public static final String TEMPLATE = "messaggio_provincia";
	static final int EVERY_DAYS = 7;
	static final int MIN_RANK = 2;
	static final long REWARD = 20_000;
	/** How close the player must come to the car to hand the letter over, and from how far the car is in sight. */
	static final double HANDOVER = 6, IN_SIGHT = 40;
	/** The historic centre, where the directions towards the zones start. */
	static final int CENTRE_X = -500, CENTRE_Z = 300;
	/** How far back from a gate (blocks) the meeting place may be. */
	static final int WALK_IN = 3000;
	/**
	 * Words that keep a meeting place out: streets and squares named after victims, magistrates and the forces of
	 * order, and the towns of the province (a group must never be paired with a real town).
	 */
	static final Pattern AVOID;

	static {
		List<String> words = new ArrayList<>(Riguardo.NAMES);
		// the old name of Erice
		words.add("san giuliano");
		for (ProvincialGroup.Zone z : ProvincialGroup.Zone.values()) {
			for (String comune : z.comuni()) {
				words.add(comune.toLowerCase(java.util.Locale.ITALIAN));
			}
		}
		words.add("calatafimi");
		words.add("segesta");
		AVOID = Riguardo.pattern(words);
	}

	/** The car of each mission that has one in the world, and the game time it arrived. */
	private static final Map<String, VehicleEntity> CARS = new ConcurrentHashMap<>();
	private static final Map<String, Long> ARRIVED = new ConcurrentHashMap<>();
	/** The car waits this long (ticks) before the letter changes hands: a letter given at the gate does not leave by itself. */
	static final int WAIT_TICKS = 60;
	/** Missions closed here (delivered, reported, seized): the generic failure handler leaves them alone. */
	private static final Set<String> HANDLED = ConcurrentHashMap.newKeySet();

	private ProvinceMessage() {
	}

	public static Mission active(ServerPlayer p) {
		return MissionsFeature.find(p, TEMPLATE);
	}

	public static boolean hasLetter(ServerPlayer p, Mission m) {
		return MissionsFeature.hasItem(p, MissionsFeature.PIZZINO, m.id());
	}

	static long day(ServerPlayer p) {
		return RoutinePlanner.day(p.level().getOverworldClockTime());
	}

	/** Once a week, in the afternoon, when the day's job of the organisation is done. */
	static void maybeOffer(ServerPlayer p, long day, double hour) {
		Profile profile = FactionsFeature.profile(p);
		RacketData d = RacketService.data(p);
		if (hour < 15 || hour > 19 || profile.factionEnum() == null || profile.rank() < MIN_RANK || !d.ending().isEmpty()
				|| day - d.lastProvinceDay() < EVERY_DAYS || RacketService.active(p) != null || active(p) != null
				|| CityCalendar.quiet(day) || TrapaniConfig.get().gameplay.schoolMode) {
			return;
		}
		RacketService.save(p, d.letterOn(day));
		start(p);
	}

	/** Starts the mission: the letter, the addressee, the meeting place. @return the mission, or null */
	public static Mission start(ServerPlayer p) {
		Profile profile = FactionsFeature.profile(p);
		Faction f = profile.factionEnum();
		MinecraftServer server = p.level().getServer();
		if (f == null || active(p) != null || server == null) {
			return null;
		}
		ProvinceWorld.Addressee to = ProvinceWorld.addressee(FactionsFeature.province(server), f);
		if (to == null || to.group() == null) {
			return null;
		}
		long day = day(p);
		// one week at the edge of the comune, the next out on a provincial road, far from every town: a group is never paired with one
		int[] far = Math.floorMod(Math.floorDiv(day, (long) EVERY_DAYS), 2) == 1 ? sullaProvinciale(to.group().zone(), day) : null, at = far != null ? far : meetingPoint(to.group().zone());
		if (at == null) {
			return null;
		}
		String id = MissionsFeature.newId(p);
		Mission m = new Mission(id, TEMPLATE, List.of(to.group().nameKey(), to.group().zone().key(),
				"trapani_mafia.mission.messaggio_provincia.purpose." + to.purpose(), to.group().id(), Integer.toString(at[2])),
				0, at[0], at[1], "", "", REWARD, day + 2, f.id());
		MissionsFeature.add(p, m);
		String[] letter = switch (to.purpose()) {
			case "rete" -> new String[]{"Pi tutti i cumpari dâ Rete: a riunioni è rinviata. Puru chista. Purtati i ricivuti di l'urtima vota.",
					"Per tutti i compari della Rete: la riunione è rinviata. Anche questa. Portate le ricevute dell'ultima volta."};
			case "accordo" -> new String[]{"Chiddu ca dicemmu resta dittu. Nuddu scrivi nenti: iu ti scrivu u stissu, accussì u sai.",
					"Quello che ci siamo detti resta detto. Nessuno scrive niente: io ti scrivo lo stesso, così lo sai."};
			default -> new String[]{"Caru amicu, u ventu cancia e nuatri puru. Si ti cummeni travagghiari cu nuatri, fammillu sapiri. Senza scriviri nenti, s'intenni.",
					"Caro amico, il vento cambia e noi pure. Se ti conviene lavorare con noi, fammelo sapere. Senza scrivere niente, s'intende."};
		};
		p.getInventory().add(PizzinoItem.sealed(MissionsFeature.PIZZINO, letter[0], letter[1], id));
		PhoneService.message(p, f.leader(), f.id(),
				far != null ? "C'è na littra sigillata pi l'amici dâ pruvincia. A machina aspetta supra a pruvinciali, luntanu dî paisi. Un l'apriri." : "C'è na littra sigillata pi l'amici dâ pruvincia. A machina aspetta ô cunfini dû comuni. Un l'apriri.",
				far != null ? "C'è una lettera sigillata per gli amici della provincia. La macchina aspetta sulla provinciale, lontano dai paesi. Non aprirla." : "C'è una lettera sigillata per gli amici della provincia. La macchina aspetta al confine del comune. Non aprirla.");
		return m;
	}

	/**
	 * Where the car of a zone waits: from the gate of the comune that best faces the zone, walking back towards the
	 * historic centre, the first point on a street where no name around is to be avoided (a street named after a
	 * victim, a magistrate or a town of the province, or a quarter that is such a town). Returns {x, z, yaw towards
	 * the gate}, or null.
	 */
	static int[] meetingPoint(ProvincialGroup.Zone zone) {
		CityRepository.Loaded city = CityRepository.get();
		if (city == null || city.data().comune() == null) {
			return null;
		}
		double[] dir = direction(zone);
		List<CityExits.Exit> gates = new ArrayList<>(CityExits.cached(city.data()));
		gates.sort(java.util.Comparator.comparingDouble(e -> -CityExits.score(e, CENTRE_X, CENTRE_Z, dir[0], dir[1])));
		for (CityExits.Exit e : gates) {
			int[] at = walkIn(city, e);
			if (at != null) {
				return at;
			}
		}
		return null;
	}

	/** How far from the city the meeting on a provincial road is, and how far from any town or hamlet, in blocks. */
	static final double VICINO = 5_000, LONTANO = 15_000, DAI_PAESI = 1_300;

	/**
	 * A place on a provincial road on the side of a zone, in the open country: so far from every town that nobody can say whose it is, on a road where a car can stop, with no name about to be avoided.
	 * Returns {x, z, yaw along the road}, or null when there is none.
	 */
	static int[] sullaProvinciale(ProvincialGroup.Zone zone, long seed) {
		it.trapanimafia.core.provincia.Mappa map = it.trapanimafia.core.provincia.Mappa.get();
		double[] dir = direction(zone);
		double len = Math.hypot(dir[0], dir[1]);
		List<int[]> all = new ArrayList<>();
		for (it.trapanimafia.core.provincia.Mappa.Strada s : map.strade) {
			if (s.tipo().equals("motorway") || s.tipo().equals("trunk")) {
				continue;
			}
			int[] l = map.linea(s);
			for (int k = 2; k + 1 < l.length; k += 6) {
				double x = l[k] - CENTRE_X, z = l[k + 1] - CENTRE_Z, far = Math.hypot(x, z);
				if (far > VICINO && far < LONTANO && (x * dir[0] + z * dir[1]) / far / len > 0.55) {
					int px = l[k], pz = l[k + 1];
					if (map.localita.stream().noneMatch(q -> Math.hypot(q.x() - px, q.z() - pz) < DAI_PAESI)) {
						all.add(new int[] {px, pz, (int) Math.round(Math.toDegrees(Math.atan2(-(px - l[k - 2]), pz - l[k - 1])))});
					}
				}
			}
		}
		all.sort(java.util.Comparator.comparingLong(a -> it.trapanimafia.world.gen.CityHash.mix(a[0] * 31L + a[1] + seed * 7919L)));
		for (int[] a : all.subList(0, Math.min(16, all.size()))) {
			CityRepository.Loaded data = CityRepository.at(a[0], a[1]);
			CityLocator.StreetHit hit = data == null ? null : CityLocator.nearestStreet(data, a[0], a[1], 30);
			if (hit != null && roadside(hit) && !avoided(hit.name()) && Riguardo.near(data, hit.x(), hit.z(), Riguardo.QUIET) == null) {
				return new int[] {hit.x(), hit.z(), a[2]};
			}
		}
		return null;
	}

	/** From a gate towards the historic centre, every 50 blocks, the first street point that is fit. */
	static int[] walkIn(CityRepository.Loaded city, CityExits.Exit e) {
		double dx = CENTRE_X - e.inX(), dz = CENTRE_Z - e.inZ(), len = Math.hypot(dx, dz);
		if (len < 1) {
			return null;
		}
		dx /= len;
		dz /= len;
		for (int d = 0; d <= WALK_IN && d < len; d += 50) {
			CityLocator.StreetHit hit = CityLocator.nearestStreet(city, e.inX() + dx * d, e.inZ() + dz * d, 60);
			if (hit != null && roadside(hit) && city.data().comune().containsBlock(hit.x(), hit.z()) && acceptable(city, hit.x(), hit.z())) {
				int yaw = (int) Math.round(Math.toDegrees(Math.atan2(-(e.x() - hit.x()), e.z() - hit.z())));
				return new int[]{hit.x(), hit.z(), yaw};
			}
		}
		return null;
	}

	/** A road where a car can stop on the side: not a motorway, a viaduct or a tunnel. */
	static boolean roadside(CityLocator.StreetHit hit) {
		it.trapanimafia.world.city.CityEnums.RoadKind kind = hit.road().kind();
		String name = hit.name().toLowerCase(java.util.Locale.ITALIAN);
		return kind != it.trapanimafia.world.city.CityEnums.RoadKind.MOTORWAY && kind != it.trapanimafia.world.city.CityEnums.RoadKind.TRUNK
				&& kind.carriesCars() && !name.startsWith("viadotto") && !name.startsWith("galleria") && !name.startsWith("autostrada")
				&& !name.startsWith("raccordo") && !name.startsWith("svincolo");
	}

	/**
	 * A fit meeting place: no name around to be avoided, and the quarter the location HUD shows lies in the comune of
	 * Trapani (a hamlet of another town would pair the group with that town).
	 */
	static boolean acceptable(CityRepository.Loaded city, int x, int z) {
		return why(city, x, z) == null;
	}

	/** Why a place is not fit, or null. */
	static String why(CityRepository.Loaded city, int x, int z) {
		int[][] around = {{0, 0}, {24, 0}, {-24, 0}, {0, 24}, {0, -24}};
		for (int[] o : around) {
			int px = x + o[0], pz = z + o[1];
			CityPlaces.Here h = CityPlaces.describe(city, px + 0.5, pz + 0.5);
			if (avoided(h.street()) || avoided(h.quarter()) || avoided(h.place())) {
				return "name: " + h.street() + " / " + h.quarter() + " / " + h.place();
			}
			it.trapanimafia.world.city.CityFeatures.Poi q = CityPlaces.nearestQuarterPoi(city, px, pz);
			if (q != null && !city.data().comune().containsBlock(q.blockX(), q.blockZ())) {
				return "quarter of another town: " + h.quarter();
			}
		}
		// never by a church, a school or a memorial
		var quiet = Riguardo.near(city, x, z, Riguardo.QUIET);
		if (quiet != null) {
			return "near " + quiet;
		}
		return null;
	}

	static boolean avoided(String name) {
		return name != null && !name.isEmpty() && AVOID.matcher(name).find();
	}

	/** Seen from the historic centre (z grows southwards): where each zone of the province lies. */
	static double[] direction(ProvincialGroup.Zone zone) {
		return switch (zone) {
			case AGRO -> new double[]{1, -0.4};
			case COSTA -> new double[]{0.25, 1};
			case PORTO -> new double[]{0.55, 1};
			case PIANA -> new double[]{1, 0.9};
			case COLLINE -> new double[]{1, 0.45};
			case VALLE -> new double[]{1, 0.7};
			case GOLFO -> new double[]{1, 0.05};
		};
	}

	public static ProvincialGroup group(Mission m) {
		return m.args().size() > 3 ? ProvincialGroup.byId(m.args().get(3)) : null;
	}

	// ------------------------------------------------------------------ every second (mission ticker)

	static void tick(ServerLevel city, ServerPlayer p, Mission m, double distanceSq) {
		if (distanceSq < IN_SIGHT * IN_SIGHT && !CARS.containsKey(m.id())) {
			VehicleEntity car = spawnCar(city, m);
			if (car != null) {
				CARS.put(m.id(), car);
				ARRIVED.put(m.id(), city.getGameTime());
				p.sendOverlayMessage(Component.translatable("trapani_mafia.racket.letter.car_waits").withStyle(ChatFormatting.GRAY));
			}
		}
		VehicleEntity there = CARS.get(m.id());
		ProvincialGroup boss = group(m);
		if (there != null && boss != null) {
			// the boss of the group has got out, and waits on the side of the road
			double rad = Math.toRadians(there.getYRot()), sx = -Math.cos(rad), sz = -Math.sin(rad);
			Capi.appear(city, boss.capo(), there.getX() + sx * 2.2, there.getZ() + sz * 2.2, m.targetX(), m.targetZ(), 80);
		}
		Long arrived = ARRIVED.get(m.id());
		if (distanceSq < HANDOVER * HANDOVER && arrived != null && city.getGameTime() - arrived >= WAIT_TICKS) {
			if (hasLetter(p, m)) {
				deliver(p, m);
			} else {
				p.sendSystemMessage(Component.translatable("trapani_mafia.racket.letter.no_letter").withStyle(ChatFormatting.RED));
				MissionsFeature.finish(p, m, "fail", false);
			}
		}
	}

	private static VehicleEntity spawnCar(ServerLevel city, Mission m) {
		VehicleEntity e = VehiclesFeature.type(VehicleType.UTILITARIA).create(city, EntitySpawnReason.EVENT);
		if (e == null) {
			return null;
		}
		float yaw = 0;
		try {
			yaw = Float.parseFloat(m.args().get(4));
		} catch (RuntimeException ignored) {
			// an old mission without the road's direction: the car stands north-south
		}
		double rad = Math.toRadians(yaw);
		double fx = -Math.sin(rad), fz = Math.cos(rad);
		// on the right-hand side of the road going out, a little beyond the meeting point
		double x = m.targetX() + 0.5 + fx * 4 - fz * 2.6, z = m.targetZ() + 0.5 + fz * 4 + fx * 2.6;
		e.setParked(true);
		e.setColor(2);
		e.snapTo(x, it.trapanimafia.world.CityTerrain.streetStandY(x, z), z, yaw, 0f);
		e.setYBodyRot(yaw);
		e.setYHeadRot(yaw);
		return city.addFreshEntity(e) ? e : null;
	}

	/** The car leaves: removed now, or after {@code ticks}. */
	private static void removeCar(String missionId, int ticks) {
		ARRIVED.remove(missionId);
		VehicleEntity car = CARS.remove(missionId);
		if (car == null) {
			return;
		}
		if (ticks <= 0) {
			car.discard();
		} else {
			TrapaniScheduler.later(ticks, server -> car.discard());
		}
	}

	static void clear() {
		CARS.values().forEach(VehicleEntity::discard);
		CARS.clear();
		ARRIVED.clear();
		HANDLED.clear();
	}

	// ------------------------------------------------------------------ outcomes

	/** At the car: the letter changes hands. Sealed, the relation grows; opened, the group notices. */
	static void deliver(ServerPlayer p, Mission m) {
		boolean sealed = m.stage() == 0;
		MissionsFeature.takeItem(p, MissionsFeature.PIZZINO, m.id());
		HANDLED.add(m.id());
		Faction f = Faction.byId(m.faction());
		ProvincialGroup g = group(m);
		MinecraftServer server = p.level().getServer();
		if (f != null && g != null && server != null) {
			FactionsFeature.setProvince(server, ProvinceWorld.letterDelivered(FactionsFeature.province(server), g, f, sealed));
		}
		CapoEntity boss = g == null ? null : Capi.about(g.capo());
		if (boss != null) {
			boss.say(g.capo().line(sealed ? 0 : 1));
			boss.gesture(0);
			boss.busy(100);
		}
		FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(m.faction(), sealed ? 8 : -5));
		p.sendSystemMessage(Component.translatable("trapani_mafia.racket.letter.window").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
		p.sendSystemMessage(Component.literal("«" + (sealed ? "Dicci ô to' capu ca a risposta arriva cu comodu. Comu sempri."
				: "Aperta? Bonu, accussì a liggisti prima di mia. Ci u dicu ô to' capu, ca ci teni ê novità.") + "»").withStyle(ChatFormatting.GOLD));
		p.sendSystemMessage(Component.literal("   " + (sealed ? "Di' al tuo capo che la risposta arriva con calma. Come sempre."
				: "Aperta? Bene, così l'hai letta prima di me. Lo dico al tuo capo, che ci tieni alle novità."))
				.withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
		MissionsFeature.finish(p, m, sealed ? "ok" : "aperta", sealed);
		removeCar(m.id(), 100);
		if (f != null) {
			if (sealed) {
				PhoneService.message(p, f.leader(), f.id(), "Bravu. A pruvincia è cchiù vicina.", "Bravo. La provincia è più vicina.");
			} else {
				PhoneService.message(p, f.leader(), f.id(), "A littra arrivò aperta. Un ti l'haiu a diri du voti.",
						"La lettera è arrivata aperta. Non te lo devo dire due volte.");
			}
		}
	}

	/** To an officer on duty: the letter goes to the DDA of Palermo, the career is over. */
	static void report(ServerPlayer p, Mission m) {
		MissionsFeature.takeItem(p, MissionsFeature.PIZZINO, m.id());
		HANDLED.add(m.id());
		Profile profile = FactionsFeature.profile(p);
		FactionsFeature.setProfile(p, profile.withFaction("", 0).withReputation(m.faction(), -60).withReputation(Profile.JUSTICE, 35)
				.withFlag("collaboratore_giustizia"));
		toTheDda(p, m, "operation_report");
		MissionsFeature.finish(p, m, "denounced", false);
		removeCar(m.id(), 0);
		PhoneService.notify(p, Component.literal("Maresciallo Lo Cascio"), "caserma", Component.translatable("trapani_mafia.sms.letter.reported"));
	}

	/** Arrested with the letter: the police seize it, and the DDA acts on it all the same. */
	static void seized(ServerPlayer p) {
		Mission m = active(p);
		if (m == null || !hasLetter(p, m)) {
			return;
		}
		MissionsFeature.takeItem(p, MissionsFeature.PIZZINO, m.id());
		HANDLED.add(m.id());
		FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(m.faction(), -15));
		toTheDda(p, m, "operation_seized");
		MissionsFeature.finish(p, m, "seized", false);
		removeCar(m.id(), 0);
		p.sendSystemMessage(Component.translatable("trapani_mafia.racket.letter.seized").withStyle(ChatFormatting.RED));
		Faction f = Faction.byId(m.faction());
		if (f != null) {
			PhoneService.message(p, f.leader(), f.id(), "T'arristaru cu a littra 'n sacchetta. Ccà i cosi s'hannu a fari cu a testa.",
					"Ti hanno fermato con la lettera in tasca. Qui le cose vanno fatte con la testa.");
		}
	}

	private static void toTheDda(ServerPlayer p, Mission m, String type) {
		ProvincialGroup g = group(m);
		MinecraftServer server = p.level().getServer();
		if (g != null && server != null) {
			FactionsFeature.setProvince(server, ProvinceWorld.operationAgainst(FactionsFeature.province(server), day(p), g, type));
		}
	}

	/** The seal was broken on the way: whoever receives the letter will notice. */
	static void opened(ServerPlayer p, String missionId) {
		Mission m = active(p);
		if (m == null || !m.id().equals(missionId) || m.stage() != 0) {
			return;
		}
		MissionsFeature.update(p, m.at(1, m.targetX(), m.targetZ(), m.targetResident()));
		p.sendSystemMessage(Component.translatable("trapani_mafia.racket.letter.opened").withStyle(ChatFormatting.YELLOW));
	}

	/** The deadline passed (or the letter was lost): the boss is not pleased. */
	static void failed(ServerPlayer p, String missionId) {
		if (HANDLED.remove(missionId)) {
			return;
		}
		removeCar(missionId, 0);
		MissionsFeature.takeItem(p, MissionsFeature.PIZZINO, missionId);
		Faction f = FactionsFeature.profile(p).factionEnum();
		if (f != null) {
			FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(f.id(), -10));
			PhoneService.message(p, f.leader(), f.id(), "A littra unn'arrivò. Ccà i cosi si fannu ô so tempu.",
					"La lettera non è arrivata. Qui le cose si fanno a tempo debito.");
		}
	}

	/** Every other way the mission closes: forget its car and its mark. */
	static void closed(String missionId) {
		HANDLED.remove(missionId);
	}
}
