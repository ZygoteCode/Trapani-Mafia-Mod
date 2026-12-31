package it.trapanimafia.vehicles;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Journey;
import it.trapanimafia.residents.sim.PopulationDirector;
import it.trapanimafia.residents.sim.RoutinePlanner;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.signals.BusStops;
import it.trapanimafia.world.signals.Linee;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Who takes the bus. Aboard are people of the census who are on their way somewhere far off at that time of the day; at a stop those get off who have nearly
 * arrived, and go on on foot; who is in the street with a long way before them may stop at the pole, wait, and get on.
 */
final class Passeggeri {
	/** Somebody who waits: at which pole, and until when, in ticks of the game. */
	private record Waiting(int x, int z, long until) {
	}

	private static final Map<UUID, Waiting> WAITING = new HashMap<>();
	/** Who still has to get off, and to get on, at the stop where a bus is; and since when somebody has been called to the door. */
	private static final Map<UUID, List<UUID>> OFF = new HashMap<>(), ON = new HashMap<>();
	private static final Map<UUID, Long> CALLED = new HashMap<>();
	/** From how far off it is worth taking the bus, and how near the end one gets off, in blocks. */
	private static final double FAR = 450, NEARLY = 260;
	/** How long people are kept aboard each time, how long one waits at a pole, how many wait there, how long a bus waits for who is slow. */
	private static final int PIN = 400, PATIENCE = 1800, QUEUE = 4, SLOW = 100;

	private Passeggeri() {
	}

	static void clear() {
		STEPS.clear();
		WAITING.clear();
		OFF.clear();
		ON.clear();
		CALLED.clear();
	}

	/** How many wait for a bus now (for the autotest). */
	static int waiting() {
		return WAITING.size();
	}

	/** How full a bus is, from 0 to 1, by the hour: to school and to work, home for lunch, home in the evening. Pure. */
	static double crowd(double hour, boolean feast) {
		double c = hour >= 7 && hour < 9 ? 0.85 : hour >= 12.5 && hour < 14.5 ? 0.75 : hour >= 17 && hour < 19.5 ? 0.6 : hour >= 9 && hour < 12.5 ? 0.5 : hour >= 14.5 && hour < 17 ? 0.35
				: hour >= 19.5 && hour < 21.5 ? 0.3 : 0.12;
		return feast ? Math.min(c, 0.4) : c;
	}

	private static double toGo(Resident r, double x, double z) {
		return Math.hypot(r.targetX + 0.5 - x, r.targetZ + 0.5 - z);
	}

	/** Fills some of the seats of a bus that comes into being. */
	static void aboard(ServerLevel city, LineBuses.Bus bus) {
		PopulationDirector director = ResidentsFeature.director();
		if (director == null || ResidentsFeature.census() == null) {
			return;
		}
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		int room = TrapaniConfig.get().population.maxActive - director.activeCount();
		int wanted = (int) Math.min(room, Math.round(bus.entity.kind().places() * crowd(CityCalendar.hour(clock), CityCalendar.weekday(day) == 6 || CityCalendar.holiday(day))
				* (0.5 + city.getRandom().nextDouble() * 0.7)));
		// those who are on their way to a place along the line first, then whoever is on a long way; when the clock has leapt (a night slept through) nobody is on their way
		// any more, and those are aboard who work or learn far from home, along the line if there are any (phase 33)
		List<Resident> along = new ArrayList<>(), others = new ArrayList<>(), late = new ArrayList<>(), away = new ArrayList<>();
		double[] end = bus.line.at(Math.min(bus.line.length(), bus.way + 1500));
		wanted = bus.phase == LineBuses.Phase.BAY ? (wanted + 1) / 2 : wanted; // the others are still to come
		for (Resident r : ResidentsFeature.census().residents()) {
			Journey j = r.journey;
			if (r.alive && j != null && j.going(clock) && Math.hypot(j.toX - j.fromX, j.toZ - j.fromZ) > FAR && director.entityOf(r.id()) == null) {
				(toGo(r, end[0], end[1]) < 900 ? along : others).add(r);
			} else if (r.alive && j == null && (r.activity == Activity.WORK || r.activity == Activity.SCHOOL)
					&& Math.hypot(r.home().doorX() - r.targetX, r.home().doorZ() - r.targetZ) > FAR && director.entityOf(r.id()) == null) {
				(toGo(r, end[0], end[1]) < 900 ? late : away).add(r);
			}
		}
		for (int k = 0; k < wanted; k++) {
			List<Resident> from = !along.isEmpty() ? along : !others.isEmpty() ? others : !late.isEmpty() ? late : away;
			if (from.isEmpty()) {
				return;
			}
			director.carry(city, from.remove(city.getRandom().nextInt(from.size())), bus.entity, PIN);
		}
	}

	/** The doors open: who gets off here, and who gets on. */
	static void opens(ServerLevel city, LineBuses.Bus bus, LineBuses.Stop stop) {
		List<UUID> off = new ArrayList<>(), on = new ArrayList<>();
		for (Entity e : bus.entity.getPassengers()) {
			if (e instanceof CittadinoEntity c && c.resident() != null && (toGo(c.resident(), stop.x(), stop.z()) < NEARLY || city.getRandom().nextInt(5) == 0)) {
				off.add(c.getUUID());
			}
		}
		PopulationDirector director = ResidentsFeature.director();
		for (Map.Entry<UUID, Waiting> w : WAITING.entrySet()) {
			CittadinoEntity e = director == null ? null : director.entityOf(w.getKey());
			if (e != null && !e.isPassenger() && Math.hypot(w.getValue().x - stop.x(), w.getValue().z - stop.z()) < 32 && e.distanceToSqr(bus.entity) < 24 * 24) {
				on.add(w.getKey());
			}
		}
		OFF.put(bus.entity.getUUID(), off);
		ON.put(bus.entity.getUUID(), on);
	}

	/** The end of the line: nobody stays aboard. */
	static void terminal(LineBuses.Bus bus) {
		List<UUID> off = new ArrayList<>();
		for (Entity e : bus.entity.getPassengers()) {
			if (e instanceof CittadinoEntity) {
				off.add(e.getUUID());
			}
		}
		OFF.put(bus.entity.getUUID(), off);
	}

	/** Who is on the steps of a bus now, going up or down: from where to where, since when. */
	private record Step(UUID bus, Vec3 from, Vec3 to, long start, boolean up) {
	}

	private static final Map<UUID, Step> STEPS = new HashMap<>();
	/** How long the two steps take, in ticks; how high the floor of the bus is over the road. */
	static final int STEP_TICKS = 14;
	static final double FLOOR = 0.44;

	/** Where one is on the steps at t (0 to 1): going along evenly, rising (or coming down) in two steps, each eased. Pure. */
	static Vec3 onTheStep(Vec3 from, Vec3 to, double t) {
		double k = Math.clamp(t, 0, 1);
		if (k >= 1) {
			return to;
		}
		double s = k * 2, whole = Math.floor(s), part = s - whole;
		double lift = (whole + part * part * (3 - 2 * part)) / 2;
		return new Vec3(from.x + (to.x - from.x) * k, from.y + (to.y - from.y) * lift, from.z + (to.z - from.z) * k);
	}

	/** Every tick: who is on the steps goes up into the bus, or down to the pavement, and when there gets on, or walks off. */
	static void steps(ServerLevel city) {
		if (STEPS.isEmpty()) {
			return;
		}
		PopulationDirector director = ResidentsFeature.director();
		long now = city.getGameTime();
		var it = STEPS.entrySet().iterator();
		while (it.hasNext()) {
			var s = it.next();
			Step step = s.getValue();
			CittadinoEntity e = director == null ? null : director.entityOf(s.getKey());
			if (e == null || e.isRemoved()) {
				it.remove();
				continue;
			}
			double t = (now - step.start()) / (double) STEP_TICKS;
			e.getNavigation().stop();
			e.setNoGravity(t < 1);
			e.setPos(onTheStep(step.from(), step.to(), t));
			if (t < 1) {
				continue;
			}
			it.remove();
			e.setDeltaMovement(Vec3.ZERO);
			if (step.up()) {
				if (city.getEntity(step.bus()) instanceof VehicleEntity bus && !bus.isRemoved() && bus.getPassengers().size() < bus.kind().places()) {
					e.startRiding(bus, true, true);
				} else {
					letGo(city, e);
				}
			} else {
				letGo(city, e);
			}
		}
	}

	/** Whether somebody is on the steps of that bus: it waits for them. */
	private static boolean stepping(VehicleEntity bus) {
		for (Step s : STEPS.values()) {
			if (s.bus().equals(bus.getUUID())) {
				return true;
			}
		}
		return false;
	}

	/** While the doors are open, one at a time: first off, then on. True while somebody is on the step. */
	static boolean atTheDoor(ServerLevel city, LineBuses.Bus bus) {
		if (stepping(bus.entity)) {
			return true;
		}
		List<UUID> off = OFF.getOrDefault(bus.entity.getUUID(), List.of()), on = ON.getOrDefault(bus.entity.getUUID(), List.of());
		PopulationDirector director = ResidentsFeature.director();
		if (off.isEmpty() && on.isEmpty() || director == null) {
			return false;
		}
		long now = city.getGameTime();
		if (now % 4 != 0) {
			return true;
		}
		if (!off.isEmpty()) {
			if (now % 12 == 0) {
				CittadinoEntity e = director.entityOf(off.removeLast());
				if (e != null && e.getVehicle() == bus.entity) {
					// down the two steps of the door to the pavement, and then on foot
					Vec3 in = inside(bus.entity);
					e.stopRiding();
					e.setPos(in);
					STEPS.put(e.getUUID(), new Step(bus.entity.getUUID(), in, door(bus.entity), now, false));
				}
			}
			return true;
		}
		// who waits comes to the door; who is slow is waited for, but not for ever
		Vec3 door = door(bus.entity);
		for (int i = on.size() - 1; i >= 0; i--) {
			UUID id = on.get(i);
			CittadinoEntity e = director.entityOf(id);
			if (e == null || e.isPassenger() || bus.entity.getPassengers().size() >= bus.entity.kind().places()) {
				on.remove(i);
				CALLED.remove(id);
				continue;
			}
			Long called = CALLED.putIfAbsent(id, now);
			e.pinnedUntil = now + PIN;
			if (called == null) {
				e.setTarget(Mth.floor(door.x), Mth.floor(door.z), e.activity(), 0);
			} else if (e.distanceToSqr(door) < 2.2 * 2.2 || now - called > SLOW) {
				on.remove(i);
				CALLED.remove(id);
				WAITING.remove(id);
				e.getNavigation().stop();
				// up the two steps of the door, then to a seat, or on foot in the aisle
				STEPS.put(id, new Step(bus.entity.getUUID(), e.position(), inside(bus.entity), now, true));
				return true;
			}
		}
		return !on.isEmpty();
	}

	/** On the floor of the bus just inside the door. */
	private static Vec3 inside(VehicleEntity bus) {
		return bus.position().add(new Vec3(-(bus.kind().width() / 2 - 0.45), bus.kind().floor(), bus.kind().door()).yRot(-bus.getYRot() * Mth.DEG_TO_RAD));
	}

	/** Before the door, on the right of the bus. */
	private static Vec3 door(VehicleEntity bus) {
		return bus.position().add(new Vec3(-(bus.kind().width() / 2 + 0.9), 0, bus.kind().door()).yRot(-bus.getYRot() * Mth.DEG_TO_RAD));
	}

	/** Off the bus, or away from the pole, and on foot to where they were going. */
	private static void letGo(ServerLevel city, CittadinoEntity e) {
		Resident r = e.resident();
		e.stopRiding();
		e.pinnedUntil = city.getGameTime() + 160;
		if (r != null) {
			e.setTarget(r.targetX, r.targetZ, r.activity, RoutinePlanner.roamRadius(r.activity));
		}
	}

	/** The bus goes where nobody sees it any more: its people with it, on their way. */
	static void everybodyOff(ServerLevel city, LineBuses.Bus bus) {
		for (Entity e : List.copyOf(bus.entity.getPassengers())) {
			if (e instanceof CittadinoEntity c) {
				letGo(city, c);
				c.pinnedUntil = 0;
			}
		}
		OFF.remove(bus.entity.getUUID());
		ON.remove(bus.entity.getUUID());
	}

	/** Every two seconds: who is aboard is kept there, who waits goes on when it is late, somebody stops at the pole. */
	static void atTheStops(ServerLevel city, long clock, boolean strike) {
		CityRepository.Loaded data = CityRepository.get();
		PopulationDirector director = ResidentsFeature.director();
		if (data == null || director == null) {
			return;
		}
		long now = city.getGameTime();
		WAITING.entrySet().removeIf(w -> {
			CittadinoEntity e = director.entityOf(w.getKey());
			if (e == null || e.isPassenger()) {
				return true;
			}
			if (now > w.getValue().until || strike) {
				letGo(city, e);
				return true;
			}
			return false;
		});
		CALLED.keySet().removeIf(id -> !WAITING.containsKey(id));
		List<CittadinoEntity> walking = new ArrayList<>();
		for (CittadinoEntity e : director.activeEntities()) {
			if (e.getVehicle() instanceof VehicleEntity v && v.kind().bus()) {
				e.pinnedUntil = now + PIN;
			} else if (!e.isRemoved() && !e.isPassenger() && e.pinnedUntil < now && e.following() == null && e.place() == null && !e.speaking() && !e.isOfficer() && e.resident() != null
					&& toGo(e.resident(), e.getX(), e.getZ()) > FAR * 0.5) {
				walking.add(e);
			}
		}
		if (strike || walking.isEmpty()) {
			return;
		}
		long day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		for (ServerPlayer p : city.players()) {
			for (BusStops.Stop s : BusStops.of(data.data(), data.index())) {
				if (Math.abs(s.signX() - p.getX()) > 56 || Math.abs(s.signZ() - p.getZ()) > 56 || queue(s) >= QUEUE) {
					continue;
				}
				List<Linee.Passa> soon = Linee.at(s.x(), s.z(), BusStops.SERVED_WITHIN, day, hour);
				if (soon.isEmpty() || soon.getFirst().minutes() > 90) {
					continue;
				}
				for (CittadinoEntity e : walking) {
					if (!WAITING.containsKey(e.getUUID()) && e.distanceToSqr(s.signX(), e.getY(), s.signZ()) < 34 * 34 && city.getRandom().nextInt(3) == 0) {
						int[] at = beside(city, s, 1 + queue(s));
						WAITING.put(e.getUUID(), new Waiting(s.signX(), s.signZ(), now + PATIENCE));
						e.pinnedUntil = now + PATIENCE + 40;
						e.setTarget(at[0], at[1], e.activity(), 0);
						return; // one at a time
					}
				}
			}
		}
	}

	private static int queue(BusStops.Stop s) {
		int n = 0;
		for (Waiting w : WAITING.values()) {
			n += w.x == s.signX() && w.z == s.signZ() ? 1 : 0;
		}
		return n;
	}

	/** A place to stand about a pole, along the street: the first beside it, the others in a row. */
	private static int[] beside(ServerLevel city, BusStops.Stop s, int k) {
		double yaw = Math.toRadians(s.rotation() * 22.5), ax = Math.cos(yaw), az = Math.sin(yaw);
		for (int step : new int[] {k, -k, k + 1, -k - 1, k + 2}) {
			int x = Mth.floor(s.signX() + 0.5 + ax * step), z = Mth.floor(s.signZ() + 0.5 + az * step);
			BlockPos at = new BlockPos(x, CityTerrain.standY(x, z), z);
			if ((x != s.signX() || z != s.signZ()) && city.getChunkSource().getChunkNow(x >> 4, z >> 4) != null && PopulationDirector.walkable(city, at)) {
				return new int[] {x, z};
			}
		}
		return new int[] {s.signX() + 1, s.signZ()};
	}
}
