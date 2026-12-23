package it.trapanimafia.vehicles;

/**
 * How fast goes what a player drives, as the server sees it [NC3-310]. The screen of the player moves it and says so once a tick; on the way two of these words may come together, and then none: counting the
 * blocks of a tick, the pace would double now and then. So each word counts as one tick, and of the last five the middle one is taken. Pure.
 */
public final class Andatura {
	private static final int PASSI = 5, FERMO = 10;
	private final double[] last = new double[PASSI];
	private int many;
	private long when = Long.MIN_VALUE / 2;

	/** One word of the player: how far it went, in blocks. */
	public void segna(double blocks, long tick) {
		if (tick - when > FERMO) {
			many = 0;
		}
		last[many++ % PASSI] = blocks;
		when = tick;
	}

	/** Whether somebody is telling. */
	public boolean viva(long tick) {
		return tick - when <= FERMO;
	}

	/** Blocks a tick. */
	public double blocchi(long tick) {
		int n = Math.min(many, PASSI);
		if (n == 0 || !viva(tick)) {
			return 0;
		}
		double[] sorted = java.util.Arrays.copyOf(last, n);
		java.util.Arrays.sort(sorted);
		return sorted[(n - 1) / 2];
	}
}
