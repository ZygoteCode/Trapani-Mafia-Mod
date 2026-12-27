package it.trapanimafia.ombre;

import it.trapanimafia.world.gen.CityHash;

/**
 * The wheel of the van (phase 30 [DD-28]): five questions out of twelve, on how one says no, on what one does when a friend is unwell, on who answers. After each answer there is something to think about; nobody keeps the marks and there is
 * nothing to win. Pure.
 *
 * @param giorno the day of it, {@code turno} which of the five, {@code risposta} what one has said, or -1
 */
record Ruota(long giorno, int turno, int risposta) {
	static final int DOMANDE = 12, GIRI = 5, RISPOSTE = 3;
	/** The answer one would give to a friend. */
	private static final int[] BUONA = {1, 1, 1, 0, 1, 1, 1, 1, 1, 1, 1, 1}, DOVE = {1, 0, 2, 0, 2, 1, 0, 2, 1, 0, 2, 1};

	static Ruota nuova(long day) {
		return new Ruota(day, 0, -1);
	}

	/** Which question the wheel stops at: five different ones in a visit. */
	static int domanda(long seed, long day, int turn) {
		long h = CityHash.mix(seed ^ day * 0x9E3779B97F4A7C15L);
		int first = (int) Math.floorMod(h, (long) DOMANDE), step = new int[] {1, 5, 7, 11}[(int) Math.floorMod(h >>> 20, 4L)];
		return (first + step * turn) % DOMANDE;
	}

	/** In which order the three answers are written: so that the good one is not always the same line. {@code place} from the top. */
	static int riga(int question, int place) {
		int shift = Math.floorMod(BUONA[question] - DOVE[question], RISPOSTE);
		return (place + shift) % RISPOSTE;
	}

	static boolean buona(int question, int answer) {
		return BUONA[question] == answer;
	}

	boolean finita() {
		return turno >= GIRI;
	}

	Ruota risponde(int answer) {
		return risposta >= 0 || finita() || answer < 0 || answer >= RISPOSTE ? this : new Ruota(giorno, turno, answer);
	}

	Ruota gira() {
		return risposta < 0 ? this : new Ruota(giorno, turno + 1, -1);
	}
}
