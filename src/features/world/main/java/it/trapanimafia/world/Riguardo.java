package it.trapanimafia.world;

import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;

import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * The regard that some places are owed: nothing of the invented organisations happens in a street named after a victim, a magistrate or the forces of order, nor by a
 * church, a school or a memorial.
 */
public final class Riguardo {
	/** Parts of the names of streets and squares that keep the organisations out. */
	public static final List<String> NAMES = List.of(
			// victims of the mafias whose names streets and squares carry (Capaci, via D'Amelio, Pizzolungo and more)
			"falcone", "borsellino", "morvillo", "montinaro", "schifani", "dicillo", "di cillo", "emanuela loi", "agostino catalano",
			"li muli", "claudio traina", "cosina", "chinnici", "gaetano costa", "terranova", "lenin mancuso", "scaglione", "basile",
			"d'aleo", "bommarito", "morici", "dalla chiesa", "setti carraro", "domenico russo", "la torre", "rosario di salvo",
			"mattarella", "michele reina", "boris giuliano", "cassarà", "beppe montana", "antiochia", "zucchetto", "insalaco",
			"impastato", "livatino", "saetta", "puglisi", "di matteo", "barbara rizzo", "asta", "ciaccio", "montalto", "rostagno",
			"giacomelli", "vito lipari", "atria", "pipitone", "agostino", "libero grassi", "rizzotto", "salvatore carnevale",
			"mario francese", "giuseppe fava", "siani", "beppe alfano", "giaccone", "ambrosoli", "giuseppe diana", "natale mondo",
			"petrosino",
			// the institutions and words of remembrance
			"vittime", "martiri", "caduti", "eroi", "strage", "capaci", "d'amelio", "giudic", "magistrat", "carabinier", "poliziott",
			"finanzier", "agent", "scorta", "legalità", "giustizia", "antimafia", "memoria", "pizzolungo");
	/** No church, school or memorial nearer than this, in blocks. */
	public static final int QUIET = 60;
	private static final Set<PoiKind> QUIET_KINDS = EnumSet.of(PoiKind.PLACE_OF_WORSHIP, PoiKind.SCHOOL, PoiKind.KINDERGARTEN, PoiKind.MEMORIAL);
	private static final Pattern HERE = pattern(NAMES);

	private Riguardo() {
	}

	/** Finds any of some words at the beginning of a word of a name. */
	public static Pattern pattern(Collection<String> words) {
		StringBuilder b = new StringBuilder("\\b(?:");
		for (String w : words) {
			b.append(b.charAt(b.length() - 1) == ':' ? "" : "|").append(Pattern.quote(w.toLowerCase(Locale.ITALIAN)));
		}
		return Pattern.compile(b.append(')').toString(), Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
	}

	/** Whether a street, a quarter or a place has a name that is owed regard. */
	public static boolean named(String name) {
		return name != null && !name.isEmpty() && HERE.matcher(name).find();
	}

	/** The church, the school or the memorial within so many blocks of a point, or null. */
	public static PoiKind near(CityRepository.Loaded city, int x, int z, int within) {
		for (int pi : city.index().pois(x - within, z - within, x + within, z + within)) {
			Poi poi = city.data().pois().get(pi);
			if (QUIET_KINDS.contains(poi.kind()) && Math.hypot(poi.blockX() - x, poi.blockZ() - z) < within) {
				return poi.kind();
			}
		}
		return null;
	}

	/** Whether the characters of the invented organisations may show themselves there. */
	public static boolean fit(CityRepository.Loaded city, int x, int z, int within) {
		for (int[] o : new int[][] {{0, 0}, {16, 0}, {-16, 0}, {0, 16}, {0, -16}}) {
			CityPlaces.Here here = CityPlaces.describe(city, x + o[0] + 0.5, z + o[1] + 0.5);
			if (named(here.street()) || named(here.place())) {
				return false;
			}
		}
		return near(city, x, z, within) == null;
	}
}
