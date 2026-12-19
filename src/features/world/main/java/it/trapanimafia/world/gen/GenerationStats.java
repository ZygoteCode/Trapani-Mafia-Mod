package it.trapanimafia.world.gen;

import java.util.concurrent.atomic.AtomicLong;

/** Lock-free counters of chunk generation cost, reported by {@code /trapani performance} and the autotests. */
public final class GenerationStats {
	private static final AtomicLong CHUNKS = new AtomicLong();
	private static final AtomicLong NANOS = new AtomicLong();
	private static final AtomicLong MAX_NANOS = new AtomicLong();
	/** Signs placed on facades (shop signs, plaques) since the start. */
	static final AtomicLong signs = new AtomicLong();
	/** Boats moored in the harbour by the generator since the start. */
	static final AtomicLong boats = new AtomicLong();
	/** Half slabs laid on the lower side of the steps of the streets (NC-9) since the start. */
	static final AtomicLong stepSlabs = new AtomicLong();
	/** Trees of OpenStreetMap planted by the generator (TF-13) since the start. */
	static final AtomicLong trees = new AtomicLong();

	private GenerationStats() {
	}

	static void record(long nanos) {
		CHUNKS.incrementAndGet();
		NANOS.addAndGet(nanos);
		MAX_NANOS.accumulateAndGet(nanos, Math::max);
	}

	public static long chunks() {
		return CHUNKS.get();
	}

	public static double averageMillis() {
		long c = CHUNKS.get();
		return c == 0 ? 0 : NANOS.get() / 1e6 / c;
	}

	public static double maxMillis() {
		return MAX_NANOS.get() / 1e6;
	}

	public static long signsPlaced() {
		return signs.get();
	}

	public static long boatsMoored() {
		return boats.get();
	}

	public static long stepSlabsLaid() {
		return stepSlabs.get();
	}

	public static long treesPlanted() {
		return trees.get();
	}
}
