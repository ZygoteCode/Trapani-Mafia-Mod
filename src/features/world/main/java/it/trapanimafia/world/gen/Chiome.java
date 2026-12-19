package it.trapanimafia.world.gen;

/**
 * Where the blocks of the crown of a palm go: (east, up, south) from the one over its trunk, in the order of their
 * {@code parte}, for a crown that faces north. Written by tools/gen_palme.py with the models: do not touch.
 */
public final class Chiome {
	public static final int[][] DATTERO = {
			{0, 0, 0}, {-1, -1, 0}, {-1, 0, -1}, {-1, 0, 1}, {0, -1, -1}, {0, -1, 1}, {0, 0, -2}, {0, 0, 2}, {0, 1, 1}, {1, -1, 0},
			{2, 0, 0}, {-2, 0, -1}, {-2, 1, 0}, {-1, 0, 2}, {1, 0, -2}, {1, 1, -1}, {2, 0, 1}};
	public static final int[][] CANARIE = {
			{0, 0, 0}, {-2, 0, 0}, {-1, -1, 0}, {0, 0, -2}, {0, 1, 1}, {0, 2, 0}, {1, -1, 0}, {-2, 0, 1}, {-1, -2, 0}, {-1, 1, -1},
			{0, -1, 2}, {0, 0, -3}, {0, 0, 3}, {0, 1, 2}, {1, 0, 2}, {1, 1, -1}, {1, 1, 1}, {2, -1, 0}, {2, 0, 1}, {3, 0, 0},
			{-3, -1, 0}, {-2, 0, -2}, {-1, -2, -1}, {-1, -1, -2}, {-1, 1, -2}, {0, -2, 2}, {0, -1, 3}, {1, 1, -2}, {2, -1, 1}, {2, 0, 2},
			{2, 2, 0}, {-2, 1, 2}, {2, -1, -2}};
	public static final int[][] WASHINGTONIA = {
			{0, 0, 0}, {0, 0, -1}, {0, 0, 1}, {1, 0, 0}, {-1, -1, 0}, {-1, 0, -1}, {-1, 0, 1}, {-1, 1, 0}, {0, -1, -1}, {1, -1, 0},
			{1, 0, -1}, {1, 0, 1}};

	private Chiome() {
	}

	/** Where (east, up, south) from the trunk goes when the crown that faces north faces that way instead. */
	public static int[] turned(int[] o, net.minecraft.core.Direction facing) {
		return switch (facing) {
			case EAST -> new int[] {-o[2], o[1], o[0]};
			case SOUTH -> new int[] {-o[0], o[1], -o[2]};
			case WEST -> new int[] {o[2], o[1], -o[0]};
			default -> o;
		};
	}
}
