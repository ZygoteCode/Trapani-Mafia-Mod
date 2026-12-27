package it.trapanimafia.ombre;

import it.trapanimafia.ombre.Stato.Fase;
import it.trapanimafia.world.gen.CityHash;

/**
 * When it goes wrong (phase 30 [DD-12]). It may be any time, the first with the others: nobody can know which. Near to each other, with little strength left, in the middle of a fall, it is far more likely. The body says so before: there is
 * time to call. In minutes of who plays, not of the town. Pure.
 */
final class Allarme {
	/** Out of a hundred: every time, the first with the others; for each of those of the last two days; while one is still down; at the most. */
	static final int SEMPRE = 4, VICINE = 14, GIU = 12, MASSIMO = 60;
	/** From the first sign to when one falls; how long alone on the ground makes it graver, in ticks. */
	static final int SEGNI = 40 * 20, TARDI = 170 * 20;

	private Allarme() {
	}

	/** The same for whoever has been to the course (phase 30 [DD-33]): the first sign is known for what it is, there is half as much time again. */
	static int segni(boolean learnt) {
		return learnt ? SEGNI * 3 / 2 : SEGNI;
	}

	static int tardi(boolean learnt) {
		return learnt ? TARDI * 4 / 3 : TARDI;
	}

	/** How likely it is this time, out of a hundred. {@code before} how one was, a moment ago. */
	static int rischio(Stato before, long now, long day) {
		int r = SEMPRE + VICINE * before.volteIn(day, 2) + Math.max(0, 60 - before.forze()) / 2;
		Fase f = before.fase(now);
		return Math.min(MASSIMO, r + (f == Fase.CROLLO || f == Fase.EFFETTO ? GIU : 0));
	}

	static boolean tocca(long seed, int risk) {
		return Math.floorMod(CityHash.mix(seed * 0x9E3779B97F4A7C15L), 100L) < risk;
	}

	/** After how many ticks from the shot the first sign comes: while it is going away. */
	static int quando(Catalogo.Sostanza s, long seed) {
		return (int) (s.dura() * 0.7) + (int) Math.floorMod(CityHash.mix(seed), 400L);
	}
}
