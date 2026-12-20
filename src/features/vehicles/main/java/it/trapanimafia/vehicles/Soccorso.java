package it.trapanimafia.vehicles;

import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.RoadWalk;
import it.trapanimafia.world.city.CityFeatures;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * The tow truck that one sees coming (phase 16): called from the phone for a broken-down car, it comes along the real street from behind it, passes it on
 * the left and stops before it; the bed slides back and goes down, the winch pulls the car up onto it, the bed comes up again and the truck goes off along
 * the street; then the car is at the garage, mended, as it always was. When nobody is near to see it, the car simply goes to the garage.
 */
final class Soccorso {
	/** How far back the truck appears, how fast it drives, in blocks per tick; how far before the car it stops, how far it goes off. */
	static final double FROM = 60, SPEED = 0.32, AHEAD = 6.1, AWAY = 56, PASS = 2.6;
	/** How long the bed takes to go down and up, how long the winch, in ticks. */
	static final int BED = 30, WINCH = 90;
	/** Where the car sits on the bed: how far behind the middle of the truck, how high. */
	static final double ON_BED_BACK = 0.75, ON_BED_UP = 0.82;

	/** A tow: the car, its owner, the street, the truck, where it all is; since when, in ticks of the game. */
	private static final class Traino {
		final UUID car, owner;
		final CityFeatures.Road road;
		final double startX, startZ, hx, hz, fromX, fromY, fromZ;
		final float carYaw;
		final Runnable done;
		CarroAttrezziEntity truck;
		long start;

		Traino(UUID car, UUID owner, CityFeatures.Road road, double startX, double startZ, double hx, double hz, double fromX, double fromY, double fromZ, float carYaw,
			   Runnable done, long start) {
			this.car = car;
			this.owner = owner;
			this.road = road;
			this.startX = startX;
			this.startZ = startZ;
			this.hx = hx;
			this.hz = hz;
			this.fromX = fromX;
			this.fromY = fromY;
			this.fromZ = fromZ;
			this.carYaw = carYaw;
			this.done = done;
			this.start = start;
		}
	}

	private static final List<Traino> ON = new ArrayList<>();

	private Soccorso() {
	}

	static void clear() {
		ON.clear();
	}

	/** The parts of a tow, in ticks from the start: the drive there, the bed down, the winch, the bed up, the drive away. Pure. */
	static long[] plan() {
		long there = Math.round((FROM + AHEAD) / SPEED);
		long away = Math.round(AWAY / SPEED);
		return new long[] {there, there + BED, there + BED + WINCH, there + BED + WINCH + BED, there + BED + WINCH + BED + away};
	}

	/** Where the truck is most to the left, and how long the pass lasts each side, in blocks driven: back in its way before it stops. */
	static final double PASSING = FROM - 1.5, HALF = 7.5;

	/** How far to the left of its way the truck is while it passes the car, by how far it has driven. Pure. */
	static double aside(double driven) {
		double d = Math.abs(driven - PASSING) / HALF;
		if (d >= 1) {
			return 0;
		}
		double k = 1 - d;
		return PASS * k * k * (3 - 2 * k);
	}

	/**
	 * Starts a tow for a car that somebody can see, or returns false (and nothing happens) when the street cannot be found: then the caller does it the old
	 * way. {@code done} takes the car to the garage at the end.
	 */
	static boolean start(ServerLevel city, VehicleEntity car, UUID owner, Runnable done) {
		CityLocator.StreetHit hit = CityLocator.nearestStreet(CityRepository.get(), car.getX(), car.getZ(), 24);
		if (hit == null || city.getNearestPlayer(car.getX(), car.getY(), car.getZ(), 96, false) == null) {
			return false;
		}
		// the truck faces the way the car faces, along the street
		double yaw = Math.toRadians(car.getYRot()), fx = -Math.sin(yaw), fz = Math.cos(yaw);
		double[] back = RoadWalk.along(hit.road(), car.getX(), car.getZ(), -fx, -fz, FROM);
		double[] h = RoadWalk.along(hit.road(), back[0], back[1], fx, fz, 0.5);
		double hx = h[0] - back[0], hz = h[1] - back[1], n = Math.hypot(hx, hz);
		if (n < 1e-6) {
			return false;
		}
		car.ejectPassengers();
		car.setNoGravity(true);
		ON.add(new Traino(car.getUUID(), owner, hit.road(), back[0], back[1], hx / n, hz / n, car.getX(), car.getY(), car.getZ(), car.getYRot(), done, city.getGameTime()));
		return true;
	}

	/** Every tick: the trucks drive, tilt their beds, winch, and go. */
	static void tick(ServerLevel city) {
		if (ON.isEmpty()) {
			return;
		}
		long[] plan = plan();
		var it = ON.iterator();
		while (it.hasNext()) {
			Traino t = it.next();
			long since = city.getGameTime() - t.start;
			if (!(city.getEntity(t.car) instanceof VehicleEntity car) || since > plan[4] + 40) {
				if (t.truck != null) {
					t.truck.discard();
				}
				it.remove();
				if (city.getEntity(t.car) instanceof VehicleEntity car) {
					car.setNoGravity(false);
					t.done.run();
				}
				continue;
			}
			// where the truck is: along the street, aside while it passes the car, then still, then off
			double driven = since < plan[0] ? since * SPEED : since < plan[3] ? FROM + AHEAD : FROM + AHEAD + (since - plan[3]) * SPEED;
			double[] at = RoadWalk.along(t.road, t.startX, t.startZ, t.hx, t.hz, driven);
			double rad = Math.toRadians(at[2]);
			double lx = Math.cos(rad), lz = Math.sin(rad); // the left of who faces (-sin, cos) is (cos, sin)
			double side = since < plan[0] ? aside(driven) : 0;
			double x = at[0] + lx * side, z = at[1] + lz * side;
			if (t.truck == null || t.truck.isRemoved()) {
				t.truck = VehiclesFeature.CARRO_ATTREZZI.create(city, EntitySpawnReason.EVENT);
				if (t.truck == null) {
					continue;
				}
				t.truck.keep(x, CityTerrain.streetStandY(x, z), z, (float) at[2]);
				city.addFreshEntity(t.truck);
			}
			t.truck.keep(x, CityTerrain.streetStandY(x, z), z, (float) at[2]);
			t.truck.open(since >= plan[0] && since < plan[2] + 4);
			// the car: still, then up the bed with the winch, then on the bed wherever the truck goes
			double bx = x + Math.sin(rad) * ON_BED_BACK, bz = z - Math.cos(rad) * ON_BED_BACK, by = CityTerrain.streetStandY(x, z) + ON_BED_UP;
			if (since < plan[1]) {
				car.teleportTo(t.fromX, t.fromY, t.fromZ);
				car.setYRot(t.carYaw);
			} else if (since < plan[2]) {
				double k = (since - plan[1]) / (double) WINCH;
				double ease = k * k * (3 - 2 * k);
				car.teleportTo(t.fromX + (bx - t.fromX) * ease, t.fromY + (by - t.fromY) * Math.min(1, ease * 1.4), t.fromZ + (bz - t.fromZ) * ease);
				car.setYRot(t.carYaw + (float) ((at[2] - t.carYaw + 540) % 360 - 180) * (float) ease);
			} else {
				car.teleportTo(bx, by, bz);
				car.setYRot((float) at[2]);
			}
			car.setDeltaMovement(Vec3.ZERO);
		}
	}
}
