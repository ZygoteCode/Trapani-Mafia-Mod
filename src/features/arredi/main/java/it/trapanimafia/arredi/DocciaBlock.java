package it.trapanimafia.arredi;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The shower of a lido: a click and it runs, cold, on whoever stands under it. */
public final class DocciaBlock extends MultiArredoBlock {
	private DocciaBlock(Properties properties, int[][] offsets, VoxelShape[] north, VoxelShape[] open, SoundEvent openSound, SoundEvent closeSound) {
		super(properties, offsets, north, open, openSound, closeSound);
	}

	static MultiArredoBlock shower(Properties properties, int[][] offsets, VoxelShape... north) {
		return build(DocciaBlock::new, properties, offsets, north, null, null, null);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (level instanceof ServerLevel server) {
			BlockPos foot = origin(pos, state);
			Direction facing = state.getValue(FACING);
			double[] at = FontanaBlock.turned(facing, 0.5, 6.4 / 16);
			server.sendParticles(ParticleTypes.FALLING_WATER, foot.getX() + at[0], foot.getY() + 2.15, foot.getZ() + at[1], 40, 0.12, 0.02, 0.12, 0);
			server.sendParticles(ParticleTypes.SPLASH, foot.getX() + at[0], foot.getY() + 0.15, foot.getZ() + at[1], 30, 0.2, 0.02, 0.2, 0.1);
			level.playSound(null, foot, SoundEvents.WATER_AMBIENT, SoundSource.BLOCKS, 0.8f, 1.5f);
			player.clearFire();
		}
		return InteractionResult.SUCCESS;
	}
}
