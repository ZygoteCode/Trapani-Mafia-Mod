package it.trapanimafia.viaggi;

import it.trapanimafia.arredi.GameBlocks;
import it.trapanimafia.core.provincia.Fermate;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.gen.CityChunkBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.PalettedContainerFactory;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** At the end of every trip one gets off by the stop, in the open: at Castellammare one came out in the ground floor of the house beside it (phase 33). */
class ArriviTest {
	private static PalettedContainerFactory containers;

	@BeforeAll
	static void load() throws Exception {
		containers = GameBlocks.containers();
	}

	/** The world as the generator makes it; the highest solid thing of a column is what the game counts as ground (SolidiTest). */
	private static final class Fatto implements Arrivi.Colonne {
		private final Map<Long, ProtoChunk> chunks = new HashMap<>();

		@Override
		public BlockState blocco(BlockPos at) {
			return chunks.computeIfAbsent((long) (at.getX() >> 4) << 32 | (at.getZ() >> 4) & 0xFFFFFFFFL, k -> {
				int cx = at.getX() >> 4, cz = at.getZ() >> 4, bx = cx << 4, bz = cz << 4;
				ProtoChunk chunk = new ProtoChunk(new ChunkPos(cx, cz), UpgradeData.EMPTY, LevelHeightAccessor.create(-64, 960), containers, null);
				CityChunkBuilder.build(chunk, CityRepository.over(bx - 4, bz - 4, bx + 19, bz + 19));
				return chunk;
			}).getBlockState(at);
		}

		@Override
		public int alto(int x, int z) {
			for (int y = it.trapanimafia.world.CityTerrain.groundY(x, z) + 90; ; y--) {
				BlockState s = blocco(new BlockPos(x, y, z));
				if (y <= -64 || !s.getFluidState().isEmpty() || s.isSolid() && !(s.getBlock() instanceof LeavesBlock)) {
					return y + 1;
				}
			}
		}
	}

	@Test
	void oneGetsOffByTheStop() {
		Fatto world = new Fatto();
		List<String> wrong = new ArrayList<>();
		double worst = 0;
		for (Fermate.Fermata f : Fermate.all()) {
			int[] at = Arrivi.posto(world, EmptyBlockGetter.INSTANCE, f.x(), f.z());
			double far = Math.hypot(at[0] - f.x(), at[1] - f.z());
			worst = Math.max(worst, far);
			if (far > 4 || it.trapanimafia.world.CityLocator.buildingAt(CityRepository.at(at[0], at[1]), at[0], at[1]) >= 0) {
				wrong.add(f.comune() + " " + f.mezzo() + ": " + Math.round(far) + " blocks from the stop");
			}
		}
		System.out.printf("  %d fermate, la piu' lontana a %.1f blocchi%n", Fermate.all().size(), worst);
		assertTrue(wrong.isEmpty(), wrong.toString());
	}
}
