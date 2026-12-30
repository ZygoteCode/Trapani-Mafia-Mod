package it.trapanimafia.world;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The ground behind the sea walls (phase 33). The laser that has measured the town goes from the top of a wall down to the beach in one slope, and some of that slope falls on the wrong
 * side: beside the wall, in the middle of the asphalt, there were pits of three and four metres. Here what is lower than all there is around it, within the width of a street, is filled
 * up to it; a street that really goes down is wider than that, and stays as it is.
 * <p>
 * It is the closing of the image processing: at each point the highest ground within reach, then the lowest of those. What is below the walls does not count.
 */
final class Terrapieno {
	/** How far one looks each way, in blocks: a pit up to twice as wide is filled. */
	static final int R = 7;
	private static final int SIDE = 16 + 4 * R, NONE = Integer.MIN_VALUE;

	/** What there is at a column: its height, or {@link Integer#MIN_VALUE} for the beach and the sea. */
	@FunctionalInterface
	interface Terra {
		int y(int x, int z);
	}

	private final Terra terra;
	private final Map<Long, int[]> kept = new ConcurrentHashMap<>(), raw = new ConcurrentHashMap<>();

	Terrapieno(Terra terra) {
		this.terra = terra;
	}

	/** The level of a column once the pits have been filled: never lower than the ground it has. */
	int y(int x, int z) {
		int cx = x >> 4, cz = z >> 4;
		int[] all = kept.computeIfAbsent(((long) cx << 32) | (cz & 0xFFFFFFFFL), k -> close(cx << 4, cz << 4));
		int y = all[(z & 15) * 16 + (x & 15)];
		return y == NONE ? terra.y(x, z) : y;
	}

	/** The sixteen by sixteen columns from (x0, z0). */
	private int[] close(int x0, int z0) {
		int from = 2 * R;
		int[] ground = new int[SIDE * SIDE];
		for (int j = 0; j < SIDE; j++) {
			for (int i = 0; i < SIDE; i++) {
				int x = x0 - from + i, z = z0 - from + j;
				ground[j * SIDE + i] = raw(x >> 4, z >> 4)[(z & 15) * 16 + (x & 15)];
			}
		}
		int[] high = sweep(sweep(ground, true, true), false, true), low = sweep(sweep(high, true, false), false, false);
		int[] out = new int[256];
		for (int j = 0; j < 16; j++) {
			for (int i = 0; i < 16; i++) {
				int at = (j + from) * SIDE + i + from;
				out[j * 16 + i] = ground[at] == NONE || low[at] == NONE ? NONE : Math.max(ground[at], low[at]);
			}
		}
		return out;
	}

	/** The ground as it is, sixteen by sixteen columns at a time: seven pieces around ask for the same. */
	private int[] raw(int cx, int cz) {
		return raw.computeIfAbsent(((long) cx << 32) | (cz & 0xFFFFFFFFL), k -> {
			int[] out = new int[256];
			for (int j = 0; j < 16; j++) {
				for (int i = 0; i < 16; i++) {
					out[j * 16 + i] = terra.y((cx << 4) + i, (cz << 4) + j);
				}
			}
			return out;
		});
	}

	/** Along the rows or along the columns, the highest or the lowest of what is within reach. */
	private static int[] sweep(int[] of, boolean rows, boolean highest) {
		int[] out = new int[of.length];
		for (int j = 0; j < SIDE; j++) {
			for (int i = 0; i < SIDE; i++) {
				int best = NONE;
				for (int d = -R; d <= R; d++) {
					int a = rows ? i + d : i, b = rows ? j : j + d;
					int v = a < 0 || b < 0 || a >= SIDE || b >= SIDE ? NONE : of[b * SIDE + a];
					best = v == NONE ? best : best == NONE ? v : highest ? Math.max(best, v) : Math.min(best, v);
				}
				out[j * SIDE + i] = best;
			}
		}
		return out;
	}
}
