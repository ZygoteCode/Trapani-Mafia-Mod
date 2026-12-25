package it.trapanimafia.arredi;

import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.gen.CityChunkBuilder;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.material.FluidState;

import java.util.HashMap;
import java.util.Map;

/** Some chunks of the city built for a test, looked at as a world: what is put up in the streets is tried on the real ground. */
public final class Town implements BlockGetter {
	private final Map<Long, ProtoChunk> chunks = new HashMap<>();

	public Town(int x0, int z0, int x1, int z1) throws Exception {
		CityRepository.Loaded city = CityRepository.get();
		for (int cz = z0 >> 4; cz <= z1 >> 4; cz++) {
			for (int cx = x0 >> 4; cx <= x1 >> 4; cx++) {
				ProtoChunk chunk = new ProtoChunk(new ChunkPos(cx, cz), UpgradeData.EMPTY, LevelHeightAccessor.create(-64, 960), GameBlocks.containers(), null);
				CityChunkBuilder.build(chunk, city);
				chunks.put(key(cx, cz), chunk);
			}
		}
	}

	public Town(Map<Long, ProtoChunk> built) {
		chunks.putAll(built);
	}

	/** Puts some blocks there, as they are. */
	void mette(Map<BlockPos, BlockState> blocks) {
		blocks.forEach((p, s) -> {
			if (at(p) != null) {
				at(p).setBlockState(p, s, 0);
			}
		});
	}

	/** Builds what is still missing under some blocks: for who looks at one thing in each of many towns. */
	public void prepara(CityRepository.Loaded city, java.util.Set<BlockPos> blocks) throws Exception {
		for (BlockPos p : blocks) {
			if (!has(p.getX(), p.getZ())) {
				ProtoChunk chunk = new ProtoChunk(new ChunkPos(p.getX() >> 4, p.getZ() >> 4), UpgradeData.EMPTY, LevelHeightAccessor.create(-64, 960), GameBlocks.containers(), null);
				CityChunkBuilder.build(chunk, city);
				chunks.put(key(p.getX() >> 4, p.getZ() >> 4), chunk);
			}
		}
	}

	/** Whether something finds its room on the ground as the generator builds it, with its trees, its lamps, its walls: for who looks for a place. */
	public boolean ciSta(CityRepository.Loaded city, Map<BlockPos, BlockState> blocks) {
		try {
			prepara(city, blocks.keySet());
		} catch (Exception e) {
			throw new IllegalStateException(e);
		}
		return SetUps.fits(this, blocks);
	}

	static long key(int cx, int cz) {
		return (long) cx << 32 | cz & 0xFFFFFFFFL;
	}

	private ProtoChunk at(BlockPos p) {
		return chunks.get(key(p.getX() >> 4, p.getZ() >> 4));
	}

	/** Whether the chunk of a column has been built. */
	boolean has(int x, int z) {
		return chunks.containsKey(key(x >> 4, z >> 4));
	}

	@Override
	public BlockState getBlockState(BlockPos p) {
		ProtoChunk chunk = at(p);
		return chunk == null ? Blocks.AIR.defaultBlockState() : chunk.getBlockState(p);
	}

	@Override
	public FluidState getFluidState(BlockPos p) {
		return getBlockState(p).getFluidState();
	}

	@Override
	public BlockEntity getBlockEntity(BlockPos p) {
		return null;
	}

	@Override
	public int getHeight() {
		return 960;
	}

	@Override
	public int getMinY() {
		return -64;
	}

	/** Puts up what finds its room, as the game does. @return whether it did */
	public boolean raise(SetUps.SetUp s) {
		java.util.function.Predicate<Map<BlockPos, BlockState>> built = m -> m.keySet().stream().allMatch(p -> has(p.getX(), p.getZ()));
		Map<BlockPos, BlockState> blocks = built.test(s.blocks().get()) ? s.fitting(this, built) : null;
		if (blocks == null) {
			return false;
		}
		blocks.forEach((p, state) -> {
			BlockPos under = p.below();
			if (SetUps.lifts(s, state) && !it.trapanimafia.world.StradaBlock.low(getBlockState(p)) && it.trapanimafia.world.StradaBlock.low(getBlockState(under))) {
				at(under).setBlockState(under, it.trapanimafia.world.StradaBlock.at(getBlockState(under), it.trapanimafia.world.StradaBlock.WHOLE), 0);
			}
			at(p).setBlockState(p, state, 0);
		});
		return true;
	}
}
