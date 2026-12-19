package it.trapanimafia.arredi;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.VoxelShape;

/** What a click turns on and off: the lamps of the rooms, the one on the bedside table, the television. Lit when put down. */
public class AccendibileBlock extends ArredoBlock {
	public static final BooleanProperty LIT = BlockStateProperties.LIT;

	public AccendibileBlock(Properties properties, VoxelShape north, int light) {
		super(properties.lightLevel(state -> state.getValue(LIT) ? light : 0), north);
		registerDefaultState(defaultBlockState().setValue(LIT, true));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(LIT);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		boolean lit = !state.getValue(LIT);
		level.setBlock(pos, state.setValue(LIT, lit), UPDATE_ALL);
		level.playSound(player, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.3f, lit ? 0.6f : 0.5f);
		touched(level, pos);
		level.gameEvent(player, lit ? GameEvent.BLOCK_ACTIVATE : GameEvent.BLOCK_DEACTIVATE, pos);
		return InteractionResult.SUCCESS;
	}
}
