package it.trapanimafia.world.gen.interior;

import it.trapanimafia.world.gen.Names;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The blocks inside one lot, column by column from the paving of the ground floor (0) to what stands on the terrace: written as
 * text, each name once. A name that starts with {@code @} is a stuff of the house (its wall, its roof), known to the generator.
 */
public final class Voxels {
	private final int columns;
	/** The highest row, over the roof with its cabin. */
	public final int top;
	/** The number of the block of each cell: wide while the house is being made, a byte each once it is done ({@link #seal}). */
	private char[] at;
	private byte[] small;
	private List<String> names = new ArrayList<>();
	private Map<String, Character> ids = new HashMap<>();
	private String last;
	private char lastId;

	Voxels(int columns, int top) {
		this.columns = columns;
		this.top = top;
		at = new char[columns * (top + 1)];
		names.add(null);
	}

	void set(int column, int y, String state) {
		if (y < 0 || y > top) {
			return;
		}
		if (state == null) {
			at[y * columns + column] = 0;
			return;
		}
		if (!state.equals(last)) {
			// a floor, a wall: the same name many times over
			last = state;
			lastId = ids.computeIfAbsent(Names.one(state), s -> {
				names.add(s);
				return (char) (names.size() - 1);
			});
		}
		at[y * columns + column] = lastId;
	}

	/** The house is done: what was needed only to write is let go. Nothing more can be written. */
	void seal() {
		ids = null;
		last = null;
		names = List.copyOf(names.subList(1, names.size()));
		if (names.size() < 256) {
			small = new byte[at.length];
			for (int i = 0; i < at.length; i++) {
				small[i] = (byte) at[i];
			}
			at = null;
		}
	}

	/** The block at a row of a column, null where the plan has nothing to say. */
	public String get(int column, int y) {
		return name(id(column, y));
	}

	private String name(int id) {
		return id == 0 ? null : ids == null ? names.get(id - 1) : names.get(id);
	}

	/** The number of that block, 0 for nothing. */
	public int id(int column, int y) {
		return y < 0 || y > top ? 0 : small != null ? small[y * columns + column] & 0xFF : at[y * columns + column];
	}

	/** Every block of the lot by its number, the first one null. */
	public List<String> names() {
		List<String> out = new ArrayList<>();
		for (int id = 0; id <= (ids == null ? names.size() : names.size() - 1); id++) {
			out.add(name(id));
		}
		return out;
	}

	boolean empty(int column, int y) {
		return id(column, y) == 0;
	}
}
