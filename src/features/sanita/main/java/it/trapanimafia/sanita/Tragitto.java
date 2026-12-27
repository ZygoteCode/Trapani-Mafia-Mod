package it.trapanimafia.sanita;

/** A way through the sky or over the water: where who follows it is at a tick is the same for the server and for every screen, a function of the clock. As one word for whoever draws it far away. Pure. */
public interface Tragitto {
	/** Where one is after so many ticks. */
	Rotta.Punto at(double gone);

	/** The tick of the game it begins at. */
	long parte();

	/** From the first moment to the last, in ticks. */
	int lungo();

	String scritta();

	/** What {@link #scritta} wrote; null for nothing one can read. */
	static Tragitto leggi(String s) {
		return s.startsWith("g;") ? Giro.leggi(s) : Rotta.leggi(s);
	}
}
