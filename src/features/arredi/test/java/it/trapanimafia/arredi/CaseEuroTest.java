package it.trapanimafia.arredi;

import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.provincia.Cantiere;
import it.trapanimafia.provincia.CaseAntiche;
import it.trapanimafia.provincia.CaseAntiche.Vecchia;
import it.trapanimafia.provincia.Restauro;
import it.trapanimafia.provincia.Rinascita;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.gen.CityChunkBuilder;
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
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The houses for one euro on the real streets (phase 20 [PV-17]): twelve in every town that gives them, in ruin, in works, finished; and nothing of the house lost on the way. */
class CaseEuroTest {
	private static PalettedContainerFactory containers;

	@BeforeAll
	static void load() throws Exception {
		containers = GameBlocks.containers();
	}

	/** The town round a house, and its blocks as the restoration changes them. */
	static final class Quartiere implements Restauro.Mondo {
		final Map<Long, ProtoChunk> chunks = new HashMap<>();
		final Town town;

		Quartiere(int x, int z, int round) {
			for (int cx = x - round >> 4; cx <= x + round >> 4; cx++) {
				for (int cz = z - round >> 4; cz <= z + round >> 4; cz++) {
					ProtoChunk chunk = new ProtoChunk(new ChunkPos(cx, cz), UpgradeData.EMPTY, LevelHeightAccessor.create(-64, 960), containers, null);
					CityChunkBuilder.build(chunk, CityRepository.over((cx << 4) - 4, (cz << 4) - 4, (cx << 4) + 19, (cz << 4) + 19));
					chunks.put(Town.key(cx, cz), chunk);
				}
			}
			town = new Town(chunks);
		}

		@Override
		public BlockState guarda(BlockPos at) {
			return town.getBlockState(at);
		}

		@Override
		public void metti(BlockPos at, BlockState state) {
			chunks.get(Town.key(at.getX() >> 4, at.getZ() >> 4)).setBlockState(at, state, 0);
		}

		/** Everything within so many blocks of a place. */
		Map<BlockPos, BlockState> tutto(int x, int y, int z, int round) {
			Map<BlockPos, BlockState> out = new HashMap<>();
			for (BlockPos p : BlockPos.betweenClosed(x - round, y - 3, z - round, x + round, y + 24, z + round)) {
				out.put(p.immutable(), guarda(p));
			}
			return out;
		}
	}

	@Test
	void theOldHouses() {
		Map<String, Integer> found = new TreeMap<>();
		for (Comuni.Profilo c : Comuni.all()) {
			if (Rinascita.adatto(c)) {
				List<Vecchia> all = CaseAntiche.trova(c.id());
				found.put(c.id(), all.size());
				System.out.println(c.nome() + ": " + all.stream().limit(5).map(v -> v.via() + " (" + v.metri() + " m², " + v.x() + "," + v.z() + ")").toList());
				assertEquals(all.size(), all.stream().map(Vecchia::chiave).distinct().count());
			}
		}
		System.out.println(found);
		assertTrue(found.size() >= 6 && found.values().stream().allMatch(n -> n == Rinascita.VECCHIE), "twelve in every town: " + found);
	}

	@Test
	void nothingOfTheHouseIsLost() {
		Map<String, int[]> pieces = new TreeMap<>();
		int holes = 0, houses = 0, tables = 0;
		for (String town : List.of("salemi", "vita", "calatafimi_segesta", "castelvetrano")) {
			for (Vecchia v : CaseAntiche.trova(town).subList(0, 3)) {
				Quartiere q = new Quartiere(v.x(), v.z(), 22);
				CityRepository.Loaded data = CaseAntiche.dati(town, true);
				int y = it.trapanimafia.world.CityTerrain.streetY(v.x(), v.z());
				Map<BlockPos, BlockState> before = q.tutto(v.x(), y, v.z(), 18);
				Restauro.Stato s = Restauro.rovina(q, data, v);
				houses++;
				holes += s.tetto().isEmpty() ? 0 : 1;
				System.out.printf("%s, %s: %d cose nelle stanze, %d blocchi di tetto, %d di intonaco, %d mucchi%n", town, v.via(), s.mobili().size(), s.tetto().size(), s.muri().size(), s.macerie().size());
				assertTrue(s.mobili().size() > 10 && s.macerie().size() >= 6 && s.muri().size() > 4, v.chiave());
				assertEquals(s.macerie().size(), Restauro.restano(q::guarda, s));
				for (int stage = 0; stage < Rinascita.Fase.values().length; stage++) {
					Rinascita.Fase f = Rinascita.Fase.values()[stage];
					for (SetUps.SetUp one : Cantiere.cose(v, f)) {
						String what = f + " " + one.id().replaceAll(".*/(\\D[a-z_]*)-?\\d*$", "$1").replaceAll(".*/ponteggio/\\d+", "ponteggio");
						pieces.computeIfAbsent(what, k -> new int[2])[one.fitting(q.town, m -> true) != null ? 0 : 1]++;
					}
				}
				List<it.trapanimafia.world.signals.Premises.Spot> chairs = new java.util.ArrayList<>();
				var table = it.trapanimafia.provincia.CenaVicini.posto(q.town, m -> m.keySet().stream().allMatch(p -> q.town.has(p.getX(), p.getZ())), v, chairs);
				tables += table != null && chairs.size() == 6 ? 1 : 0;
				Restauro.Stato clear = Restauro.porta(q, s, Restauro.SGOMBRA, 0);
				assertEquals(0, Restauro.restano(q::guarda, clear));
				Restauro.Stato covered = Restauro.porta(q, clear, Restauro.COPERTA, 0);
				for (Restauro.Posto p : s.tetto()) {
					assertEquals(p.era(), q.guarda(BlockPos.of(p.dove())), "the roof is closed");
				}
				Restauro.Stato done = Restauro.porta(q, covered, Restauro.FINITA, 2);
				assertEquals(Restauro.FINITA, done.fatto());
				Map<BlockPos, BlockState> after = q.tutto(v.x(), y, v.z(), 18);
				java.util.Set<Long> front = new java.util.HashSet<>();
				s.muri().forEach(p -> front.add(p.dove()));
				before.forEach((p, state) -> {
					if (!front.contains(p.asLong())) {
						assertEquals(state, after.get(p), v.chiave() + " " + p);
					}
				});
				assertTrue(s.muri().stream().filter(p -> q.guarda(BlockPos.of(p.dove())).is(Restauro.colore(2))).count() > s.muri().size() * 0.6, "the front is painted");
			}
		}
		pieces.forEach((k, n) -> System.out.println("  " + k + ": " + n[0] + " su " + (n[0] + n[1])));
		System.out.println("  tavola dei vicini: " + tables + " su " + houses);
		assertTrue(tables >= houses * 0.75, "room for the dinner: " + tables + " of " + houses);
		assertTrue(holes >= houses * 0.7, "holes in the roof: " + holes + " of " + houses);
		assertTrue(pieces.get("LIBERA cartello")[1] <= 1 && pieces.get("LIBERA assi")[1] <= 1, "the board and the planks");
		assertTrue(pieces.get("SGOMBERO cassone")[0] >= houses * 0.7, "room for the skip: " + pieces.get("SGOMBERO cassone")[0] + " of " + houses);
	}
}
