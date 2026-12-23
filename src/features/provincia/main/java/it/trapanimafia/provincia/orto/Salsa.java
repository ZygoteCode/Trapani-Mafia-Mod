package it.trapanimafia.provincia.orto;

/**
 * An afternoon of sauce in the courtyard (phase 25 [IT-22]): one cuts, one cooks, one passes it, one fills the bottles, each at its moment, while the hand goes back and forth. A rite of the family, not a
 * recipe: the game says when, never how to keep it safe. Pure.
 *
 * @param pomodori how many are in the pot; {@code passo} which of the four things one is at; {@code punti} from 0 to 3 for each; {@code da} since which tick
 */
public record Salsa(int pomodori, int passo, int punti, long da) {
	public static final String[] PASSI = {"taglia", "cuoce", "passa", "imbottiglia"};
	public static final int MINIMO = 12, MASSIMO = 48, LARGO = 7;
	/** Where the right moment is on each step, and how fast the hand goes. */
	private static final double[] GIUSTO = {0, 4, -3, 2}, VELOCE = {0.42, 0.34, 0.5, 0.58};

	public static Salsa nuova(int tomatoes, long now) {
		return new Salsa(Math.min(MASSIMO, tomatoes), 0, 0, now);
	}

	public boolean finita() {
		return passo >= PASSI.length;
	}

	double mano(long now) {
		double way = (now - da) * VELOCE[Math.min(passo, 3)] % (4 * LARGO);
		return way < 2 * LARGO ? way - LARGO : 3 * LARGO - way;
	}

	/** What a click at a moment is worth. */
	int vale(long now) {
		double off = Math.abs(mano(now) - GIUSTO[passo]);
		return off <= 0.8 ? 3 : off <= 1.8 ? 2 : off <= 3.2 ? 1 : 0;
	}

	public Salsa colpo(long now) {
		return finita() ? this : new Salsa(pomodori, passo + 1, punti + vale(now), now + 8);
	}

	/** How many bottles come out: four tomatoes each when all goes well, twice as many when nothing does. */
	public int bottiglie() {
		return Math.max(1, (int) Math.round(pomodori / 4.0 * (0.5 + punti / 24.0)));
	}

	public String riga(long now) {
		StringBuilder out = new StringBuilder("[");
		int at = (int) Math.round(mano(now)), good = (int) Math.round(GIUSTO[Math.min(passo, 3)]);
		for (int k = -LARGO; k <= LARGO; k++) {
			out.append(k == at ? '●' : Math.abs(k - good) <= 1 ? '▮' : '·');
		}
		return out.append(']').toString();
	}
}
