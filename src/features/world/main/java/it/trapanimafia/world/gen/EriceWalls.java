package it.trapanimafia.world.gen;

import it.trapanimafia.world.TerrainModel;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums.BarrierKind;
import it.trapanimafia.world.city.CityEnums.RoadKind;
import it.trapanimafia.world.city.CityFeatures.Barrier;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.city.Polyline2;

import java.util.ArrayList;
import java.util.List;

/**
 * The Elymian and Punic walls of Erice (TF-23, docs/studi/PROVINCIA_AGRO_ERICINO.md 2.3): the city walls of OSM that do
 * not look at the sea ({@link SeaWalls}). Curtains a little more than two metres thick that follow the slope of the
 * mountain, great blocks without mortar at the foot, squared Punic stones over them, medieval rubble on top, a crest the
 * centuries have eaten; here and there a postern one block wide under its great lintel, and one wherever a path goes
 * through. The towers are plans of their own (gen/monument/TorreMura), and so are the gates (gen/monument/PortaErice).
 * <p>
 * Pure function of the dataset and of the terrain, so every chunk builds its part of the same wall.
 */
public final class EriceWalls {
	/** How high the crest stands over the ground along the axis of the wall, in blocks. */
	static final int HIGH = 6;
	/** The walls round Porta Trapani, which are part of the plan of the gate. */
	public static final long GATE = 722379296L;
	/** The walls of Trapani itself are down by the sea. */
	private static final int MOUNTAIN = 400;
	/** A postern to so many metres of curtain, and none nearer than this to the end of one. */
	private static final double SPACING = 60, END = 9;

	/**
	 * @param posterns for every barrier, how far from its start its posterns are, in metres; null for what is no wall of Erice
	 */
	public record Plan(double[][] posterns) {
		public boolean wall(int barrier) {
			return barrier >= 0 && barrier < posterns.length && posterns[barrier] != null;
		}
	}

	/**
	 * A column of the wall.
	 *
	 * @param crest   the ground block of the natural terrain its top is measured from, plus its height: the highest block
	 * @param postern whether one walks through it
	 */
	public record Cell(int crest, boolean postern) {
	}

	private static volatile CityData cachedFor;
	private static volatile Plan cached;

	private EriceWalls() {
	}

	public static Plan of(CityData data, SeaWalls.Plan sea) {
		if (cachedFor != data) {
			synchronized (EriceWalls.class) {
				if (cachedFor != data) {
					cached = plan(data, sea);
					cachedFor = data;
				}
			}
		}
		return cached;
	}

	static Plan plan(CityData data, SeaWalls.Plan sea) {
		double[][] posterns = new double[data.barriers().size()][];
		for (int w = 0; w < posterns.length; w++) {
			Barrier b = data.barriers().get(w);
			if (b.kind() != BarrierKind.CITY_WALL || sea.rampart(w) || b.osmRef() == GATE
					|| TerrainModel.groundBlock(b.line().x(0) / 10.0, b.line().z(0) / 10.0) < MOUNTAIN) {
				continue;
			}
			List<Double> at = new ArrayList<>();
			for (Road r : data.roads()) {
				RoadKind k = r.kind();
				boolean walked = k == RoadKind.FOOTWAY || k == RoadKind.PATH || k == RoadKind.STEPS || k == RoadKind.TRACK;
				if (walked && r.line().minX <= b.line().maxX && r.line().maxX >= b.line().minX && r.line().minZ <= b.line().maxZ && r.line().maxZ >= b.line().minZ) {
					crossings(b.line(), r.line(), at);
				}
			}
			double length = b.line().lengthMetres();
			int n = length < 2 * END ? 0 : (int) Math.max(1, Math.floor(length / SPACING));
			for (int k = 0; k < n; k++) {
				double s = length * (k + 0.5) / n;
				if (at.stream().noneMatch(q -> Math.abs(q - s) < 12)) {
					at.add(s);
				}
			}
			posterns[w] = at.stream().mapToDouble(Double::doubleValue).toArray();
		}
		return new Plan(posterns);
	}

	/** Adds how far along {@code wall} another line crosses it, in metres. */
	private static void crossings(Polyline2 wall, Polyline2 other, List<Double> out) {
		double walked = 0;
		for (int i = 1; i < wall.size(); i++) {
			double ax = wall.x(i - 1) / 10.0, az = wall.z(i - 1) / 10.0, dx = wall.x(i) / 10.0 - ax, dz = wall.z(i) / 10.0 - az;
			double len = Math.hypot(dx, dz);
			for (int j = 1; j < other.size(); j++) {
				double px = other.x(j - 1) / 10.0, pz = other.z(j - 1) / 10.0, qx = other.x(j) / 10.0 - px, qz = other.z(j) / 10.0 - pz;
				double det = dx * qz - dz * qx;
				if (Math.abs(det) < 1e-9) {
					continue;
				}
				double t = ((px - ax) * qz - (pz - az) * qx) / det, u = ((px - ax) * dz - (pz - az) * dx) / det;
				if (t >= 0 && t <= 1 && u >= 0 && u <= 1) {
					out.add(walked + t * len);
				}
			}
			walked += len;
		}
	}

	/** The point {@code s} metres along a line. */
	private static double[] at(Polyline2 l, double s) {
		for (int i = 1; i < l.size(); i++) {
			double ax = l.x(i - 1) / 10.0, az = l.z(i - 1) / 10.0, dx = l.x(i) / 10.0 - ax, dz = l.z(i) / 10.0 - az, len = Math.hypot(dx, dz);
			if (s <= len || i == l.size() - 1) {
				double t = len < 1e-9 ? 0 : Math.clamp(s / len, 0.0, 1.0);
				return new double[] {ax + t * dx, az + t * dz};
			}
			s -= len;
		}
		return new double[] {l.x(0) / 10.0, l.z(0) / 10.0};
	}

	/** How far along the line the point nearest to the middle of column (x, z) is, in metres. */
	static double along(Polyline2 l, int x, int z) {
		double px = x + 0.5, pz = z + 0.5, best = Double.MAX_VALUE, found = 0, walked = 0;
		for (int i = 1; i < l.size(); i++) {
			double ax = l.x(i - 1) / 10.0, az = l.z(i - 1) / 10.0, dx = l.x(i) / 10.0 - ax, dz = l.z(i) / 10.0 - az, len2 = dx * dx + dz * dz;
			double t = len2 < 1e-9 ? 0 : Math.clamp(((px - ax) * dx + (pz - az) * dz) / len2, 0.0, 1.0);
			double d = Math.hypot(ax + t * dx - px, az + t * dz - pz), len = Math.sqrt(len2);
			if (d < best) {
				best = d;
				found = walked + t * len;
			}
			walked += len;
		}
		return found;
	}

	/** The wall at column (x, z) of barrier {@code w}. */
	public static Cell cell(CityData data, Plan plan, int w, int x, int z) {
		Polyline2 l = data.barriers().get(w).line();
		double s = along(l, x, z);
		// level across its thickness, and along it a smooth line that goes down with the mountain
		double ground = 0;
		for (int k = -2; k <= 2; k++) {
			double[] q = at(l, Math.max(0, s + 2.5 * k));
			ground += TerrainModel.groundBlock(q[0], q[1]);
		}
		int bite = CityHash.at((int) Math.floor(s / 4), w, 71) % 5;
		int crest = (int) Math.round(ground / 5) + HIGH - (bite == 0 ? 2 : bite == 1 ? 1 : 0);
		boolean postern = false;
		for (double p : plan.posterns()[w]) {
			postern |= Math.abs(p - s) <= 0.75;
		}
		return new Cell(crest, postern);
	}
}
