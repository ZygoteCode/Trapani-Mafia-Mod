package it.trapanimafia.events.processioni;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityEnums.Landmark;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.route.StreetRoute;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The way of a procession through the real streets, one after the other as its itinerary says (data/trapani_mafia/processioni/percorsi.json): where
 * it is so many blocks from the start, which way it looks there, where it rests. It begins and ends inside the church, so that a vara comes
 * out of the door and goes back in through it. Pure.
 */
public final class Percorso {
	/** A church of the itineraries by its name there. */
	private static final Map<String, Landmark> CHURCHES = Map.of("purgatorio", Landmark.CHIESA_PURGATORIO, "collegio", Landmark.CHIESA_COLLEGIO_GESUITI,
			"cattedrale", Landmark.CATTEDRALE_SAN_LORENZO, "santuario", Landmark.SANTUARIO_ANNUNZIATA);
	/** How far behind the door the way begins. */
	private static final double INSIDE = 5;

	/** The moment in which the vara of a guild goes by one of its shops: how far along the way, and where the shop is. */
	public record Saluto(double way, int x, int z) {
	}

	private final List<double[]> line;
	private final double[] at;
	/** How far along the way it rests, or -1. */
	private final double rest;
	private final List<String> streets;

	private Percorso(List<double[]> line, double rest, List<String> streets) {
		this.line = line;
		this.rest = rest;
		this.streets = streets;
		at = new double[line.size()];
		for (int i = 1; i < at.length; i++) {
			at[i] = at[i - 1] + Math.hypot(line.get(i)[0] - line.get(i - 1)[0], line.get(i)[1] - line.get(i - 1)[1]);
		}
	}

	// ------------------------------------------------------------------ reading

	private static JsonObject all;

	private static synchronized JsonObject all() {
		if (all == null) {
			try (InputStream in = Percorso.class.getResourceAsStream("/data/trapani_mafia/processioni/percorsi.json")) {
				all = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			} catch (IOException | NullPointerException e) {
				throw new IllegalStateException("percorsi.json", e);
			}
		}
		return all;
	}

	private static CityRepository.Loaded of;
	private static final Map<String, Percorso> KNOWN = new HashMap<>();

	/** The way with that name in the town as it is loaded, or null when one cannot go that way. */
	public static synchronized Percorso of(CityRepository.Loaded city, String name) {
		if (name.startsWith(PAESE)) {
			return paese(name.substring(PAESE.length()));
		}
		if (city != of) {
			of = city;
			KNOWN.clear();
		}
		if (!KNOWN.containsKey(name)) {
			KNOWN.put(name, read(city, name));
		}
		return KNOWN.get(name);
	}

	/** How the names of the ways of the towns begin: they are written as lines, found once on the map (FestaPaeseTest writes processioni/paesi.json). */
	static final String PAESE = "paese/";
	private static JsonObject towns;

	private static synchronized JsonObject towns() {
		if (towns == null) {
			try (InputStream in = Percorso.class.getResourceAsStream("/data/trapani_mafia/processioni/paesi.json")) {
				towns = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			} catch (IOException | NullPointerException e) {
				throw new IllegalStateException("processioni/paesi.json", e);
			}
		}
		return towns;
	}

	static boolean haPaese(String comune) {
		return towns().has(comune);
	}

	/** The way of the patron of a town. */
	public static synchronized Percorso paese(String comune) {
		String name = PAESE + comune;
		if (!TOWNS.containsKey(name) && haPaese(comune)) {
			List<double[]> line = new ArrayList<>();
			for (JsonElement p : towns().getAsJsonObject(comune).getAsJsonArray("linea")) {
				line.add(new double[] {p.getAsJsonArray().get(0).getAsDouble(), p.getAsJsonArray().get(1).getAsDouble()});
			}
			TOWNS.put(name, new Percorso(List.copyOf(line), -1, List.of()));
		}
		return TOWNS.get(name);
	}

	private static final Map<String, Percorso> TOWNS = new HashMap<>();

	/** Looks for the way of a town: out of its church, round the middle of the town and back; its points, or null. Any thread; slow. */
	public static List<double[]> trova(CityRepository.Loaded city, int[] church, int[] middle, int[] door) {
		List<double[]> best = null;
		double least = Double.MAX_VALUE;
		for (int radius : new int[] {110, 150, 190, 240}) {
			for (int turn = 0; turn < 6; turn++) {
				List<StreetRoute.Step> steps = new ArrayList<>();
				steps.add(StreetRoute.Step.at(door[0], door[1]));
				double first = Math.atan2(door[1] - middle[1], door[0] - middle[0]) + (turn - 2.5) * 0.22;
				for (int k = 1; k <= 3; k++) {
					double a = first + k * Math.PI / 2;
					steps.add(StreetRoute.Step.at((int) Math.round(middle[0] + Math.cos(a) * radius), (int) Math.round(middle[1] + Math.sin(a) * radius)));
				}
				steps.add(StreetRoute.Step.at(door[0], door[1]));
				StreetRoute.Way way = StreetRoute.follow(city.data(), city.index(), steps);
				if (way == null) {
					continue;
				}
				List<double[]> line = new ArrayList<>();
				double[] inside = inside(door, church);
				line.add(inside);
				line.add(new double[] {door[0] + 0.5, door[1] + 0.5});
				line.addAll(way.line());
				line.add(new double[] {door[0] + 0.5, door[1] + 0.5});
				line.add(inside);
				Percorso p = new Percorso(clean(line, null), -1, List.of());
				if (p.line.size() < 6) {
					continue;
				}
				// about eight hundred metres, without going over the same stones twice, nor up steps too steep for a vara
				double twice = 0, steep = 0;
				for (double w = 14; w < p.length() - 14; w += 6) {
					double[] a = p.point(w, 0), b = p.point(w + 6, 0);
					for (double o = w + 40; o < p.length() - 14; o += 6) {
						if (far(a, p.point(o, 0)) < 4) {
							twice += 6;
							break;
						}
					}
					steep += Math.max(0, Math.abs(it.trapanimafia.world.CityTerrain.streetY((int) a[0], (int) a[1]) - it.trapanimafia.world.CityTerrain.streetY((int) b[0], (int) b[1])) - 1) * 12;
				}
				double worth = Math.abs(p.length() - 800) + twice * 1.6 + steep;
				if (p.length() > 380 && p.length() < 1_500 && worth < least) {
					least = worth;
					best = p.line;
				}
			}
		}
		return best;
	}

	private static Percorso read(CityRepository.Loaded city, String name) {
		JsonObject entry = all().getAsJsonObject(name);
		return entry == null ? null : lungo(city, entry.getAsJsonArray("passi").asList().stream().map(JsonElement::getAsString).toList());
	}

	/** The way of who goes along some streets, written as those of the processions are: the names on the map, «@x,z» for a place; null when one cannot go that way. */
	public static Percorso lungo(CityRepository.Loaded city, List<String> passi) {
		List<StreetRoute.Step> steps = new ArrayList<>();
		List<String> streets = new ArrayList<>();
		int pause = -1;
		double[] from = null, to = null;
		for (String step : passi) {
			if (!step.startsWith("@")) {
				steps.add(StreetRoute.Step.street(step));
				streets.add(step);
				continue;
			}
			String place = step.substring(1).split(" ")[0];
			if (step.endsWith(" sosta")) {
				pause = steps.size();
			}
			Landmark church = CHURCHES.get(place);
			int[] p;
			if (church != null) {
				p = CityLocator.landmarkArrival(city, church);
				int[] middle = CityLocator.landmarkCentroid(city, church);
				if (p == null) {
					return null;
				}
				double[] inside = middle == null ? null : inside(p, middle);
				if (steps.isEmpty()) {
					from = inside;
				}
				to = inside;
			} else {
				p = new int[] {Integer.parseInt(place.split(",")[0]), Integer.parseInt(place.split(",")[1])};
				to = null;
			}
			steps.add(StreetRoute.Step.at(p[0], p[1]));
		}
		StreetRoute.Way way = StreetRoute.follow(city.data(), city.index(), steps);
		if (way == null) {
			return null;
		}
		List<double[]> line = new ArrayList<>();
		double before = 0;
		if (from != null) {
			line.add(from);
			int[] door = {steps.getFirst().x(), steps.getFirst().z()};
			line.add(new double[] {door[0] + 0.5, door[1] + 0.5});
			before = Math.hypot(from[0] - door[0] - 0.5, from[1] - door[1] - 0.5) + Math.hypot(door[0] + 0.5 - way.line().getFirst()[0], door[1] + 0.5 - way.line().getFirst()[1]);
		}
		line.addAll(way.line());
		if (to != null) {
			line.add(new double[] {steps.getLast().x() + 0.5, steps.getLast().z() + 0.5});
			line.add(to);
		}
		Percorso p = new Percorso(clean(line, pause < 0 ? null : new double[] {steps.get(pause).x(), steps.get(pause).z()}), -1, List.copyOf(streets));
		return pause < 0 || way.steps()[pause] < 0 ? p : new Percorso(p.line, p.nearest(steps.get(pause).x(), steps.get(pause).z(), before + way.steps()[pause]), p.streets);
	}

	/**
	 * The same way without the stretches walked up and at once back down, where a street is named whose beginning is enough: nobody turns a
	 * vara round in an alley, but where it has gone to rest. The corners that are less than a step apart become one.
	 */
	private static List<double[]> clean(List<double[]> line, double[] rest) {
		List<double[]> out = new ArrayList<>();
		for (double[] p : line) {
			if (!out.isEmpty() && far(out.getLast(), p) < 1.2) {
				continue;
			}
			while (out.size() > 1 && (rest == null || far(out.getLast(), rest) > 14) && back(out.get(out.size() - 2), out.getLast(), p)) {
				out.removeLast();
				if (far(out.getLast(), p) < 1.2) {
					break;
				}
			}
			if (far(out.isEmpty() ? new double[] {Double.MAX_VALUE, 0} : out.getLast(), p) >= 1.2) {
				out.add(p);
			}
		}
		return List.copyOf(out);
	}

	/** The same, for who writes the ways down. */
	public static List<double[]> pulita(List<double[]> line) {
		return clean(line, null);
	}

	private static double far(double[] a, double[] b) {
		return Math.hypot(a[0] - b[0], a[1] - b[1]);
	}

	/** Whether going from b to c one walks over the way from a to b again. */
	private static boolean back(double[] a, double[] b, double[] c) {
		double ux = b[0] - a[0], uz = b[1] - a[1], vx = c[0] - b[0], vz = c[1] - b[1], l = Math.hypot(ux, uz) * Math.hypot(vx, vz);
		return l > 0 && (ux * vx + uz * vz) / l < -0.985;
	}

	/** Where the way goes by a place, of the times it does the one nearest to a distance. */
	public double nearest(double x, double z, double about) {
		double best = Double.MAX_VALUE, where = -1;
		for (double w = 0; w <= length(); w += 1) {
			double[] p = point(w, 0);
			double d = Math.hypot(p[0] - x, p[1] - z) + Math.abs(w - about) * 0.05;
			if (d < best) {
				best = d;
				where = w;
			}
		}
		return where;
	}

	/** Some steps behind the door, towards the middle of the church. */
	private static double[] inside(int[] door, int[] middle) {
		double dx = middle[0] - door[0], dz = middle[1] - door[1], d = Math.max(1, Math.hypot(dx, dz));
		return new double[] {door[0] + 0.5 + dx / d * INSIDE, door[1] + 0.5 + dz / d * INSIDE};
	}

	/** The names of the ways that are written. */
	public static Collection<String> names() {
		return all().keySet().stream().filter(k -> !k.startsWith("_")).toList();
	}

	/** Where an itinerary comes from. */
	public static String source(String name) {
		return all().getAsJsonObject(name).get("fonte").getAsString();
	}

	// ------------------------------------------------------------------ along the way

	public double length() {
		return at[at.length - 1];
	}

	public double rest() {
		return rest;
	}

	/** The streets it goes along, in order. */
	public List<String> streets() {
		return streets;
	}

	private int leg(double way) {
		int lo = 0, hi = at.length - 2;
		while (lo < hi) {
			int mid = lo + hi + 1 >>> 1;
			if (at[mid] <= way) {
				lo = mid;
			} else {
				hi = mid - 1;
			}
		}
		return lo;
	}

	/** The point so many blocks from the start, shifted to the right of who walks. */
	public double[] point(double way, double right) {
		double w = Math.clamp(way, 0, length());
		int i = leg(w);
		double[] a = line.get(i), b = line.get(i + 1);
		double d = Math.max(1e-6, at[i + 1] - at[i]), t = (w - at[i]) / d, ux = (b[0] - a[0]) / d, uz = (b[1] - a[1]) / d;
		return new double[] {a[0] + (b[0] - a[0]) * t - uz * right, a[1] + (b[1] - a[1]) * t + ux * right};
	}

	/** The way a vara looks there, in the degrees of the game: between where its back is and where its front is. */
	public float yaw(double way) {
		double[] a = point(way - 2.2, 0), b = point(way + 2.2, 0);
		if (Math.hypot(b[0] - a[0], b[1] - a[1]) < 0.5) {
			a = point(way - 4, 0);
		}
		return (float) Math.toDegrees(Math.atan2(-(b[0] - a[0]), b[1] - a[1]));
	}

	/** The shops of a guild that the way goes by, in order, at most so many and well apart. */
	public List<Saluto> saluti(CityRepository.Loaded city, Collection<PoiKind> kinds, int most) {
		List<Saluto> out = new ArrayList<>();
		if (kinds.isEmpty()) {
			return out;
		}
		int n = Math.max(0, (int) Math.ceil((length() - 40) / 2.5)); // the way itself, looked at once and not once a shop
		double[] xs = new double[n], zs = new double[n];
		for (int k = 0; k < n; k++) {
			double[] c = point(20 + k * 2.5, 0);
			xs[k] = c[0];
			zs[k] = c[1];
		}
		for (Poi p : city.data().pois()) {
			if (!kinds.contains(p.kind())) {
				continue;
			}
			double best = 15, where = -1;
			for (int k = 0; k < n; k++) {
				double d = Math.abs(xs[k] - p.blockX()) > 15 ? 15 : Math.hypot(xs[k] - p.blockX(), zs[k] - p.blockZ());
				if (d < best) {
					best = d;
					where = 20 + k * 2.5;
				}
			}
			if (where >= 0) {
				out.add(new Saluto(where, p.blockX(), p.blockZ()));
			}
		}
		out.sort(Comparator.comparingDouble(Saluto::way));
		List<Saluto> apart = new ArrayList<>();
		for (Saluto s : out) {
			if (apart.isEmpty() || s.way - apart.getLast().way > 60) {
				apart.add(s);
			}
		}
		while (apart.size() > most) {
			apart.remove(apart.size() / 2);
		}
		return List.copyOf(apart);
	}
}
