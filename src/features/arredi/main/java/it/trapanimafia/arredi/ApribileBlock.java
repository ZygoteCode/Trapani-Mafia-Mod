package it.trapanimafia.arredi;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A piece of one block that opens and closes with a right click: the narrow windows of the flats and their roller shutter. */
public class ApribileBlock extends ArredoBlock {
	private final SoundEvent openSound, closeSound;

	public ApribileBlock(Properties properties, VoxelShape north, SoundEvent openSound, SoundEvent closeSound) {
		super(properties, north);
		this.openSound = openSound;
		this.closeSound = closeSound;
		registerDefaultState(defaultBlockState().setValue(MultiArredoBlock.OPEN, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(MultiArredoBlock.OPEN);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		boolean open = !state.getValue(MultiArredoBlock.OPEN);
		level.setBlock(pos, state.setValue(MultiArredoBlock.OPEN, open), UPDATE_ALL);
		level.playSound(player, pos, open ? openSound : closeSound, SoundSource.BLOCKS, 1.0f, level.getRandom().nextFloat() * 0.1f + 0.9f);
		touched(level, pos);
		level.gameEvent(player, open ? GameEvent.BLOCK_OPEN : GameEvent.BLOCK_CLOSE, pos);
		return InteractionResult.SUCCESS;
	}
}
