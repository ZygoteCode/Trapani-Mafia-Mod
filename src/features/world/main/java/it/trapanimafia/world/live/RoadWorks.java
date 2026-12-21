package it.trapanimafia.world.live;

import it.trapanimafia.core.DailyEvents;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.Polyline2;
import it.trapanimafia.world.route.Closures;
import it.trapanimafia.world.signals.Premises;
import it.trapanimafia.world.signals.Premises.Spot;

import java.util.ArrayList;
import java.util.List;

/**
 * The road works of some days (NC-19): the carriageway of Via Fardella that goes towards the Annunziata closed for a block, between Via
 * Nicolò Burgio and Via Giuseppe Ferro. Barriers with their lamps at the two ends, the sign, the cones, the heaps of earth, and the
 * men who work there; the cars, the buses and the taxis go round by the streets beside it ({@link Closures}), and so does the
 * navigator of who drives.
 */
public final class RoadWorks {
	/** The carriageway in OpenStreetMap, and the two crossings the stretch is between, in blocks. */
	private static final long STREET = 563264801L;
	private static final double WEST_X = 1032.7, WEST_Z = -170.7, EAST_X = 1107.9, EAST_Z = -179.5;
	public static final double FROM = 6.6, TO = 18.6;

	/** The stretch and the line down its middle: where it begins, its direction, how long it is. */
	private record Site(CityData data, Closures.Stretch stretch, double x, double z, double ux, double uz, double length, double half) {
		/** The column {@code s} blocks along the stretch and {@code t} to the right of its middle. */
		int[] at(double s, double t) {
			return new int[] {(int) Math.floor(x + ux * s - uz * t), (int) Math.floor(z + uz * s + ux * t)};
		}
	}

	private static volatile Site site;

	private RoadWorks() {
	}

	public static void register() {
		SetUps.register(RoadWorks::setUps);
		Premises.open(RoadWorks::at);
	}

	private static Site site() {
		CityRepository.Loaded city = CityRepository.get();
		if (city == null) {
			return null;
		}
		Site s = site;
		if (s == null || s.data != city.data()) {
			site = s = read(city.data());
		}
		return s;
	}

	private static Site read(CityData data) {
		for (int r = 0; r < data.roads().size(); r++) {
			if (data.roads().get(r).osmRef() != STREET) {
				continue;
			}
			Polyline2 l = data.roads().get(r).line();
			int a = nearest(l, WEST_X, WEST_Z), b = nearest(l, EAST_X, EAST_Z), from = Math.min(a, b), to = Math.max(a, b);
			if (from == to) {
				return null;
			}
			double x = l.x(from) / 10.0, z = l.z(from) / 10.0, dx = l.x(to) / 10.0 - x, dz = l.z(to) / 10.0 - z, length = Math.hypot(dx, dz);
			return new Site(data, new Closures.Stretch(r, from, to), x, z, dx / length, dz / length, length, data.roads().get(r).widthDm() / 20.0);
		}
		return null;
	}

	private static int nearest(Polyline2 l, double x, double z) {
		int best = 0;
		for (int v = 1; v < l.size(); v++) {
			if (Math.hypot(l.x(v) / 10.0 - x, l.z(v) / 10.0 - z) < Math.hypot(l.x(best) / 10.0 - x, l.z(best) / 10.0 - z)) {
				best = v;
			}
		}
		return best;
	}

	/** Whether the street is closed at a moment. */
	public static boolean on(long day, double hour) {
		return DailyEvents.of(day) == DailyEvents.Event.LAVORI && hour >= FROM && hour < TO;
	}

	/** Once a second, on both sides: closes the stretch when it is time, and opens it again. */
	public static void update(long day, double hour) {
		Site s = on(day, hour) ? site() : null;
		Closures.shut(s == null ? null : s.stretch);
	}

	/** Whether a place is in the site, or at its edge: no car is parked there that day. */
	public static boolean covers(long day, double x, double z) {
		if (SensiAlternati.covers(day, x, z)) {
			return true;
		}
		if (DailyEvents.of(day) != DailyEvents.Event.LAVORI) {
			return false;
		}
		Site s = site();
		if (s == null) {
			return false;
		}
		double along = (x - s.x) * s.ux + (z - s.z) * s.uz, off = Math.abs((z - s.z) * s.ux - (x - s.x) * s.uz);
		return along > -4 && along < s.length + 4 && off < s.half + 3;
	}

	/** The middle of the site, {x, z}; null without the data. */
	public static int[] middle() {
		Site s = site();
		return s == null ? null : s.at(s.length / 2, 0);
	}

	/** The side of the blocks one looks at going along the stretch. */
	private static int way(Site s) {
		return Math.abs(s.ux) > Math.abs(s.uz) ? s.ux > 0 ? 1 : 3 : s.uz > 0 ? 2 : 0;
	}

	private static List<SetUps.SetUp> setUps(long day) {
		Site s = DailyEvents.of(day) == DailyEvents.Event.LAVORI ? site() : null;
		if (s == null) {
			return List.of();
		}
		List<SetUps.SetUp> out = new ArrayList<>();
		int ahead = way(s), back = ahead + 2 & 3;
		// the barriers across the two ends, looking at who comes; a long one runs to the right of who stands behind it
		for (int end = 0; end < 2; end++) {
			int looks = end == 0 ? back : ahead, r = Fair.right(looks);
			double at = end == 0 ? 5 : s.length - 5, side = end == 0 ? s.half : -s.half;
			int[] first = s.at(at, side);
			for (int k = 0; k * 2 < s.half * 2; k++) {
				piece(out, "transenna", first[0] + Fair.dx(r) * 2 * k, first[1] + Fair.dz(r) * 2 * k, looks);
			}
			piece(out, "cartello_lavori", s.at(end == 0 ? 3 : s.length - 3, end == 0 ? s.half - 0.6 : -s.half + 0.6), looks);
		}
		for (double at = 11; at < s.length - 9; at += 6) {
			piece(out, "cono_stradale", s.at(at, -s.half + 0.8), ahead);
		}
		// the heaps of earth beside the hole that is being filled, and a barrier along them
		double middle = s.length / 2;
		for (double at : new double[] {middle - 7, middle - 5, middle + 2, middle + 4}) {
			piece(out, "cumulo_terra", s.at(at, 1.6), ahead);
		}
		int along = ahead + 3 & 3;
		for (int k = -2; k <= 1; k++) {
			piece(out, "transenna", s.at(middle + k * 3, -0.9), along);
		}
		piece(out, "cartello_lavori", s.at(middle - 14, 0), back);
		return out;
	}

	private static void piece(List<SetUps.SetUp> out, String id, int[] at, int way) {
		piece(out, id, at[0], at[1], way);
	}

	private static void piece(List<SetUps.SetUp> out, String id, int x, int z, int way) {
		out.add(new SetUps.SetUp("lavori/" + out.size(), x, z, FROM - 0.3 + out.size() * 0.02, TO + out.size() * 0.01,
				() -> new Pieces().add(id, x, CityTerrain.streetY(x, z) + 1, z, way).blocks()));
	}

	/** The men at work, known by the middle of the site: round the heaps, each looking at what the others do. */
	private static Premises.Place at(int x, int z) {
		Site s = site();
		if (s == null) {
			return null;
		}
		int[] middle = s.at(s.length / 2, 0);
		if (x != middle[0] || z != middle[1]) {
			return null;
		}
		List<Spot> posts = new ArrayList<>();
		for (double[] p : new double[][] {{-6, 0.3, 0}, {-3.2, 1.6, 3}, {0, 1.4, 1}, {3, 0.3, 2}, {6.2, 1.8, 3}}) {
			int[] c = s.at(s.length / 2 + p[0], p[1]);
			posts.add(new Spot(c[0], CityTerrain.streetY(c[0], c[1]) + 1, c[1], (int) p[2], false));
		}
		return new Premises.Place(0, posts, List.of());
	}
}
