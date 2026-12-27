package it.trapanimafia.ombre;

import it.trapanimafia.world.gen.CityHash;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * A shift of whoever works at the public service (phase 30 [DD-32]): some people, four hours, and the only two things that are one's to decide: how long one stays with each of them, and what comes after. Never a medicine: that is the
 * business of others, and is not told. Nobody is ever the worse for it; some go home lighter than others. Pure.
 *
 * @param casi   who comes, in their order, {@code n} whose turn it is
 * @param minuti how much is left of the four hours, {@code dati} how long one has given to who is there now, or 0 when one has not said yet
 * @param scelto what one has settled with them, or -1; {@code voti} how the others have gone, summed up
 */
record Colloqui(List<Integer> casi, int n, int minuti, int dati, int scelto, int voti) {
	/** What may come after: another date, somebody from home, a colleague, the chairs in a ring. */
	static final int DATA = 0, CASA = 1, COLLEGA = 2, CERCHIO = 3, DOPO = 4;
	static final int TURNO = 240;
	/** What one may give, in minutes. */
	static final int[] TEMPI = {30, 60, 90};
	/** What each of them would need; what comes after for the best, and what would do nearly as well. */
	private static final int[] TEMPO = {30, 90, 60, 30, 90, 60, 60, 30, 60, 60}, MEGLIO = {DATA, COLLEGA, CASA, DATA, CERCHIO, COLLEGA, DATA, CERCHIO, CASA, COLLEGA}, ANCHE = {CERCHIO, DATA, DATA, CERCHIO, DATA, CASA, CERCHIO, DATA, COLLEGA, DATA};
	static final int CASI = TEMPO.length;

	/** Who comes on a day: always people whose needs fit in four hours, so that a good shift can be done. */
	static Colloqui nuovo(long seed, long day, int many) {
		long h = CityHash.mix(seed ^ day * 0x9E3779B97F4A7C15L);
		List<Integer> all = new ArrayList<>();
		for (int k = 0; k < CASI; k++) {
			all.add(k);
		}
		all.sort(Comparator.comparingLong(k -> CityHash.mix(h ^ k * 0x2545F491L)));
		List<Integer> out = new ArrayList<>();
		int left = TURNO;
		for (int k : all) {
			if (out.size() < many && left - TEMPO[k] >= 30 * (many - out.size() - 1)) {
				out.add(k);
				left -= TEMPO[k];
			}
		}
		return new Colloqui(List.copyOf(out), 0, TURNO, 0, -1, 0);
	}

	boolean finito() {
		return n >= casi.size();
	}

	int caso() {
		return casi.get(n);
	}

	/** How many wait outside. */
	int aspettano() {
		return Math.max(0, casi.size() - n - 1);
	}

	/** Whether there is time for this. */
	boolean puo(int minutes) {
		return minutes <= minuti;
	}

	/** One says how long; with nothing left there is a quarter of an hour, on one's feet. */
	Colloqui da(int minutes) {
		if (finito() || dati > 0) {
			return this;
		}
		int given = Math.min(minutes, minuti);
		return new Colloqui(casi, n, minuti - given, Math.max(15, given), scelto, voti);
	}

	/** One has got up before the time was over. */
	Colloqui interrotto(int spent) {
		return dati == 0 || scelto >= 0 ? this : new Colloqui(casi, n, minuti + Math.max(0, dati - spent), Math.max(5, Math.min(dati, spent)), scelto, voti);
	}

	Colloqui dopo(int what) {
		return finito() || dati == 0 || scelto >= 0 || what < 0 || what >= DOPO ? this : new Colloqui(casi, n, minuti, dati, what, voti + voto(caso(), dati, what));
	}

	Colloqui avanti() {
		return scelto < 0 ? this : new Colloqui(casi, n + 1, minuti, 0, -1, voti);
	}

	/** How it has gone with one of them, out of a hundred: half is the time, half what comes after. */
	static int voto(int who, int minutes, int what) {
		int off = Math.abs(TEMPO[who] - minutes);
		return (off < 10 ? 50 : off <= 35 ? 34 : 16) + (what == MEGLIO[who] ? 50 : what == ANCHE[who] ? 36 : 14);
	}

	/** How it has gone with the last one: 0 so so, 1 fairly, 2 well. */
	int come() {
		int v = voto(caso(), dati, scelto);
		return v >= 84 ? 2 : v >= 60 ? 1 : 0;
	}

	int voto() {
		return casi.isEmpty() ? 0 : voti / casi.size();
	}
}
