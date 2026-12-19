package it.trapanimafia.arredi;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A plaque, or anything of one block with words on it: the name of a street, an office, a milestone. */
public class TargaBlock extends ArredoBlock implements Scritto {
	private final Strip strip;

	public TargaBlock(Properties properties, VoxelShape north, Strip strip) {
		super(properties, north);
		this.strip = strip;
	}

	@Override
	public Strip strip() {
		return strip;
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
		super.setPlacedBy(level, pos, state, placer, stack);
		ScrittaEntity.named(level, pos, stack);
	}

	/** The same for a piece of several blocks: the pole of the bus stop, the board at the gates of a town. */
	public static final class Grande extends MultiArredoBlock implements Scritto {
		private final Strip strip;

		private Grande(Strip strip, Properties properties, int[][] offsets, VoxelShape[] north, VoxelShape[] open, SoundEvent openSound, SoundEvent closeSound) {
			super(properties, offsets, north, open, openSound, closeSound);
			this.strip = strip;
		}

		static MultiArredoBlock create(Properties properties, int[][] offsets, VoxelShape[] north, Strip strip) {
			return build((p, o, closed, open, s1, s2) -> new Grande(strip, p, o, closed, open, s1, s2), properties, offsets, north, null, null, null);
		}

		@Override
		public Strip strip() {
			return strip;
		}

		@Override
		public boolean written(BlockState state) {
			return state.getValue(partProperty()) == strip.part();
		}

		@Override
		public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
			super.setPlacedBy(level, pos, state, placer, stack);
			ScrittaEntity.named(level, partPos(pos, state.getValue(FACING), strip.part()), stack);
		}
	}
}
