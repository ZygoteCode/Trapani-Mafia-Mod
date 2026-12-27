package it.trapanimafia.ombre;

import it.trapanimafia.world.gen.CityHash;

/**
 * Six crates on a quay and a nose (phase 30 [DD-40]). Before one of them she does not want to go away: there is always something to eat in it. Before another, on some mornings, she sits down and looks at whoever holds the lead: that is the
 * one. Whoever plays may guess, by how she behaves. Pure.
 */
final class Casse {
	static final int QUANTE = 6;

	enum Dentro {
		NIENTE, FORMAGGIO, TROVATA;

		String id() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	private Casse() {
	}

	/** Which of them has the smell of food; which one is the one, or -1 on the mornings on which there is none. */
	static int formaggio(long day) {
		return (int) Math.floorMod(CityHash.mix(day * 0x2545F4914F6CDD1DL), (long) QUANTE);
	}

	static int trovata(long day) {
		long h = CityHash.mix(day * 0x9E3779B97F4A7C15L + 77);
		if (Math.floorMod(h, 100L) >= 55) {
			return -1;
		}
		int k = (int) Math.floorMod(h >>> 13, (long) QUANTE - 1);
		return k >= formaggio(day) ? k + 1 : k; // never the same one
	}

	static Dentro dentro(long day, int crate) {
		return crate == trovata(day) ? Dentro.TROVATA : crate == formaggio(day) ? Dentro.FORMAGGIO : Dentro.NIENTE;
	}

	/** What is written on a crate: citrus, salt, tiles. */
	static int scritta(long day, int crate) {
		return (int) Math.floorMod(CityHash.mix(day * 31 + crate * 7919L), 3L);
	}
}
