package it.trapanimafia.arredi;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A piece with words on it: the board of a shop, the plaque of a street, the pole of the bus stop. The model leaves room for them
 * ({@link Strip}); the words are in its block entity ({@link ScrittaEntity}) and the client writes them.
 */
public interface Scritto extends EntityBlock {
	/**
	 * Where the words go on the piece that faces north, in pixels from the corner of its first cell.
	 *
	 * @param part the cell that keeps the words, for a piece of several
	 * @param z    the plane just before the face
	 * @param back the plane before the other face, which has the same words; NaN where there is none
	 * @param ink  their colour, when the words do not bring their own
	 * @param font the typeface, under assets/trapani_mafia/font, when the words do not bring their own
	 * @param bright whether they are lamps, that shine in the dark
	 * @param words what is written on it when nobody has written anything
	 */
	record Strip(int part, double x, double y, double z, double wide, double high, double back, int ink, String font, boolean bright, java.util.List<String> words) {
	}

	Strip strip();

	/** Whether this state is the one that keeps the words. */
	default boolean written(BlockState state) {
		return true;
	}

	@Override
	default BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return written(state) ? new ScrittaEntity(pos, state) : null;
	}
}
