package it.trapanimafia.silvestro;

/**
 * The seconds before midnight (phase 31 [CB-17]). The days of the game are short: an hour of them is fifty seconds of who plays. So the screen in the square has the hour of the game until half a minute is left, and from there on it counts
 * seconds, real ones, as everybody does. The same for everybody, because there is one clock. Pure.
 */
public final class Conto {
	/** From how many ticks before midnight the screen counts, and the square with it. */
	static final int SCHERMO = 600, VOCE = 200;
	/** For how long the wishes stay on it afterwards. */
	static final int AUGURI = 2_400;

	private Conto() {
	}

	/** How many ticks there are to the next midnight, on the clock of the world; none at midnight itself. */
	public static int manca(long clock) {
		return (int) Math.floorMod(-(clock + 6000L), 24000L);
	}

	/** What is written on the screen: the hour, the seconds, the wishes. {@code left} ticks to midnight, less than nothing after it. */
	public static String schermo(int left) {
		if (left <= 0) {
			return left > -AUGURI ? left / 30 % 2 == 0 ? "BON ANNU" : "AUGURI" : "";
		}
		if (left <= SCHERMO) {
			return Integer.toString((left + 19) / 20);
		}
		int minutes = (24_000 - left) * 60 / 1000 % (24 * 60);
		return String.format(java.util.Locale.ROOT, "%02d:%02d", minutes / 60, minutes % 60);
	}

	/** Which number the square shouts at that tick, from ten to one; none at the others. */
	public static int grida(int left) {
		return left > 0 && left <= VOCE && left % 20 == 0 ? left / 20 : 0;
	}
}
