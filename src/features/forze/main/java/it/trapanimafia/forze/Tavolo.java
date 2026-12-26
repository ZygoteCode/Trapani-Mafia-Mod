package it.trapanimafia.forze;

/**
 * The table at the Prefettura (phase 28 [FA-48]): three things to agree on, the hours of the road, the fields, the money; each way of settling one is worth something to those of the fields and something to those of the regiment, and there is a
 * paper to sign when neither goes home with too little. More than one way is good. Pure.
 */
final class Tavolo {
	enum Punto {
		ORE, CAMPI, SOLDI;

		String id() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	/** What each of the three ways is worth, from 0 to 3, {to the fields, to the regiment}: by thing and by way. */
	private static final int[][][] VALE = {{{0, 3}, {2, 2}, {2, 0}}, {{0, 3}, {3, 2}, {3, 0}}, {{0, 3}, {2, 1}, {3, 0}}};
	/** How much each side wants before it signs, out of nine; how many times one may try. */
	static final int BASTA = 5, PROVE = 3;

	/** How a proposal goes down. */
	record Esito(int campi, int reggimento) {
		boolean firmato() {
			return campi >= BASTA && reggimento >= BASTA;
		}

		/** Who is the less pleased: 0 those of the fields, 1 those of the regiment. */
		int scontento() {
			return campi <= reggimento ? 0 : 1;
		}
	}

	private Tavolo() {
	}

	/** {@code counted} how the count of the damages went, from 0 to 2: with the figures on the table the money is easier for both. */
	static Esito esito(int[] ways, int counted) {
		int a = 0, b = 0;
		for (int k = 0; k < 3; k++) {
			a += VALE[k][ways[k]][0];
			b += VALE[k][ways[k]][1];
		}
		if (ways[Punto.SOLDI.ordinal()] == 1 && counted > 0) {
			a++;
			b++;
		}
		return new Esito(Math.min(9, a), Math.min(9, b));
	}

	/** Whether the road is shut for two hours instead of the whole morning. */
	static boolean corta(int[] ways) {
		return ways[Punto.ORE.ordinal()] == 1;
	}

	/** Which of the three sums is paid: the least when nothing has been signed, the full one when the damages had been well counted. */
	static int somma(boolean signed, int counted) {
		return !signed ? 0 : counted >= 2 ? 2 : 1;
	}
}
