package it.trapanimafia.arredi;

import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.gen.CityChunkBuilder;
import it.trapanimafia.world.gen.EriceWalls;
import it.trapanimafia.world.gen.monument.Monument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Through the posterns of the walls of Erice one walks, in the town as it is built (phase 33): in the game two out of five were shut, by the slope of the path under their lintel. */
class PostierleTest {
	private static PalettedContainerFactory containers;
	private static final Map<Long, ProtoChunk> CHUNKS = new HashMap<>();

	@BeforeAll
	static void load() throws Exception {
		containers = GameBlocks.containers();
	}

	private static BlockState block(int x, int y, int z) {
		return CHUNKS.computeIfAbsent(Town.key(x >> 4, z >> 4), k -> {
			int cx = x >> 4, cz = z >> 4, bx = cx << 4, bz = cz << 4;
			ProtoChunk chunk = new ProtoChunk(new ChunkPos(cx, cz), UpgradeData.EMPTY, LevelHeightAccessor.create(-64, 960), containers, null);
			CityChunkBuilder.build(chunk, CityRepository.over(bx - 4, bz - 4, bx + 19, bz + 19));
			return chunk;
		}).getBlockState(new BlockPos(x, y, z));
	}

	private static String name(BlockState s) {
		return BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath();
	}

	@Test
	void oneWalksThroughThem() {
		CityRepository.Loaded city = CityRepository.get();
		EriceWalls.Plan plan = EriceWalls.of(city.data(), null);
		int open = 0;
		List<String> shut = new ArrayList<>();
		for (int w = 0; w < city.data().barriers().size(); w++) {
			if (!plan.wall(w)) {
				continue;
			}
			var line = city.data().barriers().get(w).line();
			for (int x = line.minX / 10 - 1; x <= line.maxX / 10 + 1; x++) {
				for (int z = line.minZ / 10 - 1; z <= line.maxZ / 10 + 1; z++) {
					if (line.distance(x * 10.0 + 5, z * 10.0 + 5) > 12 || CityTerrain.built(city.data(), city.index(), x, z) || !EriceWalls.cell(city.data(), plan, w, x, z).postern()) {
						continue;
					}
					if (!Monument.near(city.data(), x, z, x, z).isEmpty()) {
						continue; // there one goes through the gate that stands on it
					}
					var way = CityLocator.nearestStreet(city, x, z, 6);
					if (way != null && way.road().kind().carriesCars()) {
						continue;
					}
					int ground = CityTerrain.groundY(x, z), floor = Integer.MIN_VALUE;
					for (int y = ground - 1; y <= ground + 2; y++) {
						floor = !block(x, y, z).isAir() && block(x, y + 1, z).isAir() && block(x, y + 2, z).isAir() ? y : floor;
					}
					if (floor != Integer.MIN_VALUE) {
						open++;
						continue;
					}
					List<String> column = new ArrayList<>();
					for (int y = ground - 1; y <= ground + 6; y++) {
						column.add(name(block(x, y, z)));
					}
					shut.add(x + " " + z + " (ground " + ground + ", crest " + EriceWalls.cell(city.data(), plan, w, x, z).crest() + ") " + column);
				}
			}
		}
		System.out.println("  posterns: " + open + " columns open, " + shut.size() + " shut");
		shut.forEach(s -> System.out.println("    " + s));
		assertTrue(open > 20);
		assertEquals(List.of(), shut);
	}
}
