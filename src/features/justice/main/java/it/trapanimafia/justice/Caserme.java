package it.trapanimafia.justice;

import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;

/** Where one goes to report something: the nearest station, in the city and in the towns. */
public final class Caserme {
	private Caserme() {
	}

	/** {x, z} of the nearest one, or null. */
	public static int[] vicina(double x, double z) {
		Poi p = Places.nearest(PoiKind.POLICE, x, z);
		return p == null ? null : new int[] {p.blockX(), p.blockZ()};
	}

	/** What is written on it. */
	public static String nome(double x, double z) {
		Poi p = Places.nearest(PoiKind.POLICE, x, z);
		return p == null ? "" : Places.name(p);
	}
}
