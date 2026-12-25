package it.trapanimafia.world;

import it.trapanimafia.world.city.CityFeatures;
import it.trapanimafia.world.city.Polyline2;

/**
 * Driving along a real street (phase 16): where a vehicle parks by a door, on the right side of the street and facing along it, and where it is after
 * so many blocks along the street, bend after bend, keeping to its side. Used by the removal van and by the tow truck. Pure.
 */
public final class RoadWalk {
	private RoadWalk() {
	}

	/** Where a vehicle parks for a door: on the right side of the street, facing along it: {x, z, yaw, hx, hz}; null when the street has no length. */
	public static double[] park(CityFeatures.Road road, int doorX, int doorZ) {
		Polyline2 l = road.line();
		double px = doorX * 10.0 + 5, pz = doorZ * 10.0 + 5;
		double best = Double.MAX_VALUE, qx = 0, qz = 0, dx = 0, dz = 1;
		for (int s = 1; s < l.size(); s++) {
			double ax = l.x(s - 1), az = l.z(s - 1), bx = l.x(s), bz = l.z(s);
			double sx = bx - ax, sz = bz - az, len2 = sx * sx + sz * sz;
			if (len2 == 0) {
				continue;
			}
			double t = Math.max(0, Math.min(1, ((px - ax) * sx + (pz - az) * sz) / len2));
			double cx = ax + t * sx, cz = az + t * sz, dist = Math.hypot(px - cx, pz - cz);
			if (dist < best) {
				best = dist;
				qx = cx;
				qz = cz;
				double len = Math.sqrt(len2);
				dx = sx / len;
				dz = sz / len;
			}
		}
		if (best == Double.MAX_VALUE) {
			return null;
		}
		// the side of the door, and the heading that has it on the right (in Minecraft the right of who faces +z is -x)
		double nx = px - qx, nz = pz - qz, n = Math.hypot(nx, nz);
		nx = n == 0 ? -dz : nx / n;
		nz = n == 0 ? dx : nz / n;
		if (-dz * nx + dx * nz < 0) {
			dx = -dx;
			dz = -dz;
		}
		double half = Math.max(2.2, road.widthDm() / 20.0);
		// in a lane so narrow that the door is nearer than that, short of the door: not in the wall
		double off = Math.max(0, Math.min(half - 1.4, best / 10 - 1.6));
		double x = qx / 10.0 + nx * off, z = qz / 10.0 + nz * off;
		double yaw = Math.toDegrees(Math.atan2(-dx, dz));
		return new double[] {x, z, yaw, dx, dz};
	}

	/**
	 * A point further along the road from a vehicle, the way it faces, and the yaw there: {x, z, yaw}: from the vehicle's place on the middle line of the street the walk
	 * follows the line, bend after bend, and the vehicle keeps to its side, as far from the middle as it was. Where the street ends it goes straight on.
	 */
	public static double[] along(CityFeatures.Road road, double x, double z, double hx, double hz, double distance) {
		if (road == null) {
			return new double[] {x + hx * distance, z + hz * distance, Math.toDegrees(Math.atan2(-hx, hz))};
		}
		Polyline2 l = road.line();
		int seg = -1;
		double best = Double.MAX_VALUE, qx = x, qz = z;
		for (int s = 1; s < l.size(); s++) {
			double ax = l.x(s - 1) / 10.0, az = l.z(s - 1) / 10.0, bx = l.x(s) / 10.0, bz = l.z(s) / 10.0;
			double sx = bx - ax, sz = bz - az, len2 = sx * sx + sz * sz;
			if (len2 == 0) {
				continue;
			}
			double t = Math.max(0, Math.min(1, ((x - ax) * sx + (z - az) * sz) / len2));
			double cx = ax + t * sx, cz = az + t * sz, d = Math.hypot(x - cx, z - cz);
			if (d < best) {
				best = d;
				seg = s;
				qx = cx;
				qz = cz;
			}
		}
		if (seg < 0) {
			return new double[] {x + hx * distance, z + hz * distance, Math.toDegrees(Math.atan2(-hx, hz))};
		}
		double sx = l.x(seg) / 10.0 - l.x(seg - 1) / 10.0, sz = l.z(seg) / 10.0 - l.z(seg - 1) / 10.0, sl = Math.hypot(sx, sz);
		boolean forward = sx * hx + sz * hz >= 0;
		double ox = forward ? sx / sl : -sx / sl, oz = forward ? sz / sl : -sz / sl;
		// how far from the middle, and on which hand of the way it faces
		double side = Math.signum(-oz * (x - qx) + ox * (z - qz)), off = best;
		double cx = qx, cz = qz, left = distance;
		int k = forward ? seg : seg - 1, step = forward ? 1 : -1;
		while (left > 0 && k >= 0 && k < l.size()) {
			double tx = l.x(k) / 10.0, tz = l.z(k) / 10.0, dx = tx - cx, dz = tz - cz, d = Math.hypot(dx, dz);
			if (d < 1e-6) {
				k += step;
				continue;
			}
			ox = dx / d;
			oz = dz / d;
			if (d >= left) {
				cx += ox * left;
				cz += oz * left;
				left = 0;
				break;
			}
			cx = tx;
			cz = tz;
			left -= d;
			k += step;
		}
		if (left > 0) {
			cx += ox * left;
			cz += oz * left;
		}
		return new double[] {cx - oz * off * side, cz + ox * off * side, Math.toDegrees(Math.atan2(-ox, oz))};
	}
}
