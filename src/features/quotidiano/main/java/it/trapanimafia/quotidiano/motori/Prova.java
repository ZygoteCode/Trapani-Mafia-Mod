package it.trapanimafia.quotidiano.motori;

import it.trapanimafia.quotidiano.Dati;

/**
 * The check-up of a vehicle (phase 32 [AD-15]): twice round the block with the inspector watching, and at the word one brakes. How well it brakes depends on how it is kept, and a little on who has the foot; lights, tyres and smoke depend on how
 * it is kept and on nothing else. Pure.
 */
public final class Prova {
	/** What comes of it. */
	public enum Esito {
		REGOLARE, CON_NOTE, RIPETERE
	}

	/** Under this state something is wrong whatever the brakes say; under this other there is a remark on the sheet. */
	static final int FUMA = 45, NOTE = 72;
	/** How many ticks a good foot takes to stop from the pace of a town. */
	private static final int BUONO = 16;

	private Prova() {
	}

	/** How well it brakes, in a hundred: by how many ticks it has taken to stop, and by the state it is in. */
	public static int freni(int ticks, int state) {
		double foot = Math.clamp(97 - Math.max(0, ticks - BUONO) * 1.6, 15, 97);
		return (int) Math.round(foot * (0.5 + 0.5 * Math.clamp(state, 0, 100) / 100.0));
	}

	/** The best of two tries, and how it is kept. */
	public static Esito esito(int best, int state) {
		if (state < FUMA || best < Dati.intero("motori", "revisione", "soglia_freni")) {
			return Esito.RIPETERE;
		}
		return state < NOTE ? Esito.CON_NOTE : Esito.REGOLARE;
	}

	/** What the inspector writes that is not right, as the ends of keys: none when all is well. */
	public static java.util.List<String> difetti(int best, int state) {
		java.util.List<String> out = new java.util.ArrayList<>();
		if (best < Dati.intero("motori", "revisione", "soglia_freni")) {
			out.add("freni");
		}
		if (state < NOTE) {
			out.add("gomme");
		}
		if (state < FUMA + 12) {
			out.add("fari");
		}
		if (state < FUMA) {
			out.add("fumo");
		}
		return out;
	}
}
