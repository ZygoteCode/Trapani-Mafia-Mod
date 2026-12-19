package it.trapanimafia.world;

import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums.AreaKind;
import it.trapanimafia.world.city.CityEnums.Landmark;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Area;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Lot;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.city.CityFeatures.Road;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Finding places of Trapani by name and describing the place at a point: the streets with their house numbers, the
 * squares, the neighbourhoods and hamlets of the map. Pure functions of the dataset (unit-tested in
 * {@code CityPlacesTest}), shared by the {@code /trapani vai} command and the location HUD.
 */
public final class CityPlaces {
	/** Where to go: a label for the player, the block to stand on, the block to look at, a note (nearest number...). */
	public record Target(String label, int x, int z, int lookX, int lookZ, String note) {
	}

	/**
	 * What is at a point: the nearest street and house number, the neighbourhood, whether it is in the comune of
	 * Trapani, and the place (a monument, a named shop or building, a square, a garden...) with what kind of place it is
	 * (a translation key) and, for buildings, floors and height.
	 */
	public record Here(String street, String number, String quarter, boolean inComune, String place, String kindKey,
					   int levels, int height) {
	}

	private static final Pattern NUMBERED = Pattern.compile("^(.*?)[\\s,]+(\\d+\\s*[a-zA-Z]?(?:/\\s*[a-zA-Z0-9]+)?)$");
	private static final String[] PREFIXES = {"", "via ", "viale ", "corso ", "piazza ", "piazzale ", "largo ", "vicolo ", "lungomare ", "salita ",
			"discesa ", "traversa ", "contrada "};

	private static volatile CityData cachedFor;
	private static volatile Map<String, List<String>> namesByKind = Map.of();
	/** Total length of the streets with each name (the longer, the more likely the one meant). */
	private static volatile Map<String, Double> lengths = Map.of();

	private CityPlaces() {
	}

	/** Lower case, no accents, no apostrophes, single spaces: "Via dell'Àncora " -> "via dell ancora". */
	public static String norm(String s) {
		String n = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
		return n.toLowerCase(Locale.ROOT).replace('’', ' ').replace('\'', ' ').replace('.', ' ').replaceAll("\\s+", " ").trim();
	}

	// ------------------------------------------------------------------ names

	/** Street names, square names and neighbourhood names of the map, for suggestions. */
	public static List<String> names(CityRepository.Loaded city, String kind) {
		ensureNames(city);
		return namesByKind.getOrDefault(kind, List.of());
	}

	private static void ensureNames(CityRepository.Loaded city) {
		CityData data = city.data();
		if (cachedFor == data) {
			return;
		}
		synchronized (CityPlaces.class) {
			if (cachedFor == data) {
				return;
			}
			TreeSet<String> streets = new TreeSet<>(), squares = new TreeSet<>(), quarters = new TreeSet<>();
			Map<String, Double> len = new HashMap<>();
			for (Road r : data.roads()) {
				String n = data.string(r.name());
				if (n != null && !n.isBlank()) {
					(norm(n).startsWith("piazza") || norm(n).startsWith("largo") ? squares : streets).add(n);
					len.merge(n, r.line().lengthMetres(), Double::sum);
				}
			}
			lengths = Map.copyOf(len);
			for (Area a : data.areas()) {
				String n = data.string(a.name());
				if (n != null && (a.kind() == AreaKind.PEDESTRIAN || norm(n).startsWith("piazza") || norm(n).startsWith("largo"))) {
					squares.add(n);
				}
			}
			for (Poi p : data.pois()) {
				String n = data.string(p.name());
				if (p.kind() == PoiKind.QUARTIERE && n != null) {
					quarters.add(n);
				}
			}
			Map<String, List<String>> m = new HashMap<>();
			m.put("via", List.copyOf(streets));
			m.put("piazza", List.copyOf(squares));
			m.put("quartiere", List.copyOf(quarters));
			namesByKind = m;
			cachedFor = data;
		}
	}

	/** The best name among {@code names} for what the player typed ("fardella" finds "Via Giovanbattista Fardella"). */
	static String best(List<String> names, String query) {
		List<String> c = candidates(names, query);
		return c.isEmpty() ? null : c.getFirst();
	}

	/**
	 * Every name that matches what was typed as well as the best one does, the most important first: the longest
	 * street (the main avenue rather than a lane with the same surname), then the shortest name.
	 */
	static List<String> candidates(List<String> names, String query) {
		String q = norm(query);
		List<String> out = new ArrayList<>();
		if (q.isEmpty()) {
			return out;
		}
		int bestScore = Integer.MAX_VALUE;
		String[] words = q.split(" ");
		for (String name : names) {
			int score = score(norm(name), q, words);
			if (score < 0 || score > bestScore) {
				continue;
			}
			if (score < bestScore) {
				bestScore = score;
				out.clear();
			}
			out.add(name);
		}
		Map<String, Double> len = lengths;
		out.sort(Comparator.comparingDouble((String n) -> -len.getOrDefault(n, 0.0)).thenComparingInt(String::length).thenComparing(n -> n));
		return out;
	}

	/** How well a normalised name matches (0 best), or -1. */
	private static int score(String n, String q, String[] words) {
		int score;
		if (n.equals(q)) {
			score = 0;
		} else if (prefixed(n, q)) {
			score = 1;
		} else if (n.startsWith(q)) {
			score = 2;
		} else if (n.endsWith(" " + q)) {
			score = 3;
		} else if (allWords(n, words)) {
			score = 4;
		} else {
			score = -1;
		}
		return score;
	}

	private static boolean prefixed(String name, String q) {
		for (String p : PREFIXES) {
			if (!p.isEmpty() && name.equals(p + q)) {
				return true;
			}
		}
		return false;
	}

	private static boolean allWords(String name, String[] words) {
		for (String w : words) {
			if (!(" " + name + " ").contains(" " + w)) {
				return false;
			}
		}
		return true;
	}

	// ------------------------------------------------------------------ targets

	/**
	 * A street, optionally with a house number at the end ("Fardella 159", "corso vittorio emanuele, 12"): the door of
	 * that number, or of the nearest number of the same street, or the middle of the street. Streets with the same
	 * name in other towns lose to the one of Trapani.
	 */
	public static Target street(CityRepository.Loaded city, String query) {
		String name = query.trim(), number = null;
		Matcher m = NUMBERED.matcher(name);
		if (m.matches()) {
			name = m.group(1);
			number = m.group(2).replaceAll("\\s", "");
		}
		List<String> all = new ArrayList<>(names(city, "via"));
		all.addAll(names(city, "piazza"));
		List<String> matching = candidates(all, name);
		if (matching.isEmpty()) {
			return null;
		}
		String found = matching.getFirst();
		int[] centre = home(city);
		if (number != null) {
			// among streets with the same surname, the one that has this house number
			for (String candidate : matching) {
				Target door = door(city, candidate, number, centre);
				if (door != null && door.note().isEmpty()) {
					return door;
				}
			}
			Target door = door(city, found, number, centre);
			if (door != null) {
				return door;
			}
		}
		int[] mid = city.streetMidpointNear(found, centre[0], centre[1], 2500);
		if (mid == null) {
			mid = city.streetMidpoint(found);
		}
		return mid == null ? null : new Target(found, mid[0], mid[1], mid[0], mid[1], number == null ? "" : "no_number");
	}

	/** The middle of the comune of Trapani (the Corso), to prefer its streets over namesakes in other towns. */
	static int[] home(CityRepository.Loaded city) {
		int[] corso = city.streetMidpoint("Corso Vittorio Emanuele");
		return corso == null ? new int[]{0, 0} : corso;
	}

	/** The door with that house number on that street (the nearest number if it does not exist). */
	static Target door(CityRepository.Loaded city, String street, String number, int[] centre) {
		CityData data = city.data();
		String wanted = norm(number);
		int wantedValue = leadingInt(wanted);
		Target exact = null, near = null;
		double exactD = Double.MAX_VALUE;
		int nearDelta = Integer.MAX_VALUE;
		double nearD = Double.MAX_VALUE;
		for (Building b : data.buildings()) {
			for (Lot l : b.lots()) {
				if (l.doorX() == Integer.MIN_VALUE) {
					continue;
				}
				String s = data.string(l.street() >= 0 ? l.street() : b.street());
				String n = data.string(l.houseNumber() >= 0 ? l.houseNumber() : b.houseNumber());
				if (s == null || n == null || !s.equals(street)) {
					continue;
				}
				double d = Math.hypot(l.doorX() - centre[0], l.doorZ() - centre[1]);
				String nn = norm(n).replace(" ", "");
				if (nn.equals(wanted.replace(" ", "")) && d < exactD) {
					exactD = d;
					exact = new Target(street + " " + n, l.doorX(), l.doorZ(), l.doorX(), l.doorZ(), "");
				}
				int v = leadingInt(nn);
				if (v >= 0 && wantedValue >= 0) {
					int delta = Math.abs(v - wantedValue);
					if (delta < nearDelta || (delta == nearDelta && d < nearD)) {
						nearDelta = delta;
						nearD = d;
						near = new Target(street + " " + n, l.doorX(), l.doorZ(), l.doorX(), l.doorZ(), "nearest");
					}
				}
			}
		}
		return exact != null ? exact : near;
	}

	private static int leadingInt(String s) {
		int i = 0;
		while (i < s.length() && Character.isDigit(s.charAt(i))) {
			i++;
		}
		return i == 0 ? -1 : Integer.parseInt(s.substring(0, Math.min(i, 9)));
	}

	/** A square (or a named pedestrian area): its centre. */
	public static Target square(CityRepository.Loaded city, String query) {
		String found = best(names(city, "piazza"), query);
		if (found == null) {
			return null;
		}
		CityData data = city.data();
		int[] centre = home(city);
		int[] best = null;
		double bestD = Double.MAX_VALUE;
		for (Area a : data.areas()) {
			if (found.equals(data.string(a.name()))) {
				double[] c = a.shape().centroid();
				int x = (int) Math.floor(c[0] / 10.0), z = (int) Math.floor(c[1] / 10.0);
				double d = Math.hypot(x - centre[0], z - centre[1]);
				if (d < bestD) {
					bestD = d;
					best = new int[]{x, z};
				}
			}
		}
		if (best == null) {
			best = city.streetMidpointNear(found, centre[0], centre[1], 2500);
		}
		return best == null ? null : new Target(found, best[0], best[1], best[0], best[1], "");
	}

	/**
	 * The comune a hamlet outside Trapani belongs to, as docs/studi/PROVINCIA_AGRO_ERICINO.md lists them: since 2021 the hamlets of the south are the comune of
	 * Misiliscemi (docs/studi/TRAPANI.md, 3). Null where the study does not say.
	 */
	public static String comuneOf(String quarter) {
		return quarter == null ? null : COMUNI.get(quarter);
	}

	private static final java.util.Map<String, String> COMUNI = comuni();

	private static java.util.Map<String, String> comuni() {
		java.util.Map<String, String> out = new java.util.HashMap<>();
		for (String q : List.of("Fontanasalsa", "Guarrato", "Locogrande", "Marausa", "Palma", "Pietretagliate", "Rilievo", "Salinagrande", "Birgi")) {
			out.put(q, "Misiliscemi");
		}
		for (String q : List.of("Erice", "Casa Santa", "Napola", "Pizzolungo", "Rigaletta", "San Cusumano", "Torretta", "Ballata", "Crocefissello", "Raganzili", "Trentapiedi",
				"San Giuliano", "Mokarta", "Argenteria", "Specchia", "Quartana", "Adragna", "Martogna")) {
			out.put(q, "Erice");
		}
		for (String q : List.of("Valderice", "Bonagia", "Casalbianco", "Chiesanuova", "Crocci", "Crocevie", "Cubastacca", "Fico", "Misericordia", "Ragosia", "Sant'Andrea",
				"San Marco", "Santa Croce", "Paparella")) {
			out.put(q, "Valderice");
		}
		for (String q : List.of("Paceco", "Dattilo", "Nubia")) {
			out.put(q, "Paceco");
		}
		return java.util.Map.copyOf(out);
	}

	/** A neighbourhood, hamlet or town of the map (OSM place nodes). */
	public static Target quarter(CityRepository.Loaded city, String query) {
		String found = best(names(city, "quartiere"), query);
		if (found == null) {
			return null;
		}
		CityData data = city.data();
		for (Poi p : data.pois()) {
			if (p.kind() == PoiKind.QUARTIERE && found.equals(data.string(p.name()))) {
				return new Target(found, p.blockX(), p.blockZ(), p.blockX(), p.blockZ(), "");
			}
		}
		return null;
	}

	// ------------------------------------------------------------------ what is here

	/** The place at (x, z), for the location HUD. */
	public static Here describe(CityRepository.Loaded city, double x, double z) {
		return describe(city, x, z, 0, 0);
	}

	/**
	 * The place at (x, z); standing in the street, the building up to six blocks ahead in the direction (fx, fz) the
	 * player looks (the facade in front of you rather than "residential area").
	 */
	public static Here describe(CityRepository.Loaded city, double x, double z, double fx, double fz) {
		CityData data = city.data();
		int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
		CityLocator.StreetHit hit = CityLocator.nearestStreet(city, x, z, 40);
		String street = hit == null ? null : hit.name();
		String number = street == null ? null : nearestNumber(city, street, bx, bz, 24);
		boolean inComune = data.comune() != null && data.comune().containsBlock(bx, bz);
		String quarter = nearestQuarter(city, bx, bz);
		// the place: a monument or named building, a named shop or office, a named area
		String place = null, kind = null;
		int levels = 0, height = 0;
		int b = CityLocator.buildingAt(city, bx, bz);
		double fl = Math.hypot(fx, fz);
		for (double d = 1.2; b < 0 && fl > 1e-6 && d <= 6.2; d += 1.0) {
			b = CityLocator.buildingAt(city, (int) Math.floor(x + fx / fl * d), (int) Math.floor(z + fz / fl * d));
		}
		Building building = b >= 0 ? data.buildings().get(b) : null;
		if (building != null && building.landmark() != Landmark.NONE) {
			place = null;
			kind = "trapani_mafia.landmark." + building.landmark().name().toLowerCase(Locale.ROOT);
			levels = building.levels();
			height = building.height();
		} else {
			Poi poi = nearestNamedPoi(city, bx, bz, building != null ? 10 : 6);
			if (poi != null) {
				place = data.string(poi.name());
				kind = "trapani_mafia.poi." + poi.kind().name().toLowerCase(Locale.ROOT);
			} else if (building != null) {
				place = data.string(building.name());
				kind = "trapani_mafia.buildingkind." + building.kind().name().toLowerCase(Locale.ROOT);
				levels = building.levels();
				height = building.height();
			} else {
				Area area = areaAt(city, bx, bz);
				if (area != null) {
					place = data.string(area.name());
					kind = "trapani_mafia.area." + area.kind().name().toLowerCase(Locale.ROOT);
				}
			}
		}
		return new Here(street, number, quarter, inComune, place, kind, levels, height);
	}

	static String nearestNumber(CityRepository.Loaded city, String street, int x, int z, int max) {
		CityData data = city.data();
		String best = null;
		double bestD = max;
		for (int bi : city.index().buildings(x - max, z - max, x + max, z + max)) {
			Building b = data.buildings().get(bi);
			for (Lot l : b.lots()) {
				if (l.doorX() == Integer.MIN_VALUE) {
					continue;
				}
				String s = data.string(l.street() >= 0 ? l.street() : b.street());
				String n = data.string(l.houseNumber() >= 0 ? l.houseNumber() : b.houseNumber());
				if (n == null || n.isBlank() || !street.equals(s)) {
					continue;
				}
				double d = Math.hypot(l.doorX() - x, l.doorZ() - z);
				if (d < bestD) {
					bestD = d;
					best = n;
				}
			}
		}
		return best;
	}

	static String nearestQuarter(CityRepository.Loaded city, int x, int z) {
		Poi p = nearestQuarterPoi(city, x, z);
		return p == null ? null : city.data().string(p.name());
	}

	/** The named place (quarter, hamlet, town) the location HUD shows for (x, z), within 1,400 blocks, or null. */
	public static Poi nearestQuarterPoi(CityRepository.Loaded city, int x, int z) {
		CityData data = city.data();
		Poi best = null;
		double bestD = 1400;
		for (int pi : city.index().pois(x - 1400, z - 1400, x + 1400, z + 1400)) {
			Poi p = data.pois().get(pi);
			if (p.kind() != PoiKind.QUARTIERE) {
				continue;
			}
			double d = Math.hypot(p.blockX() - x, p.blockZ() - z);
			if (d < bestD) {
				bestD = d;
				best = p;
			}
		}
		return best;
	}

	private static Poi nearestNamedPoi(CityRepository.Loaded city, int x, int z, int max) {
		CityData data = city.data();
		Poi best = null;
		double bestD = max;
		for (int pi : city.index().pois(x - max, z - max, x + max, z + max)) {
			Poi p = data.pois().get(pi);
			String n = data.string(p.name());
			if (n == null || n.isBlank() || p.kind() == PoiKind.QUARTIERE || p.kind() == PoiKind.BENCH || p.kind() == PoiKind.CROSSING
					|| p.kind() == PoiKind.TRAFFIC_SIGNALS || p.kind() == PoiKind.BUS_STOP) {
				continue;
			}
			double d = Math.hypot(p.blockX() - x, p.blockZ() - z);
			if (d < bestD) {
				bestD = d;
				best = p;
			}
		}
		return best;
	}

	private static Area areaAt(CityRepository.Loaded city, int x, int z) {
		CityData data = city.data();
		Area best = null;
		for (int ai : city.index().areas(x - 1, z - 1, x + 1, z + 1)) {
			Area a = data.areas().get(ai);
			if (!a.shape().containsBlock(x, z)) {
				continue;
			}
			// a named area wins; among unnamed ones the most specific (water, squares, gardens over land use)
			if (best == null || (data.string(a.name()) != null && data.string(best.name()) == null)
					|| (data.string(a.name()) == null) == (data.string(best.name()) == null) && a.kind().ordinal() > best.kind().ordinal()) {
				best = a;
			}
		}
		return best;
	}

	/** Sorted by name, the candidates that contain what was typed (for the command suggestions). */
	public static List<String> suggest(CityRepository.Loaded city, String kind, String typed, int max) {
		String q = norm(typed);
		List<String> out = new ArrayList<>();
		for (String n : names(city, kind)) {
			if (q.isEmpty() || norm(n).contains(q)) {
				out.add(n);
			}
		}
		out.sort(Comparator.comparing((String n) -> !norm(n).startsWith(q) && !prefixedStart(norm(n), q)).thenComparing(n -> n));
		return out.size() > max ? out.subList(0, max) : out;
	}

	private static boolean prefixedStart(String n, String q) {
		for (String p : PREFIXES) {
			if (!p.isEmpty() && n.startsWith(p + q)) {
				return true;
			}
		}
		return false;
	}
}
