package it.trapanimafia.arredi;

import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Mappa;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.gen.CityChunkBuilder;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.chunk.PalettedContainerFactory;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** What the squares of the province cost (phase 20 [PV-2]): the memory each of them takes with its plans, the time of a chunk in the middle of every town, the first one included. */
class RiquadriTempiTest {
	private static long used() {
		System.gc();
		return Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory();
	}

	@Test
	void aSquareIsAffordable() throws Exception {
		PalettedContainerFactory containers = GameBlocks.containers();
		CityRepository.get();
		StringBuilder out = new StringBuilder();
		double worst = 0, sum = 0, slowest = 0;
		int n = 0;
		for (Comuni.Profilo town : Comuni.all()) {
			Mappa.Confini c = Mappa.get().confini(town.istat());
			if (CityRepository.at(c.x(), c.z()).data().city()) {
				continue;
			}
			long t0 = System.nanoTime();
			double first = 0;
			int chunks = 0;
			for (int dz = -4; dz < 4; dz++) {
				for (int dx = -4; dx < 4; dx++) {
					int cx = (c.x() >> 4) + dx, cz = (c.z() >> 4) + dz;
					ProtoChunk chunk = new ProtoChunk(new ChunkPos(cx, cz), UpgradeData.EMPTY, LevelHeightAccessor.create(-64, 960), containers, null);
					CityChunkBuilder.build(chunk, CityRepository.over((cx << 4) - 4, (cz << 4) - 4, (cx << 4) + 19, (cz << 4) + 19));
					first = chunks++ == 0 ? (System.nanoTime() - t0) / 1e6 : first;
				}
			}
			double each = ((System.nanoTime() - t0) / 1e6 - first) / (chunks - 1);
			worst = Math.max(worst, each);
			slowest = Math.max(slowest, first);
			sum += each;
			n++;
			out.append(String.format(java.util.Locale.ROOT, "%s %.0f ms il primo, %.1f gli altri; ", town.nome(), first, each));
		}
		System.out.println("tempi: " + out);
		System.out.printf(java.util.Locale.ROOT, "media %.1f ms a chunk, il centro più lento %.1f%n", sum / n, worst);
		assertTrue(worst < 60, "a chunk of a town takes " + worst + " ms");
		assertTrue(slowest < 9_000, "the first chunk of a town takes " + slowest + " ms: a plan of its square is too slow");
		// one square after the other, each read by itself and kept with what has been worked out from it
		java.util.List<CityRepository.Loaded> kept = new java.util.ArrayList<>();
		StringBuilder memory = new StringBuilder();
		long most = 0;
		for (String s : new String[] {"-1_2", "4_0", "2_5", "1_2"}) {
			long before = used();
			it.trapanimafia.world.city.CityData data;
			try (java.io.InputStream in = CityRepository.class.getResourceAsStream("/data/trapani_mafia/provincia/r_" + s + ".tpcd")) {
				data = it.trapanimafia.world.city.CityDataIO.read(in);
			}
			CityRepository.Loaded l = new CityRepository.Loaded(data, new it.trapanimafia.world.CityIndex(data));
			ProtoChunk chunk = new ProtoChunk(new ChunkPos((data.regionMinX() + data.regionMaxX()) / 2 >> 4, (data.regionMinZ() + data.regionMaxZ()) / 2 >> 4), UpgradeData.EMPTY, LevelHeightAccessor.create(-64, 960), containers, null);
			CityChunkBuilder.build(chunk, l);
			kept.add(l);
			long now = used() - before >> 20;
			most = Math.max(most, now);
			memory.append(String.format(java.util.Locale.ROOT, "%s %d MB (%d edifici); ", s, now, data.buildings().size()));
		}
		System.out.println("memoria: " + memory + kept.size() + " riquadri");
		assertTrue(most < 160, "a square takes " + most + " MB");
	}
}
