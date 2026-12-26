package it.trapanimafia.vehicles;


import it.trapanimafia.world.gen.Abitato;
import it.trapanimafia.core.provincia.Mappa;
import it.trapanimafia.core.DailyEvents;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.residents.gen.Quartiere;
import it.trapanimafia.residents.sim.PlaceBook;
import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityEnums.RoadKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.city.Polyline2;
import it.trapanimafia.world.geo.TrapaniGrid;
import it.trapanimafia.world.live.SensiAlternati;
import it.trapanimafia.world.route.Closures;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The traffic: cars, scooters, three-wheelers and buses driven along the real road network, on the right-hand
 * lane, respecting one-way streets, stopping for whatever is in front of them and, for buses, at the real bus
 * stops. Vehicles appear out of sight near players and disappear far from them; they are never saved.
 * <p>
 * All over the province (phase 20 [PV-38]): each vehicle goes along the streets of the dataset it is in, and passes from one to the next. Out of the towns one goes faster,
 * the more the bigger the road, and slows down for the bends; by day there are tractors, and the cars that pass them when the road is clear.
 */
public final class TrafficDirector {
	private static final TrafficDirector INSTANCE = new TrafficDirector();
	private static final int MAX_PER_PLAYER = 8;
	private static final int MAX_TOTAL = 40;
	private static final int MAX_BUSES_PER_PLAYER = 1;
	private static final double SPAWN_MIN = 40, SPAWN_MAX = 96, DESPAWN = 128;
	/** In the country one sees farther, and the cars come faster. */
	private static final double COUNTRY_MIN = 72, COUNTRY_MAX = 150, COUNTRY_DESPAWN = 190;

	/** One vehicle on its way: the road it follows, the next vertex, the direction along the polyline. */
	static final class Car {
		final VehicleEntity entity;
		/** Whether it has already stopped "for two minutes" by a shop, in the second row (phase 19 [UL-17]). */
		boolean errand;
		int road;
		int next;
		int dir;
		float speed;
		/** How fast it goes there, of what it would, and when it looks again. */
		float slow = 1;
		long lookAt;
		int stopTicks;
		int stalled;
		/** The same, but only behind what will not move by itself: not in a queue, not behind who waits at a light. */
		int impuntata;
		/** 1 on its own half of the street, -1 on the other where the road works take its own (phase 19 [UL-19]), and between while it goes over. */
		double side = 1;
		/** How much farther to the right it still goes to let a siren pass, in blocks; whether it has already drawn aside for this one. */
		double accosto;
		boolean accostata;
		/** How long it has been giving way at a crossing (see {@link PathDriver#yields}). */
		int yielding;
		/** The streets it goes along: the city, or a square of the province. */
		CityRepository.Loaded at;
		/** How long it has been behind somebody slow on a country road; how many ticks more it stays on the other lane to pass them. */
		int behind, passing;
		/** Whether it came from far, on a country road: it goes away farther too. */
		boolean country;
		/** What it does before a road that is closed, or behind what does not move. */
		final Manovra manovra = new Manovra();
		double lastStopX = Double.NaN, lastStopZ = Double.NaN;

		Car(VehicleEntity entity, CityRepository.Loaded at, int road, int next, int dir) {
			this.entity = entity;
			this.at = at;
			this.road = road;
			this.next = next;
			this.dir = dir;
		}
	}

	private final Map<UUID, Car> cars = new HashMap<>();
	/** The streets somebody has just found closed, by their square and their number, and until when nobody turns into them. */
	private final Map<Long, Long> closed = new HashMap<>();
	private static final int MEMORIA = 6_000;

	private static long strada(CityRepository.Loaded at, int road) {
		return (long) System.identityHashCode(at.data()) << 32 | road;
	}

	/** Cars held where they are until a tick of the game: after a minor crash (phase 19 [UL-24]) they stand, then go on their way. */
	private final Map<UUID, Long> held = new HashMap<>();
	private List<Poi> busStops;
	private long ticks;
	public long spawned, removed;

	private TrafficDirector() {
	}

	public static TrafficDirector get() {
		return INSTANCE;
	}

	public int count() {
		return cars.size();
	}

	/** How fast one goes in the narrow streets against the others: three quarters, less with the thirty an hour of the traffic plan (phase 19 [UL-46]). */
	public static volatile float streets = 0.75f;

	/** A street that gets more of the traffic while somebody works on it as a flagman (phase 19 [UL-19]); -1 for none. */
	public static volatile int favoured = -1;

	/** What is ahead on a road of the province (phase 20 [PV-7]): nothing; a red light; half of the road taken, so one goes over to the other half; the road closed, so one turns back. */
	public static final int LIBERO = 0, ROSSO = 1, ALTRA_META = 2, CHIUSO = 3;

	/** Who knows what is ahead of a car at a place going a way, at a second of the game. */
	@FunctionalInterface
	public interface Ostacolo {
		int at(double x, double z, double fx, double fz, long second);
	}

	public static volatile Ostacolo ostacoli = (x, z, fx, fz, second) -> LIBERO;

	/** How fast one goes at a place, of what one would: slower on a road full of holes or under water (phase 20 [PV-5]). Asked for now and then, not at every step. */
	@FunctionalInterface
	public interface Passo {
		float at(double x, double z, long day, double hour);
	}

	public static volatile Passo passo = (x, z, day, hour) -> 1;

	/** Holds a car of the traffic where it is until a tick of the game; false when it is not one of the traffic. */
	public boolean hold(VehicleEntity e, long until) {
		if (!cars.containsKey(e.getUUID())) {
			return false;
		}
		held.put(e.getUUID(), until);
		return true;
	}

	/** A siren comes from behind (phase 26 [VF-4, NC2-17]): a car of the traffic slows down, draws to the side as far as the street allows, and stands until a tick of the game. */
	void fallaPassare(VehicleEntity e, long until) {
		Car c = cars.get(e.getUUID());
		if (c == null) {
			return;
		}
		held.put(e.getUUID(), until);
		if (!c.accostata) {
			c.accostata = true;
			c.accosto = spazio(c.at.data().roads().get(c.road).widthDm() / 20.0, it.trapanimafia.world.signals.Righe.lane(c.at.data(), c.road), e.kind().width());
		}
	}

	/** How far a vehicle that wide can draw to the right of its lane, before the kerb: at most a block. Pure. */
	static double spazio(double half, double lane, double wide) {
		return Math.clamp(half - lane - wide / 2 - 0.15, 0, 1);
	}

	/** A step aside, still rolling: seven parts forward, three to the right. */
	private static void accosta(Car c) {
		VehicleEntity e = c.entity;
		double step = Math.min(0.05, c.accosto), yaw = Math.toRadians(e.getYRot()), fx = -Math.sin(yaw), fz = Math.cos(yaw);
		c.accosto = c.accosto - step < 1e-3 ? 0 : c.accosto - step;
		c.speed = 0;
		double x = e.getX() - fz * step + fx * step * 2.4, z = e.getZ() + fx * step + fz * step * 2.4;
		if (it.trapanimafia.world.CityTerrain.built(c.at.data(), c.at.index(), (int) Math.floor(x - fz), (int) Math.floor(z + fx))) {
			c.accosto = 0;
			return;
		}
		e.setPos(x, it.trapanimafia.world.CityTerrain.surfaceY(e.level(), x, z), z);
	}

	/** Lets a held car go on its way. */
	public void release(VehicleEntity e) {
		held.remove(e.getUUID());
	}

	public void clear() {
		for (Car c : cars.values()) {
			c.entity.ejectPassengers();
			c.entity.discard();
		}
		cars.clear();
		closed.clear();
	}

	public void tick(ServerLevel city) {
		if (CityRepository.get() == null) {
			return;
		}
		ticks++;
		Iterator<Car> it = cars.values().iterator();
		while (it.hasNext()) {
			Car c = it.next();
			Long until = held.get(c.entity.getUUID());
			if (until != null && !c.entity.isRemoved()) {
				if (city.getGameTime() < until) {
					if (c.accosto > 0) {
						accosta(c);
					}
					continue;
				}
				held.remove(c.entity.getUUID());
				c.accosto = 0;
				c.accostata = false;
			}
			if (c.entity.isRemoved() || !drive(city, c.at, c)) {
				c.entity.ejectPassengers();
				c.entity.discard();
				it.remove();
				removed++;
			}
		}
		if (ticks % 1_200 == 7) {
			closed.values().removeIf(until -> until < city.getGameTime());
		}
		if (ticks % 20 == 3) {
			manage(city);
		}
		if (ticks % 20 == 11) {
			greet(city);
		}
	}

	/** The cars that greet: a car going slowly past a bar with friends sitting outside gives two taps of the horn, and one of them raises a hand (phase 11 [10]). */
	private final Map<UUID, Long> tooted = new HashMap<>();

	private void greet(ServerLevel city) {
		for (Car c : cars.values()) {
			if (c.entity.kind().bus() || c.speed > 0.32f || ticks - tooted.getOrDefault(c.entity.getUUID(), Long.MIN_VALUE / 2) < 20 * 90) {
				continue;
			}
			for (it.trapanimafia.residents.entity.CittadinoEntity e : city.getEntitiesOfClass(it.trapanimafia.residents.entity.CittadinoEntity.class, c.entity.getBoundingBox().inflate(7))) {
				if (e.activity() == it.trapanimafia.residents.model.Activity.BAR && e.seated() && city.getRandom().nextInt(4) == 0) {
					tooted.put(c.entity.getUUID(), ticks);
					city.playSound(null, c.entity.getX(), c.entity.getY() + 1, c.entity.getZ(), VehiclesFeature.CLACSON, net.minecraft.sounds.SoundSource.NEUTRAL, 0.9f, 0.96f + city.getRandom().nextFloat() * 0.08f);
					e.gesture(it.trapanimafia.residents.model.Gesto.SALUTA);
					break;
				}
			}
		}
		if (tooted.size() > 200) {
			tooted.clear();
		}
	}

	// ------------------------------------------------------------------ spawning and despawning

	/** How much there is around a player in the province against the city: in a town, along the houses of a contrada, on the roads of the country. */
	private static double share(CityRepository.Loaded loaded, double x, double z) {
		Abitato lived = Abitato.of(loaded.data());
		return lived.town((int) x, (int) z) ? 0.85 : lived.hamlet((int) x, (int) z) ? 0.6 : 0.55;
	}

	private void manage(ServerLevel city) {
		List<ServerPlayer> players = city.players();
		Iterator<Car> it = cars.values().iterator();
		while (it.hasNext()) {
			Car c = it.next();
			double nearest = Double.MAX_VALUE;
			for (ServerPlayer p : players) {
				nearest = Math.min(nearest, p.distanceToSqr(c.entity));
			}
			double gone = c.country ? COUNTRY_DESPAWN : DESPAWN;
			if ((nearest > gone * gone && c.entity.getPassengers().isEmpty()) || c.stalled > 600) {
				c.entity.ejectPassengers();
				c.entity.discard();
				it.remove();
				removed++;
			}
		}
		RandomSource rng = city.getRandom();
		for (ServerPlayer p : players) {
			if (cars.size() >= MAX_TOTAL) {
				return;
			}
			CityRepository.Loaded loaded = CityRepository.at(p.getBlockX(), p.getBlockZ());
			if (loaded == null) {
				continue; // at sea
			}
			CityData data = loaded.data();
			boolean country = !Abitato.of(data).hamlet(p.getBlockX(), p.getBlockZ());
			double about = country ? COUNTRY_MAX : SPAWN_MAX;
			int near = 0, buses = 0;
			for (Car c : cars.values()) {
				if (c.entity.distanceToSqr(p) < about * about) {
					near++;
					if (c.entity.kind().bus()) {
						buses++;
					}
				}
			}
			// the hour, the quarter and the schools say how much traffic there is around the player, never more than the cap (phase 19 [UL-16])
			long clock = city.getOverworldClockTime(), today = CityCalendar.day(clock);
			String quarter = Quartiere.at(p.getX(), p.getZ()).name();
			boolean school = false;
			boolean comune = "081021".equals(Mappa.get().comuneAt(p.getX(), p.getZ()));
			for (PlaceBook.Place s : comune ? PlaceBook.get().schools : List.<PlaceBook.Place>of()) {
				school |= Math.hypot(s.x() - p.getX(), s.z() - p.getZ()) < ProfiloTraffico.NEAR_SCHOOL;
			}
			double much = ProfiloTraffico.factor(today, CityCalendar.hour(clock), comune ? quarter : "", school) * (comune && !country ? 1 : share(loaded, p.getX(), p.getZ()));
			if (near >= ProfiloTraffico.limit(MAX_PER_PLAYER, much)) {
				continue;
			}
			// with real bus lines in the data, the buses are those of the lines (LineBuses)
			boolean bus = comune && buses < MAX_BUSES_PER_PLAYER && rng.nextInt(6) == 0 && !LineBuses.get().hasLines();
			trySpawn(city, loaded, data, p, rng, bus, country);
		}
	}

	private void trySpawn(ServerLevel city, CityRepository.Loaded loaded, CityData data, ServerPlayer p, RandomSource rng, boolean bus, boolean country) {
		int px = p.getBlockX(), pz = p.getBlockZ();
		double from = country ? COUNTRY_MIN : SPAWN_MIN, to = country ? COUNTRY_MAX : SPAWN_MAX, hour = CityCalendar.hour(city.getOverworldClockTime());
		int[] roads = loaded.index().roads(px - (int) to, pz - (int) to, px + (int) to, pz + (int) to);
		if (roads.length == 0) {
			return;
		}
		Vec3 look = p.getLookAngle();
		// a tractor now and then, in the country, by day, not in the heat of the summer afternoon
		boolean tractor = country && !bus && hour >= 6.5 && hour < 18.5 && !(DailyEvents.summer(CityCalendar.day(city.getOverworldClockTime())) && hour >= 13 && hour < 16.5) && rng.nextInt(7) == 0;
		for (int attempt = 0; attempt < (country ? 14 : 8); attempt++) {
			int ri = data.city() && favoured >= 0 && favoured < data.roads().size() && attempt % 2 == 0 ? favoured : roads[rng.nextInt(roads.length)];
			Road r = data.roads().get(ri);
			if (!(tractor ? r.kind() == RoadKind.SECONDARY || r.kind() == RoadKind.TERTIARY || r.kind() == RoadKind.UNCLASSIFIED || r.kind() == RoadKind.TRACK : drivable(r, bus)) || r.line().size() < 2) {
				continue;
			}
			// most of the cars of the country are on the bigger roads
			if (country && !tractor && attempt < 9 && r.kind() != RoadKind.MOTORWAY && r.kind() != RoadKind.TRUNK && r.kind() != RoadKind.PRIMARY && r.kind() != RoadKind.SECONDARY && rng.nextInt(3) > 0) {
				continue;
			}
			Polyline2 l = r.line();
			int v = rng.nextInt(l.size());
			double x = l.x(v) / 10.0, z = l.z(v) / 10.0;
			double dx = x - p.getX(), dz = z - p.getZ();
			double d = Math.sqrt(dx * dx + dz * dz);
			if (d < from || d > to || (d < (country ? 118 : 70) && (dx * look.x + dz * look.z) / d > 0.2)) {
				continue;
			}
			if (city.getChunkSource().getChunkNow((int) Math.floor(x) >> 4, (int) Math.floor(z) >> 4) == null || crowded(x, z)) {
				continue;
			}
			int only = it.trapanimafia.world.signals.Sensi.di(data, r);
			boolean oneway = only != 0;
			int dir = oneway ? only : rng.nextBoolean() ? 1 : -1;
			if (v + dir < 0 || v + dir >= l.size()) {
				if (oneway) {
					continue;
				}
				dir = -dir;
			}
			if (data.city() && Closures.leg(ri, v, v + dir) || SensiAlternati.inside(CityCalendar.day(city.getOverworldClockTime()), x, z) != null) {
				continue; // the road works
			}
			VehicleType kind = bus ? VehicleType.AUTOBUS : tractor ? VehicleType.TRATTORE : pickKind(rng, r.kind(), country, !data.city());
			if (!bus && !tractor && country && Marmisti.passa(rng, kind, x, z, city.getOverworldClockTime())) {
				kind = VehicleType.PIANALE;
			}
			VehicleEntity e = VehiclesFeature.type(kind).create(city, EntitySpawnReason.EVENT);
			if (e == null) {
				return;
			}
			e.setTraffic(true);
			// of the pick-ups most are of the farmers, one in ten of the foresters; that of the fires goes only where there is one
			e.setColor(kind != VehicleType.FUORISTRADA ? rng.nextInt(VehicleType.COLORS) : rng.nextInt(10) == 0 ? 1 : 2 + rng.nextInt(2));
			// now and then a lesson of the driving school in the traffic, in its opening hours (phase 19 [UL-22])
			long today = it.trapanimafia.core.CityCalendar.day(city.getOverworldClockTime());
			if (kind == VehicleType.UTILITARIA && rng.nextInt(18) == 0 && Autoscuola.open(today, it.trapanimafia.core.CityCalendar.hour(city.getOverworldClockTime()))) {
				e.setSchool(true);
				e.setColor(1);
			}
			double nx = l.x(v + dir) / 10.0, nz = l.z(v + dir) / 10.0;
			float yaw = yaw(nx - x, nz - z);
			if (kind == VehicleType.PIANALE) {
				e.setColor(Marmisti.livrea(rng, x, z, nx - x, nz - z));
			}
			Vec3 lane = lane(loaded.data(), ri, nx - x, nz - z);
			e.snapTo(x + lane.x, it.trapanimafia.world.CityTerrain.surfaceY(e.level(), x + lane.x, z + lane.z), z + lane.z, yaw, 0f);
			e.setYBodyRot(yaw);
			e.setYHeadRot(yaw);
			if (city.addFreshEntity(e)) {
				Car car = new Car(e, loaded, ri, v + dir, dir);
				car.country = country;
				cars.put(e.getUUID(), car);
				spawned++;
			}
			return;
		}
	}

	private static VehicleType pickKind(RandomSource rng, RoadKind road, boolean country, boolean province) {
		int roll = rng.nextInt(100);
		if (road == RoadKind.MOTORWAY || road == RoadKind.TRUNK) {
			return roll < 84 ? VehicleType.UTILITARIA : VehicleType.CAMION;
		}
		if (country) {
			return roll < 70 ? VehicleType.UTILITARIA : roll < 78 ? VehicleType.CAMION : roll < 82 ? VehicleType.MOTORINO : roll < 91 ? VehicleType.FUORISTRADA : VehicleType.MOTOCARRO;
		}
		if (province) { // in the towns the three-wheeler is still a way of life
			return roll < 64 ? VehicleType.UTILITARIA : roll < 78 ? VehicleType.MOTORINO : VehicleType.MOTOCARRO;
		}
		return roll < 62 ? VehicleType.UTILITARIA : roll < 86 ? VehicleType.MOTORINO : VehicleType.MOTOCARRO;
	}

	private static boolean drivable(Road r, boolean bus) {
		RoadKind k = r.kind();
		if (!k.carriesCars() || k == RoadKind.TRACK || k == RoadKind.SERVICE) {
			return false;
		}
		return !bus || k == RoadKind.PRIMARY || k == RoadKind.SECONDARY || k == RoadKind.TERTIARY || k == RoadKind.TRUNK;
	}

	private boolean crowded(double x, double z) {
		for (Car c : cars.values()) {
			if (c.entity.distanceToSqr(x, c.entity.getY(), z) < 14 * 14) {
				return true;
			}
		}
		return false;
	}

	// ------------------------------------------------------------------ driving

	/** One tick of driving. @return false when the vehicle should be removed */
	private boolean drive(ServerLevel city, CityRepository.Loaded loaded, Car c) {
		VehicleEntity e = c.entity;
		if (ticks % 10 == Math.floorMod(e.getId(), 10)) {
			// out of a square of the province, or of the city: along the same street, by the data of the other side
			CityRepository.Loaded here = CityRepository.at(e.getBlockX(), e.getBlockZ());
			if (here != null && here.data() != loaded.data() && adopt(c, here)) {
				loaded = here;
			}
		}
		CityData data = loaded.data();
		Road r = data.roads().get(c.road);
		Polyline2 l = r.line();
		boolean end = c.next < 0 || c.next >= l.size();
		if (end || data.city() && Closures.leg(c.road, c.next - c.dir, c.next) && reached(c, l)) {
			if (!junction(loaded, c, end ? c.dir > 0 ? l.size() - 1 : 0 : c.next - c.dir)) {
				return false;
			}
			r = data.roads().get(c.road);
			l = r.line();
		}
		if (city.getChunkSource().getChunkNow(e.getBlockX() >> 4, e.getBlockZ() >> 4) == null) {
			return false;
		}
		int prev = Math.clamp(c.next - c.dir, 0, l.size() - 1);
		double sx = l.x(prev) / 10.0, sz = l.z(prev) / 10.0;
		double tx = l.x(c.next) / 10.0, tz = l.z(c.next) / 10.0;
		Vec3 lane = lane(data, c.road, tx - sx, tz - sz);
		// where the road works take half of the street one goes over to the other half, and back after them (phase 19 [UL-19])
		double leg = Math.hypot(tx - sx, tz - sz);
		boolean steering = false;
		int ahead = leg > 1e-6 ? ostacoli.at(e.getX(), e.getZ(), (tx - sx) / leg, (tz - sz) / leg, city.getGameTime() / 20) : LIBERO;
		if (ahead == CHIUSO || c.impuntata >= Manovra.PAZIENZA || c.manovra.inCorso()) {
			boolean oneway = it.trapanimafia.world.signals.Sensi.di(data, r) != 0;
			double yaw = Math.toRadians(e.getYRot()), fx = -Math.sin(yaw), fz = Math.cos(yaw);
			boolean clear = ahead(city, e, -fx, -fz, 1, 0) > 0;
			switch (c.manovra.passo(ahead == CHIUSO, c.impuntata, clear, !oneway && free(city, e, fx, fz, lane))) {
				case FERMO -> {
					c.speed = Math.max(0, c.speed - 0.06f);
					c.stalled = c.impuntata = 0;
					return true;
				}
				case INDIETRO -> {
					c.speed = 0;
					c.stalled = c.impuntata = 0;
					double bx = e.getX() - fx * 0.09, bz = e.getZ() - fz * 0.09;
					if (!it.trapanimafia.world.CityTerrain.built(data, loaded.index(), (int) Math.floor(bx - fx * 2.4), (int) Math.floor(bz - fz * 2.4))) {
						e.setPos(bx, it.trapanimafia.world.CityTerrain.surfaceY(e.level(), bx, bz), bz);
					}
					return true;
				}
				case GIRA -> {
					closed.put(strada(loaded, c.road), city.getGameTime() + MEMORIA);
					if (oneway) {
						return false;
					}
					// back where it came from
					c.dir = -c.dir;
					c.next = Math.clamp(c.next + c.dir, 0, l.size() - 1);
					c.speed = 0.1f;
					c.stalled = c.impuntata = 0;
					return true;
				}
				case SCAVALCA -> c.passing = 95;
				default -> {
				}
			}
		} else {
			c.manovra.passo(false, c.impuntata, true, false);
		}
		if (leg > 1e-6) {
			double ux = (tx - sx) / leg, uz = (tz - sz) / leg, along = (e.getX() - sx) * ux + (e.getZ() - sz) * uz + 6;
			boolean over = c.passing > 0 || ahead == ALTRA_META || SensiAlternati.aside(CityCalendar.day(city.getOverworldClockTime()), e.getX(), e.getZ(), ux, uz);
			c.side = over ? Math.max(-1, c.side - 0.07) : Math.min(1, c.side + 0.07);
			c.passing = Math.max(0, c.passing - 1);
			if (c.side < 1 && along < leg) {
				steering = true;
				tx = sx + ux * along;
				tz = sz + uz * along;
			}
		}
		tx += lane.x * c.side;
		tz += lane.z * c.side;
		double dx = tx - e.getX(), dz = tz - e.getZ();
		double dist = Math.sqrt(dx * dx + dz * dz);

		VehicleType kind = e.kind();
		float cruise = switch (kind) {
			case UTILITARIA -> 0.36f;
			case MOTORINO -> 0.32f;
			case MOTOCARRO -> 0.24f;
			case AUTOBUS, MINIBUS, CORRIERA, AUTOEMOTECA -> 0.26f;
			case CAMION, CISTERNA, PIANALE, AUTOPOMPA, AUTOSCALA, AUTOBOTTEPOMPA, AUTOGRU, CARRO_SOCCORSO, MEZZO_AEROPORTUALE, CAMION_TELONATO, BLINDATO, CINGOLATO -> 0.24f;
			case BICI, MONOPATTINO -> 0.2f;
			case TRATTORE -> 0.19f;
			case FUORISTRADA, FUORISTRADA_VVF, FURGONE_VVF, AMBULANZA, AUTOMEDICA, FUORISTRADA_TELONATO -> 0.34f;
		};
		boolean open = !Abitato.of(data).hamlet(e.getBlockX(), e.getBlockZ());
		if (open && kind != VehicleType.TRATTORE && !kind.pedals()) {
			// out of the houses one goes as the road allows, and no engine goes faster than it can
			float road = switch (r.kind()) {
				case MOTORWAY -> 1.05f;
				case TRUNK -> 0.85f;
				case PRIMARY -> 0.64f;
				case SECONDARY -> 0.58f;
				case TERTIARY -> 0.5f;
				default -> 0.36f;
			};
			cruise = Math.max(cruise, Math.min(road, kind == VehicleType.UTILITARIA ? 1.05f : kind == VehicleType.CAMION || kind == VehicleType.CISTERNA || kind == VehicleType.PIANALE ? 0.72f : kind == VehicleType.MOTORINO ? 0.44f : 0.32f));
		}
		if (!open && (r.kind() == RoadKind.RESIDENTIAL || r.kind() == RoadKind.LIVING_STREET || r.kind() == RoadKind.UNCLASSIFIED)) {
			cruise *= streets;
		}
		if (ticks >= c.lookAt) {
			c.lookAt = ticks + 20;
			c.slow = passo.at(e.getX(), e.getZ(), CityCalendar.day(city.getOverworldClockTime()), CityCalendar.hour(city.getOverworldClockTime()));
		}
		cruise *= c.slow;
		float desired = cruise;
		// the bends of the country roads: the sharper, the slower, from as far as it takes to slow down
		if (cruise > 0.4f && !steering) {
			desired = Math.min(desired, bend(r, c, dist));
		} else if (cruise > 0.4f) {
			desired = Math.min(desired, bend(r, c, leg - ((e.getX() - sx) * (l.x(c.next) / 10.0 - sx) + (e.getZ() - sz) * (l.z(c.next) / 10.0 - sz)) / Math.max(1e-6, leg)));
		}
		// one driver in eight stops "for two minutes" by a shop, in the second row, once; who is behind waits (phase 19 [UL-17])
		if (data.city() && !c.errand && !kind.bus() && ticks % 40 == Math.floorMod(e.getId(), 40) && Math.floorMod(e.getId() * 2654435761L, 8L) == 0) {
			double now = CityCalendar.hour(city.getOverworldClockTime());
			if (now >= 8 && now < 20) {
				for (PlaceBook.Place s : PlaceBook.get().shops) {
					if (Math.abs(s.x() - e.getX()) < 6 && Math.abs(s.z() - e.getZ()) < 6) {
						c.errand = true;
						c.stopTicks = 400;
						break;
					}
				}
			}
		}
		if (c.stopTicks > 0) {
			c.stopTicks--;
			desired = 0;
		} else if (kind.bus() && atNewBusStop(c, e)) {
			c.stopTicks = 100;
			desired = 0;
		}
		// red or amber light just ahead on this street: wait at the line (not counted as stalled)
		if (ahead == ROSSO || desired > 0 && dist > 1e-6 && TrafficLights.mustStop(city, e.getX(), e.getZ(), dx / dist, dz / dist)) {
			desired = 0;
		}
		// at a roundabout who goes round goes first, and who is about to enter waits (phase 19 [UL-15]); elsewhere who comes from the right goes first; the
		// horn after a while, then the lower number goes
		boolean round = Rotatorie.ring(data, c.road);
		if (desired > 0 && dist > 1e-6 && !round && Rotatorie.mustYield(city, e, dx / dist, dz / dist)) {
			desired = 0;
			c.yielding = 0;
		} else if (desired > 0 && dist > 1e-6 && !round && PathDriver.yields(city, e, dx / dist, dz / dist, c.yielding)) {
			desired = 0;
			if (++c.yielding == PathDriver.HORN) {
				city.playSound(null, e.blockPosition(), VehiclesFeature.CLACSON, net.minecraft.sounds.SoundSource.NEUTRAL, 0.8f, 1.0f + (e.getId() % 5) * 0.03f);
			}
		} else {
			c.yielding = 0;
		}
		double clear = desired > 0 ? ahead(city, e, dx, dz, dist, c.speed) : 0;
		if (desired > 0 && clear <= 0) {
			desired = 0;
			c.stalled++;
			c.impuntata = coda(e, blocker) ? 0 : c.impuntata + 1;
		} else if (desired > 0) {
			c.stalled = c.impuntata = 0;
			if (clear < Double.MAX_VALUE) { // there is somebody farther on: as fast as one can still stop
				desired = (float) Math.min(desired, Math.max(slowest, Math.sqrt(0.1 * clear)));
			}
		}
		// stuck behind a tractor on an open road: past it, when nobody comes
		if (open && slowest > 0 && slowest < cruise * 0.7 && c.passing == 0 && kind != VehicleType.TRATTORE && !kind.pedals()) {
			if (++c.behind > 50 && r.widthDm() >= 50 && l.size() > 1 && dist > 34 && free(city, e, dx / dist, dz / dist, lane)) {
				c.passing = 95;
				c.behind = 0;
			}
		} else {
			c.behind = Math.max(0, c.behind - 1);
		}
		c.speed = desired > c.speed ? Math.min(desired, c.speed + 0.02f) : Math.max(desired, c.speed - 0.06f);
		if (dist < Math.max(0.7, c.speed) && !steering) {
			c.next += c.dir;
			if (c.speed < 0.45f || c.next < 0 || c.next >= l.size()) {
				return true;
			}
		}
		double step = Math.min(dist, c.speed);
		double nx = e.getX() + dx / dist * step, nz = e.getZ() + dz / dist * step;
		float target = yaw(dx, dz);
		float current = e.getYRot();
		float yaw = current + net.minecraft.util.Mth.wrapDegrees(target - current) * 0.35f;
		e.setPos(nx, it.trapanimafia.world.CityTerrain.surfaceY(e.level(), nx, nz), nz);
		e.setYRot(yaw);
		e.setYBodyRot(yaw);
		e.setYHeadRot(yaw);
		return true;
	}

	/** Whether a car is still at the point of the road before the next one, where it can turn off. */
	private static boolean reached(Car c, Polyline2 l) {
		int at = c.next - c.dir;
		return at >= 0 && at < l.size() && Math.hypot(l.x(at) / 10.0 - c.entity.getX(), l.z(at) / 10.0 - c.entity.getZ()) < 5;
	}

	/**
	 * At the end of a road, or where it is closed: continue on a connected drivable road, preferring to go straight; else turn back.
	 *
	 * @param last the point of the road one has come to
	 */
	private boolean junction(CityRepository.Loaded loaded, Car c, int last) {
		CityData data = loaded.data();
		Road r = data.roads().get(c.road);
		Polyline2 l = r.line();
		int before = Math.clamp(last - c.dir, 0, l.size() - 1);
		double ex = l.x(last) / 10.0, ez = l.z(last) / 10.0;
		double hx = ex - l.x(before) / 10.0, hz = ez - l.z(before) / 10.0;
		double hl = Math.max(1e-6, Math.sqrt(hx * hx + hz * hz));
		hx /= hl;
		hz /= hl;
		boolean bus = c.entity.kind().bus();
		CityIndex index = loaded.index();
		int[] near = index.roads((int) ex - 4, (int) ez - 4, (int) ex + 4, (int) ez + 4);
		List<int[]> options = new ArrayList<>();
		List<Double> weights = new ArrayList<>();
		for (int ri : near) {
			if (ri == c.road) {
				continue;
			}
			Road o = data.roads().get(ri);
			if (!drivable(o, bus) && !(c.entity.kind() == VehicleType.TRATTORE && o.kind() == RoadKind.TRACK) || o.line().size() < 2) {
				continue;
			}
			int only = it.trapanimafia.world.signals.Sensi.di(data, o);
			Polyline2 ol = o.line();
			for (int v = 0; v < ol.size(); v++) {
				double vx = ol.x(v) / 10.0, vz = ol.z(v) / 10.0;
				if ((vx - ex) * (vx - ex) + (vz - ez) * (vz - ez) > 9) {
					continue;
				}
				for (int d : new int[]{1, -1}) {
					if (only != 0 && d != only) {
						continue;
					}
					int n = v + d;
					if (n < 0 || n >= ol.size() || data.city() && Closures.leg(ri, v, n)) {
						continue;
					}
					double ox = ol.x(n) / 10.0 - vx, oz = ol.z(n) / 10.0 - vz;
					double ollen = Math.max(1e-6, Math.sqrt(ox * ox + oz * oz));
					double dot = (ox * hx + oz * hz) / ollen;
					if (dot < -0.3) {
						continue;
					}
					options.add(new int[]{ri, n, d});
					// where somebody has just found it closed one goes only when there is no other way
					boolean shut = closed.getOrDefault(strada(loaded, ri), Long.MIN_VALUE) > c.entity.level().getGameTime();
					weights.add((0.4 + dot + (o.kind() == r.kind() ? 0.3 : 0)) * (shut ? 0.01 : 1));
				}
			}
		}
		if (options.isEmpty()) {
			if (it.trapanimafia.world.signals.Sensi.di(data, r) != 0) {
				return false;
			}
			c.dir = -c.dir;
			c.next = last + c.dir;
			return c.next >= 0 && c.next < l.size();
		}
		double total = 0;
		for (double w : weights) {
			total += w;
		}
		double roll = c.entity.getRandom().nextDouble() * total;
		int pick = 0;
		for (int i = 0; i < weights.size(); i++) {
			roll -= weights.get(i);
			if (roll <= 0) {
				pick = i;
				break;
			}
		}
		int[] o = options.get(pick);
		c.road = o[0];
		c.next = o[1];
		c.dir = o[2];
		return true;
	}

	/** Who was found just ahead by {@link #ahead}, or null. */
	private Entity blocker;

	/** Whether who is ahead is of the traffic too and goes the same way: they are waiting for something, and so does one behind them. */
	private boolean coda(VehicleEntity e, Entity other) {
		if (other == null || !(other.getVehicle() instanceof VehicleEntity v) || !cars.containsKey(v.getUUID())) {
			return false;
		}
		return Math.cos(Math.toRadians(net.minecraft.util.Mth.wrapDegrees(v.getYRot() - e.getYRot()))) > -0.3;
	}

	/** How fast whoever is just ahead goes, after {@link #ahead}; 0 when nobody is. */
	private double slowest;

	/**
	 * How far the way ahead is clear, as far as it takes to stop at that speed: 0 when something stands within a couple of blocks (people, animals, other vehicles), the
	 * blocks to whoever is nearest farther on, or as far as one likes.
	 */
	private double ahead(ServerLevel city, VehicleEntity e, double dx, double dz, double dist, float speed) {
		slowest = 0;
		blocker = null;
		if (dist < 1e-6) {
			return Double.MAX_VALUE;
		}
		double fx = dx / dist, fz = dz / dist;
		double reach = e.kind().muso();
		double far = speed < 0.4 ? 0 : Math.min(22, speed * speed / 0.1);
		for (double more = 0; more <= far; more += 2) {
			Vec3 at = e.position().add(fx * (reach + more), 0, fz * (reach + more));
			AABB box = new AABB(at.x - 1.1, at.y - (more > 4 ? 1.5 : 0), at.z - 1.1, at.x + 1.1, at.y + 2.5, at.z + 1.1);
			for (Entity other : city.getEntities(e, box, x -> (x instanceof LivingEntity || x instanceof it.trapanimafia.personaggi.fauna.AnimaleEntity) && !e.hasPassenger(x) && !(x.getVehicle() == e))) {
				blocker = other;
				slowest = Math.max(0, (other.getX() - other.xo) * fx + (other.getZ() - other.zo) * fz);
				return more;
			}
		}
		return Double.MAX_VALUE;
	}

	/** Whether the other lane is clear for so long that one can pass who is ahead: nobody on it, and nobody who comes. */
	private static boolean free(ServerLevel city, VehicleEntity e, double fx, double fz, Vec3 lane) {
		double nx = -fz, nz = fx, off = Math.max(1.4, Math.hypot(lane.x, lane.z)) * 2;
		for (VehicleEntity o : city.getEntitiesOfClass(VehicleEntity.class, e.getBoundingBox().inflate(90, 12, 90), v -> v != e)) {
			double along = (o.getX() - e.getX()) * fx + (o.getZ() - e.getZ()) * fz, across = (o.getX() - e.getX()) * nx + (o.getZ() - e.getZ()) * nz;
			if (along > -4 && along < 90 && Math.abs(across + off) < 1.7) {
				return false;
			}
		}
		return true;
	}

	/** How fast one takes the next point of a road, that far away: by how much the road turns there. */
	private static float bend(Road r, Car c, double away) {
		Polyline2 l = r.line();
		int a = c.next - c.dir, b = c.next, d = c.next + c.dir;
		if (a < 0 || a >= l.size() || d < 0 || d >= l.size()) {
			// at the end of a road there is a crossing, but the big ones only change their number there
			boolean goesOn = r.kind() == RoadKind.MOTORWAY || r.kind() == RoadKind.TRUNK || r.kind() == RoadKind.PRIMARY;
			return goesOn || away >= 16 ? Float.MAX_VALUE : r.kind() == RoadKind.SECONDARY ? 0.5f : 0.42f;
		}
		double ax = l.x(b) - l.x(a), az = l.z(b) - l.z(a), bx = l.x(d) - l.x(b), bz = l.z(d) - l.z(b);
		double turn = Math.toDegrees(Math.acos(Math.clamp((ax * bx + az * bz) / Math.max(1e-6, Math.hypot(ax, az) * Math.hypot(bx, bz)), -1, 1)));
		if (turn < 14) {
			return Float.MAX_VALUE;
		}
		double there = turn > 80 ? 0.22 : turn > 50 ? 0.3 : turn > 28 ? 0.42 : 0.58;
		return (float) Math.sqrt(there * there + 0.1 * Math.max(0, away));
	}

	/** Goes on along the streets of another dataset, from where it is: the nearest road that goes its way. False when there is none. */
	private boolean adopt(Car c, CityRepository.Loaded other) {
		VehicleEntity e = c.entity;
		double rad = Math.toRadians(e.getYRot()), fx = -Math.sin(rad), fz = Math.cos(rad), best = 7;
		int x = e.getBlockX(), z = e.getBlockZ(), road = -1, next = 0, dir = 1;
		for (int ri : other.index().roads(x - 8, z - 8, x + 8, z + 8)) {
			Road r = other.data().roads().get(ri);
			if (!drivable(r, e.kind().bus()) && !(e.kind() == VehicleType.TRATTORE && r.kind() == RoadKind.TRACK)) {
				continue;
			}
			int only = it.trapanimafia.world.signals.Sensi.di(other.data(), r);
			Polyline2 l = r.line();
			for (int i = 1; i < l.size(); i++) {
				double ax = l.x(i - 1) / 10.0, az = l.z(i - 1) / 10.0, dx = l.x(i) / 10.0 - ax, dz = l.z(i) / 10.0 - az, len = Math.max(1e-6, Math.hypot(dx, dz));
				double along = Math.clamp(((e.getX() - ax) * dx + (e.getZ() - az) * dz) / len, 0, len), d = Math.hypot(ax + dx / len * along - e.getX(), az + dz / len * along - e.getZ());
				double same = (dx * fx + dz * fz) / len;
				if (d < best && Math.abs(same) > 0.7 && (only == 0 || only == (same > 0 ? 1 : -1))) {
					best = d;
					road = ri;
					dir = same > 0 ? 1 : -1;
					next = same > 0 ? i : i - 1;
				}
			}
		}
		if (road < 0) {
			return false;
		}
		c.at = other;
		c.road = road;
		c.next = next;
		c.dir = dir;
		return true;
	}

	private boolean atNewBusStop(Car c, VehicleEntity e) {
		if (busStops == null) {
			busStops = new ArrayList<>();
			CityRepository.Loaded loaded = CityRepository.get();
			if (loaded != null) {
				for (Poi poi : loaded.data().pois()) {
					if (poi.kind() == PoiKind.BUS_STOP || poi.kind() == PoiKind.BUS_STATION) {
						busStops.add(poi);
					}
				}
			}
		}
		for (Poi stop : busStops) {
			double sx = stop.blockX() + 0.5, sz = stop.blockZ() + 0.5;
			if (e.distanceToSqr(sx, e.getY(), sz) < 7 * 7) {
				if (sx == c.lastStopX && sz == c.lastStopZ) {
					return false;
				}
				c.lastStopX = sx;
				c.lastStopZ = sz;
				return true;
			}
		}
		return false;
	}

	/** Offset to the right-hand lane of a road for a heading (dx, dz). */
	private static Vec3 lane(CityData data, int road, double dx, double dz) {
		double len = Math.sqrt(dx * dx + dz * dz);
		if (len < 1e-6) {
			return Vec3.ZERO;
		}
		double offset = it.trapanimafia.world.signals.Righe.lane(data, road);
		return new Vec3(-dz / len * offset, 0, dx / len * offset);
	}

	private static float yaw(double dx, double dz) {
		return (float) Math.toDegrees(Math.atan2(-dx, dz));
	}
}
