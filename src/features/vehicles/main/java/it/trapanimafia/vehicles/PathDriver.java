package it.trapanimafia.vehicles;

import it.trapanimafia.world.geo.TrapaniGrid;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;

/**
 * Drives a city vehicle (taxi, line bus) along a road path: on the right-hand side of the street, slowing down only
 * for real corners, waiting at red lights and behind whatever is in front, never driving into streets that are not
 * loaded yet. One instance per vehicle; all state is here.
 */
public final class PathDriver {
	/** Offset of the right-hand lane from the axis of the street, in blocks. */
	static final double LANE = 1.6;

	List<double[]> path = List.of();
	int next = 1;
	float speed;
	int stalled;
	/** Blocks travelled while {@code count} was true (the taxi meter). */
	double driven;
	int redTicks, blockedTicks, overtakes;
	/** Why an overtake was not started although the vehicle was stuck behind another one (reason → ticks). */
	final java.util.Map<String, Integer> refused = new java.util.TreeMap<>();
	/** What blocked the vehicle most often (entity type → ticks), for diagnostics. */
	final java.util.Map<String, Integer> blockers = new java.util.TreeMap<>();
	/** Current lateral offset from the axis of the street (positive: right-hand lane), and the one it keeps to: a bus draws up to the kerb before a stop. */
	double lane = LANE, keep = LANE;
	/** How far ahead along the street it looks while it steers, in blocks: how soon it is in its lane. */
	private static final double LOOK = 7;
	/**
	 * How long the vehicle has been stuck behind another one lately: it grows while a vehicle blocks the way and fades
	 * slowly, so stop-and-go behind a slow scooter (blocked, free, blocked again) still leads to an overtake.
	 */
	int behind;
	/** Ticks left on the opposite lane while overtaking a slower vehicle. */
	int overtaking;
	/** How long it has been giving way at a crossing, and how often it has, for diagnostics. */
	int yielding, yieldTicks;
	/** The sign at a junction one is waiting at, and since how many ticks; the one that has already been honoured. */
	private it.trapanimafia.world.signals.StreetThings.Obbligo sign, passed;
	private int atSign;
	/** After this long giving way, the one with the lower number goes; at this point it sounds the horn. */
	static final int PATIENCE = 80, HORN = 55;

	/** Whether it runs to help with the siren on (phase 26 [VF-4]): it goes through the red lights, slowly, gives way to nobody and passes who has stopped for it without waiting. */
	public boolean urgent;

	/** Follows a new path (cleaned by {@link #simplify}) from its start. */
	public void follow(List<double[]> newPath) {
		path = simplify(newPath);
		next = 1;
	}

	/** Keeps to a lane so far from the middle of the street, for the narrow streets of the towns; the usual one is 1.6. */
	public void lane(double offset) {
		keep = offset;
		lane = offset;
	}

	/** Whether the path is over. */
	public boolean done() {
		return next >= path.size();
	}

	/** Road distance from the vehicle to the end of the path. */
	double remaining(Entity e) {
		double d = 0;
		if (e != null && next < path.size()) {
			d += Math.hypot(path.get(next)[0] - e.getX(), path.get(next)[1] - e.getZ());
			for (int i = next + 1; i < path.size(); i++) {
				d += Math.hypot(path.get(i)[0] - path.get(i - 1)[0], path.get(i)[1] - path.get(i - 1)[1]);
			}
		}
		return d;
	}

	/**
	 * One tick along the path. {@code unseen}: far from every player, the vehicle goes faster and skips stretches in
	 * chunks that are not loaded (nobody sees it). {@code count}: add the distance to {@link #driven}.
	 * @return true when the end of the path is reached
	 */
	public boolean step(ServerLevel city, VehicleEntity e, float cruise, float street, boolean unseen, boolean count) {
		if (next >= path.size()) {
			return true;
		}
		if (unseen) {
			while (next < path.size() - 1 && city.getChunkSource().getChunkNow(Mth.floor(path.get(next)[0]) >> 4,
					Mth.floor(path.get(next)[1]) >> 4) == null) {
				next++;
			}
			double[] at = path.get(next);
			if (city.getChunkSource().getChunkNow(Mth.floor(e.getX()) >> 4, Mth.floor(e.getZ()) >> 4) == null) {
				e.setPos(at[0], it.trapanimafia.world.CityTerrain.surfaceY(e.level(), at[0], at[1]), at[1]);
			}
		}
		double[] a = path.get(next - 1), b = path.get(next);
		double sx = b[0] - a[0], sz = b[1] - a[1];
		double sl = Math.max(1e-6, Math.hypot(sx, sz));
		boolean last = next == path.size() - 1;
		// lane changes are gradual: about a tenth of a block per tick
		// where the road works take our half of the street, by the other one (phase 19 [UL-19])
		long day = it.trapanimafia.core.CityCalendar.day(city.getOverworldClockTime());
		boolean over = it.trapanimafia.world.live.SensiAlternati.aside(day, e.getX(), e.getZ(), sx / sl, sz / sl);
		double targetLane = overtaking > 0 || over ? -LANE : keep;
		lane += Math.signum(targetLane - lane) * Math.min(0.12, Math.abs(targetLane - lane));
		double tx = b[0] + (last ? 0 : -sz / sl * lane), tz = b[1] + (last ? 0 : sx / sl * lane);
		double dx = tx - e.getX(), dz = tz - e.getZ();
		double dist = Math.hypot(dx, dz);
		// the street just ahead (not the next corner, which can be far away) must be loaded
		double look = Math.min(dist, 8.0) / Math.max(dist, 1e-6);
		if (city.getChunkSource().getChunkNow(Mth.floor(e.getX() + dx * look) >> 4, Mth.floor(e.getZ() + dz * look) >> 4) == null) {
			speed = 0;
			return false;
		}
		if (dist < Math.max(last ? 0.6 : 1.0, speed)) {
			// corner reached: on to the next point without losing the tick
			next++;
			if (next >= path.size()) {
				return true;
			}
			return step(city, e, cruise, street, unseen, count);
		}
		float desired = unseen ? 1.6f : sl < 25 ? street : cruise;
		// slow down only before a real corner and at the end
		double turn = next + 1 < path.size() ? angle(a, b, path.get(next + 1)) : 180;
		if (turn > 35 || last) {
			float corner = (float) Math.min(1.0, (180 - turn) / 145.0);
			desired = (float) Math.min(desired, 0.3 + corner * 0.3 + dist * 0.06);
		}
		// it steers for a point of its lane not far ahead, not for the next corner, that may be a long way off
		double ux = sx / sl, uz = sz / sl, ahead = (e.getX() - a[0]) * ux + (e.getZ() - a[1]) * uz + LOOK;
		if (ahead < sl) {
			dx = a[0] + ux * ahead - uz * lane - e.getX();
			dz = a[1] + uz * ahead + ux * lane - e.getZ();
		}
		double reach = Math.max(1e-6, Math.hypot(dx, dz)), fx = dx / reach, fz = dz / reach;
		boolean light = TrafficLights.mustStop(city, e.getX(), e.getZ(), fx, fz), red = light && !urgent;
		if (light && urgent) {
			desired = Math.min(desired, 0.22f);
		}
		Entity blocker = red ? null : blocker(city, e, fx, fz, 0);
		// right of way at a crossing without lights: who comes from the right goes first
		boolean giveWay = !urgent && !red && blocker == null && !last && overtaking == 0 && (Rotatorie.mustYield(city, e, fx, fz) || yields(city, e, fx, fz, yielding));
		// a stop, a give-way of the map
		it.trapanimafia.world.signals.StreetThings.Obbligo ahead2 = urgent || red || blocker != null || overtaking > 0 ? null : Segnali.davanti(e, fx, fz);
		if (ahead2 == null || ahead2 != sign) {
			atSign = 0;
		}
		sign = ahead2;
		if (sign != null && sign != passed) {
			if (speed < 0.05f) {
				atSign++;
			}
			if (Segnali.attende(city, e, fx, fz, sign, atSign)) {
				desired = 0;
			} else {
				passed = sign;
			}
		} else if (sign == null) {
			passed = null;
		}
		if (giveWay) {
			desired = 0;
			yielding++;
			yieldTicks++;
			if (yielding == HORN) {
				city.playSound(null, e.blockPosition(), VehiclesFeature.CLACSON, net.minecraft.sounds.SoundSource.NEUTRAL, 0.9f, 0.95f + (e.getId() % 7) * 0.02f);
			}
		} else {
			yielding = 0;
		}
		if (red) {
			desired = 0;
			redTicks++;
		} else if (blocker != null) {
			stalled++;
			blockedTicks++;
			blockers.merge(blocker.getType().toShortString(), 1, Integer::sum);
			if (blocker instanceof VehicleEntity) {
				behind = Math.min(behind + 3, 300);
			}
			// behind a slower vehicle: overtake on the opposite lane when it is clear ahead and no corner is near
			// (the next corner may be far: a sharp one a hundred blocks away does not forbid it)
			boolean stuck = blocker instanceof VehicleEntity && (urgent || stalled > 8 || behind > 45);
			boolean room = dist > 18 || (dist > 10 && turn <= 35);
			boolean clear = stuck && room && !last && it.trapanimafia.world.live.SensiAlternati.inside(day, e.getX(), e.getZ()) == null && blocker(city, e, fx, fz, -2 * LANE) == null && blocker(city, e, fx, fz, -2 * LANE, 2.2) == null;
			if (overtaking == 0 && clear) {
				overtaking = 70;
				overtakes++;
				stalled = 0;
				behind = 0;
			} else if (overtaking == 0 && stuck) {
				refused.merge(last ? "end" : !room ? "corner" : "oncoming", 1, Integer::sum);
			}
			if (overtaking > 0) {
				// already on the other lane
			} else if (stalled < (urgent && blocker instanceof VehicleEntity ? 14 : 40)) {
				// a pedestrian crossing, a head-on meeting in a narrow street: wait, then squeeze past after two seconds
				desired = 0;
			}
		} else {
			stalled = 0;
			behind = Math.max(0, behind - 1);
		}
		if (overtaking > 0) {
			overtaking--;
			// back to the right-hand lane only when there is room
			if (overtaking == 0 && blocker(city, e, fx, fz, 2 * LANE) != null) {
				overtaking = 10;
			}
		}
		speed = desired > speed ? Math.min(desired, speed + 0.04f) : Math.max(desired, speed - 0.1f);
		double stepLength = Math.min(dist, speed);
		e.setPos(e.getX() + fx * stepLength, it.trapanimafia.world.CityTerrain.surfaceY(e.level(), e.getX() + fx * stepLength, e.getZ() + fz * stepLength), e.getZ() + fz * stepLength);
		float target = (float) Math.toDegrees(Math.atan2(-dx, dz));
		float yaw = e.getYRot() + Mth.wrapDegrees(target - e.getYRot()) * 0.3f;
		e.setYRot(yaw);
		e.setYBodyRot(yaw);
		e.setYHeadRot(yaw);
		if (count) {
			driven += stepLength;
		}
		return false;
	}

	/** Brakes to a stop (a bus at its stop). */
	void halt() {
		speed = 0;
	}

	/**
	 * Right of way (phase 16 [NC-70]): whether another vehicle that is moving crosses this one's way just ahead, coming from its right. Who comes from the right
	 * goes first, as the rule says; after {@link #PATIENCE} ticks of waiting each other, the one with the lower number goes. Players do not wait for anybody:
	 * the town waits for them when they come from the right.
	 */
	static boolean yields(ServerLevel city, VehicleEntity e, double fx, double fz, int waited) {
		double rx = -fz, rz = fx;
		for (VehicleEntity o : city.getEntitiesOfClass(VehicleEntity.class, e.getBoundingBox().inflate(12), v -> v != e && !v.isParked())) {
			if (Math.hypot(o.getX() - o.xo, o.getZ() - o.zo) < 0.03) {
				continue; // standing still: it is not coming
			}
			double yaw = Math.toRadians(o.getYRot()), gx = -Math.sin(yaw), gz = Math.cos(yaw);
			if (!crosses(fx, fz, o.getX() - e.getX(), o.getZ() - e.getZ(), gx, gz)) {
				continue;
			}
			boolean right = (o.getX() - e.getX()) * rx + (o.getZ() - e.getZ()) * rz > 0;
			if (right && (waited < PATIENCE || o.getId() < e.getId())) {
				return true;
			}
		}
		return false;
	}

	/**
	 * Whether two ways cross just ahead of both: one going f from where it is, the other going g from w (where it is, from the first). Not when they are
	 * parallel or opposite; the meeting point within eleven blocks ahead of each. Pure.
	 */
	static boolean crosses(double fx, double fz, double wx, double wz, double gx, double gz) {
		double cross = fx * gz - fz * gx;
		if (Math.abs(cross) < 0.6) {
			return false;
		}
		double s = (wx * gz - gx * wz) / cross, t = (fz * wx - fx * wz) / cross;
		return s >= 1 && s <= 11 && t >= -2 && t <= 11;
	}

	static double angle(double[] a, double[] b, double[] c) {
		double ux = b[0] - a[0], uz = b[1] - a[1], vx = c[0] - b[0], vz = c[1] - b[1];
		double lu = Math.hypot(ux, uz), lv = Math.hypot(vx, vz);
		if (lu < 1e-6 || lv < 1e-6) {
			return 0;
		}
		double cos = Math.clamp((ux * vx + uz * vz) / (lu * lv), -1.0, 1.0);
		return Math.toDegrees(Math.acos(cos));
	}

	static boolean blocked(ServerLevel city, VehicleEntity e, double fx, double fz) {
		return blocker(city, e, fx, fz, 0) != null;
	}

	/** Whatever stands just ahead, {@code lateral} blocks to the right of the vehicle's line (negative: to the left). */
	static Entity blocker(ServerLevel city, VehicleEntity e, double fx, double fz, double lateral) {
		return blocker(city, e, fx, fz, lateral, 1.0);
	}

	/**
	 * As above, {@code reachFactor} times farther ahead (to see whether the opposite lane is clear). The area looked
	 * at is a rectangle along the street, longer ahead when looking far but always one lane wide, so the far check of
	 * the opposite lane never sees the slow vehicle in front on our own lane.
	 */
	static Entity blocker(ServerLevel city, VehicleEntity e, double fx, double fz, double lateral, double reachFactor) {
		double reach = (1.2 + e.kind().width()) * reachFactor;
		double rx = -fz, rz = fx;
		double ax = e.getX() + fx * reach + rx * lateral, az = e.getZ() + fz * reach + rz * lateral;
		double ahead = reachFactor > 1 ? 1.0 + reach / 2 : 1.0, side = 1.0;
		double ex = Math.abs(fx) * ahead + Math.abs(rx) * side, ez = Math.abs(fz) * ahead + Math.abs(rz) * side;
		AABB box = new AABB(ax - ex - 1, e.getY(), az - ez - 1, ax + ex + 1, e.getY() + 2, az + ez + 1);
		for (Entity other : city.getEntities(e, box, x -> (x instanceof LivingEntity || x instanceof it.trapanimafia.personaggi.fauna.AnimaleEntity) && !e.hasPassenger(x)
				&& !(x instanceof VehicleEntity v && v.isParked()))) {
			double ox = other.getX() - ax, oz = other.getZ() - az, half = other.getBbWidth() / 2;
			if (Math.abs(ox * fx + oz * fz) <= ahead + half && Math.abs(ox * rx + oz * rz) <= side + half) {
				return other;
			}
		}
		return null;
	}

	/**
	 * Cleans a road path for driving: points closer than 3 blocks (where two OSM ways meet) are merged, then the
	 * path is simplified within 1.5 blocks of the real streets (Ramer-Douglas-Peucker), so only real corners remain
	 * and the vehicle neither brakes at every joint of the map nor cuts through the buildings.
	 */
	static List<double[]> simplify(List<double[]> path) {
		if (path.size() < 3) {
			return path;
		}
		List<double[]> merged = new ArrayList<>();
		merged.add(path.getFirst());
		for (int i = 1; i < path.size() - 1; i++) {
			double[] last = merged.getLast(), p = path.get(i);
			if (Math.hypot(p[0] - last[0], p[1] - last[1]) >= 3.0) {
				merged.add(p);
			}
		}
		double[] end = path.getLast();
		if (merged.size() > 1 && Math.hypot(end[0] - merged.getLast()[0], end[1] - merged.getLast()[1]) < 3.0) {
			merged.removeLast();
		}
		merged.add(end);
		boolean[] keep = new boolean[merged.size()];
		keep[0] = true;
		keep[merged.size() - 1] = true;
		rdp(merged, 0, merged.size() - 1, 1.5, keep);
		List<double[]> out = new ArrayList<>();
		for (int i = 0; i < merged.size(); i++) {
			if (keep[i]) {
				out.add(merged.get(i));
			}
		}
		return out;
	}

	private static void rdp(List<double[]> pts, int from, int to, double epsilon, boolean[] keep) {
		if (to - from < 2) {
			return;
		}
		double[] a = pts.get(from), b = pts.get(to);
		double dx = b[0] - a[0], dz = b[1] - a[1], len2 = dx * dx + dz * dz;
		int worst = -1;
		double worstD = epsilon;
		for (int i = from + 1; i < to; i++) {
			double[] p = pts.get(i);
			double t = len2 == 0 ? 0 : Math.clamp(((p[0] - a[0]) * dx + (p[1] - a[1]) * dz) / len2, 0.0, 1.0);
			double d = Math.hypot(a[0] + t * dx - p[0], a[1] + t * dz - p[1]);
			if (d > worstD) {
				worstD = d;
				worst = i;
			}
		}
		if (worst >= 0) {
			keep[worst] = true;
			rdp(pts, from, worst, epsilon, keep);
			rdp(pts, worst, to, epsilon, keep);
		}
	}
}
