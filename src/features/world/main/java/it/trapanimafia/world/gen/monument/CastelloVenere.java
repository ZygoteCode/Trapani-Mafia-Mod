package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.city.CityFeatures.Building;

import java.util.List;

/**
 * The Castello di Venere, on the crag where the temple of Venus Erycina was: to the west, over the end of the steps that
 * climb from the road, the battlemented block with its three towers and the gate in the recess between the first two, a
 * window of two lights over it; along the cliff to the south a lower wall with square windows; all round the plateau the
 * wall that follows the rock, ruined, its northern side of squared stones (the wall of Daedalus, says the legend). Inside,
 * the open plateau with its natural ground, the well of Venus, the footings of rooms that are no more.
 */
final class CastelloVenere extends Rocca {
	static final long OSM = 721674795L;
	private static final int TERRACE = 11, GATE = -1775;

	private final Torre nord, centro, sud;
	private final int floor;

	CastelloVenere(List<Building> buildings, int index) {
		super(buildings, index);
		floor = ground(6949, GATE);
		nord = new Torre(6939, -1783, 6947, -1777, floor, TERRACE, 2, false, "east");
		centro = new Torre(6933, -1773, 6947, -1765, floor, TERRACE + 1, 2, false, "east");
		sud = new Torre(6938, -1764, 6946, -1758, floor, TERRACE, 2, false, "east");
	}

	@Override
	public int[] entrance() {
		return new int[] {6939, GATE};
	}

	@Override
	public int margin() {
		return 9; // the last stretch of the way up to the gate
	}

	@Override
	public Plaque plaque() {
		return new Plaque(6938, 3, GATE - 2, "west");
	}

	/** The passage of the gate, with the room over it. */
	private static boolean gate(int x, int z) {
		return x >= 6939 && x <= 6947 && Math.abs(z - GATE) <= 1;
	}

	/** The little courtyard behind the block, level with its doors. */
	private static boolean yard(int x, int z) {
		return x >= 6947 && x <= 6950 && z >= -1783 && z <= -1760;
	}

	private boolean keep(int x, int z) {
		return nord.depth(x, z) >= 0 || centro.depth(x, z) >= 0 || sud.depth(x, z) >= 0 || gate(x, z);
	}

	private boolean rampart(int x, int z) {
		return inside(x, z) && distance(x, z) < 1.7 && !(x < 6940 && z > -1775 && z < -1764);
	}

	@Override
	public boolean covers(int x, int z) {
		return keep(x, z) || yard(x, z) || rampart(x, z);
	}

	private static boolean approach(int x, int z) {
		return way(x, z, 1.7, 6924.9, -1769.6, 6930.5, -1773.2, 6938.5, GATE + 0.5);
	}

	@Override
	protected void column(int x, int z, Column c) {
		if (gate(x, z)) {
			passage(x, z, c);
		} else if (torre(x, z, nord, c) || torre(x, z, centro, c) || torre(x, z, sud, c)) {
			return;
		} else if (yard(x, z)) {
			c.own().fill(Math.min(0, ground(x, z)), floor - 1, ROCCIA).set(floor, CIOTTOLI);
		} else if (rampart(x, z)) {
			rampartColumn(x, z, c);
		} else if (approach(x, z)) {
			paving(x, z, CIOTTOLI, CIOTTOLI, (a, b) -> approach(a, b) || a == 6939 && Math.abs(b - GATE) <= 1 ? 1 : 0, c);
		} else if (inside(x, z)) {
			plateau(x, z, c);
		}
	}

	/** The way in climbs half a block at a time under a pointed vault; over it the room with the window of two lights. */
	private void passage(int x, int z, Column c) {
		int d = Math.abs(z - GATE), halves = Math.min(2 * floor, (x - 6939) / 2 * (floor > 2 ? 2 : 1));
		boolean face = x == 6939 || x == 6947, west = x == 6939;
		c.own().fill(-3, halves / 2, CIOTTOLI);
		c.clear(halves / 2 + 1, floor + 3).set(floor + 4, SOLAIO);
		if (halves % 2 != 0) {
			c.set(halves / 2 + 1, slab(CIOTTOLI, false));
		}
		if (d == 1) {
			c.set(floor + 3, stairs(CONCI, z < GATE ? "north" : "south", true)); // the shoulders of the pointed arch
		}
		if (x == 6943 && d == 0) {
			c.set(floor + 3, LANTERNA);
		}
		c.clear(floor + 5, TERRACE - 1).set(TERRACE, LASTRE);
		if (face) {
			c.fill(floor + 4, TERRACE, CONCI);
			if (west) {
				// the arms over the arch, the two lights over the arms
				c.set(floor + 4, d == 0 ? "minecraft:chiseled_stone_bricks" : CONCI);
			}
			c.fill(floor + 6, floor + 7, d == 0 ? COLONNA : AIR).set(floor + 8, d == 0 ? CONCI : stairs(CONCI, z < GATE ? "north" : "south", true));
			merlon(c, TERRACE, d == 1, CONCI);
		} else if (d == 1 && x == 6943) {
			c.set(floor + 5, "minecraft:spruce_stairs[facing=" + (z < GATE ? "north" : "south") + ",half=bottom]"); // the seats of the guard
		}
	}

	private void rampartColumn(int x, int z, Column c) {
		boolean edge = edge(x, z), front = x < 6953 && z > -1763, daedalus = z < -1776 && x < 6972;
		int plateau = inner(x, z, 5), top = front ? TERRACE - 3 : plateau + crest(x, z, 1, daedalus ? 5 : 4);
		if (front && z > -1746) {
			top++; // the corner over the cliff
		} else if (!front) {
			top = Math.min(top, ground(x, z) + 8); // where the rock falls away the wall goes down with it
		}
		wall(x, z, top, daedalus ? CONCI : ERICE, c);
		if (plateau - ground(x, z) >= 4) {
			c.fill(ground(x, z) - 1, plateau - 1 - hash(x / 3, z / 3, 12) % 3, ROCCIA); // the wall stands on the lip of the cliff
		}
		if (front && edge && top - 3 > ground(x, z) && Math.floorMod(x + 2 * z, 9) == 0) {
			c.fill(top - 3, top - 2, AIR); // the square windows over the void
		} else if (!front && edge && Math.floorMod(x * 2 + z, 13) == 0 && top > plateau + 2) {
			c.set(plateau + 2, AIR);
		}
	}

	/** On the open ground: the well, the footings of the rooms along the northern wall, stones of the temple lying about. */
	private void plateau(int x, int z, Column c) {
		int g = ground(x, z);
		double well = Math.hypot(x - 6976, z + 1757);
		if (well < 2.6) {
			if (well > 1.5) {
				c.fill(g, g + 1, CONCI);
			} else {
				c.fill(g - 6, g - 4, "minecraft:water").clear(g - 3, g);
			}
			return;
		}
		if (well < 4.2) {
			c.set(g, LASTRE);
			return;
		}
		int u = x - 6953, v = z + 1797;
		if (x > 6952 && x < 6971 && z < -1779 && g >= floor - 1 && distance(x, z) > 2) {
			if ((Math.floorMod(u, 6) == 0 || Math.floorMod(v, 7) == 0) && hash(x / 2, z / 2, 7) % 5 != 0 && Math.floorMod(u + v, 11) > 1) {
				c.fill(g + 1, g + 1 + hash(x / 3, z / 3, 9) % 2, ERICE);
			} else if (hash(x, z, 3) % 4 == 0) {
				c.set(g, CIOTTOLI);
			}
			return;
		}
		// drums and blocks of the temple, where they fell
		if (x > 6984 && x < 7004 && z > -1771 && z < -1749 && Math.floorMod(x * 7 + z * 11, 53) == 0) {
			c.set(g + 1, hash(x, z, 1) % 2 == 0 ? "minecraft:bone_block[axis=x]" : CONCI);
			return;
		}
		// trodden earth, with the rock that shows through and some grass along the walls
		int bare = hash(x, z, 5) % 12;
		if (bare < (distance(x, z) > 6 ? 10 : 4)) {
			c.set(g, bare == 0 ? ROCCIA : bare < 3 ? "minecraft:coarse_dirt" : "minecraft:dirt_path");
		}
		for (int[] t : new int[][] {{6956, -1772}, {6961, -1766}, {6958, -1781}, {7000, -1772}}) {
			tree(x, z, t[0], t[1], 3, "minecraft:oak_log[axis=y]", "foglie_olivo", c);
		}
	}
}
