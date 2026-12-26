package it.trapanimafia.sanita;

/**
 * From when somebody faints to when somebody comes (phase 27 [OS-28]). Whoever sees it calls after a few seconds; with nobody about the call goes by itself after a minute: in the game help always comes, and nothing one carries, nor what
 * one has done so far, is lost. Pure.
 */
public final class Svenimento {
	/** After how many ticks somebody who has seen it telephones; after how many the call goes by itself; how near one must be to see it. */
	public static final int VISTO = 8 * 20, SOLO = 60 * 20;
	public static final double VEDE = 28;
	/** The health one is kept at while one waits, and that with which one wakes up. */
	public static final float TENUTO = 2, SVEGLIO = 12;

	private Svenimento() {
	}

	/** After how many ticks from the fall the 118 knows. */
	public static int chiama(boolean qualcuno) {
		return qualcuno ? VISTO : SOLO;
	}

	/** How dark it is for who has fainted, 0 to 1: it closes in a breath, then one sees a little, and when somebody is there more. */
	public static float buio(long gone, boolean assistito) {
		float shut = Math.clamp(gone / 24f, 0f, 1f), open = Math.clamp((gone - 70) / 90f, 0f, 1f);
		return shut * (1 - open * (assistito ? 0.62f : 0.34f));
	}
}
