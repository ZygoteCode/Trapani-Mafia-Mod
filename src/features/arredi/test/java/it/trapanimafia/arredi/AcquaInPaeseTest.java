package it.trapanimafia.arredi;

import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.provincia.AcquaInPaese;
import it.trapanimafia.provincia.Piazze;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.gen.CityChunkBuilder;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.chunk.PalettedContainerFactory;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** The tanker and the burst main in the real towns (phase 20 [PV-14]): a level street for each of them, room for the lorry, the water and the barriers where they must be. */
class AcquaInPaeseTest {
	private static PalettedContainerFactory containers;

	@BeforeAll
	static void load() throws Exception {
		containers = GameBlocks.containers();
	}

	private static Town town(int x, int z, int round) {
		Map<Long, ProtoChunk> chunks = new HashMap<>();
		for (int cx = x - round >> 4; cx <= x + round >> 4; cx++) {
			for (int cz = z - round >> 4; cz <= z + round >> 4; cz++) {
				ProtoChunk chunk = new ProtoChunk(new ChunkPos(cx, cz), UpgradeData.EMPTY, LevelHeightAccessor.create(-64, 960), containers, null);
				int bx = cx << 4, bz = cz << 4;
				CityChunkBuilder.build(chunk, CityRepository.over(bx - 4, bz - 4, bx + 19, bz + 19));
				chunks.put(Town.key(cx, cz), chunk);
			}
		}
		return new Town(chunks);
	}

	@Test
	void aPlaceInEveryTown() {
		List<String> without = new ArrayList<>(), narrow = new ArrayList<>();
		Map<String, int[]> pieces = new TreeMap<>();
		for (Comuni.Profilo c : Comuni.all()) {
			if (c.id().equals("trapani")) {
				continue;
			}
			Piazze.Largo l = Piazze.trova(c.id());
			if (l == null) {
				without.add(c.nome());
				continue;
			}
			// the lorry at the kerb: how much of its room is taken by something
			double[] at = l.accosto();
			Town town = town(l.x(), l.z(), 20);
			int taken = 0;
			for (double a = -4.2; a <= 4.2; a += 0.7) {
				for (double s = -1.1; s <= 1.1; s += 0.55) {
					int x = (int) Math.floor(at[0] + l.ux() * a - l.uz() * s), z = (int) Math.floor(at[1] + l.uz() * a + l.ux() * s), y = CityTerrain.streetY(x, z);
					taken += town.getBlockState(new BlockPos(x, y + 2, z)).canBeReplaced() ? 0 : 1;
				}
			}
			if (taken > 2) {
				narrow.add(c.nome() + " " + taken);
			}
			System.out.printf("%s: largo a %d,%d, mezza via %.1f, %s%n", c.nome(), l.x(), l.z(), l.half(), taken == 0 ? "libero" : taken + " punti occupati");
			Piazze.Largo burst = AcquaInPaese.scoppia(c.id(), 100);
			if (burst == null) {
				without.add(c.nome() + " (tubo)");
				continue;
			}
			for (boolean works : new boolean[] {false, true}) {
				List<SetUps.SetUp> all = new ArrayList<>();
				AcquaInPaese.tubo(all, c.id(), burst, works);
				Town street = town(burst.x(), burst.z(), 18);
				for (SetUps.SetUp u : all) {
					String what = u.id().substring(u.id().lastIndexOf('/') + 1).replaceAll("-?1$", "") + (works ? " (lavori)" : "");
					pieces.computeIfAbsent(what, k -> new int[2])[street.raise(u) ? 0 : 1]++;
				}
			}
		}
		pieces.forEach((what, n) -> System.out.println("  " + what + ": " + n[0] + " su " + (n[0] + n[1])));
		System.out.println("senza posto: " + without + ", stretti: " + narrow);
		assertTrue(without.size() <= 1, "without a place: " + without);
		assertTrue(narrow.size() <= 5, "no room for the lorry in " + narrow);
		assertTrue(pieces.get("acqua")[1] == 0, "the water stands in the street");
		assertTrue(pieces.get("transenna")[0] > pieces.get("transenna")[1] * 4);
	}
}
