package it.trapanimafia.silvestro;

import java.util.ArrayList;
import java.util.List;

/** Where a table for the supper goes in a room (phase 31 [CB-15]): three cells in a row with room for the chairs on both sides. Pure. */
final class Apparecchia {
	/** Whether a cell of the room is free. */
	@FunctionalInterface
	interface Libera {
		boolean di(int x, int z);
	}

	/** The first cell of the table, whether it runs from west to east, and its chairs as x, z and the way who sits there looks. */
	record Posto(int x, int z, boolean est, List<int[]> sedie) {
	}

	private Apparecchia() {
	}

	/** The best place among those of a room: the one with the most chairs; null where not even four fit. */
	static Posto cerca(List<int[]> columns, Libera free) {
		Posto best = null;
		for (int[] c : columns) {
			for (boolean east : new boolean[] {true, false}) {
				int dx = east ? 1 : 0, dz = east ? 0 : 1;
				boolean all = true;
				for (int k = 0; k < 3; k++) {
					all &= free.di(c[0] + dx * k, c[1] + dz * k);
				}
				if (!all) {
					continue;
				}
				List<int[]> chairs = new ArrayList<>();
				for (int k = 0; k < 3; k++) {
					for (int side : new int[] {-1, 1}) {
						int x = c[0] + dx * k + dz * side, z = c[1] + dz * k + dx * side;
						if (free.di(x, z)) {
							chairs.add(new int[] {x, z, east ? side < 0 ? 2 : 0 : side < 0 ? 1 : 3});
						}
					}
				}
				if (chairs.size() >= 4 && (best == null || chairs.size() > best.sedie.size())) {
					best = new Posto(c[0], c[1], east, List.copyOf(chairs));
				}
			}
		}
		return best;
	}
}
