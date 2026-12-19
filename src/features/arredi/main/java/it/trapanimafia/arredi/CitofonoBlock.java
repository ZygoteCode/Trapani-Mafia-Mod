package it.trapanimafia.arredi;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.function.BiPredicate;

/**
 * The bells beside the door of the blocks of flats (E-28): one rings, and if somebody is at home they ask who it is. Who lives there
 * is the business of the residents, who answer through {@link #ANSWER}.
 */
public final class CitofonoBlock extends ArredoBlock {
	/** Answers whoever rings at a plate; false when nobody does. */
	public static BiPredicate<ServerPlayer, BlockPos> ANSWER = (player, pos) -> false;

	public CitofonoBlock(Properties properties, VoxelShape north) {
		super(properties, north);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (player instanceof ServerPlayer caller) {
			level.playSound(null, pos, SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), SoundSource.BLOCKS, 0.5f, 1.7f);
			if (!ANSWER.test(caller, pos)) {
				caller.sendOverlayMessage(Component.translatable("trapani_mafia.citofono.nobody"));
			}
		}
		return InteractionResult.SUCCESS;
	}
}
