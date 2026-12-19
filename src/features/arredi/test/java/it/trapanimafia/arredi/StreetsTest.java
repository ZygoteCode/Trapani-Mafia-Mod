package it.trapanimafia.arredi;

import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.gen.CityChunkBuilder;
import it.trapanimafia.world.gen.House;
import it.trapanimafia.world.gen.Houses;
import it.trapanimafia.world.gen.Insegne;
import it.trapanimafia.world.signals.BusStops;
import it.trapanimafia.world.signals.SignalPlan;
import it.trapanimafia.world.signals.StreetThings;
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

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The signs of the city on the ground the generator builds (section 4.4): the traffic lights, the poles of the stops, the road signs and
 * the things of the pavements of the plans are there, whole; the boards and the plaques of the houses hang on a wall and have their
 * words.
 */
class StreetsTest {
	private static PalettedContainerFactory containers;
	private static CityRepository.Loaded city;
	private static final Map<Long, ProtoChunk> CHUNKS = new HashMap<>();

	@BeforeAll
	static void register() throws Exception {
		containers = GameBlocks.containers();
		city = CityRepository.get();
		assertNotNull(city, "city data");
	}

	private static ProtoChunk chunk(int x, int z) {
		int cx = x >> 4, cz = z >> 4;
		if (CHUNKS.size() > 600) {
			CHUNKS.clear();
		}
		return CHUNKS.computeIfAbsent((long) cx << 32 | cz & 0xFFFFFFFFL, k -> {
			ProtoChunk chunk = new ProtoChunk(new ChunkPos(cx, cz), UpgradeData.EMPTY, LevelHeightAccessor.create(-64, 960), containers, null);
			CityChunkBuilder.build(chunk, city);
			return chunk;
		});
	}

	private static String name(BlockState state) {
		return BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
	}

	@Test
	void theLightsAndTheStopsStand() {
		int lights = 0, arms = 0, stops = 0, lines = 0;
		List<SignalPlan.Signal> signals = SignalPlan.of(city.data(), city.index());
		for (SignalPlan.Signal s : signals) {
			BlockPos foot = new BlockPos(s.poleX(), CityTerrain.streetY(s.poleX(), s.poleZ()) + 1, s.poleZ());
			String stands = name(chunk(s.poleX(), s.poleZ()).getBlockState(foot));
			lights += stands.startsWith("semaforo") ? 1 : 0;
			arms += stands.equals("semaforo_sbraccio") ? 1 : 0;
		}
		List<BusStops.Stop> all = BusStops.of(city.data(), city.index());
		for (BusStops.Stop s : all) {
			BlockPos sign = new BlockPos(s.signX(), CityTerrain.streetY(s.signX(), s.signZ()) + 3, s.signZ());
			ProtoChunk chunk = chunk(s.signX(), s.signZ());
			if (name(chunk.getBlockState(sign)).equals("palina_fermata")) {
				stops++;
				var tag = chunk.getBlockEntityNbt(sign);
				assertNotNull(tag, "the words of the stop at " + sign);
				lines += tag.getListOrEmpty(ScrittaEntity.LINES).size() == 1 ? 1 : 0;
			}
		}
		System.out.println("traffic lights " + lights + " of " + signals.size() + ", over the street " + arms + ", stops " + stops + " of " + all.size());
		assertTrue(lights >= signals.size() * 0.85 && stops >= all.size() * 0.85, lights + " lights, " + stops + " stops");
		assertEquals(stops, lines, "every stop says its lines");
	}

	@Test
	void theThingsOfThePlanAreInTheStreets() {
		Map<String, int[]> found = new TreeMap<>();
		int n = 0;
		for (StreetThings.Thing t : StreetThings.of(city.data(), city.index())) {
			if (n++ % 4 != 0 && t.words() == null) {
				continue;
			}
			BlockPos at = new BlockPos(t.x(), CityTerrain.streetY(t.x(), t.z()) + t.y(), t.z());
			int[] count = found.computeIfAbsent(t.piece(), k -> new int[2]);
			count[0]++;
			count[1] += name(chunk(t.x(), t.z()).getBlockState(at)).equals(t.piece()) ? 1 : 0;
		}
		int wanted = 0, there = 0;
		StringBuilder out = new StringBuilder();
		for (var e : found.entrySet()) {
			out.append(e.getKey()).append(' ').append(e.getValue()[1]).append('/').append(e.getValue()[0]).append("  ");
			wanted += e.getValue()[0];
			there += e.getValue()[1];
		}
		System.out.println("street things in the city: " + out);
		assertTrue(there >= wanted * 0.85, there + " of " + wanted + ": " + out);
	}

	/** The step of the pavements (StradaBlock): the carriageways are two pixels lower, nothing stands over the gap, the paint is only down there, and the ground is firm. */
	@Test
	void theCarriagewaysAreAStepLower() {
		int low = 0, kerbs = 0, paint = 0;
		Map<String, Integer> hanging = new TreeMap<>();
		for (int[] from : new int[][] {{1120, -260}, {-480, 176}, {96, 400}, {400, 48}}) {
			for (int x = from[0]; x < from[0] + 112; x++) {
				for (int z = from[1]; z < from[1] + 96; z++) {
					ProtoChunk chunk = chunk(x, z);
					int y = CityTerrain.streetY(x, z);
					BlockPos at = new BlockPos(x, y, z);
					BlockState ground = chunk.getBlockState(at), over = chunk.getBlockState(at.above());
					if (over.getBlock() instanceof it.trapanimafia.world.RigaBlock) {
						paint++;
						assertTrue(it.trapanimafia.world.StradaBlock.low(ground), "paint on " + ground + " at " + at);
					}
					if (!it.trapanimafia.world.StradaBlock.low(ground)) {
						continue;
					}
					low++;
					assertTrue(ground.isFaceSturdy(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO, net.minecraft.core.Direction.UP), "firm ground for whoever asks");
					if (!over.isAir() && !(over.getBlock() instanceof it.trapanimafia.world.RigaBlock)) {
						hanging.merge(name(over), 1, Integer::sum);
					}
					for (net.minecraft.core.Direction d : net.minecraft.core.Direction.Plane.HORIZONTAL) {
						kerbs += name(chunk(x + d.getStepX(), z + d.getStepZ()).getBlockState(at.relative(d))).equals("cordolo") ? 1 : 0;
					}
				}
			}
		}
		System.out.println("carriageway " + low + " columns, " + kerbs + " sides of it along a kerb, " + paint + " pieces of paint, over the gap " + hanging);
		assertTrue(low > 4000 && kerbs > 800 && paint > 500, low + " columns, " + kerbs + " kerbs, " + paint + " of paint");
		assertTrue(hanging.isEmpty(), "hanging over a carriageway: " + hanging);
	}

	@Test
	void whatHangsOnTheHousesIsThere() {
		Map<Insegne.Kind, int[]> found = new TreeMap<>();
		int houses = 0;
		for (int b = 0; b < city.data().buildings().size(); b += 97) {
			House house = Houses.of(city.data(), city.index(), b);
			if (house == null) {
				continue;
			}
			houses++;
			for (int li = 0; li < house.building.lots().size(); li++) {
				int level = CityTerrain.lotY(city.data(), city.index(), b, li);
				for (Insegne.Hung h : house.hung(li)) {
					BlockPos at = new BlockPos(h.x(), level + h.y(), h.z());
					ProtoChunk chunk = chunk(h.x(), h.z());
					BlockState state = chunk.getBlockState(at);
					int[] count = found.computeIfAbsent(h.kind(), k -> new int[2]);
					count[0]++;
					if (h.state().startsWith("trapani_mafia:" + name(state) + "[")) {
						count[1]++;
						if (h.words() != null) {
							var tag = chunk.getBlockEntityNbt(at);
							assertNotNull(tag, "the words of " + h);
							assertEquals(h.words().size(), tag.getListOrEmpty(ScrittaEntity.LINES).size(), "the lines of " + h);
						}
					}
				}
			}
		}
		StringBuilder out = new StringBuilder();
		found.forEach((k, v) -> out.append(k).append(' ').append(v[1]).append('/').append(v[0]).append("  "));
		System.out.println("on the fronts of " + houses + " buildings: " + out);
		for (var e : found.entrySet()) {
			assertTrue(e.getValue()[1] >= e.getValue()[0] * 0.85, e.getKey() + ": " + out);
		}
	}

	@Test
	void everyNumberIsWrittenAsItIs() {
		BlockState tile = ArrediInterni.all().get("targa_civico").defaultBlockState();
		for (int n = 1; n < 1000; n++) {
			assertEquals(n, CivicoBlock.number(CivicoBlock.numbered(tile, n)), "number " + n);
		}
	}
}
