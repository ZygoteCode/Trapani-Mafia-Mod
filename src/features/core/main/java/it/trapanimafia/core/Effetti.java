package it.trapanimafia.core;

/**
 * How much moves and flashes on the screen (phase 26 [VF-50]): the flames and the smoke have a ceiling for everybody, and one in three is drawn for who asks for fewer effects; the blue lamps never flash more than three times in a second,
 * and for who asks for fewer effects they glow, now one and now the other. Pure: the client asks it.
 */
public final class Effetti {
	/** The most flames and puffs of smoke that are drawn in a tick, with all the effects and with few; out of how many one is kept with few. */
	public static final int AL_TICK = 64, AL_TICK_POCHI = 14, UNO_SU = 3;
	/** The most flashes in a second; after how many ticks the lamps begin again, with all the effects and with few. */
	public static final int LAMPI = 3, GIRO = 34, GIRO_POCHI = 48;
	private static final float LAMPO = 2.4f;

	private long tick = Long.MIN_VALUE;
	private int disegnati, visti;

	/** Whether one more flame, or puff of smoke, is drawn in this tick. */
	public boolean passa(long now, boolean few) {
		if (now != tick) {
			tick = now;
			disegnati = 0;
		}
		if (disegnati >= (few ? AL_TICK_POCHI : AL_TICK) || few && visti++ % UNO_SU != 0) {
			return false;
		}
		disegnati++;
		return true;
	}

	/** Whether one of the two blue lamps is lit: twice the right one, twice the left one, in turn; {@code beat} in ticks. */
	public static boolean lampo(float beat, boolean left, boolean few) {
		if (few) {
			return beat % GIRO_POCHI >= GIRO_POCHI / 2f == left;
		}
		float at = beat % GIRO - (left ? GIRO / 2f : 0);
		return at >= 0 && at < LAMPO || at >= 6 && at < 6 + LAMPO;
	}
}
