package it.trapanimafia.arredi;

import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.provincia.Allagamenti;
import it.trapanimafia.provincia.AsfaltoConsumato;
import it.trapanimafia.provincia.StatoProvincia;
import it.trapanimafia.provincia.Tratte;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.gen.CityChunkBuilder;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.chunk.PalettedContainerFactory;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The streets under water, the sandbags, the holes of the worn roads, on the real ground (phase 20 [PV-5, PV-40]). */
class MaltempoTest {
	private static final long DAY = 777_021;
	private static PalettedContainerFactory containers;

	@BeforeAll
	static void load() throws Exception {
		containers = GameBlocks.containers();
		Tempo.forza(DAY, 60);
	}

	@AfterAll
	static void dry() {
		Tempo.forza(Long.MIN_VALUE, 0);
	}

	private static Town town(int x0, int z0, int x1, int z1) {
		Map<Long, ProtoChunk> chunks = new HashMap<>();
		for (int cx = x0 >> 4; cx <= x1 >> 4; cx++) {
			for (int cz = z0 >> 4; cz <= z1 >> 4; cz++) {
				ProtoChunk chunk = new ProtoChunk(new ChunkPos(cx, cz), UpgradeData.EMPTY, LevelHeightAccessor.create(-64, 960), containers, null);
				int bx = cx << 4, bz = cz << 4;
				CityChunkBuilder.build(chunk, CityRepository.over(bx - 4, bz - 4, bx + 19, bz + 19));
				chunks.put(Town.key(cx, cz), chunk);
			}
		}
		return new Town(chunks);
	}

	@Test
	void theStreetsThatFlood() {
		// the city and the towns by the sea: name, a corner, how many squares each way
		String[] places = {"trapani", "mazara_del_vallo", "marsala", "castellammare_del_golfo"};
		Map<String, int[]> pieces = new TreeMap<>();
		int seen = 0;
		for (String place : places) {
			String istat = it.trapanimafia.core.provincia.Comuni.of(place).istat();
			var town0 = it.trapanimafia.core.provincia.Mappa.get().confini.stream().filter(c -> c.istat().equals(istat)).findFirst().orElseThrow();
			int found = 0, wet = 0, n = 12, x0 = Math.floorDiv(town0.x(), 128) * 128 - n / 2 * 128, z0 = Math.floorDiv(town0.z(), 128) * 128 - n / 2 * 128;
			List<int[]> most = new ArrayList<>();
			long t = System.nanoTime();
			for (int c = 0; c < n; c++) {
				for (int r = 0; r < n; r++) {
					int x = x0 + c * 128, z = z0 + r * 128;
					CityRepository.Loaded data = CityRepository.at(x + 64, z + 64);
					Allagamenti.Pozza p = data == null ? null : Allagamenti.basso(data, x, z);
					found += p != null ? 1 : 0;
					int doors = p == null || Allagamenti.cose(data, DAY, x, z).isEmpty() ? -1 : Allagamenti.porte(data, p, DAY).size();
					wet += doors >= 0 ? 1 : 0;
					if (doors > 3) {
						most.add(new int[] {doors, x, z, p.x(), p.z()});
					}
				}
			}
			double ms = (System.nanoTime() - t) / 1e6 / n / n;
			most.sort((a, b) -> b[0] - a[0]);
			System.out.printf("%s: %d zone su %d hanno una strada bassa, %d sott'acqua, %.1f ms a zona; con piu' porte %s%n", place, found, n * n, wet, ms, most.stream().limit(4).map(java.util.Arrays::toString).toList());
			assertTrue(wet > 0, place + " floods somewhere");
			assertTrue(found < n * n * 0.8, "not every street is low");
			for (int[] m : most.subList(0, Math.min(3, most.size()))) {
				Town town = town(m[3] - 44, m[4] - 44, m[3] + 44, m[4] + 44);
				CityRepository.Loaded data = CityRepository.at(m[1] + 64, m[2] + 64);
				boolean water = false;
				int bags = 0;
				for (SetUps.SetUp u : Allagamenti.cose(data, DAY, m[1], m[2])) {
					String what = u.blocks().get().values().stream().findFirst().map(b -> BuiltInRegistries.BLOCK.getKey(b.getBlock()).getPath()).orElse("niente");
					boolean up = town.raise(u);
					pieces.computeIfAbsent(what, k -> new int[2])[up ? 0 : 1]++;
					water |= up && what.equals("acqua_alta");
					if (!up && what.equals("acqua_alta")) {
						System.out.println("    niente acqua: " + ChiusureInStradaTest.why(town, u.blocks().get()));
					}
					bags += up && u.id().startsWith("~sacco") ? 1 : 0;
				}
				seen += water ? 1 : 0;
				System.out.println("  " + place + " a " + m[3] + "," + m[4] + ": " + (water ? "acqua" : "ASCIUTTA") + ", " + bags + " porte con i sacchi su " + m[0]);
			}
		}
		pieces.forEach((what, n) -> System.out.println(what + ": " + n[0] + " su " + (n[0] + n[1])));
		assertTrue(seen >= 9, seen + " streets under water of 12");
		assertTrue(pieces.get("sacchi_sabbia")[0] > pieces.get("sacchi_sabbia")[1] * 2, "most doors have the room for their bags");
	}

	@Test
	void theWornRoads() {
		StatoProvincia s = StatoProvincia.nuovo(40);
		List<Tratte.Tratta> worn = Tratte.all().stream().filter(t -> s.fondo.getOrDefault(t.id(), 100) < 42).toList();
		System.out.println("fondi: " + s.fondo.values().stream().sorted().toList());
		assertTrue(worn.size() > 3, worn.size() + " worn stretches");
		int groups = 0, up = 0, squares = 0;
		for (int k = 0; k < 5; k++) {
			Tratte.Tratta t = worn.get(k * (worn.size() - 1) / 4);
			assertEquals(t, Tratte.vicina(t.x(), t.z(), 40), "the middle of a stretch is on it");
			int x0 = Math.floorDiv(t.x(), 128) * 128, z0 = Math.floorDiv(t.z(), 128) * 128;
			CityRepository.Loaded data = CityRepository.at(x0 + 64, z0 + 64);
			List<SetUps.SetUp> holes = AsfaltoConsumato.buche(s, data, x0, z0, 128);
			Town town = town(x0 - 8, z0 - 8, x0 + 136, z0 + 136);
			squares++;
			for (SetUps.SetUp u : holes) {
				groups++;
				up += town.raise(u) ? 1 : 0;
			}
			System.out.println("  " + t.id() + " fondo " + s.fondo.get(t.id()) + " a " + t.x() + "," + t.z() + ": " + holes.size() + " gruppi di buche");
			int before = s.fondo.put(t.id(), 95);
			assertTrue(AsfaltoConsumato.buche(s, data, x0, z0, 128).size() < Math.max(1, holes.size()), "laid again, the holes are gone");
			s.fondo.put(t.id(), before);
		}
		System.out.println("buche: " + up + " gruppi su " + groups + " in " + squares + " zone");
		assertTrue(groups > 5 && up > groups * 0.85, up + " of " + groups);
	}
}
