package it.trapanimafia.world.gen.interior;

import java.util.Locale;

/** What the inner face of a wall wears (IN-04): plaster, plaster over a skirting, a painted band, white tiles, majolica. */
public enum Finish {
	CALCE, ZOCCOLO, BANDA, PIASTRELLE, MAIOLICA;

	private static final Finish[] ALL = values();
	private final String id = name().toLowerCase(Locale.ROOT);
	/** The inner walls by the finish of their four faces, north, east, south and west: written once. */
	private static final String[] PARTITIONS = new String[ALL.length * ALL.length * ALL.length * ALL.length];

	static {
		int n = ALL.length;
		for (int k = 0; k < PARTITIONS.length; k++) {
			PARTITIONS[k] = "trapani_mafia:tramezzo[east=" + ALL[k / n % n].id + ",north=" + ALL[k % n].id + ",south=" + ALL[k / n / n % n].id + ",west=" + ALL[k / n / n / n].id + "]";
		}
	}

	public String id() {
		return id;
	}

	/** An inner wall with these finishes to the north, east, south and west. */
	static String partition(Finish north, Finish east, Finish south, Finish west) {
		int n = ALL.length;
		return PARTITIONS[north.ordinal() + n * (east.ordinal() + n * (south.ordinal() + n * west.ordinal()))];
	}
}
