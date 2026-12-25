package it.trapanimafia.arredi;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The curtain of beads before a door left open in summer (phase 15): one walks through it, and it rattles; a click ties it to a side. */
public class TendaBlock extends MultiArredoBlock {
	private TendaBlock(Properties properties, int[][] offsets, VoxelShape[] north, VoxelShape[] open, SoundEvent openSound, SoundEvent closeSound) {
		super(properties, offsets, north, open, openSound, closeSound);
	}

	static MultiArredoBlock tenda(Properties properties, int[][] parts, VoxelShape[] shapes) {
		return build(TendaBlock::new, properties, parts, shapes, shapes, SoundEvents.BAMBOO_WOOD_FENCE_GATE_OPEN, SoundEvents.BAMBOO_WOOD_FENCE_GATE_CLOSE);
	}

	@Override
	protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effects, boolean moves) {
		if (!level.isClientSide() && state.getValue(partProperty()) == 0 && !state.getValue(OPEN) && entity.tickCount % 7 == 0 && entity.getDeltaMovement().horizontalDistanceSqr() > 1e-4) {
			level.playSound(null, pos, SoundEvents.BAMBOO_WOOD_BUTTON_CLICK_ON, SoundSource.BLOCKS, 0.4f, 1.6f + level.getRandom().nextFloat() * 0.4f);
		}
	}
}
