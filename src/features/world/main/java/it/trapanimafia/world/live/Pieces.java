package it.trapanimafia.world.live;

import it.trapanimafia.arredi.ArrediFeature;
import it.trapanimafia.arredi.ArrediInterni;
import it.trapanimafia.arredi.MultiArredoBlock;
import it.trapanimafia.core.TrapaniIds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.LinkedHashMap;
import java.util.Map;

/** The blocks of a thing made of pieces of furniture, put together one piece after the other. */
public final class Pieces {
	private final Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();

	/** The way 0 north, 1 east, 2 south, 3 west of the plans, as the game has it. */
	public static Direction way(int way) {
		return new Direction[] {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST}[way & 3];
	}

	/** A block of the mod by its name. */
	public static Block block(String id) {
		Block b = ArrediInterni.all().get(id);
		return b != null ? b : BuiltInRegistries.BLOCK.getValue(TrapaniIds.id(id));
	}

	/**
	 * A piece with its first cell at (x, y, z), looking {@code way}: a stall looks at who buys. A big one runs from there to the right of
	 * who looks at it from behind.
	 */
	public Pieces add(String id, int x, int y, int z, int way) {
		Block b = block(id);
		if (b == Blocks.AIR) {
			throw new IllegalArgumentException("no piece named " + id);
		}
		Direction facing = way(way);
		BlockPos at = new BlockPos(x, y, z);
		BlockState state = b.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, facing);
		if (b instanceof MultiArredoBlock big) {
			for (int k = 0; k < big.parts(); k++) {
				blocks.put(big.partPos(at, facing, k), state.setValue(big.partProperty(), k));
			}
		} else {
			blocks.put(at, state);
		}
		return this;
	}

	/** What lies on the bottom, with the water round it. */
	public Pieces sommersi() {
		blocks.replaceAll((at, s) -> s.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED)
				? s.setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED, true) : s);
		return this;
	}

	/** A block of the game. */
	public Pieces add(BlockState state, int x, int y, int z) {
		blocks.put(new BlockPos(x, y, z), state);
		return this;
	}

	public Map<BlockPos, BlockState> blocks() {
		return blocks;
	}

	/** The chair of the old houses, for who sits out in the evening. */
	public static Block chair() {
		return ArrediFeature.SEDIA_IMPAGLIATA;
	}
}
