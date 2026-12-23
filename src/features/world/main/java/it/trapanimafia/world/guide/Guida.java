package it.trapanimafia.world.guide;

import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityPlaces;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Lot;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.gen.Houses;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.UnaryOperator;

/**
 * The guide of the town (NC-96): what there is near here, and finding anything by name as one types it, accents and prefixes
 * forgiven: the places of the Atlante, the streets with their numbers, the squares, the quarters, the shops and the offices, also
 * by what they are ("farmacia"). Pure functions of the dataset; the phone and {@code /trapani vai posto} use them.
 */
public final class Guida {
	/** The lists of the guide. */
	public enum Category {
		METE(0xC79A3B), MANGIARE(0xC4632E), BOTTEGHE(0x8A5FA8), SALUTE(0x3FA35B), UFFICI(0x4A6FA5), FERMATE(0x3D6FB5), DORMIRE(0x9A7B52);

		public final int colour;

		Category(int colour) {
			this.colour = colour;
		}

		public String key() {
			return "trapani_mafia.guida." + name().toLowerCase(Locale.ROOT);
		}

		/** The list a kind of place belongs to, or null. */
		public static Category of(PoiKind kind) {
			return switch (kind) {
				case BAR, CAFE, RESTAURANT, FAST_FOOD, ICE_CREAM, PUB, PASTRY -> MANGIARE;
				case BAKERY, FISHMONGER, BUTCHER, GREENGROCER, SUPERMARKET, CONVENIENCE, TOBACCO, CLOTHES, SHOES, HAIRDRESSER, BEAUTY, HARDWARE, ELECTRONICS, BOOKS, NEWSAGENT,
						JEWELRY, FURNITURE, CAR_REPAIR, CAR_DEALER, BICYCLE, FLORIST, GIFT, OPTICIAN, LAUNDRY, WINE, DELI, SHOP_OTHER, CRAFT, MARKETPLACE -> BOTTEGHE;
				case PHARMACY, HOSPITAL, CLINIC, DOCTORS, DENTIST -> SALUTE;
				case BANK, ATM, POST_OFFICE, POLICE, FIRE_STATION, TOWNHALL, COURTHOUSE, LIBRARY, OFFICE, LAWYER, NOTARY, SCHOOL, UNIVERSITY, ESTATE_AGENT, TRAVEL_AGENCY -> UFFICI;
				case BUS_STOP, BUS_STATION, FERRY_TERMINAL, TRAIN_STATION, FUEL -> FERMATE;
				case HOTEL, GUEST_HOUSE -> DORMIRE;
				default -> null;
			};
		}
	}

	/**
	 * Something found.
	 *
	 * @param id      what the favourites remember: "meta:colombaia", "posto:123", "via:Via Torrearsa", "civico:Via Torrearsa 12"...
	 * @param name    its name, or null: then it is called by what it is
	 * @param kindKey what it is, as a translation key
	 * @param poi     the kind of place, or null
	 * @param meta    its page in the Atlante, or null
	 * @param x       where one walks to
	 */
	public record Found(String id, String name, String kindKey, PoiKind poi, Atlante.Meta meta, int colour, int x, int z) {
		public double distance(double px, double pz) {
			return Math.hypot(x + 0.5 - px, z + 0.5 - pz);
		}

		/** The number the place has on the map, or 0. */
		public long ref() {
			return id.startsWith("posto:") ? Long.parseLong(id.substring(6)) : 0;
		}

		/** The command that takes there who may be taken. */
		public String command() {
			int colon = id.indexOf(':');
			String what = id.substring(colon + 1);
			return "trapani vai " + switch (id.substring(0, colon)) {
				case "civico" -> "via";
				default -> id.substring(0, colon);
			} + " " + what;
		}
	}

	private Guida() {
	}

	// ------------------------------------------------------------------ one by one

	public static Found of(Atlante.Meta m, String language) {
		return new Found("meta:" + m.id(), m.name(language), m.kind().key(), null, m, m.kind().colour, m.x(), m.z());
	}

	public static Found of(CityRepository.Loaded city, Poi p) {
		Category c = Category.of(p.kind());
		int[] at = door(city, p);
		return new Found("posto:" + p.osmRef(), city.data().string(p.name()), "trapani_mafia.poi." + p.kind().name().toLowerCase(Locale.ROOT), p.kind(), null,
				c == null ? 0x8A8F98 : c.colour, at[0], at[1]);
	}

	/** A town or a hamlet of the province: {@code paese:salemi}, {@code paese:Marausa Lido}; null when there is none with that name. */
	public static Found paese(String what) {
		for (var c : it.trapanimafia.core.provincia.Comuni.all()) {
			if (c.id().equals(what) || CityPlaces.norm(c.nome()).equals(CityPlaces.norm(what))) {
				var at = it.trapanimafia.core.provincia.Mappa.get().confini(c.istat());
				return new Found("paese:" + c.id(), c.nome(), "trapani_mafia.guida.comune", null, null, 0x2F6B4F, at.x(), at.z());
			}
		}
		for (var l : it.trapanimafia.core.provincia.Mappa.get().localita) {
			if (CityPlaces.norm(l.nome()).equals(CityPlaces.norm(what))) {
				return new Found("paese:" + l.nome(), l.nome(), "trapani_mafia.guida.frazione", null, null, 0x6E8B4E, l.x(), l.z());
			}
		}
		return null;
	}

	/** The street in front of the door of a place; the place itself when it has no door. */
	public static int[] door(CityRepository.Loaded city, Poi p) {
		if (p.building() >= 0) {
			Building b = city.data().buildings().get(p.building());
			Lot l = Houses.nearestDoor(b, p.blockX(), p.blockZ());
			if (l != null) {
				int[] out = CityTerrain.doorSide(city.data(), city.index(), l.doorX(), l.doorZ());
				return out != null ? out : new int[] {l.doorX(), l.doorZ()};
			}
		}
		return new int[] {p.blockX(), p.blockZ()};
	}

	/** What a favourite was: the same place, read again from the data; null when it is no longer there. */
	public static Found byId(CityRepository.Loaded city, String id, String language) {
		int colon = id.indexOf(':');
		if (colon < 0) {
			return null;
		}
		String what = id.substring(colon + 1);
		switch (id.substring(0, colon)) {
			case "paese" -> {
				return paese(what);
			}
			case "meta" -> {
				Atlante.Meta m = Atlante.get(what);
				return m == null ? null : of(m, language);
			}
			case "posto" -> {
				for (Poi p : city.data().pois()) {
					if (Long.toString(p.osmRef()).equals(what)) {
						return of(city, p);
					}
				}
				return null;
			}
			case "via", "civico" -> {
				return street(CityPlaces.street(city, what), id.substring(0, colon));
			}
			case "piazza" -> {
				CityPlaces.Target t = CityPlaces.square(city, what);
				return t == null ? null : new Found(id, t.label(), "trapani_mafia.guida.piazza", null, null, 0xC79A3B, t.x(), t.z());
			}
			case "quartiere" -> {
				CityPlaces.Target t = CityPlaces.quarter(city, what);
				return t == null ? null : new Found(id, t.label(), "trapani_mafia.poi.quartiere", null, null, 0x9A7B52, t.x(), t.z());
			}
			default -> {
				return null;
			}
		}
	}

	private static Found street(CityPlaces.Target t, String kind) {
		return t == null ? null : new Found(kind + ":" + t.label(), t.label(), kind.equals("via") ? "trapani_mafia.guida.via" : "trapani_mafia.guida.civico", null, null,
				0x6C7A89, t.x(), t.z());
	}

	// ------------------------------------------------------------------ lists

	/** The places of a list, the nearest first. */
	public static List<Found> near(CityRepository.Loaded city, Category category, double x, double z, String language, int max) {
		List<Found> out = new ArrayList<>();
		if (category == Category.METE) {
			for (Atlante.Meta m : Atlante.all()) {
				out.add(of(m, language));
			}
			out.sort(Comparator.comparingDouble(f -> f.distance(x, z)));
			return out;
		}
		List<Poi> pois = new ArrayList<>();
		for (Poi p : city.data().pois()) {
			if (Category.of(p.kind()) == category) {
				pois.add(p);
			}
		}
		pois.sort(Comparator.comparingDouble(p -> Math.hypot(p.blockX() - x, p.blockZ() - z)));
		for (Poi p : pois.subList(0, Math.min(max, pois.size()))) {
			out.add(of(city, p));
		}
		return out;
	}

	/** The places open now within {@code radius}, the nearest first. */
	public static List<Found> open(CityRepository.Loaded city, double x, double z, long day, double hour, int radius, int max) {
		List<Poi> pois = new ArrayList<>();
		for (int i : city.index().pois((int) x - radius, (int) z - radius, (int) x + radius, (int) z + radius)) {
			Poi p = city.data().pois().get(i);
			Category c = Category.of(p.kind());
			if (c != null && c != Category.FERMATE && c != Category.DORMIRE && Orari.kept(p.kind()) && Bottega.aperta(p.kind(), p.osmRef(), day, hour)
					&& Math.hypot(p.blockX() - x, p.blockZ() - z) <= radius) {
				pois.add(p);
			}
		}
		pois.sort(Comparator.comparingDouble(p -> Math.hypot(p.blockX() - x, p.blockZ() - z)));
		List<Found> out = new ArrayList<>();
		for (Poi p : pois.subList(0, Math.min(max, pois.size()))) {
			out.add(of(city, p));
		}
		return out;
	}

	// ------------------------------------------------------------------ finding

	private record Hit(Found found, double rank) {
	}

	/**
	 * Everything that answers to what was typed, the best first: a name that begins so before one that only holds the words, a place
	 * of the Atlante before a shop, the nearer before the farther.
	 *
	 * @param translate the words of a translation key in the language of who types, so that "pharmacy" finds one too
	 */
	public static List<Found> search(CityRepository.Loaded city, String query, double x, double z, String language, UnaryOperator<String> translate, int max) {
		String q = CityPlaces.norm(query);
		if (q.isEmpty()) {
			return List.of();
		}
		List<Hit> hits = new ArrayList<>();
		Set<String> taken = new HashSet<>();
		for (Atlante.Meta m : Atlante.all()) {
			int best = -1;
			for (String name : m.names().values()) {
				int s = score(CityPlaces.norm(name), q);
				best = best < 0 ? s : s < 0 ? best : Math.min(best, s);
			}
			if (best >= 0) {
				Found f = of(m, language);
				hits.add(new Hit(f, best * 10 + far(f, x, z)));
			}
		}
		// the towns and the hamlets of the province (phase 20)
		for (var c : it.trapanimafia.core.provincia.Comuni.all()) {
			int s = score(CityPlaces.norm(c.nome()), q);
			if (s >= 0) {
				hits.add(new Hit(paese(c.id()), s * 10 - 2));
			}
		}
		for (var l : it.trapanimafia.core.provincia.Mappa.get().localita) {
			int s = score(CityPlaces.norm(l.nome()), q);
			if (s >= 0 && it.trapanimafia.core.provincia.Comuni.all().stream().noneMatch(c -> c.nome().equals(l.nome()))) {
				Found f = paese(l.nome());
				hits.add(new Hit(f, s * 10 + 1 + far(f, x, z)));
			}
		}
		// a street with its number is one answer, the others are the names that match
		if (q.matches(".*\\D.* \\d+ ?[a-z]?")) {
			CityPlaces.Target t = CityPlaces.street(city, query);
			if (t != null && !"no_number".equals(t.note())) {
				hits.add(new Hit(street(t, "civico"), -5));
			}
		}
		for (String kind : List.of("via", "piazza", "quartiere")) {
			int n = 0;
			for (String name : CityPlaces.suggest(city, kind, query, 400)) {
				int s = score(CityPlaces.norm(name), q);
				if (s >= 0 && ++n <= 24) {
					hits.add(new Hit(new Found(kind + ":" + name, name, kind.equals("quartiere") ? "trapani_mafia.poi.quartiere" : "trapani_mafia.guida." + kind, null, null,
							kind.equals("via") ? 0x6C7A89 : kind.equals("piazza") ? 0xC79A3B : 0x9A7B52, Integer.MIN_VALUE, 0), s * 10 + 4 + name.length() * 0.02));
				}
			}
		}
		for (Poi p : city.data().pois()) {
			if (!listed(p.kind())) {
				continue;
			}
			String name = city.data().string(p.name());
			int s = name == null ? -1 : score(CityPlaces.norm(name), q);
			if (s < 0) {
				int k = score(CityPlaces.norm(translate.apply("trapani_mafia.poi." + p.kind().name().toLowerCase(Locale.ROOT))), q);
				s = k < 0 ? -1 : 2 + Math.min(k, 2);
			}
			if (s >= 0) {
				double d = Math.hypot(p.blockX() - x, p.blockZ() - z);
				hits.add(new Hit(new Found("posto:" + p.osmRef(), name, null, p.kind(), null, 0, p.blockX(), p.blockZ()), s * 10 + 2 + Math.min(6, d / 400)));
			}
		}
		hits.sort(Comparator.comparingDouble(Hit::rank));
		List<Found> out = new ArrayList<>();
		for (Hit h : hits) {
			if (out.size() >= max) {
				break;
			}
			Found f = h.found;
			if (f.kindKey == null || f.x == Integer.MIN_VALUE) {
				f = byId(city, f.id, language); // its door, the middle of the street: only for what is shown
			}
			if (f != null && taken.add(f.id) && (f.name == null || taken.add(CityPlaces.norm(f.name) + "@" + f.x / 60 + "," + f.z / 60))) {
				out.add(f);
			}
		}
		return out;
	}

	private static boolean listed(PoiKind kind) {
		return Category.of(kind) != null || switch (kind) {
			case PLACE_OF_WORSHIP, MUSEUM, THEATRE, CINEMA, MONUMENT, ATTRACTION, FOUNTAIN, MEMORIAL, HISTORIC, SPORTS_CENTRE, GYM, STADIUM, MARINA, BEACH_RESORT, WINDMILL, KINDERGARTEN,
					TOURISM_OTHER, AMENITY_OTHER -> true;
			default -> false;
		};
	}

	private static double far(Found f, double x, double z) {
		return Math.min(3, f.distance(x, z) / 1500);
	}

	/** How well a name answers (0 best), or -1. */
	static int score(String name, String q) {
		if (name.equals(q)) {
			return 0;
		}
		if (name.startsWith(q)) {
			return 1;
		}
		String spaced = " " + name;
		if (spaced.contains(" " + q)) {
			return 2;
		}
		for (String w : q.split(" ")) {
			if (!spaced.contains(" " + w)) {
				return -1;
			}
		}
		return 3;
	}

	/** Where a place can be reached from the nearest street, for the maps that only know a point. */
	public static String street(CityRepository.Loaded city, int x, int z) {
		CityLocator.StreetHit hit = CityLocator.nearestStreet(city, x + 0.5, z + 0.5, 80);
		return hit == null ? "" : hit.name();
	}

	/** Whether a place of the map is in the comune of Trapani. */
	public static boolean inComune(CityData data, Poi p) {
		return (p.flags() & CityEnums.FLAG_IN_COMUNE) != 0;
	}
}
