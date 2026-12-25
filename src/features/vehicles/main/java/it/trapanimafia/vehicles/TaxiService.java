package it.trapanimafia.vehicles;

import it.trapanimafia.TrapaniMafiaMod;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityEnums.Landmark;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.geo.TrapaniGrid;
import it.trapanimafia.world.route.RouteFinder;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

/**
 * Taxis called from the phone: a white city car with its driver comes along the streets to the player, waits,
 * takes them to the chosen destination on a real driving route (carriageways only, one-way streets respected) and
 * charges a metered fare. Routes are computed off the server thread; taxis are never saved.
 */
public final class TaxiService {
	/** € 4,00 when the meter starts, € 1,20 per kilometre. */
	public static final long BASE_CENTS = 400, PER_KM_CENTS = 120;
	/** Blocks per tick: about 65 km/h on long stretches, 43 km/h in the side streets. */
	private static final float CRUISE = 0.9f, STREET = 0.75f;
	private static final long WAIT_TICKS = 1200, COMING_TIMEOUT = 2400;

	/** A place a taxi can go: id, label (a translation key when it starts with "trapani_mafia."), block position. */
	public record Destination(String id, String label, int x, int z) {
	}

	public enum Phase {
		DISPATCH, COMING, WAITING, RIDING, LEAVING,
		/** Nobody is free: one waits one's turn. */
		CODA
	}

	static final class Ride {
		final UUID customer;
		final Destination destination;
		Phase phase = Phase.DISPATCH;
		VehicleEntity taxi;
		CompletableFuture<List<double[]>> approach;
		CompletableFuture<List<double[]>> trip;
		final PathDriver driver = new PathDriver();
		/** The map it drives on: the city's, or that about a town. */
		CityRepository.Loaded carta;
		long since;
		long fare;

		Ride(UUID customer, Destination destination) {
			this.customer = customer;
			this.destination = destination;
		}
	}

	private static final Map<UUID, Ride> RIDES = new HashMap<>();
	/** How many taxis there are, and who waits for one [NC2-20]; the others who take them. */
	private static final int TAXI = 3;
	private static final it.trapanimafia.core.Coda<UUID> CODA = new it.trapanimafia.core.Coda<>(TAXI);
	private static final Altri ALTRI = new Altri(TAXI, 1_100);
	private static final List<Function<ServerPlayer, List<Destination>>> PROVIDERS = new ArrayList<>();
	private static List<Destination> places;

	private TaxiService() {
	}

	/** Other features add destinations of their own (the player's home, the place of a mission...). */
	public static void addDestinations(Function<ServerPlayer, List<Destination>> provider) {
		PROVIDERS.add(provider);
	}

	public static Phase phase(UUID player) {
		Ride r = RIDES.get(player);
		return r == null ? null : r.phase;
	}

	/** How many go before a player who waits, 0 when they are the next one. */
	public static int inCoda(UUID player, long now) {
		return Math.max(0, CODA.davanti(player, now));
	}

	public static VehicleEntity taxiOf(UUID player) {
		Ride r = RIDES.get(player);
		return r == null ? null : r.taxi;
	}

	/** What a ride costs today against the other days, in percent: dearer while the buses are on strike. */
	private static int rate = 100;
	private static final int STRIKE_RATE = 150;

	/** Fare for a distance in blocks (1 block = 1 m). */
	public static long fare(double blocks) {
		return (BASE_CENTS + Math.round(blocks / 1000.0 * PER_KM_CENTS)) * rate / 100;
	}

	/** Estimated fare from a point: streets are about a third longer than the straight line. */
	public static long estimate(double fromX, double fromZ, Destination d) {
		return fare(Math.hypot(d.x() - fromX, d.z() - fromZ) * 1.35);
	}

	/** How the names of the places too far to be driven to in earnest begin: another town, or Trapani from a town (phase 20 [PV-10]). */
	public static final String LONTANO = "lontano/";
	/** Takes somebody to a town by a jump in time, as the coaches do: {player, comune, minutes, cents}. Set by the feature of the journeys, that comes later. */
	@FunctionalInterface
	public interface Viaggio {
		void parte(ServerPlayer p, String comune, int minutes, long cents);
	}

	public static volatile Viaggio viaggio;

	/** The map one is on: the city's, or that of the square of the province a town is in. */
	private static CityRepository.Loaded carta(ServerPlayer p) {
		CityRepository.Loaded city = CityRepository.get();
		return city != null && city.data().inRegion(p.getBlockX(), p.getBlockZ()) ? city : CityRepository.at(p.getBlockX(), p.getBlockZ());
	}

	private static final Map<String, List<Destination>> PAESI = new HashMap<>();

	/** What a taxi of a town knows: its station, its town hall, its hospital, its church, the sea; and the way to Trapani. */
	private static synchronized List<Destination> paese(ServerPlayer p) {
		it.trapanimafia.core.provincia.Comuni.Profilo town = it.trapanimafia.core.provincia.Comuni.at(p.getX(), p.getZ());
		CityRepository.Loaded data = carta(p);
		if (town == null || data == null) {
			return List.of();
		}
		return PAESI.computeIfAbsent(town.id(), id -> {
			it.trapanimafia.core.provincia.Fermate.Fermata stop = it.trapanimafia.core.provincia.Fermate.all().stream().filter(f -> f.comune().equals(id)).findFirst().orElse(null);
			int[] centre = stop == null ? new int[] {p.getBlockX(), p.getBlockZ()} : new int[] {stop.x(), stop.z()};
			List<Destination> list = new ArrayList<>();
			list.add(new Destination("fermata", "trapani_mafia.taxi.dest.fermata", centre[0], centre[1]));
			addPoi(list, data, centre, "stazione", "trapani_mafia.taxi.dest.stazione", PoiKind.TRAIN_STATION);
			addPoi(list, data, centre, "porto", "trapani_mafia.taxi.dest.porto", PoiKind.FERRY_TERMINAL);
			addPoi(list, data, centre, "municipio", "trapani_mafia.taxi.dest.municipio", PoiKind.TOWNHALL);
			addPoi(list, data, centre, "ospedale", "trapani_mafia.taxi.dest.ospedale", PoiKind.HOSPITAL);
			addPoi(list, data, centre, "chiesa", "trapani_mafia.taxi.dest.chiesa", PoiKind.PLACE_OF_WORSHIP);
			addPoi(list, data, centre, "mare", "trapani_mafia.taxi.dest.mare", PoiKind.BEACH_RESORT);
			if (!town.zona().equals("isole")) {
				list.add(new Destination(LONTANO + "trapani", "Trapani", -300, 300));
			}
			return List.copyOf(list);
		});
	}

	/** The other towns one can be taken to from the city: those one gets to by road. */
	private static List<Destination> paesi() {
		List<Destination> out = new ArrayList<>();
		for (it.trapanimafia.core.provincia.Fermate.Fermata f : it.trapanimafia.core.provincia.Fermate.all()) {
			it.trapanimafia.core.provincia.Comuni.Profilo c = it.trapanimafia.core.provincia.Comuni.of(f.comune());
			if (c != null && f.mezzo() == it.trapanimafia.core.provincia.Fermate.Mezzo.CORRIERA && !c.zona().equals("isole") && !c.id().equals("trapani") && out.stream().noneMatch(d -> d.label().equals(c.nome()))) {
				out.add(new Destination(LONTANO + c.id(), c.nome(), f.x(), f.z()));
			}
		}
		return out;
	}

	/** How long a taxi takes to somewhere far, in minutes: sixty kilometres an hour on roads a third longer than the crow's way. */
	static int minuti(double blocks) {
		return (int) Math.max(8, Math.round(blocks * 1.35 / 1000));
	}

	/** The places of the city a taxi knows, then the player's own; in a town those of the town. */
	public static List<Destination> destinations(ServerPlayer p) {
		List<Destination> out = new ArrayList<>();
		CityRepository.Loaded city = CityRepository.get();
		if (city != null && !city.data().inRegion(p.getBlockX(), p.getBlockZ())) {
			return paese(p);
		}
		for (Function<ServerPlayer, List<Destination>> f : PROVIDERS) {
			out.addAll(f.apply(p));
		}
		out.addAll(places());
		if (viaggio != null) {
			out.addAll(paesi());
		}
		return out;
	}

	private static synchronized List<Destination> places() {
		if (places != null) {
			return places;
		}
		CityRepository.Loaded city = CityRepository.get();
		if (city == null) {
			return List.of();
		}
		List<Destination> list = new ArrayList<>();
		int[] centre = CityLocator.landmarkArrival(city, Landmark.CATTEDRALE_SAN_LORENZO);
		if (centre == null) {
			return List.of();
		}
		// generic places are translation keys (shown in each player's language), proper names stay as they are
		addPoi(list, city, centre, "stazione", "trapani_mafia.taxi.dest.stazione", PoiKind.TRAIN_STATION);
		addPoi(list, city, centre, "porto", "trapani_mafia.taxi.dest.porto", PoiKind.FERRY_TERMINAL);
		list.add(new Destination("cattedrale", "Cattedrale di San Lorenzo", centre[0], centre[1]));
		addLandmark(list, city, "ligny", "Torre di Ligny", Landmark.TORRE_DI_LIGNY);
		addLandmark(list, city, "annunziata", "Santuario dell'Annunziata", Landmark.SANTUARIO_ANNUNZIATA);
		addLandmark(list, city, "mercato", "Mercato del Pesce", Landmark.MERCATO_PESCE);
		addPoi(list, city, centre, "tribunale", "Palazzo di Giustizia", PoiKind.COURTHOUSE);
		addPoi(list, city, centre, "ospedale", "trapani_mafia.taxi.dest.ospedale", PoiKind.HOSPITAL);
		addPoi(list, city, centre, "municipio", "trapani_mafia.taxi.dest.municipio", PoiKind.TOWNHALL);
		int[] fardella = city.streetMidpointNear("Via Giovanbattista Fardella", centre[0], centre[1], 3000);
		if (fardella != null) {
			list.add(new Destination("fardella", "Via Fardella", fardella[0], fardella[1]));
		}
		places = List.copyOf(list);
		return places;
	}

	private static void addLandmark(List<Destination> list, CityRepository.Loaded city, String id, String label, Landmark l) {
		int[] at = CityLocator.landmarkArrival(city, l);
		if (at != null) {
			list.add(new Destination(id, label, at[0], at[1]));
		}
	}

	private static void addPoi(List<Destination> list, CityRepository.Loaded city, int[] centre, String id, String label, PoiKind kind) {
		Poi best = null;
		double bestD = Double.MAX_VALUE;
		for (Poi p : city.data().pois()) {
			if (p.kind() == kind) {
				double d = Math.hypot(p.blockX() - centre[0], p.blockZ() - centre[1]);
				if (d < bestD) {
					bestD = d;
					best = p;
				}
			}
		}
		if (best != null && bestD < 6000) {
			list.add(new Destination(id, label, best.blockX(), best.blockZ()));
		}
	}

	// ------------------------------------------------------------------ calling

	/** Sends a taxi to the player. @return a message key explaining why not, or null when the taxi is on its way */
	public static String call(ServerPlayer p, String destinationId) {
		if (RIDES.containsKey(p.getUUID())) {
			return "trapani_mafia.taxi.busy";
		}
		Destination d = destinations(p).stream().filter(x -> x.id().equals(destinationId)).findFirst().orElse(null);
		CityRepository.Loaded city = carta(p);
		if (d == null || city == null || !(p.level() instanceof ServerLevel level) || level.dimension() != it.trapanimafia.world.TrapaniWorld.LEVEL) {
			return "trapani_mafia.taxi.none";
		}
		long estimate = estimate(p.getX(), p.getZ(), d);
		if (EconomyService.wallet(p).total() < estimate) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.taxi.money", Money.format(estimate)).withStyle(ChatFormatting.RED));
			return "trapani_mafia.taxi.money";
		}
		if (startPoints(city, level, p, 1).isEmpty()) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.taxi.none").withStyle(ChatFormatting.GRAY));
			return "trapani_mafia.taxi.none";
		}
		Ride ride = new Ride(p.getUUID(), d);
		ride.carta = city;
		long now = level.getGameTime(), clock = level.getOverworldClockTime();
		ride.since = now;
		ALTRI.vivono(CODA, now, it.trapanimafia.core.CityCalendar.day(clock), it.trapanimafia.core.CityCalendar.hour(clock), rate > 100);
		RIDES.put(p.getUUID(), ride);
		if (!CODA.chiama(p.getUUID(), 0, 600, now)) {
			ride.phase = Phase.CODA;
			p.sendSystemMessage(Component.translatable("trapani_mafia.taxi.coda", inCoda(p.getUUID(), now) + 1).withStyle(ChatFormatting.YELLOW));
			return null;
		}
		if (!parte(level, city, p, ride)) {
			RIDES.remove(p.getUUID());
			CODA.libera(p.getUUID());
			p.sendSystemMessage(Component.translatable("trapani_mafia.taxi.none").withStyle(ChatFormatting.GRAY));
			return "trapani_mafia.taxi.none";
		}
		return null;
	}

	/** A taxi is free: it sets off for where the customer is now. @return false where none can come from */
	private static boolean parte(ServerLevel level, CityRepository.Loaded city, ServerPlayer p, Ride ride) {
		Destination d = ride.destination;
		List<double[]> starts = startPoints(city, level, p, 4);
		if (starts.isEmpty()) {
			return false;
		}
		int px = p.getBlockX(), pz = p.getBlockZ();
		// the free taxi with the shortest drive (one-way streets can turn a short distance into a long tour)
		ride.approach = CompletableFuture.supplyAsync(() -> {
			List<double[]> best = List.of();
			double bestLength = Double.MAX_VALUE;
			for (double[] start : starts) {
				List<double[]> path = RouteFinder.drive(city.data(), city.index(), (int) start[0], (int) start[1], px, pz);
				double length = RouteFinder.length(path);
				if (path.size() >= 2 && length < bestLength) {
					bestLength = length;
					best = path;
				}
			}
			return best;
		}, Util.backgroundExecutor());
		ride.trip = d.id().startsWith(LONTANO) ? CompletableFuture.completedFuture(List.of()) : CompletableFuture.supplyAsync(() -> RouteFinder.drive(city.data(), city.index(), px, pz, d.x(), d.z()), Util.backgroundExecutor());
		ride.since = level.getGameTime();
		ride.phase = Phase.DISPATCH;
		p.sendSystemMessage(Component.translatable("trapani_mafia.taxi.coming", label(d)).withStyle(ChatFormatting.YELLOW));
		if (rate > 100) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.taxi.strike").withStyle(ChatFormatting.GRAY));
		}
		return true;
	}

	public static void cancel(ServerPlayer p) {
		CODA.libera(p.getUUID());
		Ride r = RIDES.remove(p.getUUID());
		if (r != null) {
			if (r.taxi != null) {
				r.taxi.ejectPassengers();
				r.taxi.discard();
			}
			p.sendSystemMessage(Component.translatable("trapani_mafia.taxi.cancelled").withStyle(ChatFormatting.GRAY));
		}
	}

	/** Road vertices 45–90 blocks from the player, in loaded chunks: the taxi comes from round the corner. */
	private static List<double[]> startPoints(CityRepository.Loaded city, ServerLevel level, ServerPlayer p, int count) {
		RandomSource rng = level.getRandom();
		int x = p.getBlockX(), z = p.getBlockZ();
		List<double[]> candidates = new ArrayList<>();
		for (int ri : city.index().roads(x - 90, z - 90, x + 90, z + 90)) {
			Road r = city.data().roads().get(ri);
			if (!RouteFinder.drivable(r)) {
				continue;
			}
			for (int v = 0; v < r.line().size(); v++) {
				double vx = r.line().x(v) / 10.0, vz = r.line().z(v) / 10.0;
				double d = Math.hypot(vx - p.getX(), vz - p.getZ());
				if (d >= 45 && d <= 90 && level.getChunkSource().getChunkNow(Mth.floor(vx) >> 4, Mth.floor(vz) >> 4) != null) {
					candidates.add(new double[]{vx, vz});
				}
			}
		}
		java.util.Collections.shuffle(candidates, new java.util.Random(rng.nextLong()));
		return List.copyOf(candidates.subList(0, Math.min(count, candidates.size())));
	}

	/** The customer gets in. @return true when the click was the customer's on their waiting taxi */
	static boolean board(VehicleEntity taxi, ServerPlayer p) {
		Ride r = RIDES.get(p.getUUID());
		if (r == null || r.taxi != taxi) {
			p.sendOverlayMessage(Component.translatable("trapani_mafia.taxi.not_yours"));
			return false;
		}
		if (r.phase != Phase.WAITING || p.isPassenger()) {
			return false;
		}
		p.startRiding(taxi);
		return true;
	}

	// ------------------------------------------------------------------ driving

	public static void tick(ServerLevel city) {
		if (city.getGameTime() % 20 == 7) {
			long clock = city.getOverworldClockTime();
			rate = LineBuses.onStrike(it.trapanimafia.core.CityCalendar.day(clock), it.trapanimafia.core.CityCalendar.hour(clock)) ? STRIKE_RATE : 100;
			if (!RIDES.isEmpty()) {
				ALTRI.vivono(CODA, city.getGameTime(), it.trapanimafia.core.CityCalendar.day(clock), it.trapanimafia.core.CityCalendar.hour(clock), rate > 100);
			}
			CODA.avanza(city.getGameTime());
		}
		Iterator<Map.Entry<UUID, Ride>> it = RIDES.entrySet().iterator();
		while (it.hasNext()) {
			Map.Entry<UUID, Ride> e = it.next();
			Ride r = e.getValue();
			ServerPlayer p = city.getServer().getPlayerList().getPlayer(e.getKey());
			if (!step(city, r, p)) {
				if (r.taxi != null) {
					r.taxi.ejectPassengers();
					r.taxi.discard();
				}
				CODA.libera(e.getKey());
				it.remove();
			}
		}
	}

	/** @return false when the ride is over */
	private static boolean step(ServerLevel city, Ride r, ServerPlayer p) {
		long now = city.getGameTime();
		if (p == null || p.level() != city) {
			return false;
		}
		switch (r.phase) {
			case CODA -> {
				if (CODA.servito(p.getUUID())) {
					CityRepository.Loaded data = r.carta;
					if (data == null || !parte(city, data, p, r)) {
						p.sendSystemMessage(Component.translatable("trapani_mafia.taxi.none").withStyle(ChatFormatting.GRAY));
						return false;
					}
				}
			}
			case DISPATCH -> {
				if (!r.approach.isDone()) {
					return now - r.since < 400;
				}
				List<double[]> path = r.approach.getNow(List.of());
				if (path.size() < 2 || !spawn(city, r, path)) {
					p.sendSystemMessage(Component.translatable("trapani_mafia.taxi.none").withStyle(ChatFormatting.GRAY));
					return false;
				}
				r.phase = Phase.COMING;
				r.since = now;
			}
			case COMING -> {
				if (r.taxi.isRemoved() || now - r.since > COMING_TIMEOUT) {
					p.sendSystemMessage(Component.translatable("trapani_mafia.taxi.none").withStyle(ChatFormatting.GRAY));
					return false;
				}
				// on its way to the customer and far out of sight: faster, and through streets not loaded yet
				if (r.driver.step(city, r.taxi, CRUISE, STREET, r.taxi.distanceToSqr(p) > 80 * 80, false)) {
					r.phase = Phase.WAITING;
					r.since = now;
					r.taxi.setGlowingTag(true);
					p.sendSystemMessage(Component.translatable("trapani_mafia.taxi.waiting", Math.round(r.taxi.distanceTo(p))).withStyle(ChatFormatting.YELLOW));
				}
			}
			case WAITING -> {
				if (r.taxi.isRemoved()) {
					return false;
				}
				if (r.taxi.hasPassenger(p) && r.destination.id().startsWith(LONTANO)) { // the rest of the way is told, not driven
					if (viaggio == null) {
						return false;
					}
					double far = Math.hypot(r.destination.x() - p.getX(), r.destination.z() - p.getZ());
					long cents = Math.min(fare(far * 1.35), EconomyService.wallet(p).total());
					EconomyService.pay(p, cents, "trapani_mafia.ledger.taxi", "Taxi");
					p.stopRiding();
					viaggio.parte(p, r.destination.id().substring(LONTANO.length()), minuti(far), cents);
					return false;
				}
				if (r.taxi.hasPassenger(p)) {
					List<double[]> trip = r.trip.isDone() ? r.trip.getNow(List.of()) : null;
					if (trip == null) {
						return true; // the driver is still checking the map
					}
					if (trip.size() < 2) {
						p.stopRiding();
						p.sendSystemMessage(Component.translatable("trapani_mafia.taxi.unknown_way").withStyle(ChatFormatting.GRAY));
						return false;
					}
					List<double[]> path = new ArrayList<>();
					path.add(new double[]{r.taxi.getX(), r.taxi.getZ()});
					path.addAll(trip);
					r.driver.follow(path);
					r.driver.driven = 0;
					r.phase = Phase.RIDING;
					r.since = now;
					r.taxi.setGlowingTag(false);
					say(p, "trapani_mafia.taxi.driver.where");
				} else if (now - r.since > WAIT_TICKS) {
					p.sendSystemMessage(Component.translatable("trapani_mafia.taxi.gone").withStyle(ChatFormatting.GRAY));
					return false;
				}
			}
			case RIDING -> {
				if (r.taxi.isRemoved()) {
					return false;
				}
				if (!r.taxi.hasPassenger(p)) {
					// got out before the end: the meter says how much
					charge(p, r, false);
					r.phase = Phase.LEAVING;
					r.since = now;
					return true;
				}
				if (r.driver.step(city, r.taxi, CRUISE, STREET, false, true)) {
					say(p, "trapani_mafia.taxi.driver.here");
					charge(p, r, true);
					p.stopRiding();
					r.phase = Phase.LEAVING;
					r.since = now;
				}
			}
			case LEAVING -> {
				return !r.taxi.isRemoved() && now - r.since < 200 && r.taxi.distanceToSqr(p) < 14 * 14;
			}
		}
		return true;
	}

	private static boolean spawn(ServerLevel city, Ride r, List<double[]> path) {
		VehicleEntity e = VehiclesFeature.type(VehicleType.UTILITARIA).create(city, EntitySpawnReason.EVENT);
		if (e == null) {
			return false;
		}
		e.setTaxi(true);
		e.setColor(1); // white, as the taxis of Trapani
		double[] a = path.get(0), b = path.get(1);
		float yaw = (float) Math.toDegrees(Math.atan2(-(b[0] - a[0]), b[1] - a[1]));
		e.snapTo(a[0], it.trapanimafia.world.CityTerrain.surfaceY(e.level(), a[0], a[1]), a[1], yaw, 0f);
		e.setYBodyRot(yaw);
		e.setYHeadRot(yaw);
		if (!city.addFreshEntity(e)) {
			return false;
		}
		r.taxi = e;
		r.driver.follow(path);
		return true;
	}

	private static void charge(ServerPlayer p, Ride r, boolean arrived) {
		long fare = fare(r.driver.driven);
		long paid = Math.min(fare, EconomyService.wallet(p).total());
		EconomyService.pay(p, paid, "trapani_mafia.ledger.taxi", "Taxi");
		r.fare = paid;
		p.sendSystemMessage(Component.translatable(arrived ? "trapani_mafia.taxi.arrived" : "trapani_mafia.taxi.left_early",
				label(r.destination), Money.format(paid)).withStyle(ChatFormatting.GREEN));
		TrapaniMafiaMod.LOGGER.debug("Taxi: {} blocchi, {} centesimi", Math.round(r.driver.driven), paid);
	}

	/** The driver's words, in Sicilian with the Italian subtitle, as the residents speak. */
	private static void say(ServerPlayer p, String key) {
		p.sendSystemMessage(Component.translatable("trapani_mafia.taxi.driver").withStyle(ChatFormatting.GOLD)
				.append(Component.literal(": ").withStyle(ChatFormatting.GOLD))
				.append(Component.translatable(key + ".scn").withStyle(ChatFormatting.WHITE))
				.append(Component.literal(" (").withStyle(ChatFormatting.GRAY))
				.append(Component.translatable(key).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC))
				.append(Component.literal(")").withStyle(ChatFormatting.GRAY)));
	}

	public static Component label(Destination d) {
		return d.label().startsWith("trapani_mafia.") ? Component.translatable(d.label()) : Component.literal(d.label());
	}

	/** Meter of the ride under way, in cents (0 when not riding). */
	public static long meter(UUID player) {
		Ride r = RIDES.get(player);
		return r == null || r.phase != Phase.RIDING ? 0 : fare(r.driver.driven);
	}

	/** State of a ride for logs and the autotest. */
	public static String describe(UUID player) {
		Ride r = RIDES.get(player);
		if (r == null) {
			return "no ride";
		}
		PathDriver d = r.driver;
		return String.format(java.util.Locale.ROOT, "%s, point %d/%d, speed %.2f, driven %.0f, left %.0f blocks, red-light ticks %d, blocked ticks %d %s, overtakes %s",
				r.phase, d.next, d.path.size(), d.speed, d.driven, d.remaining(r.taxi), d.redTicks, d.blockedTicks, d.blockers, d.overtakes + (d.refused.isEmpty() ? "" : " (not overtaking: " + d.refused + ")"));
	}


	/** Where the ride goes, or null. */
	public static Destination destinationOf(UUID player) {
		Ride r = RIDES.get(player);
		return r == null ? null : r.destination;
	}

	public static void forget(UUID player) {
		CODA.libera(player);
		Ride r = RIDES.remove(player);
		if (r != null && r.taxi != null) {
			r.taxi.ejectPassengers();
			r.taxi.discard();
		}
	}

	public static void clear() {
		for (Ride r : RIDES.values()) {
			if (r.taxi != null) {
				r.taxi.ejectPassengers();
				r.taxi.discard();
			}
		}
		RIDES.clear();
		CODA.svuota();
		ALTRI.dimentica();
		places = null;
	}
}
