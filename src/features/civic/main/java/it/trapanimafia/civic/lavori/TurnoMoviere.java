package it.trapanimafia.civic.lavori;

/**
 * The shift of a flagman at a street with half of it closed (phase 19 [UL-19]): the lights on wheels are off, and who holds the paddle says which way goes. A
 * change neither too soon, or nobody gets through, nor too late, or the others blow their horns; the time for the last one to come out is kept by the
 * colleague at the other end. Three hours of the game, two minutes and a half, paid by the hour with a little more for each change well done. Figures of the
 * game. Pure.
 */
public final class TurnoMoviere {
	/** Three hours of the game; paid from when; the ticks of an hour, the pay of an hour and of a change well done (cents). */
	public static final int SHIFT = 3_000, PAID_FROM = 500, HOUR = 1_000;
	public static final long HOURLY = 600, GOOD = 20;
	/** The seconds of green: fewer than the first are too few, more than the second too many; after the last the horns. */
	public static final int LEAST = 8, MOST = 35, HORNS = 45;

	/** How a change came. */
	public enum Cambio {
		PRESTO, GIUSTO, TARDI
	}

	private TurnoMoviere() {
	}

	public static Cambio judge(int seconds) {
		return seconds < LEAST ? Cambio.PRESTO : seconds <= MOST ? Cambio.GIUSTO : Cambio.TARDI;
	}

	/** What a shift of so many ticks with so many good changes is paid; nothing for who left at once. */
	public static long pay(int ticks, int good) {
		return ticks < PAID_FROM ? 0 : HOURLY * Math.min(ticks, SHIFT) / HOUR + GOOD * Math.min(good, 25);
	}
}
