package it.trapanimafia.arredi;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A fountain of the squares of Trapani: a piece bigger than a block whose water runs. Near the player the client lets the
 * drops fall from every spout, splashes them where they land and plays the sound of the water now and then.
 */
public final class FontanaBlock extends MultiArredoBlock implements net.minecraft.world.level.block.EntityBlock {
	/**
	 * Where the water leaves the stone and where it lands, for the piece facing north: {x, y, z, x, y, z} in blocks from
	 * the lower corner of part 0.
	 */
	private final double[][] jets;

	private FontanaBlock(double[][] jets, Properties properties, int[][] offsets, VoxelShape[] north, VoxelShape[] open, SoundEvent openSound,
			SoundEvent closeSound) {
		super(properties, offsets, north, open, openSound, closeSound);
		this.jets = jets;
	}

	static MultiArredoBlock fountain(double[][] jets, Properties properties, int[][] offsets, VoxelShape... north) {
		return build((p, o, closed, open, s1, s2) -> new FontanaBlock(jets, p, o, closed, open, s1, s2), properties, offsets, north, null, null, null);
	}

	/** The stone, and who stands on it, are of free faces, as the statues are ({@link StatuaBlock}). */
	@Override
	public net.minecraft.world.level.block.entity.BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return state.getValue(partProperty()) == 0 ? new StatuaEntity(pos, state) : null;
	}

	@Override
	protected net.minecraft.world.level.block.RenderShape getRenderShape(BlockState state) {
		return net.minecraft.world.level.block.RenderShape.INVISIBLE;
	}

	/** The jets, to check them. */
	public double[][] jets() {
		return jets;
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (state.getValue(partProperty()) != 0) {
			return;
		}
		Direction facing = state.getValue(FACING);
		for (double[] jet : jets) {
			double t = random.nextDouble();
			// a drop somewhere on its arc: level at the spout, steeper and steeper as it falls
			double x = jet[0] + (jet[3] - jet[0]) * t, y = jet[1] + (jet[4] - jet[1]) * t * t, z = jet[2] + (jet[5] - jet[2]) * t;
			double[] at = turned(facing, x, z), end = turned(facing, jet[3], jet[5]);
			level.addParticle(ParticleTypes.FALLING_WATER, pos.getX() + at[0], pos.getY() + y, pos.getZ() + at[1], 0, 0, 0);
			level.addParticle(ParticleTypes.SPLASH, pos.getX() + end[0] + random.nextGaussian() * 0.08, pos.getY() + jet[4], pos.getZ() + end[1]
					+ random.nextGaussian() * 0.08, 0, 0.1, 0);
		}
		if (random.nextInt(24) == 0) {
			level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, SoundEvents.WATER_AMBIENT, SoundSource.BLOCKS,
					0.35f + random.nextFloat() * 0.2f, 1.1f + random.nextFloat() * 0.3f, false);
		}
	}

	/** A point of the piece facing north, where the piece faces {@code facing}: turned round the middle of its block. */
	static double[] turned(Direction facing, double x, double z) {
		double dx = x - 0.5, dz = z - 0.5;
		return switch (facing) {
			case EAST -> new double[] {0.5 - dz, 0.5 + dx};
			case SOUTH -> new double[] {0.5 - dx, 0.5 - dz};
			case WEST -> new double[] {0.5 + dz, 0.5 - dx};
			default -> new double[] {x, z};
		};
	}
}
