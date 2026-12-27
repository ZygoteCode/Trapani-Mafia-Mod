package it.trapanimafia.silvestro;

/**
 * How frightened a dog is (phase 31 [CB-22]): every bang it hears adds to it, twenty minutes of the city take one away, and somebody who gets down beside it does that in a quarter of the time. Pure.
 *
 * @param quanta how much there was of it, {@code da} at that tick
 */
record Paura(double quanta, long da) {
	static final Paura CALMA = new Paura(0, 0);
	/** From how loud a bang it is worth anything; in how many ticks one measure of it is gone: twenty minutes of the city. */
	static final int SOGLIA = 2, PASSA = 333;
	/** Above this a dog that is out slips its lead. */
	static final double TROPPA = 2.6, TREMA = 0.12;

	/** As far as this a bang frightens, by how loud it is, from 1 to 5. */
	static double arriva(int loud) {
		return loud < SOGLIA ? 0 : 12 + 12 * (loud - 1);
	}

	double adesso(long now) {
		return Math.max(0, quanta - Math.max(0, now - da) / (double) PASSA);
	}

	/** Another bang, so far off. */
	Paura scoppio(int loud, double far, long now) {
		return far > arriva(loud) ? this : new Paura(Math.min(4, adesso(now) + 0.35 + 0.2 * (loud - SOGLIA)), now);
	}

	/** Somebody has stayed beside it for so many ticks. */
	Paura accanto(int ticks, long now) {
		return new Paura(Math.max(0, adesso(now) - 3.0 * ticks / PASSA), now);
	}

	boolean trema(long now) {
		return adesso(now) > TREMA;
	}

	boolean scappa(long now) {
		return adesso(now) > TROPPA;
	}
}
