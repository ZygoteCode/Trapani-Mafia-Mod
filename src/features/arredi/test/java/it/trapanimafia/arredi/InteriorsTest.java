package it.trapanimafia.arredi;

import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.gen.Facades;
import it.trapanimafia.world.gen.Fronts;
import it.trapanimafia.world.gen.House;
import it.trapanimafia.world.gen.Houses;
import it.trapanimafia.world.gen.interior.Chiesa;
import it.trapanimafia.world.gen.interior.Interior;
import it.trapanimafia.world.gen.interior.Plot;
import it.trapanimafia.world.gen.interior.Space;
import it.trapanimafia.world.gen.interior.Stairs;
import it.trapanimafia.world.gen.interior.Trade;
import it.trapanimafia.world.gen.interior.Use;
import it.trapanimafia.world.gen.interior.Voxels;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The insides of the houses (TF-24), on one building in seventeen of Trapani, Erice and Paceco: every block they name exists with
 * those properties; somebody as tall as a man walks in from the street and, with the shapes of the game and no jump, gets to every
 * room of every storey and up to the terraces; the dwellings have what a dwelling needs; nobody has put a wardrobe before a window.
 */
class InteriorsTest {
	private static final int EVERY = 17;
	private static CityRepository.Loaded city;
	private static final Map<String, BlockState> STATES = new HashMap<>();
	private static final Set<String> UNKNOWN = new HashSet<>();

	@BeforeAll
	static void load() throws Exception {
		GameBlocks.containers();
		city = CityRepository.get();
		assertNotNull(city, "city data");
	}

	private interface Look {
		void at(House house, House.Part part, Interior in, String where);
	}

	private static void everyHouse(Look look) {
		CityData data = city.data();
		for (int b = 3; b < data.buildings().size(); b += EVERY) {
			Building bd = data.buildings().get(b);
			if (!Facades.grammar(bd.kind())) {
				continue;
			}
			// one house in nine with a shop, every trade in turn
			Trade[] trades = Trade.values();
			int turn = b;
			House house = new House(data, city.index(), b, li -> Math.floorMod(turn * 31 + li, 9) == 0 ? trades[(turn / 9 + li) % trades.length] : null);
			for (int li = 0; li < Math.max(1, bd.lots().size()); li++) {
				for (Interior in : house.lot(li).inside()) {
					look.at(house, house.lot(li), in, "building " + b + " lot " + li);
				}
			}
		}
	}

	/** The block a plan names; what the generator puts for the stuffs of the house is as good as a wall here. */
	private static BlockState state(String text) {
		return text == null ? Blocks.AIR.defaultBlockState() : STATES.computeIfAbsent(text, t -> {
			if (t.startsWith("@")) {
				return t.equals("@roof_thin") || t.equals("@roof_lamp") ? BuiltInRegistries.BLOCK.getValue(it.trapanimafia.core.TrapaniIds.id("terrazza_cotto_lastra")).defaultBlockState()
						.setValue(net.minecraft.world.level.block.SlabBlock.TYPE, net.minecraft.world.level.block.state.properties.SlabType.TOP) : Blocks.STONE.defaultBlockState();
			}
			try {
				return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK, t, false).blockState();
			} catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
				UNKNOWN.add(t + ": " + e.getMessage());
				return Blocks.AIR.defaultBlockState();
			}
		});
	}

	@Test
	void everyBlockExists() {
		int[] n = new int[1];
		everyHouse((house, part, in, where) -> {
			for (String name : in.blocks.names()) {
				if (name != null) {
					state(name);
					n[0]++;
				}
			}
		});
		assertTrue(n[0] > 10000 && UNKNOWN.isEmpty(), n[0] + " names, unknown: " + UNKNOWN.stream().limit(12).toList());
	}

	// ------------------------------------------------------------------ a walk

	/** Half a block: a man's step. The columns of the walk are as wide, and he stands wherever he has 1.8 blocks over his feet. */
	private record Foot(int x, int z, int y) {
	}

	private static final int MAN = 29, STEP = 10; // in sixteenths: 1.8 blocks, and what one climbs without a jump

	/** The inside as a solid: what stops a man in each quarter of a column, from the paving up, in sixteenths of a block. */
	private static final class Solid {
		final Plot plot;
		final Voxels blocks;
		final int height;
		final Map<Long, List<int[]>> filled = new HashMap<>();

		Solid(Plot plot, Voxels blocks) {
			this.plot = plot;
			this.blocks = blocks;
			this.height = blocks.top;
		}

		/** The spans of height that are full in the quarter (x, z), in half blocks. */
		List<int[]> spans(int x, int z) {
			return filled.computeIfAbsent((long) x << 32 | z & 0xFFFFFFFFL, k -> {
				int cx = Math.floorDiv(x, 2), cz = Math.floorDiv(z, 2);
				double x0 = (x - 2 * cx) / 2.0, z0 = (z - 2 * cz) / 2.0;
				List<int[]> out = new ArrayList<>();
				boolean room = plot.room(cx, cz), known = cx >= plot.x0 && cz >= plot.z0 && cx < plot.x0 + plot.w && cz < plot.z0 + plot.h;
				for (int y = 0; y <= height; y++) {
					String text = known ? blocks.get(plot.column(cx, cz), y) : null;
					if (text == null && !room && y <= plot.height + 1) {
						out.add(new int[] {16 * y, 16 * y + 16}); // a wall, and the parapet on it
						continue;
					}
					if (text == null && y == plot.height) {
						text = "@roof";
					}
					BlockState state = state(text);
					if (state.getBlock() instanceof DoorBlock || state.getBlock() instanceof LadderBlock) {
						continue; // one opens it
					}
					for (AABB box : state.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).toAabbs()) {
						if (box.maxX > x0 + 0.1 && box.minX < x0 + 0.4 && box.maxZ > z0 + 0.1 && box.minZ < z0 + 0.4) {
							out.add(new int[] {16 * y + (int) Math.floor(box.minY * 16), 16 * y + (int) Math.ceil(box.maxY * 16)});
						}
					}
				}
				return out;
			});
		}

		boolean open(int x, int z, int from, int to) {
			for (int[] s : spans(x, z)) {
				if (s[0] < to && s[1] > from) {
					return false;
				}
			}
			return true;
		}

		/** Where one stands in a quarter coming from a height: the highest place within a step up or a short drop. */
		int stand(int x, int z, int from) {
			int best = Integer.MIN_VALUE;
			for (int[] s : spans(x, z)) {
				if (s[1] <= from + STEP && s[1] >= from - 18 && s[1] > best && open(x, z, s[1], s[1] + MAN)) {
					best = s[1];
				}
			}
			return best;
		}
	}

	/** A room and what is round it, a letter for every quarter of a column: o where the man has been, . where he could stand, # what is full. */
	private static String map(Interior in, Solid solid, Set<Foot> reached, Space s) {
		List<int[]> c = s.columns(in);
		int x0 = c.stream().mapToInt(a -> a[0]).min().orElseThrow() - 2, x1 = c.stream().mapToInt(a -> a[0]).max().orElseThrow() + 2;
		int z0 = c.stream().mapToInt(a -> a[1]).min().orElseThrow() - 2, z1 = c.stream().mapToInt(a -> a[1]).max().orElseThrow() + 2;
		int floor = 16 * in.plot.floors[s.storey] + 16;
		StringBuilder out = new StringBuilder();
		for (int z = 2 * z0; z < 2 * z1 + 2; z++) {
			out.append("\n    ");
			for (int x = 2 * x0; x < 2 * x1 + 2; x++) {
				int y = solid.stand(x, z, floor);
				out.append(y == Integer.MIN_VALUE ? '#' : reached.contains(new Foot(x, z, y)) ? 'o' : y == floor ? '.' : '^');
			}
		}
		return out.toString();
	}

	/** Everywhere a man gets from a column of the ground floor. */
	private static Set<Foot> walk(Solid solid, int x, int z) {
		Set<Foot> seen = new HashSet<>();
		ArrayDeque<Foot> queue = new ArrayDeque<>();
		for (int dx = 0; dx < 2; dx++) {
			for (int dz = 0; dz < 2; dz++) {
				int y = solid.stand(2 * x + dx, 2 * z + dz, 16);
				if (y != Integer.MIN_VALUE) {
					Foot f = new Foot(2 * x + dx, 2 * z + dz, y);
					seen.add(f);
					queue.add(f);
				}
			}
		}
		while (!queue.isEmpty()) {
			Foot f = queue.poll();
			for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
				int nx = f.x + d[0], nz = f.z + d[1], y = solid.stand(nx, nz, f.y);
				if (y == Integer.MIN_VALUE) {
					continue;
				}
				// going up or down, the head passes at the higher of the two heights on both sides
				int high = Math.max(y, f.y);
				Foot n = new Foot(nx, nz, y);
				if (solid.open(f.x, f.z, high, high + MAN) && solid.open(nx, nz, high, high + MAN) && seen.add(n)) {
					queue.add(n);
				}
			}
		}
		return seen;
	}

	private static Set<Foot> fromTheStreet(Solid solid, Interior in) {
		Set<Foot> reached = new HashSet<>();
		for (int[] door : in.doorsIn()) {
			if (!reached.contains(new Foot(2 * door[0], 2 * door[1], 16))) {
				reached.addAll(walk(solid, door[0], door[1]));
			}
		}
		return reached;
	}

	/** Whether a man has been on the ground floor within a block of a column: beside a chair, before a counter. */
	private static boolean near(Set<Foot> reached, int x, int z) {
		for (int dx = -1; dx <= 2; dx++) {
			for (int dz = -1; dz <= 2; dz++) {
				for (int y = 16; y <= 32; y += 4) {
					if (reached.contains(new Foot(2 * x + dx, 2 * z + dz, y))) {
						return true;
					}
				}
			}
		}
		return false;
	}

	@Test
	void oneWalksFromTheStreetToEveryRoom() {
		Map<String, Integer> lost = new TreeMap<>();
		List<String> examples = new ArrayList<>();
		int[] n = new int[4];
		everyHouse((house, part, in, where) -> {
			Space first = in.spaces.stream().filter(s -> s.storey == 0 && s.use != Use.SEALED && s.entryX(in) != Integer.MIN_VALUE).findFirst().orElse(null);
			if (first == null || in.stairs.kind == Stairs.Kind.LADDER) {
				return;
			}
			Solid solid = new Solid(in.plot, in.blocks);
			Set<Foot> reached = fromTheStreet(solid, in);
			if (reached.isEmpty()) {
				return;
			}
			Set<Integer> rooms = new HashSet<>();
			boolean roof = false;
			for (Foot f : reached) {
				int cx = Math.floorDiv(f.x, 2), cz = Math.floorDiv(f.z, 2);
				for (int k = 0; k < in.plot.levels; k++) {
					if (f.y >= 16 * in.plot.floors[k] + 12 && f.y <= 16 * in.plot.floors[k] + 20) {
						Space s = in.at(cx, cz, k);
						if (s != null) {
							rooms.add(s.id);
						}
					}
				}
				roof |= f.y == 16 * in.plot.height + 16;
			}
			for (Space s : in.spaces) {
				if (s.use == Use.SEALED) {
					continue;
				}
				n[0]++;
				if (!rooms.contains(s.id)) {
					n[1]++;
					lost.merge(in.stairs.kind + (s.storey == 0 ? " ground" : " above") + " " + s.use, 1, Integer::sum);
					if (examples.size() < 12) {
						examples.add(map(in, solid, reached, s));
						examples.add(where + " " + in.stairs.kind + " storey " + s.storey + " " + s.use + " of " + s.size() + " at " + java.util.Arrays.toString(s.columns(in).getFirst()) + " heights "
								+ java.util.Arrays.toString(in.plot.floors));
					}
				}
			}
			if (in.stairs.terrace()) {
				n[2]++;
				n[3] += roof ? 1 : 0;
			}
		});
		System.out.println(n[0] + " rooms, " + n[1] + " never reached; terraces " + n[3] + " of " + n[2] + "; " + lost);
		examples.forEach(System.out::println);
		assertTrue(n[0] > 5000, "rooms: " + n[0]);
		assertTrue(n[1] * 200 < n[0], n[1] + " rooms of " + n[0] + " cannot be reached: " + lost);
		assertTrue(n[3] * 100 >= n[2] * 98, "terraces reached " + n[3] + " of " + n[2]);
	}

	@Test
	void theDwellingsHaveWhatTheyNeed() {
		int[] n = new int[8];
		everyHouse((house, part, in, where) -> {
			Map<Integer, List<Space>> units = new TreeMap<>();
			for (Space s : in.spaces) {
				if (s.unit > 0 && s.use.home()) {
					units.computeIfAbsent(s.unit, k -> new ArrayList<>()).add(s);
				}
			}
			units.forEach((unit, rooms) -> {
				int size = rooms.stream().mapToInt(Space::size).sum();
				boolean whole = rooms.stream().anyMatch(s -> s.use == Use.KITCHEN || s.use == Use.LIVING_KITCHEN || s.use == Use.STUDIO);
				if (size < 24 || !whole) {
					return;
				}
				n[0]++;
				n[1] += rooms.stream().anyMatch(s -> s.use == Use.BATH) ? 1 : 0;
				n[2] += has(in, rooms, "cucina_fornelli") ? 1 : 0;
				n[3] += has(in, rooms, "letto_") ? 1 : 0;
				n[4] += has(in, rooms, ":wc[") ? 1 : 0;
				n[5] += has(in, rooms, "tavolo_") ? 1 : 0;
			});
		});
		System.out.println(n[0] + " dwellings: bathroom " + n[1] + ", cooker " + n[2] + ", bed " + n[3] + ", toilet " + n[4] + ", table " + n[5]);
		assertTrue(n[0] > 800, "dwellings: " + n[0]);
		assertTrue(n[1] * 100 >= n[0] * 95, "with a bathroom: " + n[1] + " of " + n[0]);
		assertTrue(n[2] * 100 >= n[0] * 95, "with a cooker: " + n[2] + " of " + n[0]);
		assertTrue(n[3] * 100 >= n[0] * 90, "with a bed: " + n[3] + " of " + n[0]);
		assertTrue(n[4] * 100 >= n[0] * 90, "with a toilet: " + n[4] + " of " + n[0]);
	}

	private static boolean has(Interior in, List<Space> rooms, String what) {
		for (Space s : rooms) {
			for (int[] c : s.columns(in)) {
				String block = in.block(c[0], c[1], in.plot.floors[s.storey] + 1);
				if (block != null && block.contains(what)) {
					return true;
				}
			}
		}
		return false;
	}

	/** Behind every window with its shutters open there is a room, and nothing tall before it. */
	@Test
	void theWindowsLookIntoTheRooms() {
		int[] n = new int[3];
		List<String> examples = new ArrayList<>();
		CityData data = city.data();
		for (int b = 3; b < data.buildings().size(); b += EVERY) {
			Building bd = data.buildings().get(b);
			if (!Facades.grammar(bd.kind())) {
				continue;
			}
			House house = new House(data, city.index(), b, li -> null);
			for (Fronts.Front f : house.fronts.all) {
				Facades.Sheet sheet = house.sheet(f);
				for (int c = 0; c < f.length(); c++) {
					int x = f.x(c) - f.side.dx, z = f.z(c) - f.side.dz;
					Interior in = house.lot(f.lot).at(x, z);
					for (int y = 1; y < sheet.top; y++) {
						String piece = sheet.wall[c][y];
						if (piece == null || !piece.contains("finestra_") || !piece.contains("open=true")) {
							continue;
						}
						n[0]++;
						String behind = in == null ? "a wall" : in.block(x, z, y);
						if (behind != null && (behind.equals("a wall") || behind.contains("tramezzo") || behind.contains("armadio") || behind.contains("libreria") || behind.contains("frigorifero"))) {
							n[1]++;
							if (examples.size() < 8) {
								examples.add("building " + b + " lot " + f.lot + " at " + x + "," + z + " y " + y + ": " + behind);
							}
						}
					}
				}
			}
		}
		System.out.println(n[0] + " windows open, " + n[1] + " onto a wall or a wardrobe " + examples);
		assertTrue(n[0] > 5000, "windows: " + n[0]);
		assertTrue(n[1] * 100 < n[0], n[1] + " of " + n[0] + ": " + examples);
	}

	/** Every business of the city has somebody who serves, and one gets to them and to the chairs. */
	@Test
	void theShopsAreKept() {
		int[] n = new int[6];
		Map<Trade, int[]> trades = new TreeMap<>();
		Map<String, Integer> shut = new TreeMap<>();
		List<String> examples = new ArrayList<>();
		CityData data = city.data();
		for (int b = 0; b < data.buildings().size(); b++) {
			Building bd = data.buildings().get(b);
			if (!Facades.grammar(bd.kind())) {
				continue;
			}
			for (int li = 0; li < bd.lots().size(); li++) {
				Trade trade = Houses.trade(data, city.index(), b, li);
				if (trade == null) {
					continue;
				}
				for (Interior in : Houses.of(data, city.index(), b).lot(li).inside()) {
					for (String name : in.blocks.names()) {
						state(name);
					}
					int size = in.spaces.stream().filter(s -> s.storey == 0 && (s.use == Use.SHOP || s.use == Use.CLASSROOM)).mapToInt(Space::size).sum();
					if (in.trade == null || size < 10) {
						continue;
					}
					int[] t = trades.computeIfAbsent(trade, k -> new int[2]);
					n[0]++;
					t[0]++;
					if (!in.posts.isEmpty()) {
						n[1]++;
						t[1]++;
					} else if (trade != Trade.LAUNDRY && examples.size() < 12) {
						examples.add(trade + " building " + b + " lot " + li + " of " + size);
					}
					Set<Foot> reached = fromTheStreet(new Solid(in.plot, in.blocks), in);
					for (List<int[]> places : List.of(in.posts, in.customers)) {
						for (int[] p : places) {
							if (p[p.length - 1] != 0) {
								continue; // upstairs
							}
							n[2]++;
							if (near(reached, p[0], p[1])) {
								n[3]++;
							} else {
								shut.merge(trade + " " + b + "/" + li + (places == in.posts ? " post" : p[3] == 1 ? " seat" : " place"), 1, Integer::sum);
							}
						}
					}
				}
			}
		}
		System.out.println(n[0] + " businesses, " + n[1] + " with somebody who serves; " + n[2] + " places, " + n[3] + " reached; " + examples + " out of reach " + shut);
		assertTrue(UNKNOWN.isEmpty(), "unknown: " + UNKNOWN.stream().limit(12).toList());
		assertTrue(n[0] > 600, "businesses: " + n[0]);
		assertTrue(n[1] * 100 >= n[0] * 98, n[1] + " of " + n[0] + " have somebody: " + examples);
		assertTrue(n[3] * 100 >= n[2] * 98, n[3] + " of " + n[2] + " places reached");
		assertTrue(trades.size() >= java.util.Arrays.stream(Trade.values()).filter(x -> !x.given()).count() - 1, "trades met: " + trades.keySet());
		assertTrue(trades.keySet().stream().noneMatch(x -> x.given()), "given back before anybody was arrested: " + trades.keySet());
	}

	/** In every church one walks from the door to the altar, the benches are whole and nothing stands on the altar. */
	@Test
	void theChurchesAreQuiet() {
		int[] n = new int[4];
		List<String> examples = new ArrayList<>();
		CityData data = city.data();
		for (int b = 0; b < data.buildings().size(); b++) {
			Building bd = data.buildings().get(b);
			Chiesa c = bd.kind().isReligious() && !Facades.grammar(bd.kind()) ? Houses.church(data, city.index(), b) : null;
			if (c == null) {
				continue;
			}
			n[0]++;
			for (String name : c.blocks.names()) {
				state(name);
			}
			for (int z = c.plot.z0; z < c.plot.z0 + c.plot.h; z++) {
				for (int x = c.plot.x0; x < c.plot.x0 + c.plot.w; x++) {
					String block = c.plot.room(x, z) ? c.blocks.get(c.plot.column(x, z), 1) : null;
					if (block != null && block.startsWith("trapani_mafia:banco_chiesa[")) {
						String facing = block.substring(block.indexOf('=') + 1, block.indexOf(','));
						int right = block.contains("part=0") ? 1 : -1;
						int dx = facing.equals("north") ? right : facing.equals("south") ? -right : 0, dz = facing.equals("east") ? right : facing.equals("west") ? -right : 0;
						String other = block.replace(right > 0 ? "part=0" : "part=1", right > 0 ? "part=1" : "part=0");
						assertEquals(other, c.blocks.get(c.plot.column(x + dx, z + dz), 1), "the other half of the bench at " + x + "," + z + " of the church " + b);
					}
				}
			}
			int[] altar = c.altar();
			if (altar == null) {
				continue;
			}
			n[1]++;
			assertEquals(null, c.blocks.get(c.plot.column(altar[0], altar[1]), altar[2] + 1), "on the altar of the church " + b);
			int[] door = c.gate();
			if (near(walk(new Solid(c.plot, c.blocks), door[0], door[1]), altar[0], altar[1])) {
				n[2]++;
			} else if (examples.size() < 8) {
				examples.add(b + " at " + altar[0] + "," + altar[1]);
			}
		}
		System.out.println(n[0] + " churches and chapels, " + n[1] + " with an altar, " + n[2] + " where one walks up to it " + examples);
		assertTrue(UNKNOWN.isEmpty(), "unknown: " + UNKNOWN.stream().limit(12).toList());
		assertTrue(n[0] > 80 && n[1] >= 75, n[0] + " churches, " + n[1] + " altars");
		assertTrue(n[2] * 100 >= n[1] * 98, n[2] + " of " + n[1] + ": " + examples);
	}

	@Test
	void theSamePlanEveryTime() {
		CityData data = city.data();
		for (int b = 600; b < 900; b += 7) {
			if (!Facades.grammar(data.buildings().get(b).kind())) {
				continue;
			}
			Interior a = new House(data, city.index(), b, li -> null).lot(0).inside()[0], c = new House(data, city.index(), b, li -> null).lot(0).inside()[0];
			for (int k = 0; k < a.plot.levels; k++) {
				assertEquals(String.join("\n", a.drawing(k)), String.join("\n", c.drawing(k)), "building " + b + " storey " + k);
			}
			assertEquals(a.blocks.names(), c.blocks.names(), "building " + b);
		}
	}
}
