package it.trapanimafia.world.gen.monument;

/**
 * What a monument puts in one column of blocks: block states as text ("minecraft:stone", "trapani_mafia:tufo",
 * "minecraft:smooth_sandstone_stairs[facing=east,half=top]"), by height above the paving in front of its door (0 the
 * paving itself, less than 0 the bottom of a basin). Text, so that a plan can be built, tested and drawn without the game; the generator turns it into
 * block states once.
 */
public final class Column {
	/** The heights go from MIN, included, to MAX, left out: down to the foot of the walls of a castle on its crag. */
	public static final int MIN = -40, MAX = 96;
	public static final String AIR = "minecraft:air";

	private final String[] blocks = new String[MAX - MIN];
	private boolean owned;

	/** Puts a block; heights out of range are ignored. */
	public Column set(int y, String state) {
		if (y >= MIN && y < MAX) {
			blocks[y - MIN] = state;
		}
		return this;
	}

	/** Puts the same block from y0 to y1, both included. */
	public Column fill(int y0, int y1, String state) {
		for (int y = y0; y <= y1; y++) {
			set(y, state);
		}
		return this;
	}

	public Column clear(int y0, int y1) {
		return fill(y0, y1, AIR);
	}

	public String get(int y) {
		return y >= MIN && y < MAX ? blocks[y - MIN] : null;
	}

	public boolean solid(int y) {
		String s = get(y);
		return s != null && !s.equals(AIR);
	}

	/**
	 * The whole column belongs to the monument: what it leaves out is air up to the sky, whatever was there. Without
	 * this only the blocks put are written (the ornaments that stand out over the street).
	 */
	public Column own() {
		owned = true;
		return this;
	}

	public boolean owned() {
		return owned;
	}

	/** The highest block put, or one less than MIN when there is none. */
	public int top() {
		for (int y = MAX - 1; y >= MIN; y--) {
			if (solid(y)) {
				return y;
			}
		}
		return MIN - 1;
	}

	public boolean empty() {
		return !owned && top() < MIN;
	}

	/** Empties the column, to use it for another one. */
	public Column reset() {
		java.util.Arrays.fill(blocks, null);
		owned = false;
		return this;
	}
}
