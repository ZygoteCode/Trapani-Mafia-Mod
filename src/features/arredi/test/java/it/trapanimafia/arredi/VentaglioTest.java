package it.trapanimafia.arredi;

import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.Pendio;
import it.trapanimafia.world.StradaBlock;
import it.trapanimafia.world.gen.CityChunkBuilder;
import net.minecraft.core.BlockPos;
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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * In a square that climbs the slope goes round the corners of the terraces (phase 33): where it did not, between two slopes there was a pit three quarters of a block deep, that one saw as a
 * black triangle and stumbled into.
 */
class VentaglioTest {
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

	/** How high the paving of a column is; not a number where there is none, or where something stands on it. */
	private static double top(int x, int z) {
		int ground = CityTerrain.groundY(x, z);
		for (int y = ground + 3; y >= ground - 1; y--) {
			BlockState s = block(x, y, z);
			if (Pendio.puo(s)) {
				return y + Pendio.alto(s);
			}
			if (!s.isAir()) {
				return Double.NaN;
			}
		}
		return Double.NaN;
	}

	/** Five squares that climb. */
	private static Map<String, int[]> places() {
		Map<String, int[]> places = new LinkedHashMap<>();
		places.put("piazza Garibaldi", new int[] {-477, 358});
		places.put("Buseto Palizzolo", new int[] {17441, 1093});
		places.put("Partanna", new int[] {32377, 33068});
		places.put("Valderice", new int[] {9273, -2075});
		places.put("Salemi", new int[] {24728, 22795});
		return places;
	}

	/** A lamp post stands on the street, and not in a hole of it with the slope going up all round. */
	@Test
	void noLampInAHole() {
		Map<String, Integer> holes = new java.util.TreeMap<>();
		List<String> where = new ArrayList<>();
		int lamps = 0;
		for (Map.Entry<String, int[]> e : places().entrySet()) {
			for (int x = e.getValue()[0] - 36; x <= e.getValue()[0] + 36; x++) {
				for (int z = e.getValue()[1] - 36; z <= e.getValue()[1] + 36; z++) {
					int ground = CityTerrain.groundY(x, z);
					double under = Double.NaN;
					String what = null;
					for (int y = ground + 3; y >= ground - 1 && Double.isNaN(under); y--) {
						BlockState s = block(x, y, z);
						if (Pendio.puo(s)) {
							under = y + Pendio.alto(s);
						} else if (!s.isAir()) {
							what = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath();
						}
					}
					if (what == null || Double.isNaN(under)) {
						continue;
					}
					boolean lamp = what.startsWith("lampione_");
					lamps += lamp ? 1 : 0;
					int over = 0;
					for (int s = 0; s < 4; s++) {
						double a = top(x + (s < 2 ? s * 2 - 1 : 0), z + (s < 2 ? 0 : s * 2 - 5)) - under;
						over += a > 0.45 && a < 1.3 ? 1 : 0;
					}
					if (over >= 3) {
						holes.merge(what, 1, Integer::sum);
						if (lamp) {
							where.add(e.getKey() + " " + x + " " + z);
						}
					}
				}
			}
		}
		System.out.println("  " + lamps + " lamp posts; what stands in a hole: " + holes);
		assertTrue(lamps > 20, "" + lamps);
		assertTrue(where.isEmpty(), "lamp posts in a hole: " + where);
	}

	@Test
	void noPitsBetweenTheSlopes() {
		int pits = 0, paved = 0;
		List<String> where = new ArrayList<>();
		for (Map.Entry<String, int[]> e : places().entrySet()) {
			int cx = e.getValue()[0], cz = e.getValue()[1], r = 36, here = 0;
			double[][] t = new double[2 * r + 3][2 * r + 3];
			for (int i = 0; i < t.length; i++) {
				for (int k = 0; k < t.length; k++) {
					t[i][k] = top(cx - r - 1 + i, cz - r - 1 + k);
				}
			}
			for (int i = 1; i < t.length - 1; i++) {
				for (int k = 1; k < t.length - 1; k++) {
					if (Double.isNaN(t[i][k])) {
						continue;
					}
					paved++;
					// a side and the one round the corner from it both three quarters of a block higher, or more, and one of them a piece of slope
					boolean pit = false;
					for (int s = 0; s < 4 && !pit; s++) {
						double a = t[i + (s & 1) * 2 - 1][k] - t[i][k], b = t[i][k + (s >> 1) * 2 - 1] - t[i][k];
						pit = a > 0.6 && a < 1.01 && b > 0.6 && b < 1.01 && (slope(cx - r - 1 + i + (s & 1) * 2 - 1, cz - r - 1 + k) || slope(cx - r - 1 + i, cz - r - 1 + k + (s >> 1) * 2 - 1));
					}
					if (pit) {
						here++;
						where.add(e.getKey() + " " + (cx - r - 1 + i) + " " + (cz - r - 1 + k));
					}
				}
			}
			System.out.println("  " + e.getKey() + ": " + here + " pits");
			pits += here;
		}
		System.out.println("  " + pits + " pits on " + paved + " columns of paving; " + where.stream().limit(12).toList());
		assertTrue(paved > 8_000, "" + paved);
		assertTrue(pits * 1000 < paved, pits + " pits on " + paved + " columns: " + where.stream().limit(12).toList());
	}

	private static boolean slope(int x, int z) {
		int ground = CityTerrain.groundY(x, z);
		for (int y = ground + 3; y >= ground - 1; y--) {
			BlockState s = block(x, y, z);
			if (Pendio.puo(s)) {
				return StradaBlock.slope(s);
			}
		}
		return false;
	}
}
