package it.trapanimafia.arredi;

import it.trapanimafia.core.CityWeather;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.gen.CityChunkBuilder;
import it.trapanimafia.world.gen.Facades;
import it.trapanimafia.world.live.Habits;
import it.trapanimafia.world.live.LotLife;
import it.trapanimafia.world.live.TownLife;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The houses that live by themselves (NC-15, NC-16): what changes in them is where the plan says, and the town keeps its hours. */
class TownLifeTest {
	/** A corner of the old town with shops and palazzi, and one of the blocks of flats round Via Fardella. */
	private static final int[][] PLACES = {{-200, 0, -120, 80}, {560, -200, 640, -120}};
	private static CityRepository.Loaded city;
	private static final Map<Long, ProtoChunk> CHUNKS = new HashMap<>();
	private static final List<LotLife> LIVES = new ArrayList<>();

	@BeforeAll
	static void build() throws Exception {
		var containers = GameBlocks.containers();
		city = CityRepository.get();
		assertNotNull(city, "city data");
		CityWeather.force(8, CityWeather.Wind.CALMO);
		for (int[] a : PLACES) {
			for (int cz = a[1] >> 4; cz <= a[3] >> 4; cz++) {
				for (int cx = a[0] >> 4; cx <= a[2] >> 4; cx++) {
					ProtoChunk chunk = new ProtoChunk(new ChunkPos(cx, cz), UpgradeData.EMPTY, LevelHeightAccessor.create(-64, 960), containers, null);
					CityChunkBuilder.build(chunk, city);
					CHUNKS.put(key(cx, cz), chunk);
				}
			}
			for (int b : city.index().buildings(a[0], a[1], a[2], a[3])) {
				if (Facades.grammar(city.data().buildings().get(b).kind())) {
					for (int li = 0; li < Math.max(1, city.data().buildings().get(b).lots().size()); li++) {
						LIVES.add(LotLife.of(city.data(), city.index(), b, li));
					}
				}
			}
		}
	}

	@AfterAll
	static void calm() {
		CityWeather.force(-1, CityWeather.Wind.CALMO);
	}

	private static long key(int cx, int cz) {
		return ((long) cx << 32) | (cz & 0xFFFFFFFFL);
	}

	private static final Function<BlockPos, BlockState> WORLD = p -> {
		ProtoChunk chunk = CHUNKS.get(key(p.getX() >> 4, p.getZ() >> 4));
		return chunk == null ? Blocks.AIR.defaultBlockState() : chunk.getBlockState(p);
	};

	private static String name(BlockState s) {
		return BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath();
	}

	/** Everything the plan says is in the world, and every lamp, shutter and rack of the world is in the plan. */
	@Test
	void thePlanIsTheWorld() {
		Map<LotLife.Thing, int[]> found = new EnumMap<>(LotLife.Thing.class);
		Set<BlockPos> known = new HashSet<>();
		Map<String, Integer> missing = new TreeMap<>();
		for (LotLife life : LIVES) {
			for (LotLife.Piece p : life.pieces) {
				known.add(new BlockPos(p.x, p.y, p.z));
				if (!CHUNKS.containsKey(key(p.x >> 4, p.z >> 4))) {
					continue;
				}
				int[] n = found.computeIfAbsent(p.thing, k -> new int[2]);
				n[0]++;
				if (TownLife.changes(WORLD, p, true) == null) {
					missing.merge(p.thing + " where there is " + name(WORLD.apply(new BlockPos(p.x, p.y, p.z))), 1, Integer::sum);
				} else {
					n[1]++;
				}
			}
		}
		StringBuilder out = new StringBuilder();
		found.forEach((k, v) -> out.append(k).append(' ').append(v[1]).append('/').append(v[0]).append("  "));
		System.out.println(LIVES.size() + " lots: " + out + missing);
		for (LotLife.Thing t : LotLife.Thing.values()) {
			int[] n = found.getOrDefault(t, new int[2]);
			assertTrue(n[0] > 0, "some " + t);
			// for the racks of the vicoli the plan only knows the windows where one may be
			assertTrue(t == LotLife.Thing.WASHING ? n[1] > 0 : n[1] >= n[0] * 0.97, t + ": " + n[1] + " of " + n[0] + " " + missing);
		}
		// the other way round
		Map<String, Integer> strangers = new TreeMap<>();
		int all = 0;
		for (int[] a : PLACES) {
			for (BlockPos at : BlockPos.betweenClosed(new BlockPos(a[0], 60, a[1]), new BlockPos(a[2] - 1, 110, a[3] - 1))) {
				BlockState s = WORLD.apply(at);
				String n = name(s);
				boolean lamp = n.startsWith("lampadario") || n.startsWith("plafoniera") || n.startsWith("televisore") || n.startsWith("tv_tubo") || n.startsWith("comodino") || n.equals("specchio_bagno");
				boolean first = !(s.getBlock() instanceof MultiArredoBlock m) || s.getValue(m.partProperty()) == 0;
				boolean rack = n.equals("stendibiancheria") || n.equals("stenditoio_terrazza") && first;
				if (lamp || rack) {
					all++;
					if (!known.contains(at)) {
						strangers.merge(n, 1, Integer::sum);
					}
				}
			}
		}
		System.out.println(all + " lamps and racks in the world, not in the plan: " + strangers);
		assertTrue(strangers.values().stream().mapToInt(Integer::intValue).sum() <= all / 50, strangers.toString());
	}

	private static double lit(double hour, LotLife.Thing thing) {
		LotLife.Moment now = new LotLife.Moment(8, hour, false);
		Map<String, Boolean> homes = new HashMap<>();
		for (LotLife life : LIVES) {
			for (LotLife.Piece p : life.pieces) {
				if (p.unit > 0 && p.thing == thing && life.home(p)) {
					homes.merge(life.building + "/" + life.lot + "/" + p.unit, life.wanted(p, now, null, false), Boolean::logicalOr);
				}
			}
		}
		return homes.values().stream().filter(v -> v).count() / (double) homes.size();
	}

	/** Dark at three in the night, bright at nine in the evening, the old people's televisions at lunch. */
	@Test
	void theEveningOfTheTown() {
		StringBuilder out = new StringBuilder("homes with a lamp on: ");
		for (double h : new double[] {0.5, 2, 3, 4, 5, 6.2, 7, 12, 17.5, 18.5, 19.5, 20.5, 21.5, 22.5, 23.3}) {
			out.append(String.format("%s %.0f%%  ", h, lit(h, LotLife.Thing.LAMP) * 100));
		}
		System.out.println(out);
		double evening = lit(20.5, LotLife.Thing.LAMP), night = lit(3, LotLife.Thing.LAMP), noon = lit(12, LotLife.Thing.LAMP), late = lit(23.3, LotLife.Thing.LAMP);
		assertTrue(evening > 0.6 && evening < 0.92, "in the evening: " + evening);
		assertTrue(night < 0.1 && night > 0.005, "at three in the night somebody is always awake: " + night);
		assertTrue(noon < 0.35, "by day: " + noon);
		assertTrue(late < evening * 0.7 && late > night, "towards midnight they go out one by one: " + late);
		assertTrue(lit(21, LotLife.Thing.SCREEN) > 0.45, "the television after dinner: " + lit(21, LotLife.Thing.SCREEN));
		assertTrue(lit(13.5, LotLife.Thing.SCREEN) > 0.03 && lit(13.5, LotLife.Thing.SCREEN) < 0.3, "at lunch: " + lit(13.5, LotLife.Thing.SCREEN));
	}

	@Test
	void theShopsKeepTheirHours() {
		int[] open = new int[24];
		int rollers = 0;
		for (LotLife life : LIVES) {
			for (LotLife.Piece p : life.pieces) {
				if (p.thing == LotLife.Thing.ROLLER) {
					rollers++;
					for (int h = 0; h < 24; h++) {
						open[h] += life.wanted(p, new LotLife.Moment(8, h + 0.5, false), null, false) ? 1 : 0;
					}
				}
			}
		}
		System.out.println(rollers + " rolling shutters, open by the hour: " + java.util.Arrays.toString(open));
		assertTrue(rollers > 20);
		assertTrue(open[10] > rollers / 2 && open[18] > rollers / 2, "open in the morning and in the evening");
		assertTrue(open[14] < open[10] / 2, "down for the controra: " + open[14]);
		assertEquals(0, open[4], "at night");
	}

	/** The scirocco shuts the windows, the maestrale and the rain take the washing in. */
	@Test
	void theWindAndTheWashing() {
		int out = 0, open = 0, windows = 0, hot = 0;
		CityWeather.force(9, CityWeather.Wind.SCIROCCO);
		List<LotLife.Piece> wet = new ArrayList<>();
		for (LotLife life : LIVES) {
			for (LotLife.Piece p : life.pieces) {
				if (p.thing == LotLife.Thing.WASHING) {
					out += life.wanted(p, new LotLife.Moment(9, 12, false), null, false) ? 1 : 0;
					if (life.wanted(p, new LotLife.Moment(9, 12, true), null, false) || life.wanted(p, new LotLife.Moment(9, 23, false), null, false)) {
						wet.add(p);
					}
				} else if (p.thing == LotLife.Thing.SHUTTERS) {
					windows++;
					hot += life.wanted(p, new LotLife.Moment(9, 14, false), null, false) ? 1 : 0;
				}
			}
		}
		CityWeather.force(9, CityWeather.Wind.MAESTRALE);
		for (LotLife life : LIVES) {
			for (LotLife.Piece p : life.pieces) {
				if (p.thing == LotLife.Thing.WASHING) {
					assertFalse(life.wanted(p, new LotLife.Moment(9, 12, false), null, false), "the washing out in the maestrale");
				}
			}
		}
		CityWeather.force(8, CityWeather.Wind.CALMO);
		for (LotLife life : LIVES) {
			for (LotLife.Piece p : life.pieces) {
				open += p.thing == LotLife.Thing.SHUTTERS && life.wanted(p, new LotLife.Moment(8, 12, false), null, false) ? 1 : 0;
			}
		}
		System.out.println(windows + " windows, " + open + " open at noon, " + hot + " with the scirocco; " + out + " racks with the washing");
		assertTrue(wet.isEmpty(), "the washing out in the rain or at night");
		assertTrue(out > 0 && open > windows / 4 && hot < open / 3);
	}

	@Test
	void whoLivesInTheTown() {
		Map<Habits.Family, Integer> kinds = new EnumMap<>(Habits.Family.class);
		for (long k = 0; k < 4000; k++) {
			kinds.merge(Habits.family(k * 7919, false), 1, Integer::sum);
		}
		System.out.println(kinds);
		assertEquals(Habits.Family.values().length, kinds.size());
		assertTrue(kinds.get(Habits.Family.FAMILY) > 1200);
		// nobody goes to bed before getting up
		for (Habits.Family f : Habits.Family.values()) {
			int awake = 0;
			for (int h = 0; h < 24; h++) {
				awake += Habits.awake(f, 77, 8, h) ? 1 : 0;
			}
			assertTrue(f == Habits.Family.EMPTY ? awake == 0 : awake >= 13 && awake <= 20, f + " is awake " + awake + " hours");
		}
	}
}
