package it.trapanimafia.world;

import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums.RoadKind;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.city.Polygon2;
import it.trapanimafia.world.city.Polyline2;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Where the main roads leave the comune of Trapani: the gates towards the rest of the province. For every road of
 * the main network that crosses the municipal boundary, the first point outside it; crossings close to each other
 * (dual carriageways, slip roads, a road running along the boundary) count once, keeping the bigger road. Pure,
 * computed from the city data; unit-tested in {@code CityExitsTest}.
 */
public final class CityExits {
	/** Roads that lead out of town. */
	static final Set<RoadKind> MAIN = EnumSet.of(RoadKind.MOTORWAY, RoadKind.TRUNK, RoadKind.PRIMARY, RoadKind.SECONDARY, RoadKind.TERTIARY);
	/** Crossings closer than this (blocks) are the same gate. */
	static final int MERGE = 250;

	/**
	 * A gate: the road's name ("" when the data has none), the first point of the road outside the comune (x, z), the
	 * last one inside it (inX, inZ), the kind of road.
	 */
	public record Exit(String road, int x, int z, int inX, int inZ, RoadKind kind) {
	}

	private static volatile CityData cachedFor;
	private static volatile List<Exit> cached = List.of();

	private CityExits() {
	}

	/** The gates of this dataset, computed once. */
	public static List<Exit> cached(CityData data) {
		if (cachedFor != data) {
			cached = of(data);
			cachedFor = data;
		}
		return cached;
	}

	public static List<Exit> of(CityData data) {
		Polygon2 comune = data.comune();
		if (comune == null) {
			return List.of();
		}
		List<Exit> raw = new ArrayList<>();
		for (Road r : data.roads()) {
			if (!MAIN.contains(r.kind())) {
				continue;
			}
			Polyline2 l = r.line();
			if (l.size() < 2) {
				continue;
			}
			boolean wasIn = comune.contains(l.x(0), l.z(0));
			for (int i = 1; i < l.size(); i++) {
				boolean in = comune.contains(l.x(i), l.z(i));
				if (in != wasIn) {
					int out = in ? i - 1 : i, inside = in ? i : i - 1;
					String name = data.string(r.name());
					Exit e = new Exit(name == null ? "" : name, Math.floorDiv(l.x(out), 10), Math.floorDiv(l.z(out), 10),
							Math.floorDiv(l.x(inside), 10), Math.floorDiv(l.z(inside), 10), r.kind());
					if (data.inRegion(e.x(), e.z()) && data.inRegion(e.inX(), e.inZ())) {
						raw.add(e);
					}
				}
				wasIn = in;
			}
		}
		// bigger roads first, so that a gate keeps the name of its most important road
		raw.sort((a, b) -> a.kind().ordinal() != b.kind().ordinal() ? Integer.compare(a.kind().ordinal(), b.kind().ordinal())
				: Boolean.compare(a.road().isEmpty(), b.road().isEmpty()));
		List<Exit> out = new ArrayList<>();
		for (Exit e : raw) {
			boolean near = false;
			for (Exit kept : out) {
				if (Math.hypot(kept.x() - e.x(), kept.z() - e.z()) < MERGE) {
					near = true;
					break;
				}
			}
			if (!near) {
				out.add(e);
			}
		}
		return List.copyOf(out);
	}

	/**
	 * The gate most in the direction (dx, dz) seen from (cx, cz): the one whose bearing is closest to it, the
	 * bigger road winning between gates in almost the same direction. Null if there are none.
	 */
	public static Exit toward(List<Exit> exits, double cx, double cz, double dx, double dz) {
		Exit best = null;
		double bestScore = -Double.MAX_VALUE;
		for (Exit e : exits) {
			double score = score(e, cx, cz, dx, dz);
			if (score > bestScore) {
				bestScore = score;
				best = e;
			}
		}
		return bestScore == -Double.MAX_VALUE ? null : best;
	}

	/** How well a gate faces the direction (dx, dz) seen from (cx, cz): the cosine of the angle, a bigger road worth a little more. */
	public static double score(Exit e, double cx, double cz, double dx, double dz) {
		double ex = e.x() - cx, ez = e.z() - cz, el = Math.hypot(ex, ez), len = Math.hypot(dx, dz);
		if (el == 0 || len == 0) {
			return -Double.MAX_VALUE;
		}
		return (ex * dx + ez * dz) / (el * len) - 0.02 * e.kind().ordinal();
	}
}
