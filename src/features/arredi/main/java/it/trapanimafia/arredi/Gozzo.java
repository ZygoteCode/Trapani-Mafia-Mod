package it.trapanimafia.arredi;

/** What there is to know of a gozzo without having one: its paints, the signs of its bow, how it goes (E-57, phase 25 [IT-46]). Pure. */
public final class Gozzo {
	/** The colours of the hull, in the order of {@link ArrediFeature#GOZZI}. */
	public static final String[] COLORI = {"azzurro", "rosso", "verde", "giallo"};
	/** The signs of the bow: none, an eye, a star, a fish. */
	public static final int SEGNI = 4;
	/** How long the pitch lasts, in days; the mornings of work of one made with the most care; how much faster it goes, of a hundred, and how much slower one that takes in water. */
	public static final int PECE = 28, MASSIMA = 15, SVELTO = 16, LENTO = 30;

	private Gozzo() {
	}

	/** How much is added to the push of the oars: more for one made with care, less for one that takes in water. */
	public static double spinta(int hand, boolean leaks) {
		return leaks ? -LENTO / 100.0 : SVELTO / 100.0 * Math.clamp(hand, 0, MASSIMA) / MASSIMA;
	}
}
