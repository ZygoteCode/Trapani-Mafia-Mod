package it.trapanimafia.usi.cucina;

/**
 * "Ncucciari u cùscusu": the semolina in the bowl, some water with the fingertips, the hand that goes round, light and steady, until the flour becomes grains. Too much water, or too much haste, and it
 * turns into lumps; too dry, and nothing happens. Pure: a tick at a time, so the same hand always makes the same couscous, on the screen and on the server.
 */
public final class Incocciata {
	/** How long it lasts, in ticks. */
	public static final int TICKS = 20 * 30;
	/** The pace of a good hand, in turns a second. */
	public static final double SLOW = 0.55, FAST = 1.75;
	/** How damp the semolina must be. */
	public static final double DRY = 0.3, WET = 0.62;
	/** A tick of the hand in a byte: the pace in twentieths of a turn a second, and the highest bit for the water. */
	private static final int STEP = 20, MOST = 127, WATER = 128;

	private double grain, lumps, water = 0.46, hand;
	private int tick;

	/** What a hand does in one tick, as it is written down and sent. */
	public static byte tick(double turns, boolean sprinkle) {
		return (byte) (Math.min(MOST, Math.round(Math.abs(turns) * STEP)) | (sprinkle ? WATER : 0));
	}

	/** The whole work of a hand, tick by tick. */
	public static Incocciata of(byte[] hands) {
		Incocciata out = new Incocciata();
		for (byte b : hands) {
			out.step(b);
		}
		return out;
	}

	public void step(byte b) {
		step((b & MOST) / (double) STEP, (b & WATER) != 0);
	}

	/**
	 * One tick of work.
	 *
	 * @param turns    how fast the hand goes round now, in turns a second
	 * @param sprinkle whether some water is thrown in
	 */
	void step(double turns, boolean sprinkle) {
		if (over()) {
			return;
		}
		tick++;
		hand += (Math.min(turns, 6) - hand) * 0.16;
		water = Math.clamp(water - 0.0019 - hand * 0.0011 + (sprinkle ? 0.15 : 0), 0, 1);
		boolean pace = pace(), damp = damp();
		grain = Math.min(1, grain + (pace ? damp ? 0.0025 : water <= DRY ? 0.0003 : 0.0011 : 0));
		lumps = Math.clamp(lumps + (water > WET ? (water - WET) * 0.016 : 0) + (hand > FAST ? (hand - FAST) * 0.0022 : 0) - (pace && damp ? 0.0005 : 0), 0, 1);
	}

	/** Whether the hand goes as it should. */
	public boolean pace() {
		return hand > SLOW && hand < FAST;
	}

	/** Whether the semolina is as damp as it should be. */
	public boolean damp() {
		return water > DRY && water < WET;
	}

	public boolean over() {
		return tick >= TICKS || grain >= 1;
	}

	/** How much of the flour has become grains, from 0 to 1. */
	public double grain() {
		return grain;
	}

	/** How many lumps there are, from 0 to 1. */
	public double lumps() {
		return lumps;
	}

	public double water() {
		return water;
	}

	/** How fast the hand goes, in turns a second. */
	public double hand() {
		return hand;
	}

	public int ticks() {
		return tick;
	}

	/** For how many it is enough: three when it is as it should be, none when it is for the hens. */
	public int portions() {
		return grain >= 0.92 && lumps < 0.1 ? 3 : grain >= 0.68 && lumps < 0.26 ? 2 : grain >= 0.36 && lumps < 0.6 ? 1 : 0;
	}
}
