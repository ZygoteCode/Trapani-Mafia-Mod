package it.trapanimafia.world.gen;

/** Stateless deterministic hashes: world generation must be identical on every run and every thread. */
public final class CityHash {
	private CityHash() {
	}

	public static long mix(long v) {
		long h = v * 0x9E3779B97F4A7C15L;
		h ^= h >>> 31;
		h *= 0xBF58476D1CE4E5B9L;
		return h ^ (h >>> 29);
	}

	public static int at(int x, int z, int salt) {
		long h = mix(((long) x << 32) ^ (z & 0xFFFFFFFFL) ^ ((long) salt * 0x632BE59BD9B4E019L));
		return (int) (h ^ (h >>> 32)) & 0x7FFFFFFF;
	}
}
