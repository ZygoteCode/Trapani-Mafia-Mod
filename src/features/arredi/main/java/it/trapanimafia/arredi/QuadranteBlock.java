package it.trapanimafia.arredi;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A dial of the monuments of Trapani (TF-19), three blocks wide, or two like that of the railway station; numbered like every
 * piece bigger than a block: from the lower row up. The stone and the marks are the model; the hands, or the moon in its round
 * hole, are drawn by the client at the time of the world, from the block entity of the part in the middle, or of the first of four
 * ({@link QuadranteEntity}).
 */
public final class QuadranteBlock extends MultiArredoBlock implements EntityBlock {
	/** The part in the middle of the nine. */
	public static final int MIDDLE = 4;
	static final int[][] PARTS = {{0, 0}, {1, 0}, {2, 0}, {0, 1}, {1, 1}, {2, 1}, {0, 2}, {1, 2}, {2, 2}}, SMALL = {{0, 0}, {1, 0}, {0, 1}, {1, 1}};

	private final QuadranteTime kind;

	private QuadranteBlock(QuadranteTime kind, Properties properties, int[][] offsets, VoxelShape[] north, VoxelShape[] open, SoundEvent openSound,
			SoundEvent closeSound) {
		super(properties, offsets, north, open, openSound, closeSound);
		this.kind = kind;
	}

	/** A dial that tells {@code kind}, each of its nine parts, or of its four, with the same shape. */
	static MultiArredoBlock dial(QuadranteTime kind, Properties properties, int[][] parts, VoxelShape north) {
		VoxelShape[] shapes = new VoxelShape[parts.length];
		java.util.Arrays.fill(shapes, north);
		return build((p, offsets, closed, open, s1, s2) -> new QuadranteBlock(kind, p, offsets, closed, open, s1, s2), properties, parts, shapes, null, null, null);
	}

	/** Whether it is one of the dials two blocks wide, whose middle is the corner of its four parts. */
	public boolean small() {
		return partProperty().getPossibleValues().size() == SMALL.length;
	}

	public QuadranteTime kind() {
		return kind;
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return state.getValue(partProperty()) == (small() ? 0 : MIDDLE) ? new QuadranteEntity(pos, state) : null;
	}
}
