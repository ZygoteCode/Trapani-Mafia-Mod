package it.trapanimafia.vehicles;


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
 * City traffic: cars, scooters, three-wheelers and buses driven along the real road network, on the right-hand
 * lane, respecting one-way streets, stopping for whatever is in front of them and, for buses, at the real bus
 * stops. Vehicles appear out of sight near players and disappear far from them; they are never saved.
 */
public final class TrafficDirector {
	private static final TrafficDirector INSTANCE = new TrafficDirector();
	private static final int MAX_PER_PLAYER = 8;
	private static final int MAX_TOTAL = 40;
	private static final int MAX_BUSES_PER_PLAYER = 1;
	private static final double SPAWN_MIN = 40, SPAWN_MAX = 96, DESPAWN = 128;

	/** One vehicle on its way: the road it follows, the next vertex, the direction along the polyline. */
	static final class Car {
		final VehicleEntity entity;
		/** Whether it has already stopped "for two minutes" by a shop, in the second row (phase 19 [UL-17]). */
		boolean errand;
		int road;
		int next;
		int dir;
		float speed;
		int stopTicks;
		int stalled;
		/** 1 on its own half of the street, -1 on the other where the road works take its own (phase 19 [UL-19]), and between while it goes over. */
		double side = 1;
		/** How long it has been giving way at a crossing (see {@link PathDriver#yields}). */
		int yielding;
		double lastStopX = Double.NaN, lastStopZ = Double.NaN;

		Car(VehicleEntity entity, int road, int next, int dir) {
			this.entity = entity;
			this.road = road;
			this.next = next;
			this.dir = dir;
		}
	}

	private final Map<UUID, Car> cars = new HashMap<>();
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

	/** Holds a car of the traffic where it is until a tick of the game; false when it is not one of the traffic. */
	public boolean hold(VehicleEntity e, long until) {
		if (!cars.containsKey(e.getUUID())) {
			return false;
		}
		held.put(e.getUUID(), until);
		return true;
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
	}

	public void tick(ServerLevel city) {
		CityRepository.Loaded loaded = CityRepository.get();
		if (loaded == null) {
			return;
		}
		ticks++;
		CityData data = loaded.data();
		Iterator<Car> it = cars.values().iterator();
		while (it.hasNext()) {
			Car c = it.next();
			Long until = held.get(c.entity.getUUID());
			if (until != null && !c.entity.isRemoved()) {
				if (city.getGameTime() < until) {
					continue;
				}
				held.remove(c.entity.getUUID());
			}
			if (c.entity.isRemoved() || !drive(city, loaded, c)) {
				c.entity.ejectPassengers();
				c.entity.discard();
				it.remove();
				removed++;
			}
		}
		if (ticks % 20 == 3) {
			manage(city, loaded, data);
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

	private void manage(ServerLevel city, CityRepository.Loaded loaded, CityData data) {
		List<ServerPlayer> players = city.players();
		Iterator<Car> it = cars.values().iterator();
		while (it.hasNext()) {
			Car c = it.next();
			double nearest = Double.MAX_VALUE;
			for (ServerPlayer p : players) {
				nearest = Math.min(nearest, p.distanceToSqr(c.entity));
			}
			if ((nearest > DESPAWN * DESPAWN && c.entity.getPassengers().isEmpty()) || c.stalled > 600) {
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
			int near = 0, buses = 0;
			for (Car c : cars.values()) {
				if (c.entity.distanceToSqr(p) < SPAWN_MAX * SPAWN_MAX) {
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
			for (PlaceBook.Place s : PlaceBook.get().schools) {
				school |= Math.hypot(s.x() - p.getX(), s.z() - p.getZ()) < ProfiloTraffico.NEAR_SCHOOL;
			}
			if (near >= ProfiloTraffico.limit(MAX_PER_PLAYER, ProfiloTraffico.factor(today, CityCalendar.hour(clock), quarter, school))) {
				continue;
			}
			// with real bus lines in the data, the buses are those of the lines (LineBuses)
			boolean bus = buses < MAX_BUSES_PER_PLAYER && rng.nextInt(6) == 0 && !LineBuses.get().hasLines();
			trySpawn(city, loaded, data, p, rng, bus);
		}
	}

	private void trySpawn(ServerLevel city, CityRepository.Loaded loaded, CityData data, ServerPlayer p, RandomSource rng, boolean bus) {
		int px = p.getBlockX(), pz = p.getBlockZ();
		int[] roads = loaded.index().roads(px - (int) SPAWN_MAX, pz - (int) SPAWN_MAX, px + (int) SPAWN_MAX, pz + (int) SPAWN_MAX);
		if (roads.length == 0) {
			return;
		}
		Vec3 look = p.getLookAngle();
		for (int attempt = 0; attempt < 8; attempt++) {
			int ri = favoured >= 0 && favoured < data.roads().size() && attempt % 2 == 0 ? favoured : roads[rng.nextInt(roads.length)];
			Road r = data.roads().get(ri);
			if (!drivable(r, bus) || r.line().size() < 2) {
				continue;
			}
			Polyline2 l = r.line();
			int v = rng.nextInt(l.size());
			double x = l.x(v) / 10.0, z = l.z(v) / 10.0;
			double dx = x - p.getX(), dz = z - p.getZ();
			double d = Math.sqrt(dx * dx + dz * dz);
			if (d < SPAWN_MIN || d > SPAWN_MAX || (d < 70 && (dx * look.x + dz * look.z) / d > 0.2)) {
				continue;
			}
			if (city.getChunkSource().getChunkNow((int) Math.floor(x) >> 4, (int) Math.floor(z) >> 4) == null || crowded(x, z)) {
				continue;
			}
			boolean oneway = r.hasFlag(it.trapanimafia.world.city.CityEnums.FLAG_ONEWAY);
			int dir = oneway || rng.nextBoolean() ? 1 : -1;
			if (v + dir < 0 || v + dir >= l.size()) {
				if (oneway) {
					continue;
				}
				dir = -dir;
			}
			if (Closures.leg(ri, v, v + dir) || SensiAlternati.inside(CityCalendar.day(city.getOverworldClockTime()), x, z) != null) {
				continue; // the road works
			}
			VehicleType kind = bus ? VehicleType.AUTOBUS : pickKind(rng);
			VehicleEntity e = VehiclesFeature.type(kind).create(city, EntitySpawnReason.EVENT);
			if (e == null) {
				return;
			}
			e.setTraffic(true);
			e.setColor(rng.nextInt(VehicleType.COLORS));
			// now and then a lesson of the driving school in the traffic, in its opening hours (phase 19 [UL-22])
			long today = it.trapanimafia.core.CityCalendar.day(city.getOverworldClockTime());
			if (kind == VehicleType.UTILITARIA && rng.nextInt(18) == 0 && Autoscuola.open(today, it.trapanimafia.core.CityCalendar.hour(city.getOverworldClockTime()))) {
				e.setSchool(true);
				e.setColor(1);
			}
			double nx = l.x(v + dir) / 10.0, nz = l.z(v + dir) / 10.0;
			float yaw = yaw(nx - x, nz - z);
			Vec3 lane = lane(loaded.data(), ri, nx - x, nz - z);
			e.snapTo(x + lane.x, it.trapanimafia.world.CityTerrain.surfaceY(e.level(), x + lane.x, z + lane.z), z + lane.z, yaw, 0f);
			e.setYBodyRot(yaw);
			e.setYHeadRot(yaw);
			if (city.addFreshEntity(e)) {
				cars.put(e.getUUID(), new Car(e, ri, v + dir, dir));
				spawned++;
			}
			return;
		}
	}

	private static VehicleType pickKind(RandomSource rng) {
		int roll = rng.nextInt(100);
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
		CityData data = loaded.data();
		Road r = data.roads().get(c.road);
		Polyline2 l = r.line();
		boolean end = c.next < 0 || c.next >= l.size();
		if (end || Closures.leg(c.road, c.next - c.dir, c.next) && reached(c, l)) {
			if (!junction(loaded, c, end ? c.dir > 0 ? l.size() - 1 : 0 : c.next - c.dir)) {
				return false;
			}
			r = data.roads().get(c.road);
			l = r.line();
		}
		VehicleEntity e = c.entity;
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
		if (leg > 1e-6) {
			double ux = (tx - sx) / leg, uz = (tz - sz) / leg, along = (e.getX() - sx) * ux + (e.getZ() - sz) * uz + 6;
			boolean over = SensiAlternati.aside(CityCalendar.day(city.getOverworldClockTime()), e.getX(), e.getZ(), ux, uz);
			c.side = over ? Math.max(-1, c.side - 0.07) : Math.min(1, c.side + 0.07);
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
			case AUTOBUS, MINIBUS, CORRIERA -> 0.26f;
			case CAMION -> 0.24f;
			case BICI, MONOPATTINO -> 0.2f;
		};
		if (r.kind() == RoadKind.RESIDENTIAL || r.kind() == RoadKind.LIVING_STREET || r.kind() == RoadKind.UNCLASSIFIED) {
			cruise *= streets;
		}
		float desired = cruise;
		// one driver in eight stops "for two minutes" by a shop, in the second row, once; who is behind waits (phase 19 [UL-17])
		if (!c.errand && !kind.bus() && ticks % 40 == Math.floorMod(e.getId(), 40) && Math.floorMod(e.getId() * 2654435761L, 8L) == 0) {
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
		if (desired > 0 && dist > 1e-6 && TrafficLights.mustStop(city, e.getX(), e.getZ(), dx / dist, dz / dist)) {
			desired = 0;
		}
		// at a roundabout who goes round goes first, and who is about to enter waits (phase 19 [UL-15]); elsewhere who comes from the right goes first; the
		// horn after a while, then the lower number goes
		boolean round = Rotatorie.ring(c.road);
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
		if (desired > 0 && blocked(city, e, dx, dz, dist)) {
			desired = 0;
			c.stalled++;
		} else if (desired > 0) {
			c.stalled = 0;
		}
		c.speed = desired > c.speed ? Math.min(desired, c.speed + 0.02f) : Math.max(desired, c.speed - 0.06f);
		if (dist < 0.7 && !steering) {
			c.next += c.dir;
			return true;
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
			if (!drivable(o, bus) || o.line().size() < 2) {
				continue;
			}
			boolean oneway = o.hasFlag(it.trapanimafia.world.city.CityEnums.FLAG_ONEWAY);
			Polyline2 ol = o.line();
			for (int v = 0; v < ol.size(); v++) {
				double vx = ol.x(v) / 10.0, vz = ol.z(v) / 10.0;
				if ((vx - ex) * (vx - ex) + (vz - ez) * (vz - ez) > 9) {
					continue;
				}
				for (int d : new int[]{1, -1}) {
					if (oneway && d < 0) {
						continue;
					}
					int n = v + d;
					if (n < 0 || n >= ol.size() || Closures.leg(ri, v, n)) {
						continue;
					}
					double ox = ol.x(n) / 10.0 - vx, oz = ol.z(n) / 10.0 - vz;
					double ollen = Math.max(1e-6, Math.sqrt(ox * ox + oz * oz));
					double dot = (ox * hx + oz * hz) / ollen;
					if (dot < -0.3) {
						continue;
					}
					options.add(new int[]{ri, n, d});
					weights.add(0.4 + dot + (o.kind() == r.kind() ? 0.3 : 0));
				}
			}
		}
		if (options.isEmpty()) {
			if (r.hasFlag(it.trapanimafia.world.city.CityEnums.FLAG_ONEWAY)) {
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

	/** Something in front within a couple of blocks (people, animals, other vehicles): wait. */
	private boolean blocked(ServerLevel city, VehicleEntity e, double dx, double dz, double dist) {
		if (dist < 1e-6) {
			return false;
		}
		double fx = dx / dist, fz = dz / dist;
		double reach = e.kind() == VehicleType.AUTOBUS ? 5.8 : e.kind() == VehicleType.CORRIERA ? 6.3 : e.kind() == VehicleType.MINIBUS ? 3.9 : 1.2 + e.kind().width();
		Vec3 ahead = e.position().add(fx * reach, 0, fz * reach);
		AABB box = new AABB(ahead.x - 1.1, ahead.y, ahead.z - 1.1, ahead.x + 1.1, ahead.y + 2, ahead.z + 1.1);
		for (Entity other : city.getEntities(e, box, x -> x instanceof LivingEntity && !e.hasPassenger(x) && !(x.getVehicle() == e))) {
			return true;
		}
		return false;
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
