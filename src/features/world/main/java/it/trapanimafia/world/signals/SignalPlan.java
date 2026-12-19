package it.trapanimafia.world.signals;

import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.city.Polyline2;

import java.util.ArrayList;
import java.util.List;

/**
 * Traffic lights at the real positions of OpenStreetMap ({@code highway=traffic_signals} nodes): the street each
 * one stands on and its direction, the pole on the sidewalk beside it, and the phase group. Lights closer than
 * {@link #JUNCTION} blocks form one junction; in a junction the lights along the first street's axis share group 0
 * and the crossing ones group 1, so the two directions take turns. Pure function of the dataset, unit-tested; used by
 * the world generator (poles) and by the traffic (who stops on red).
 */
public final class SignalPlan {
	/** Lights of one junction are within this distance of each other, in blocks. */
	public static final double JUNCTION = 35;
	/** Seconds of a full cycle: green, amber, red for one group while the other waits. */
	public static final int CYCLE = 40, GREEN = 17, AMBER = 3;

	public enum Lamp {
		RED, AMBER, GREEN
	}

	/**
	 * One light: where the node is, the axis of its street (unit vector), the pole cell, the junction and the group.
	 * {@code offset} is the junction's phase shift in seconds, so neighbouring junctions do not switch together.
	 *
	 * @param headX with {@code headZ}, the way go those it stops: towards the junction, or along a one-way street
	 * @param both  whether it stands in the junction itself and stops those who come from either side
	 */
	public record Signal(int x, int z, double axisX, double axisZ, int poleX, int poleZ, int junction, int group, int offset, double headX, double headZ, boolean both) {
	}

	private static volatile CityData cachedFor;
	private static volatile List<Signal> cached = List.of();

	private SignalPlan() {
	}

	/** The plan of the loaded city, computed once (thread-safe: the generator asks from its worker threads). */
	public static List<Signal> of(CityData data, CityIndex index) {
		if (cachedFor != data) {
			synchronized (SignalPlan.class) {
				if (cachedFor != data) {
					cached = List.copyOf(plan(data, index));
					cachedFor = data;
				}
			}
		}
		return cached;
	}

	public static List<Signal> plan(CityData data, CityIndex index) {
		List<Poi> nodes = new ArrayList<>();
		for (Poi p : data.pois()) {
			if (p.kind() == PoiKind.TRAFFIC_SIGNALS) {
				nodes.add(p);
			}
		}
		int n = nodes.size();
		double[][] axes = new double[n][];
		Road[] roads = new Road[n];
		for (int i = 0; i < n; i++) {
			Poi p = nodes.get(i);
			Road road = nearestCarRoad(data, index, p.xDm() / 10.0, p.zDm() / 10.0);
			if (road == null) {
				continue;
			}
			double[] axis = tangent(road.line(), p.xDm() / 10.0, p.zDm() / 10.0);
			axes[i] = axis;
			roads[i] = road;
		}
		// junctions: lights within JUNCTION blocks of each other (union-find)
		int[] parent = new int[n];
		for (int i = 0; i < n; i++) {
			parent[i] = i;
		}
		for (int i = 0; i < n; i++) {
			for (int j = i + 1; j < n; j++) {
				if (axes[i] != null && axes[j] != null && Math.hypot((nodes.get(i).xDm() - nodes.get(j).xDm()) / 10.0,
						(nodes.get(i).zDm() - nodes.get(j).zDm()) / 10.0) < JUNCTION) {
					parent[find(parent, i)] = find(parent, j);
				}
			}
		}
		double[][] middle = new double[n][3]; // by root: the sum of the positions of its lights, and how many
		for (int i = 0; i < n; i++) {
			if (axes[i] != null) {
				double[] m = middle[find(parent, i)];
				m[0] += nodes.get(i).xDm() / 10.0;
				m[1] += nodes.get(i).zDm() / 10.0;
				m[2]++;
			}
		}
		List<Signal> out = new ArrayList<>();
		int[] junctionOf = new int[n];
		java.util.Arrays.fill(junctionOf, -1);
		double[][] reference = new double[n][];
		int junctions = 0;
		for (int i = 0; i < n; i++) {
			if (axes[i] == null) {
				continue;
			}
			int root = find(parent, i);
			// who it stops: on a one-way street those who follow it, else those who go towards the middle of the junction
			Poi node = nodes.get(i);
			double x = node.xDm() / 10.0, z = node.zDm() / 10.0, mx = middle[root][0] / middle[root][2] - x, mz = middle[root][1] / middle[root][2] - z;
			double ahead = mx * axes[i][0] + mz * axes[i][1];
			boolean oneWay = roads[i].hasFlag(it.trapanimafia.world.city.CityEnums.FLAG_ONEWAY), both = !oneWay && Math.abs(ahead) < 2.5;
			double way = oneWay || both || ahead > 0 ? 1 : -1;
			double[] head = {axes[i][0] * way, axes[i][1] * way};
			int[] pole = pole(data, index, x, z, head, roads[i].widthDm() / 20.0 + 1.3);
			if (pole == null) {
				continue;
			}
			if (junctionOf[root] < 0) {
				junctionOf[root] = junctions++;
				reference[root] = axes[i];
			}
			double[] ref = reference[root];
			// same axis (either way along it) as the junction's first light: group 0, crossing: group 1
			double cos = Math.abs(axes[i][0] * ref[0] + axes[i][1] * ref[1]);
			int group = cos >= Math.cos(Math.toRadians(45)) ? 0 : 1;
			int junction = junctionOf[root];
			out.add(new Signal(Math.floorDiv(node.xDm(), 10), Math.floorDiv(node.zDm(), 10), axes[i][0], axes[i][1], pole[0], pole[1],
					junction, group, Math.floorMod(junction * 7, CYCLE), head[0], head[1], both));
		}
		return out;
	}

	/** The lamp lit for a group at a time (seconds of game time), with the junction's offset. */
	public static Lamp lamp(Signal s, long seconds) {
		int t = (int) Math.floorMod(seconds + s.offset(), (long) CYCLE);
		int half = CYCLE / 2;
		int local = s.group() == 0 ? t : (t + half) % CYCLE;
		if (local < GREEN) {
			return Lamp.GREEN;
		}
		if (local < half) {
			return Lamp.AMBER;
		}
		return Lamp.RED;
	}

	/** The street a light minds: the nearest one that goes the way of those it stops, not the one they come to; null when there is none. */
	public static Road street(CityData data, CityIndex index, Signal s) {
		Road best = null;
		double least = 9 * 9;
		for (int ri : index.roads(s.x() - 10, s.z() - 10, s.x() + 10, s.z() + 10)) {
			Road r = data.roads().get(ri);
			if (!r.kind().carriesCars() || r.layer() != 0 || r.line().size() < 2) {
				continue;
			}
			double[] t = tangent(r.line(), s.x() + 0.5, s.z() + 0.5);
			double d = distanceSq(r.line(), s.x() + 0.5, s.z() + 0.5);
			if (d < least && Math.abs(t[0] * s.headX() + t[1] * s.headZ()) > 0.8) {
				least = d;
				best = r;
			}
		}
		return best;
	}

	/**
	 * Whether a vehicle at (x, z) heading (fx, fz) must stop: a light of its own axis between 2 and 8 blocks ahead,
	 * within 6 blocks of its line, showing red or amber.
	 */
	public static boolean mustStop(List<Signal> near, double x, double z, double fx, double fz, long seconds) {
		// only the light of this street counts: the best aligned with the heading (a diagonal street's light, also
		// ahead, belongs to the other direction of the junction)
		Signal best = null;
		double bestAlign = 0, bestAhead = Double.MAX_VALUE;
		for (Signal s : near) {
			double dx = s.x() + 0.5 - x, dz = s.z() + 0.5 - z;
			double ahead = dx * fx + dz * fz;
			if (ahead < 2 || ahead > 8) {
				continue;
			}
			double side = Math.abs(dx * fz - dz * fx);
			double align = s.both() ? Math.abs(s.axisX() * fx + s.axisZ() * fz) : s.headX() * fx + s.headZ() * fz;
			if (side > 6 || align < 0.7) {
				continue; // another street's, or that of those who come the other way
			}
			if (align > bestAlign + 0.05 || (Math.abs(align - bestAlign) <= 0.05 && ahead < bestAhead)) {
				best = s;
				bestAlign = align;
				bestAhead = ahead;
			}
		}
		return best != null && lamp(best, seconds) != Lamp.GREEN;
	}

	private static int find(int[] parent, int i) {
		while (parent[i] != i) {
			parent[i] = parent[parent[i]];
			i = parent[i];
		}
		return i;
	}

	public static Road nearestCarRoad(CityData data, CityIndex index, double x, double z) {
		int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
		Road best = null;
		double bestD = 6 * 6;
		for (int ri : index.roads(bx - 8, bz - 8, bx + 8, bz + 8)) {
			Road r = data.roads().get(ri);
			if (!r.kind().carriesCars() || r.line().size() < 2 || r.layer() != 0) {
				continue;
			}
			double d = distanceSq(r.line(), x, z);
			if (d < bestD) {
				bestD = d;
				best = r;
			}
		}
		return best;
	}

	/** Unit direction of the polyline's segment nearest to (x, z). */
	static double[] tangent(Polyline2 l, double x, double z) {
		double best = Double.MAX_VALUE;
		double[] axis = {1, 0};
		for (int i = 1; i < l.size(); i++) {
			double ax = l.x(i - 1) / 10.0, az = l.z(i - 1) / 10.0, bx = l.x(i) / 10.0, bz = l.z(i) / 10.0;
			double d = segmentDistanceSq(ax, az, bx, bz, x, z);
			double len = Math.hypot(bx - ax, bz - az);
			if (d < best && len > 1e-6) {
				best = d;
				axis = new double[]{(bx - ax) / len, (bz - az) / len};
			}
		}
		return axis;
	}

	/** The pole: on the sidewalk to the right of the axis (or to the left if a building is there), never inside a building. */
	static int[] pole(CityData data, CityIndex index, double x, double z, double[] axis, double offset) {
		double rx = -axis[1], rz = axis[0];
		for (double side : new double[]{1, -1}) {
			// a little before the line or after it, nearer to the kerb or farther, where the pavement leaves room
			for (double along : new double[]{0, -1.5, 1.5, -3, 3, -5, 5, -7.5, 7.5}) {
				for (double more : new double[]{0, -0.5, 0.7, 1.5}) {
					int px = (int) Math.floor(x + rx * (offset + more) * side + axis[0] * along);
					int pz = (int) Math.floor(z + rz * (offset + more) * side + axis[1] * along);
					if (!insideBuilding(data, index, px, pz) && distanceToCarriageway(data, index, px + 0.5, pz + 0.5) > 0.6) {
						return new int[]{px, pz};
					}
				}
			}
		}
		return null;
	}

	private static boolean insideBuilding(CityData data, CityIndex index, int x, int z) {
		for (int b : index.buildings(x - 1, z - 1, x + 1, z + 1)) {
			Building bd = data.buildings().get(b);
			if (bd.shape().containsBlock(x, z)) {
				return true;
			}
		}
		return false;
	}

	/** How far outside the nearest carriageway a point is (negative inside), in blocks. */
	private static double distanceToCarriageway(CityData data, CityIndex index, double x, double z) {
		double best = Double.MAX_VALUE;
		int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
		for (int ri : index.roads(bx - 10, bz - 10, bx + 10, bz + 10)) {
			Road r = data.roads().get(ri);
			if (!r.kind().carriesCars() || r.layer() != 0) {
				continue;
			}
			best = Math.min(best, Math.sqrt(distanceSq(r.line(), x, z)) - Math.max(1.0, r.widthDm() / 20.0));
		}
		return best;
	}

	static double distanceSq(Polyline2 l, double x, double z) {
		double best = Double.MAX_VALUE;
		for (int i = 1; i < l.size(); i++) {
			best = Math.min(best, segmentDistanceSq(l.x(i - 1) / 10.0, l.z(i - 1) / 10.0, l.x(i) / 10.0, l.z(i) / 10.0, x, z));
		}
		return best;
	}

	private static double segmentDistanceSq(double ax, double az, double bx, double bz, double x, double z) {
		double dx = bx - ax, dz = bz - az, len2 = dx * dx + dz * dz;
		double t = len2 == 0 ? 0 : Math.clamp(((x - ax) * dx + (z - az) * dz) / len2, 0.0, 1.0);
		double qx = ax + t * dx - x, qz = az + t * dz - z;
		return qx * qx + qz * qz;
	}
}
