package it.trapanimafia.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Map;

/** The trunk of a tree of the streets or of a palm: some pixels thick, not a metre, along any of the three axes. */
public final class FustoBlock extends RotatedPillarBlock {
	private final Map<Direction.Axis, VoxelShape> shapes;

	/** @param thick in pixels */
	public FustoBlock(Properties properties, int thick) {
		super(properties);
		double a = 8 - thick / 2.0, b = 8 + thick / 2.0;
		shapes = Map.of(Direction.Axis.X, Block.box(0, a, a, 16, b, b), Direction.Axis.Y, Block.box(a, 0, a, b, 16, b), Direction.Axis.Z, Block.box(a, a, 0, b, b, 16));
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return shapes.get(state.getValue(AXIS));
	}
}
