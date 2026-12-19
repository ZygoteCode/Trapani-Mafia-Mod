package it.trapanimafia.arredi;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A window of several blocks that shows whether somebody is at home (NC-15): with {@link #LIT} its panes are warm and glow in the
 * dark, and light comes out between the slats of its shutters. Nobody lights it with their hands: the town does, with the lamps of
 * the room behind it (TownLife).
 */
public class FinestraBlock extends MultiArredoBlock {
	public static final BooleanProperty LIT = BlockStateProperties.LIT;

	protected FinestraBlock(Properties properties, int[][] offsets, VoxelShape[] north, VoxelShape[] open, SoundEvent openSound, SoundEvent closeSound) {
		super(properties, offsets, north, open, openSound, closeSound);
		registerDefaultState(defaultBlockState().setValue(LIT, false));
	}

	/** A window; {@code open} is null for one that does not open. */
	public static MultiArredoBlock window(Properties properties, int[][] offsets, SoundEvent openSound, SoundEvent closeSound, VoxelShape[] closed, VoxelShape[] open) {
		return build(FinestraBlock::new, properties, offsets, closed, open, openSound, closeSound);
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(LIT);
	}

	/** The windows of one block: the glass bricks of the stairs. */
	public static class Fissa extends ArredoBlock {
		public Fissa(Properties properties, VoxelShape north) {
			super(properties, north);
			registerDefaultState(defaultBlockState().setValue(LIT, false));
		}

		@Override
		protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
			super.createBlockStateDefinition(builder);
			builder.add(LIT);
		}
	}

	/** The narrow windows of the flats, which open. */
	public static class Stretta extends ApribileBlock {
		public Stretta(Properties properties, VoxelShape north, SoundEvent openSound, SoundEvent closeSound) {
			super(properties, north, openSound, closeSound);
			registerDefaultState(defaultBlockState().setValue(LIT, false));
		}

		@Override
		protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
			super.createBlockStateDefinition(builder);
			builder.add(LIT);
		}
	}
}
