package it.trapanimafia.world.gen.interior;

/** One room of a lot: where it is, what it is for, which dwelling it belongs to. */
public final class Space {
	/** Its number in the lot, from 1. */
	public final int id;
	public final int storey;
	/** The dwelling, shop or office it is part of; 0 for what belongs to everybody. */
	public final int unit;
	public Use use;
	/** Its columns, as numbers on the grid of the plot. */
	public final int[] cells;
	/** How many of them look out of a window. */
	final int light;
	/** The column where one comes in, and the one behind the last door on the way there; -1 where nobody can. */
	int entry = -1;

	Space(int id, int storey, int unit, Use use, int[] cells, int light) {
		this.id = id;
		this.storey = storey;
		this.unit = unit;
		this.use = use;
		this.cells = cells;
		this.light = light;
	}

	/** The columns of the room in the world: {x, z}. */
	public java.util.List<int[]> columns(Interior in) {
		java.util.List<int[]> out = new java.util.ArrayList<>();
		for (int i : cells) {
			out.add(new int[] {in.plot.x(i), in.plot.z(i)});
		}
		return out;
	}

	/** Where one comes in, or Integer.MIN_VALUE. */
	public int entryX(Interior in) {
		return entry < 0 ? Integer.MIN_VALUE : in.plot.x(entry);
	}

	public int entryZ(Interior in) {
		return entry < 0 ? Integer.MIN_VALUE : in.plot.z(entry);
	}

	/** Whether no window looks out of it. */
	public boolean blind() {
		return light == 0;
	}

	public int size() {
		return cells.length;
	}
}
