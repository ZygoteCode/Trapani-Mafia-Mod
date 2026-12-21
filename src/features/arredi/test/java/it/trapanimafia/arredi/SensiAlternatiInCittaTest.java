package it.trapanimafia.arredi;

import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.Materiali;
import it.trapanimafia.world.gen.CityChunkBuilder;
import it.trapanimafia.world.live.SensiAlternati;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.PalettedContainerFactory;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** The road works that take half a street put up in the generated streets (phase 19 [UL-19]): the lights, the barriers and the hole find their room. */
class SensiAlternatiInCittaTest {
	private static PalettedContainerFactory containers;
	private static CityRepository.Loaded city;

	@BeforeAll
	static void load() throws Exception {
		containers = GameBlocks.containers();
		city = CityRepository.get();
		SensiAlternati.register();
	}

	private static Town town(SensiAlternati.Sito s) {
		Map<Long, ProtoChunk> chunks = new HashMap<>();
		double[] a = s.point(-34, 0), b = s.point(SensiAlternati.CLOSED + 34, 0);
		for (int cx = (int) Math.floor(Math.min(a[0], b[0]) - 8) >> 4; cx <= (int) Math.floor(Math.max(a[0], b[0]) + 8) >> 4; cx++) {
			for (int cz = (int) Math.floor(Math.min(a[1], b[1]) - 8) >> 4; cz <= (int) Math.floor(Math.max(a[1], b[1]) + 8) >> 4; cz++) {
				ProtoChunk chunk = new ProtoChunk(new ChunkPos(cx, cz), UpgradeData.EMPTY, LevelHeightAccessor.create(-64, 960), containers, null);
				CityChunkBuilder.build(chunk, city);
				chunks.put((long) cx << 32 | cz & 0xFFFFFFFFL, chunk);
			}
		}
		return new Town(chunks);
	}

	@Test
	void everythingFindsItsRoom() {
		Map<String, int[]> pieces = new TreeMap<>();
		int sites = 0, dug = 0, lights = 0;
		for (long cycle = 0; cycle < 5; cycle++) {
			for (SensiAlternati.Sito s : SensiAlternati.of(city.data(), city.index(), cycle)) {
				Town town = town(s);
				sites++;
				String mine = "alternato/" + s.tratto().road() + "/";
				for (SetUps.SetUp u : SetUps.of(s.from())) {
					if (!u.id().startsWith(mine)) {
						continue;
					}
					BlockState first = u.blocks().get().values().iterator().next();
					String what = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(first.getBlock()).getPath();
					int[] n = pieces.computeIfAbsent(what, k -> new int[2]);
					n[town.raise(u) ? 0 : 1]++;
				}
				for (int[] c : SensiAlternati.dug(s)) {
					BlockState there = town.getBlockState(new BlockPos(c[0], CityTerrain.streetY(c[0], c[1]), c[1]));
					if (!there.is(Materiali.SCAVO) && !there.is(Materiali.ASFALTO_FRESATO) && !there.is(Materiali.ASFALTO_FRESCO) && !it.trapanimafia.world.StradaBlock.low(there)) {
						System.out.printf("non si scava: %s a %d,%d (%.1f lungo, %.1f di lato, mezza %.2f) %s%n", s.tratto().name(), c[0], c[1], s.along(c[0] + 0.5, c[1] + 0.5), s.across(c[0] + 0.5, c[1] + 0.5) * s.side(), s.tratto().half(), there);
					}
				}
				int[] hole = SensiAlternati.dug(s).get(3);
				BlockState ground = town.getBlockState(new BlockPos(hole[0], CityTerrain.streetY(hole[0], hole[1]), hole[1]));
				dug += ground.is(Materiali.SCAVO) || ground.is(Materiali.ASFALTO_FRESATO) || ground.is(Materiali.ASFALTO_FRESCO) ? 1 : 0;
				for (int way = 1; way >= -1; way -= 2) {
					lights += SensiAlternati.lights(s, way).stream().anyMatch(at -> town.getBlockState(new BlockPos(at[0], CityTerrain.streetY(at[0], at[1]) + 1, at[1])).getBlock() instanceof SemaforoBlock) ? 1 : 0;
				}
			}
		}
		StringBuilder out = new StringBuilder("cantieri in citta': " + sites + ", scavati " + dug + ", semafori " + lights);
		pieces.forEach((k, n) -> out.append(", ").append(k).append(' ').append(n[0]).append('/').append(n[0] + n[1]));
		System.out.println(out);
		assertTrue(dug == sites, "the ground is dug or milled at every site: " + dug + " of " + sites);
		assertTrue(lights >= sites * 2 * 0.95, "the lights on wheels find their place: " + lights + " of " + sites * 2);
		pieces.forEach((k, n) -> assertTrue(n[0] >= (n[0] + n[1]) * 0.75, k + " put up " + n[0] + " of " + (n[0] + n[1])));
	}
}
