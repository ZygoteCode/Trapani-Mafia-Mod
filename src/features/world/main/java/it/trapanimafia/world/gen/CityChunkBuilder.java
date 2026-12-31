package it.trapanimafia.world.gen;

import net.minecraft.world.level.block.Block;
import it.trapanimafia.core.TrapaniIds;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.core.registries.BuiltInRegistries;
import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.StreetLevels;
import it.trapanimafia.world.city.TreeKind;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums;
import it.trapanimafia.world.city.CityEnums.AreaKind;
import it.trapanimafia.world.city.CityEnums.BarrierKind;
import it.trapanimafia.world.city.CityEnums.BuildingKind;
import it.trapanimafia.world.city.CityEnums.RoadKind;
import it.trapanimafia.world.city.CityEnums.RoofShape;
import it.trapanimafia.world.city.CityEnums.Surface;
import it.trapanimafia.world.city.CityFeatures;
import it.trapanimafia.world.city.CityFeatures.Barrier;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Lot;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.city.Polygon2;
import it.trapanimafia.world.city.Polyline2;
import it.trapanimafia.world.gen.interior.Interior;
import it.trapanimafia.world.gen.monument.Column;
import it.trapanimafia.world.gen.monument.Monument;
import it.trapanimafia.world.geo.TrapaniGrid;
import it.trapanimafia.world.signals.BusStops;
import it.trapanimafia.world.signals.Linee;
import it.trapanimafia.world.signals.Crossings;
import it.trapanimafia.world.signals.SignalPlan;
import it.trapanimafia.world.signals.StreetThings;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.WallSide;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Writes one chunk of Trapani from the city dataset. Pure function of (dataset, chunk position):
 * the result is identical whatever the generation order, and never touches neighbouring chunks.
 * Columns are classified over the chunk plus a margin so that walls, trees and facades that cross
 * chunk borders are evaluated consistently on both sides.
 */
public final class CityChunkBuilder {
	private static final int M = 4;
	/** How far beyond its sides a chunk looks at the data. */
	public static final int MARGIN = M;
	private static final int W = 16 + 2 * M;
	private static final int GROUND = TrapaniGrid.GROUND_Y;
	private static final int SEA = TrapaniGrid.SEA_SURFACE_Y;
	private static final int BED = TrapaniGrid.SEA_BED_Y;

	private static final BlockState AIR = Blocks.AIR.defaultBlockState();
	private static final BlockState BEDROCK = Blocks.BEDROCK.defaultBlockState();
	private static final BlockState STONE = Blocks.STONE.defaultBlockState();
	private static final BlockState DIRT = Blocks.DIRT.defaultBlockState();
	private static final BlockState GRASS = Blocks.GRASS_BLOCK.defaultBlockState();
	private static final BlockState SAND = Blocks.SAND.defaultBlockState();
	private static final BlockState GRAVEL = Blocks.GRAVEL.defaultBlockState();
	private static final BlockState WATER = Blocks.WATER.defaultBlockState();
	private static final BlockState ASPHALT = Palette.concrete(DyeColor.GRAY);
	private static final BlockState SIDEWALK = Blocks.SMOOTH_STONE.defaultBlockState();
	private static final BlockState PAVED = Blocks.SMOOTH_STONE.defaultBlockState();
	private static final BlockState DIRT_PATH = Blocks.DIRT_PATH.defaultBlockState();
	private static final BlockState COARSE = Blocks.COARSE_DIRT.defaultBlockState();
	private static final BlockState QUAY = Blocks.STONE_BRICKS.defaultBlockState();
	private static final BlockState GLASS = Blocks.GLASS.defaultBlockState();
	private static final BlockState RAIL = Blocks.RAIL.defaultBlockState();
	private static final BlockState POST = Blocks.STONE_BRICK_WALL.defaultBlockState();
	private static final BlockState LANTERN = Blocks.LANTERN.defaultBlockState();
	private static final BlockState HANGING_LANTERN = Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
	private static final BlockState OAK_LOG = Blocks.OAK_LOG.defaultBlockState();
	private final BlockState HEDGE = it.trapanimafia.world.Verde.FOGLIE_SIEPE.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true);
	private static final BlockState PALM_LEAVES = Blocks.JUNGLE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
	private static final BlockState[] BOULDERS = {
			Blocks.STONE.defaultBlockState(), Blocks.ANDESITE.defaultBlockState(), Blocks.COBBLESTONE.defaultBlockState(),
			Blocks.TUFF.defaultBlockState()
	};

	private final ChunkAccess chunk;
	private final CityData data;
	private final CityIndex index;
	private final int x0, z0, gx, gz, minY, maxY;
	private final LevelChunkSection[] sections;
	private final boolean[] land = new boolean[W * W];
	private final int[] area = new int[W * W];
	private final int[] building = new int[W * W];
	private final int[] lot = new int[W * W];
	private final int[] road = new int[W * W];
	private final float[] roadDist = new float[W * W];
	/** How much the street of a column comes before the others there ({@link StreetLevels#precedence}). */
	private final byte[] roadRank = new byte[W * W];
	private final float[] carEdge = new float[W * W];
	/** How far beyond the paving of the nearest street of those on foot a column is (the Corso is wider than OSM says), and which of them paves it, if one does. */
	private final float[] footEdge = new float[W * W];
	private final int[] onFoot = new int[W * W];
	private final int[] barrier = new int[W * W];
	/** The shore under the sea walls, rocks and beach, at the height of the terrain (see {@link SeaWalls}). */
	private final boolean[] fore = new boolean[W * W];
	/** The flower bed between the two carriageways of an avenue (Viali). */
	private final boolean[] bed = new boolean[W * W];
	/** What each column is of a promenade by the sea, or null: its parapet, its pavement, the boulders under it (Lungomare). */
	private final it.trapanimafia.world.Lungomare.Place[] seafront = new it.trapanimafia.world.Lungomare.Place[W * W];
	/** The top of the sea walls: the promenade, the steps up to it, the wall between the bastions (WallWalk). */
	private final boolean[] deck = new boolean[W * W];
	private it.trapanimafia.world.WallWalk walls;
	private SeaWalls.Plan seaPlan;
	private EriceWalls.Plan ericePlan;
	private final boolean[] nearBuilding = new boolean[W * W];
	/**
	 * The way that runs under the building in a column (FLAG_PASSAGE), or -1, and how far its axis is, in blocks. Kept
	 * apart from {@link #road}, where a larger street that brushes the front of the building would hide the archway.
	 */
	private final int[] archRoad = new int[W * W];
	private final float[] archDist = new float[W * W];
	/**
	 * How many blocks each column is raised above the flat ground of the first cities (CityTerrain, TF-16): the
	 * base of its lot inside a building, the terrain on the land, nothing at sea. Every block written goes up by it.
	 */
	private final int[] lift = new int[W * W];
	/** The monument built by hand (TF-19, gen/monument) whose ground a column is, or null; those that reach the window. */
	private final Monument[] plan = new Monument[W * W];
	private List<Monument> monuments = List.of();
	/** The Villa Margherita, when its garden reaches the window, or null. */
	private VillaMargherita villa;
	/** The cemeteries that reach the window (phase 19 [UL-32]). */
	private List<Camposanto> campi = List.of();
	/** While not NO_LIFT, the lift of whatever is being written (the balconies and signs of a facade take its lot's). */
	private int liftOverride = NO_LIFT;
	private static final int NO_LIFT = Integer.MIN_VALUE;
	private final double[][] holder = {new double[64]};
	private boolean historicChunk;
	/** The country of a square of the province; null in the city, whose fields are drawn as they always were. */
	private final Campagna country;
	private final Abitato lived;
	/** What each column of the open country is used for (the number of its Campagna.Uso, plus one), 0 for the rest; how far the middle of a stream is, in blocks. */
	private final byte[] use = new byte[W * W];
	private final float[] stream = new float[W * W];
	private static final Campagna.Uso[] USES = Campagna.Uso.values();

	private CityChunkBuilder(ChunkAccess chunk, CityRepository.Loaded city) {
		this.chunk = chunk;
		this.data = city == null ? null : city.data();
		this.index = city == null ? null : city.index();
		ChunkPos pos = chunk.getPos();
		this.x0 = pos.getMinBlockX();
		this.z0 = pos.getMinBlockZ();
		this.gx = x0 - M;
		this.gz = z0 - M;
		this.minY = chunk.getMinY();
		this.maxY = chunk.getMinY() + chunk.getHeight() - 1;
		this.sections = chunk.getSections();
		this.country = data == null || data.city() ? null : new Campagna(data);
		this.lived = country == null ? null : Abitato.of(data);
		Arrays.fill(high, minY - 1);
	}

	public static void build(ChunkAccess chunk, CityRepository.Loaded city) {
		new CityChunkBuilder(chunk, city).run();
	}

	private void run() {
		if (data != null) {
			classify();
			solid = rock();
		}
		for (LevelChunkSection s : sections) {
			s.acquire();
		}
		try {
			if (data == null) {
				for (int lz = 0; lz < 16; lz++) {
					for (int lx = 0; lx < 16; lx++) {
						if (wild(x0 + lx, z0 + lz)) {
							hills(x0 + lx, z0 + lz);
						} else {
							sea(x0 + lx, z0 + lz);
						}
					}
				}
			} else {
				for (int lz = 0; lz < 16; lz++) {
					for (int lx = 0; lx < 16; lx++) {
						column(x0 + lx, z0 + lz, (lz + M) * W + lx + M);
						foundation(x0 + lx, z0 + lz, (lz + M) * W + lx + M);
						if (rotaie != null) {
							opere(x0 + lx, z0 + lz, (lz + M) * W + lx + M);
						}
					}
				}
				monuments();
				villaFurniture();
				// before the lamp posts and the trees of the streets, which go elsewhere
				trafficLights();
				busStops();
				decorate();
				marketFountain();
				pedestrianLamps();
				harbourLamps();
				quays();
				signs();
				cartelliZona();
				streetThings();
				benches();
				mappedTrees();
				fields();
				seenPlants();
				flowerBeds();
				villaPalms();
				coseDiCava();
				stazioni();
				geraniums();
				sbarre();
				stepSlabs();
				ramps();
				cunei();
		portali();
				paint();
			}
			leftovers();
		} finally {
			for (LevelChunkSection s : sections) {
				s.release();
			}
		}
		heights();
	}

	private static final net.minecraft.world.level.chunk.Strategy<BlockState> SECTIONS = net.minecraft.world.level.chunk.Strategy.createForBlockStates(Block.BLOCK_STATE_REGISTRY);

	/**
	 * Makes the sections that are stone from side to side at once, not a block at a time: under the ground of Erice there are seven
	 * hundred metres of it. The stone written there afterwards is there already.
	 *
	 * @return the height where the last of them ends
	 */
	private int rock() {
		int low = Integer.MAX_VALUE;
		for (int lz = 0; lz < 16; lz++) {
			for (int lx = 0; lx < 16; lx++) {
				int x = x0 + lx, z = z0 + lz, i = (lz + M) * W + lx + M;
				int top = !land[i] ? seaBed(x, z) - 1 : deck[i] ? Math.min(GROUND + lift[i], it.trapanimafia.world.CityTerrain.terrainY(x, z)) - 2 : GROUND - 4 + lift[i];
				low = Math.min(low, top);
			}
		}
		int end = minY;
		for (int k = 0; k < sections.length && end + 15 <= low; k++) {
			sections[k] = new LevelChunkSection(new net.minecraft.world.level.chunk.PalettedContainer<>(STONE, SECTIONS), sections[k].getBiomes());
			end += 16;
		}
		return end;
	}

	/** Under this height every column is stone, down to the bedrock. */
	private int solid = Integer.MIN_VALUE;
	/** The highest block written in each column of the chunk. */
	private final int[] high = new int[256];

	/** The height maps of the game, from what was written: the scan of the game starts from the top of the highest tower for every column. */
	private void heights() {
		for (Heightmap.Types type : new Heightmap.Types[] {Heightmap.Types.OCEAN_FLOOR_WG, Heightmap.Types.WORLD_SURFACE_WG}) {
			Heightmap map = chunk.getOrCreateHeightmapUnprimed(type);
			java.util.function.Predicate<BlockState> counts = type.isOpaque();
			for (int c = 0; c < 256; c++) {
				for (int y = Math.max(high[c], solid - 1); y >= minY; y--) {
					BlockState state = sections[chunk.getSectionIndex(y)].getBlockState(c & 15, y & 15, c >> 4);
					if (counts.test(state)) {
						map.update(c & 15, y, c >> 4, state);
						break;
					}
				}
			}
		}
	}

	// ------------------------------------------------------------------ classification

	private void classify() {
		Arrays.fill(area, -1);
		Arrays.fill(building, -1);
		Arrays.fill(road, -1);
		Arrays.fill(archRoad, -1);
		Arrays.fill(archDist, Float.MAX_VALUE);
		Arrays.fill(barrier, -1);
		Arrays.fill(roadDist, Float.MAX_VALUE);
		Arrays.fill(carEdge, Float.MAX_VALUE);
		Arrays.fill(footEdge, Float.MAX_VALUE);
		Arrays.fill(onFoot, -1);
		Arrays.fill(stream, Float.MAX_VALUE);
		data.landMask().fill(gx, gz, W, W, land);
		for (int dz = 0; dz < W; dz++) {
			for (int dx = 0; dx < W; dx++) {
				int x = gx + dx, z = gz + dz;
				if (!data.inRegion(x, z)) {
					// Beyond the imported region the west and north are open sea, the east and south inland.
					land[dz * W + dx] = x > data.regionMaxX() || z > data.regionMaxZ();
				}
			}
		}
		int x1 = gx + W - 1, z1 = gz + W - 1;
		for (int a : index.areas(gx, gz, x1, z1)) {
			raster(data.areas().get(a).shape(), a, area, false);
		}
		// a car park in a square of the new town: the asphalt with its stalls goes over the paving
		int[] lots = null;
		for (int a : index.areas(gx, gz, x1, z1)) {
			if (data.areas().get(a).kind() == AreaKind.PARKING && !oldTown(gx)) {
				lots = lots == null ? new int[W * W] : lots;
				Arrays.fill(lots, -1);
				raster(data.areas().get(a).shape(), a, lots, false);
				for (int i = 0; i < lots.length; i++) {
					if (lots[i] >= 0 && area[i] >= 0 && data.areas().get(area[i]).kind() == AreaKind.PEDESTRIAN) {
						area[i] = lots[i];
					}
				}
			}
		}
		for (int b : index.buildings(gx, gz, x1, z1)) {
			Building bd = data.buildings().get(b);
			raster(bd.shape(), b, building, true);
			if ((bd.flags() & CityEnums.FLAG_HISTORIC_CENTRE) != 0) {
				historicChunk = true;
			}
		}
		// two outlines that miss one another by a hand leave a well of one column between the houses: it goes to one of them
		for (int dz = 1; dz < W - 1; dz++) {
			for (int dx = 1; dx < W - 1; dx++) {
				int i = dz * W + dx;
				if (building[i] < 0 && building[i - 1] >= 0 && building[i + 1] >= 0 && building[i - W] >= 0 && building[i + W] >= 0) {
					building[i] = building[i - 1];
				}
			}
		}
		for (int i = 0; i < W * W; i++) {
			lot[i] = building[i] < 0 ? -1 : data.buildings().get(building[i]).lotAt(gx + i % W, gz + i / W);
		}
		// the real terrain: a building stands at the level of the street in front of its lot's door, a street at the
		// level of its axis, a pavement at its carriageway's, the rest of the land at the terrain; the sea stays
		StreetLevels.Pick[] picks = streetPicks(x1, z1);
		for (int i = 0; i < W * W; i++) {
			int x = gx + i % W, z = gz + i / W;
			if (building[i] >= 0) {
				lift[i] = it.trapanimafia.world.CityTerrain.lotY(data, index, building[i], lot[i]) - GROUND;
			} else if (land[i] && water(i) && (picks[i] == null || picks[i].road() < 0)) {
				lift[i] = Rurali.of(data).level(area[i]) - GROUND;
			} else if (land[i]) {
				lift[i] = StreetLevels.level(data, picks[i] == null ? StreetLevels.NONE : picks[i], x, z, true) - GROUND;
			} else {
				lift[i] = 0;
			}
		}
		villa = VillaMargherita.near(data, gx, gz, x1, z1);
		campi = Camposanto.near(data, index, gx, gz, x1, z1);
		cave = Cave.near(data, gx, gz, x1, z1);
		rotaie = it.trapanimafia.world.live.treno.LineaMilo.vicina(gx, gz, x1, z1) ? new it.trapanimafia.world.live.treno.LineaMilo.Posto[W * W] : null;
		for (int i = 0; rotaie != null && i < W * W; i++) {
			rotaie[i] = it.trapanimafia.world.live.treno.LineaMilo.proietta(gx + i % W + 0.5, gz + i / W + 0.5);
		}
		// a monument built by hand stands all at the level of the street in front of its main door, courtyards included
		monuments = Monument.near(data, gx, gz, x1, z1);
		for (Monument m : monuments) {
			for (int i = 0; i < W * W; i++) {
				int x = gx + i % W, z = gz + i / W;
				if (plan[i] == null && m.covers(x, z)) {
					plan[i] = m;
					lift[i] = monumentLevel(m);
				}
			}
		}
		// what a whole monument leaves uncovered inside its building (the plateau of a castle) is open ground
		for (int i = 0; i < W * W; i++) {
			Monument m = plan[i] == null && building[i] >= 0 && !monuments.isEmpty() ? Monument.ofBuilding(data, building[i]) : null;
			if (m != null && m.whole()) {
				building[i] = -1;
				lot[i] = -1;
				lift[i] = land[i] ? StreetLevels.level(data, picks[i] == null ? StreetLevels.NONE : picks[i], gx + i % W, gz + i / W, true) - GROUND : 0;
			}
		}
		it.trapanimafia.world.Lungomare promenade = it.trapanimafia.world.Lungomare.of(data);
		for (int w : index.barriers(gx, gz, x1, z1)) {
			if (promenade.wall(w)) {
				continue; // drawn with its parapet
			}
			Barrier br = data.barriers().get(w);
			if (br.height() < 0) {
				continue; // a monument has its own there (Ritocchi)
			}
			if (br.kind() == BarrierKind.STREAM) {
				bed(br);
				continue;
			}
			double half = br.kind() == BarrierKind.CITY_WALL ? 15 : 5;
			line(br.line(), half, w, br.kind() == BarrierKind.FENCE || br.kind() == BarrierKind.HEDGE || br.kind() == BarrierKind.DRY_WALL || br.kind() == BarrierKind.RECINTO);
		}
		for (int r : index.roads(gx, gz, x1, z1)) {
			roadRaster(r);
		}
		for (int dz = 0; dz < W; dz++) {
			for (int dx = 0; dx < W; dx++) {
				boolean near = false;
				for (int oz = -3; oz <= 3 && !near; oz++) {
					for (int ox = -3; ox <= 3; ox++) {
						int nx = dx + ox, nz = dz + oz;
						if (nx >= 0 && nz >= 0 && nx < W && nz < W && building[nz * W + nx] >= 0) {
							near = true;
							break;
						}
					}
				}
				nearBuilding[dz * W + dx] = near;
			}
		}
		for (int i = 0; rotaie != null && i < W * W; i++) {
			if (ferrovia(i)) {
				carEdge[i] = 0;
				stream[i] = Float.MAX_VALUE;
				if (barrier[i] >= 0 && data.barriers().get(barrier[i]).kind() != BarrierKind.CITY_WALL) {
					barrier[i] = -1;
				}
			}
		}
		for (int i = 0; i < W * W && promenade.near(gx, gz, x1, z1); i++) {
			int x = gx + i % W, z = gz + i / W;
			it.trapanimafia.world.Lungomare.Place p = building[i] >= 0 || plan[i] != null || road[i] >= 0 ? null : promenade.at(x, z);
			if (p != null && p.part() != it.trapanimafia.world.Lungomare.Part.ROCKS) {
				seafront[i] = p;
				land[i] = true; // where the sea comes up to the wall too
				lift[i] = p.level() - GROUND;
			} else if (p != null && !land[i] && p.out() < 9 && it.trapanimafia.world.Beaches.depth(data, x, z) <= 0 && it.trapanimafia.world.Lungomare.boulders(p, x, z) >= 0) {
				seafront[i] = p;
				land[i] = true; // a boulder out of the water
				lift[i] = SEA + it.trapanimafia.world.Lungomare.boulders(p, x, z) - GROUND;
			} else if (p != null && land[i] && !it.trapanimafia.world.Beaches.sand(data, x, z)) {
				AreaKind ak = area[i] >= 0 ? data.areas().get(area[i]).kind() : null;
				seafront[i] = ak == null || ak == AreaKind.RESIDENTIAL || ak == AreaKind.COMMERCIAL || ak == AreaKind.BARE_ROCK ? p : null;
			}
		}
		it.trapanimafia.world.Viali avenues = it.trapanimafia.world.Viali.of(data);
		List<Giardini.Pianta> seen = Giardini.near(gx, gz, x1, z1, 2);
		for (int i = 0; i < W * W; i++) {
			int x = gx + i % W, z = gz + i / W;
			if (land[i] && building[i] < 0 && road[i] < 0 && plan[i] == null) {
				it.trapanimafia.world.Viali.Place p = avenues.at(x, z);
				bed[i] = p != null && p.bed() && !crossing(avenues, x + 0.5, z + 0.5) || Giardini.bed(seen, x, z);
			}
		}
		seaPlan = SeaWalls.of(data, index);
		ericePlan = EriceWalls.of(data, seaPlan);
		walls = it.trapanimafia.world.WallWalk.of(data);
		walls = walls != null && walls.near(gx, gz, x1, z1) ? walls : null;
		int[] ramparts = SeaWalls.near(index, seaPlan, gx, gz, x1, z1);
		for (int i = 0; i < W * W && (walls != null || ramparts.length > 0); i++) {
			int x = gx + i % W, z = gz + i / W;
			if (!land[i] || building[i] >= 0 || plan[i] != null) {
				continue;
			}
			deck[i] = walls != null && walls.block(x, z) != Integer.MIN_VALUE;
			Road rd = road[i] >= 0 ? data.roads().get(road[i]) : null;
			if (!deck[i] && (rd == null || !rd.kind().carriesCars())) {
				fore[i] = walls != null && walls.shore(x, z) || barrier[i] < 0 && SeaWalls.seaward(data, seaPlan, ramparts, x + 0.5, z + 0.5) > SeaWalls.HALF;
			}
		}
		for (int i = 0; i < W * W && country != null; i++) {
			use[i] = (byte) use(gx + i % W, gz + i / W, i);
		}
	}

	/** What a column of the province is used for, as a number of {@link #USES} plus one; 0 where it is a town, a street, a house, a square, a beach. */
	private int use(int x, int z, int i) {
		if (!land[i] || building[i] >= 0 || road[i] >= 0 || plan[i] != null || seafront[i] != null || bed[i]) {
			return 0;
		}
		AreaKind ak = area[i] >= 0 ? data.areas().get(area[i]).kind() : null;
		ak = zonaMilitare(i) ? AreaKind.MEADOW : ak;
		boolean plain = ak == null || ak == AreaKind.RESIDENTIAL;
		if (plain && (lived.town(x, z) || nearBuilding[i] || it.trapanimafia.world.Beaches.sand(data, x, z) || quayside(x, z) != null)) {
			return 0;
		}
		if (!plain && !ak.grove() && ak != AreaKind.FARMLAND && ak != AreaKind.MEADOW && ak != AreaKind.GRASS && ak != AreaKind.SCRUB && ak != AreaKind.FOREST && ak != AreaKind.WETLAND && ak != AreaKind.SOLAR
				&& ak != AreaKind.QUARRY) {
			return 0;
		}
		return country.use(x, z, ak, steep(i), lived.hamlet(x, z)).ordinal() + 1;
	}

	/** Whether a column is inside the fence of a military zone (phase 28): what the map has there is not built, it is a meadow. */
	private boolean zonaMilitare(int i) {
		return area[i] >= 0 && data.areas().get(area[i]).kind() == AreaKind.MILITARY && it.trapanimafia.world.city.ZoneMilitari.conArea(data.areas().get(area[i]).osmRef()) != null;
	}

	/** The paving by the water in a small port of the province (phase 20 [PV-37]): the slabs of the quay, the asphalt behind them; null elsewhere. */
	private Piazzali.Ground quayside(int x, int z) {
		return country == null || !HarbourWorks.harbour(x, z) || it.trapanimafia.world.Beaches.sand(data, x, z) ? null : Piazzali.quayside(data, x, z);
	}

	/** Whether the ground round a column climbs two blocks in two. */
	private boolean steep(int i) {
		int dx = i % W, dz = i / W;
		for (Direction d : SIDES) {
			int nx = dx + 2 * d.getStepX(), nz = dz + 2 * d.getStepZ();
			if (nx >= 0 && nz >= 0 && nx < W && nz < W && land[nz * W + nx] && Math.abs(lift[nz * W + nx] - lift[i]) >= 2) {
				return true;
			}
		}
		return false;
	}

	/** The area a column of the country belongs to when it is a field of the map, or -1. */
	private int fieldOf(int i) {
		return area[i] >= 0 && (data.areas().get(area[i]).kind().grove() || data.areas().get(area[i]).kind() == AreaKind.FARMLAND || data.areas().get(area[i]).kind() == AreaKind.SOLAR) ? area[i] : -1;
	}

	/** Whether a column of the province is a lake, a tank or a pool: they are level, whatever the ground does under them. */
	private boolean water(int i) {
		AreaKind ak = country == null || area[i] < 0 ? null : data.areas().get(area[i]).kind();
		return ak == AreaKind.WATER || ak == AreaKind.TANK || ak == AreaKind.POOL;
	}

	/** Whether the streets here have pavements: everywhere in the city, in the province where the houses stand close. */
	private boolean town(int x, int z) {
		return country == null || lived.town(x, z);
	}

	/** The bed of a stream: how far each column is from its middle; the wide ones count as nearer. */
	private void bed(Barrier br) {
		double wide = br.height() > 1 ? 1.4 : 0;
		Polyline2 l = br.line();
		for (int s = 1; s < l.size(); s++) {
			double ax = l.x(s - 1), az = l.z(s - 1), bx = l.x(s), bz = l.z(s);
			if (Math.max(ax, bx) / 10 < gx - 5 || Math.min(ax, bx) / 10 > gx + W + 5 || Math.max(az, bz) / 10 < gz - 5 || Math.min(az, bz) / 10 > gz + W + 5) {
				continue;
			}
			for (int i = 0; i < W * W; i++) {
				double d = Polygon2.segmentDistance((gx + i % W) * 10.0 + 5, (gz + i / W) * 10.0 + 5, ax, az, bx, bz) / 10 - wide;
				stream[i] = Math.min(stream[i], (float) d);
			}
		}
	}

	/** What grows in the fields of the country, stands in them or lies about: after the trees, whose trunks were there before. */
	private void fields() {
		for (int lz = 0; lz < 16 && country != null; lz++) {
			for (int lx = 0; lx < 16; lx++) {
				int i = (lz + M) * W + lx + M, x = x0 + lx, z = z0 + lz;
				if (use[i] == 0 || barrier[i] >= 0 || carEdge[i] <= 1.3f || !get(x, GROUND + 1, z).isAir() || rocky(i, null, area[i] < 0 ? null : data.areas().get(area[i]).kind())) {
					continue;
				}
				BlockState plant;
				if (stream[i] < 2.4f) {
					plant = stream[i] > 0.7f && CityHash.at(x, z, 0x540) % 100 < 42 ? it.trapanimafia.world.Colture.CANNA.defaultBlockState() : null;
				} else {
					plant = country.plant(x, z, USES[use[i] - 1], fieldOf(i));
				}
				if (plant != null) {
					set(x, GROUND + 1, z, plant);
				}
			}
		}
	}

	/** Whether somebody crosses the reservation of an avenue here: another street, with a step of paving on each side, or a zebra crossing. */
	private boolean crossing(it.trapanimafia.world.Viali avenues, double px, double pz) {
		int x = (int) Math.floor(px), z = (int) Math.floor(pz);
		for (int r : index.roads(x - 9, z - 9, x + 9, z + 9)) {
			Road rd = data.roads().get(r);
			if (!avenues.carriageway(r) && rd.layer() == 0 && rd.kind() != RoadKind.RAIL && rd.line().distance(px * 10, pz * 10) < rd.widthDm() / 2.0 + 22) {
				return true;
			}
		}
		for (Crossings.Crossing c : Crossings.of(data, index)) {
			// along the street the crossing is on: whoever walks over it goes on over the reservation
			double dx = px - c.x(), dz = pz - c.z();
			if (Math.abs(dx * c.axisX() + dz * c.axisZ()) < 2.2 && Math.abs(-dx * c.axisZ() + dz * c.axisX()) < 9) {
				return true;
			}
		}
		return false;
	}

	/**
	 * The bed of the reservations, within its kerb of cast stone, after the trees that stand in it (TF-11, TF-13): as in the photographs of
	 * Via Fardella, earth and dead leaves between the trunks.
	 */
	private void flowerBeds() {
		Block block = BuiltInRegistries.BLOCK.getOptional(TrapaniIds.id("aiuola")).orElse(null);
		for (int lz = 0; lz < 16 && block != null; lz++) {
			for (int lx = 0; lx < 16; lx++) {
				int i = (lz + M) * W + lx + M, x = x0 + lx, z = z0 + lz;
				if (!bed[i] || !get(x, GROUND + 1, z).isAir()) {
					continue;
				}
				BlockState state = block.defaultBlockState();
				for (Direction d : SIDES) {
					int j = i + d.getStepX() + d.getStepZ() * W;
					state = state.setValue(net.minecraft.world.level.block.PipeBlock.PROPERTY_BY_DIRECTION.get(d), bed[j] && lift[j] == lift[i]);
				}
				set(x, GROUND + 1, z, state);
			}
		}
	}

	private void raster(Polygon2 shape, int value, int[] target, boolean tallestWins) {
		for (int dz = 0; dz < W; dz++) {
			double pz = (gz + dz) * 10.0 + 5.0;
			if (pz < shape.minZ || pz > shape.maxZ) {
				continue;
			}
			int n = shape.crossings(pz, holder);
			double[] xs = holder[0];
			for (int k = 0; k + 1 < n; k += 2) {
				int from = (int) Math.ceil((xs[k] - 5.0) / 10.0);
				int to = (int) Math.ceil((xs[k + 1] - 5.0) / 10.0) - 1;
				from = Math.max(from, gx);
				to = Math.min(to, gx + W - 1);
				for (int x = from; x <= to; x++) {
					int i = dz * W + (x - gx);
					if (tallestWins && target[i] >= 0
							&& data.buildings().get(target[i]).height() >= data.buildings().get(value).height()) {
						continue;
					}
					target[i] = value;
				}
			}
		}
	}

	/** @param joined every column the line goes through, so that each one has a side in common with the next: bars join only so */
	private void line(Polyline2 l, double halfDm, int value, boolean joined) {
		for (int s = 1; s < l.size(); s++) {
			double ax = l.x(s - 1), az = l.z(s - 1), bx = l.x(s), bz = l.z(s), length = Math.hypot(bx - ax, bz - az);
			double half = joined && length > 0 ? halfDm * (Math.abs(bx - ax) + Math.abs(bz - az)) / length : halfDm;
			int fx = Math.max(gx, (int) Math.floor((Math.min(ax, bx) - halfDm) / 10.0) - 1);
			int tx = Math.min(gx + W - 1, (int) Math.ceil((Math.max(ax, bx) + halfDm) / 10.0) + 1);
			int fz = Math.max(gz, (int) Math.floor((Math.min(az, bz) - halfDm) / 10.0) - 1);
			int tz = Math.min(gz + W - 1, (int) Math.ceil((Math.max(az, bz) + halfDm) / 10.0) + 1);
			for (int z = fz; z <= tz; z++) {
				for (int x = fx; x <= tx; x++) {
					double d = Polygon2.segmentDistance(x * 10.0 + 5, z * 10.0 + 5, ax, az, bx, bz);
					if (d <= half) {
						barrier[(z - gz) * W + (x - gx)] = value;
					}
				}
			}
		}
	}

	/**
	 * For every column of the window, the road it lies on or the carriageway of its pavement, weighed with the same
	 * rules as {@link StreetLevels#pick}, so the generator and the features find the same street level. Null where
	 * no road reaches.
	 */
	private StreetLevels.Pick[] streetPicks(int x1, int z1) {
		StreetLevels.Pick[] picks = new StreetLevels.Pick[W * W];
		int search = StreetLevels.SEARCH;
		for (int r : index.roads(gx - search, gz - search, x1 + search, z1 + search)) {
			Road rd = data.roads().get(r);
			double reach = StreetLevels.reachDm(rd);
			if (reach < 0) {
				continue;
			}
			Polyline2 l = rd.line();
			for (int s = 1; s < l.size(); s++) {
				double ax = l.x(s - 1), az = l.z(s - 1), bx = l.x(s), bz = l.z(s);
				int fx = Math.max(gx, (int) Math.floor((Math.min(ax, bx) - reach) / 10.0) - 1);
				int tx = Math.min(x1, (int) Math.ceil((Math.max(ax, bx) + reach) / 10.0) + 1);
				int fz = Math.max(gz, (int) Math.floor((Math.min(az, bz) - reach) / 10.0) - 1);
				int tz = Math.min(z1, (int) Math.ceil((Math.max(az, bz) + reach) / 10.0) + 1);
				for (int z = fz; z <= tz; z++) {
					for (int x = fx; x <= tx; x++) {
						int i = (z - gz) * W + (x - gx);
						if (picks[i] == null) {
							picks[i] = new StreetLevels.Pick();
						}
						StreetLevels.consider(data, r, s, x, z, land[i], picks[i]);
					}
				}
			}
		}
		return picks;
	}

	private void roadRaster(int r) {
		Road rd = data.roads().get(r);
		if (rd.hasFlag(CityEnums.FLAG_TUNNEL) || rd.layer() < 0 && !rd.hasFlag(CityEnums.FLAG_PASSAGE)) {
			return;
		}
		boolean bridge = rd.hasFlag(CityEnums.FLAG_BRIDGE) || rd.layer() > 0;
		boolean car = rd.kind().carriesCars() && rd.kind() != RoadKind.TRACK;
		boolean passage = rd.hasFlag(CityEnums.FLAG_PASSAGE);
		double hw = Math.max(10.0, rd.widthDm() / 2.0);
		boolean foot = rd.kind() == RoadKind.PEDESTRIAN && rd.hasFlag(CityEnums.FLAG_HISTORIC_CENTRE);
		double reach = car ? hw + 80.0 : foot ? hw + 50.0 : hw;
		Polyline2 l = rd.line();
		for (int s = 1; s < l.size(); s++) {
			double ax = l.x(s - 1), az = l.z(s - 1), bx = l.x(s), bz = l.z(s), len2 = (bx - ax) * (bx - ax) + (bz - az) * (bz - az);
			int fx = Math.max(gx, (int) Math.floor((Math.min(ax, bx) - reach) / 10.0) - 1);
			int tx = Math.min(gx + W - 1, (int) Math.ceil((Math.max(ax, bx) + reach) / 10.0) + 1);
			int fz = Math.max(gz, (int) Math.floor((Math.min(az, bz) - reach) / 10.0) - 1);
			int tz = Math.min(gz + W - 1, (int) Math.ceil((Math.max(az, bz) + reach) / 10.0) + 1);
			for (int z = fz; z <= tz; z++) {
				for (int x = fx; x <= tx; x++) {
					int i = (z - gz) * W + (x - gx);
					if (bridge && land[i]) {
						continue; // the span is drawn only over water; the road below keeps the ground
					}
					double d = Polygon2.segmentDistance(x * 10.0 + 5, z * 10.0 + 5, ax, az, bx, bz);
					if (passage && building[i] >= 0 && d / 10.0 < archDist[i]) {
						archRoad[i] = r;
						archDist[i] = (float) (d / 10.0);
					}
					if (foot && d <= hw && (rd.surface() == Surface.PAVING_STONES || rd.surface() == Surface.SETT)) {
						onFoot[i] = r;
					}
					if (foot && d <= reach) {
						footEdge[i] = (float) Math.min(footEdge[i], Math.max(0, d - hw) / 10.0);
					}
					if (d <= hw) {
						double t = len2 == 0 ? 0 : Math.clamp(((x * 10.0 + 5 - ax) * (bx - ax) + (z * 10.0 + 5 - az) * (bz - az)) / len2, 0, 1);
						int cur = road[i], myRank = StreetLevels.precedence(data, r, ax + t * (bx - ax), az + t * (bz - az)); // the same as for the level of the street
						if (cur < 0 || myRank > roadRank[i] || myRank == roadRank[i] && d / 10.0 < roadDist[i]) {
							road[i] = r;
							roadRank[i] = (byte) myRank;
							roadDist[i] = (float) (d / 10.0);
						}
					} else if (car && d <= reach) {
						carEdge[i] = (float) Math.min(carEdge[i], (d - hw) / 10.0);
					}
				}
			}
		}
	}

	// ------------------------------------------------------------------ writing

	private void set(int x, int y, int z, BlockState state) {
		setRaw(x, y + liftOf(x, z), z, state);
		if (state.hasBlockEntity()) {
			blockEntity(x, y, z, state); // who has words of its own gets them after
		}
	}

	/** Writes at the real height, without the lift of the column. */
	private void setRaw(int x, int y, int z, BlockState state) {
		if (y < minY || y > maxY || y < solid && state == STONE) {
			return;
		}
		int column = (z & 15) << 4 | x & 15;
		if (y > high[column] && !state.isAir()) {
			high[column] = y;
		}
		sections[chunk.getSectionIndex(y)].setBlockState(x & 15, y & 15, z & 15, state, false);
	}

	/** The lift of column (x, z), or the one of the facade being decorated. */
	private int liftOf(int x, int z) {
		if (liftOverride != NO_LIFT) {
			return liftOverride;
		}
		int dx = x - gx, dz = z - gz;
		return dx < 0 || dz < 0 || dx >= W || dz >= W ? 0 : lift[dz * W + dx];
	}

	/**
	 * Under a raised column the ground goes on down to the bedrock: the column was written as on the flat ground and
	 * lifted, so the blocks at the bottom of the world are filled here. A lowered column (land a metre above the sea)
	 * gets its bedrock back.
	 */
	private void foundation(int x, int z, int i) {
		int l = lift[i];
		if (l < 0) {
			setRaw(x, minY, z, BEDROCK); // a lowered column lost its bedrock below the bottom of the world
			return;
		}
		if (l == 0) {
			return;
		}
		setRaw(x, minY, z, BEDROCK);
		for (int y = Math.max(minY + 1, solid); y <= minY + l && y <= maxY; y++) {
			setRaw(x, y, z, STONE);
		}
	}

	/**
	 * The sea bed under column (x, z): the depth of the real sea (EMODnet, through the terrain), at least two metres
	 * of water; the old level of 12 m beyond the terrain.
	 */
	private int seaBed(int x, int z) {
		return it.trapanimafia.world.CityTerrain.fondale(data, x, z, minY);
	}

	/** Whether there is land in a column of which no dataset says anything: the hills of the next province, by their height alone. */
	static boolean wild(int x, int z) {
		it.trapanimafia.world.TerrainModel t = it.trapanimafia.world.TerrainModel.get();
		return t != null && t.heightAt(x + 0.5, z + 0.5) > 0.5;
	}

	/** A column of the hills beyond the province: nobody has drawn them, they are grass and stone. */
	private void hills(int x, int z) {
		int top = it.trapanimafia.world.CityTerrain.terrainY(x, z);
		setRaw(x, minY, z, BEDROCK);
		for (int y = minY + 1; y < top - 3; y++) {
			setRaw(x, y, z, STONE);
		}
		for (int y = Math.max(minY + 1, top - 3); y < top; y++) {
			setRaw(x, y, z, DIRT);
		}
		int h = CityHash.at(x, z, 0x3A1);
		setRaw(x, top, z, h % 41 == 0 ? COARSE : GRASS);
		if (h % 5 == 0) {
			setRaw(x, top + 1, z, Blocks.SHORT_GRASS.defaultBlockState());
		}
	}

	private boolean inChunk(int x, int z) {
		return x >= x0 && x < x0 + 16 && z >= z0 && z < z0 + 16;
	}

	/** Like {@link #set} but ignores positions outside this chunk (for structures computed from the margin). */
	private void setSafe(int x, int y, int z, BlockState state) {
		if (x >= x0 && x < x0 + 16 && z >= z0 && z < z0 + 16) {
			set(x, y, z, state);
		}
	}

	private void fill(int x, int z, int fromY, int toY, BlockState state) {
		int from = Math.max(minY, fromY);
		if (state == STONE && solid > minY) {
			from = Math.max(from, solid - liftOf(x, z));
		}
		for (int y = from; y <= Math.min(maxY, toY); y++) {
			set(x, y, z, state);
		}
	}

	private void sea(int x, int z) {
		int bed = seaBed(x, z);
		set(x, minY, z, BEDROCK);
		fill(x, z, minY + 1, bed - 1, STONE);
		fill(x, z, bed + 1, SEA, WATER);
		seaFloor(x, z, bed);
		deck(x, z);
	}

	/** What one walks on aboard the trawlers of the small ports of the province (Porti). */
	private void deck(int x, int z) {
		if (country != null && Porti.ponte(data, index, x, z)) {
			set(x, SEA + 1, z, it.trapanimafia.world.Colture.PONTE_NAVE.defaultBlockState());
		}
	}

	/** The bottom of the sea in column (x, z), and what grows on it (SeaBed). */
	private void seaFloor(int x, int z, int bed) {
		SeaBed.Floor floor = data != null && it.trapanimafia.world.Beaches.depth(data, x, z) > 0 ? SeaBed.Floor.SAND : SeaBed.at(x, z, SEA - bed);
		set(x, bed, z, switch (floor) {
			case SAND, MEADOW -> SAND;
			case GRAVEL -> GRAVEL;
			case ROCK -> calcarenite;
			case MUD -> Blocks.MUD.defaultBlockState();
		});
		if (floor == SeaBed.Floor.ROCK && bed < SEA - 3 && CityHash.at(x, z, 0x5EB6) % 4 == 0) {
			set(x, bed + 1, z, calcarenite); // a boulder
		} else if (floor == SeaBed.Floor.MEADOW && SeaBed.tuft(x, z) && bed + 1 < SEA) {
			set(x, bed + 1, z, Blocks.SEAGRASS.defaultBlockState());
		}
	}

	private void column(int x, int z, int i) {
		Road rd = road[i] >= 0 ? data.roads().get(road[i]) : null;
		AreaKind ak = area[i] >= 0 ? data.areas().get(area[i]).kind() : null;
		int b = building[i];
		if (rd == null && b < 0 && land[i] && (ak == null || ak == AreaKind.RESIDENTIAL) && it.trapanimafia.world.Beaches.sand(data, x, z)) {
			ak = AreaKind.BEACH; // the shore between the outline of a beach and the water
		}

		if (!land[i]) {
			waterColumn(x, z, i, rd, ak, b);
			return;
		}
		if (fore[i]) {
			shoreColumn(x, z, i, rd);
			return;
		}
		if (deck[i]) {
			wallColumn(x, z, i);
			return;
		}
		if (seafront[i] != null) {
			seafrontColumn(x, z, i);
			return;
		}
		set(x, minY, z, BEDROCK);
		boolean coast = isCoast(i);
		boolean beach = ak == AreaKind.BEACH || ak == AreaKind.SAND;
		fill(x, z, minY + 1, GROUND - 4, STONE);
		if (barrier[i] >= 0 && seaPlan.rampart(barrier[i])) {
			// the face of the rampart above the rocks, in the tufa of the walls
			fill(x, z, GROUND - Math.max(3, drop(i)), GROUND - 1, it.trapanimafia.world.Materiali.TUFO.defaultBlockState());
		} else if (beside(i, fore)) {
			fill(x, z, GROUND - 3, GROUND - 1, STONE);
		} else if (coast && !beach) {
			fill(x, z, BED - 2, GROUND - 1, QUAY);
		} else if (beach) {
			fill(x, z, GROUND - 3, GROUND - 1, SAND);
		} else if (rocky(i, rd, ak) || plan[i] != null && plan[i].onCrag()) {
			fill(x, z, GROUND - Math.max(3, drop(i)), GROUND - 1, rock(i));
		} else if (b >= 0 && drop(i) > 0) {
			// the footing of a house that stands higher than what is beside it, on the lower side of the slope
			fill(x, z, GROUND - drop(i), GROUND - 1, (erice(i) ? it.trapanimafia.world.Materiali.PIETRA_ERICE : it.trapanimafia.world.Materiali.TUFO).defaultBlockState());
		} else {
			fill(x, z, GROUND - 3, GROUND - 1, DIRT);
		}

		if (plan[i] != null) {
			set(x, GROUND, z, PAVED); // the rest comes from its plan (monuments)
			return;
		}
		if (b >= 0) {
			buildingColumn(x, z, i, b);
			return;
		}
		if (water(i) && rd == null) {
			basin(x, z, i, ak);
			return;
		}
		if (ak == AreaKind.WATER && rd == null) {
			set(x, GROUND - 3, z, SAND);
			fill(x, z, GROUND - 2, GROUND - 1, WATER);
			return;
		}
		if (rd == null) {
			SaltPans.Cell cell = ak == AreaKind.SALT_POND ? SaltPans.of(data).at(x, z) : null;
			if (cell != null) {
				saltPond(x, z, cell);
				return;
			}
			// the strip of land between two basins that the map leaves out of both
			SaltWorks.Sluice sluice = SaltPans.of(data).works(data).channel(x, z);
			if (sluice != null) {
				channel(x, z, sluice);
				return;
			}
		}
		if (rd == null && !campi.isEmpty() && camposanto(x, z, i)) {
			return;
		}
		if (rd == null && !cave.isEmpty() && cava(x, z, i)) {
			return;
		}
		if (rd == null && rotaie != null && massicciata(x, z, i)) {
			return;
		}
		// where the houses stand on the street itself a strip of stone along their walls is the pavement, as in the old town
		boolean cars = rd != null && carriageway(rd) && onFoot[i] < 0 && !erice(i), strip = cars && besideBuilding(i % W, i / W) && town(x, z);
		BlockState paving = bed[i] ? DIRT : rocky(i, rd, ak) ? rockTop(x, z, i) : strip ? historicChunk ? basole : marciapiede : surface(x, z, i, rd, ak);
		BlockState laid = bed[i] ? paving : asphalt(x, z, i, rd, paving);
		set(x, GROUND, z, cars && !strip || carPark(i) ? it.trapanimafia.world.StradaBlock.at(laid, it.trapanimafia.world.StradaBlock.LOW) : laid);
		if (drop(i) > 0 && stepSlabMap().containsKey(paving.getBlock())) {
			fill(x, z, GROUND - drop(i), GROUND - 1, paving); // the side of a step is paved like the step, not earth
		}
		if (rd != null && rd.kind() == RoadKind.BREAKWATER) {
			// where the sand has come up to a breakwater it is the same heap of boulders that stands in the water
			for (int y = GROUND; y <= Math.max(GROUND, GROUND - lift[i] + CityHash.at(x, z, 7) % 3); y++) {
				set(x, y, z, BOULDERS[CityHash.at(x, z, y) % BOULDERS.length]);
			}
			return;
		}
		if (rd != null) {
			roadDetails(x, z, i, rd);
		}
		if (barrier[i] >= 0 && seaPlan.rampart(barrier[i])) {
			rampartColumn(x, z, i, rd);
		} else if (barrier[i] >= 0 && ericePlan.wall(barrier[i])) {
			if (rd == null || !rd.kind().carriesCars()) {
				ericeWall(x, z, i);
			}
		} else if (barrier[i] >= 0 && data.barriers().get(barrier[i]).osmRef() == EriceWalls.GATE) {
			// drawn with the gate (gen/monument/PortaErice)
		} else if (barrier[i] >= 0 && !cancello(x, z, i, data.barriers().get(barrier[i])) && !gate(x, z, data.barriers().get(barrier[i])) && !crossed(i, data.barriers().get(barrier[i]))) {
			barrierColumn(x, z, data.barriers().get(barrier[i]), GROUND + 1);
		}
		if (villa != null && villa.gate(x, z) == 2) {
			// a pillar of one of the gates of the Villa, with its urn
			fill(x, z, GROUND + 1, GROUND + 3, it.trapanimafia.world.Materiali.PIETRA_DA_TAGLIO.defaultBlockState());
			set(x, GROUND + 4, z, Blocks.SMOOTH_SANDSTONE.defaultBlockState());
			BlockState urn = furniture("urna_pietra", Direction.NORTH);
			if (urn != null) {
				set(x, GROUND + 5, z, urn);
			}
		}
		if (nearBuilding[i]) {
			marketCornice(x, z, i);
		}
	}

	/** How far column i stands over the lowest of its neighbours on land, in blocks: how much of its side shows. */
	private int drop(int i) {
		int dx = i % W, dz = i / W, most = 0;
		for (Direction d : SIDES) {
			int nx = dx + d.getStepX(), nz = dz + d.getStepZ();
			if (nx >= 0 && nz >= 0 && nx < W && nz < W && land[nz * W + nx]) {
				most = Math.max(most, lift[i] - lift[nz * W + nx]);
			}
		}
		return most;
	}

	/** How high over the flat ground the limestone of Monte Erice starts, in blocks; below it the rock is calcarenite. */
	private static final int LIMESTONE = 40;

	/** The rock of a column (MA-01): the bedded limestone of the mountain, the honey-coloured calcarenite of the plain and the shore. */
	private BlockState rock(int i) {
		return lift[i] >= LIMESTONE ? roccia : calcarenite;
	}

	/** Bare rock underfoot: on the mountain with some grass and some earth in its cracks. */
	private BlockState rockTop(int x, int z, int i) {
		int h = CityHash.at(x, z, 17) % 9;
		return lift[i] < LIMESTONE ? calcarenite : h == 0 ? GRASS : h == 1 ? COARSE : roccia;
	}

	/**
	 * A column of the Elymian and Punic walls of Erice (EriceWalls): from under the ground on its lower side up to the crest,
	 * the great blocks at the foot, the squared stones, the rubble; a postern goes through under its lintel.
	 */
	private void ericeWall(int x, int z, int i) {
		EriceWalls.Cell cell = EriceWalls.cell(data, ericePlan, barrier[i], x, z);
		BlockState massi = it.trapanimafia.world.Materiali.MEGALITI_ERICE.defaultBlockState(), conci = it.trapanimafia.world.Materiali.CONCI_ERICE.defaultBlockState(),
				pietrame = it.trapanimafia.world.Materiali.PIETRA_ERICE.defaultBlockState();
		int crest = Math.max(GROUND + 3, cell.crest() - lift[i]);
		boolean postern = cell.postern();
		for (int w : index.barriers(x - 1, z - 1, x + 1, z + 1)) { // where two curtains touch, the way through one goes through the other as well
			postern |= !postern && w != barrier[i] && ericePlan.wall(w) && data.barriers().get(w).line().distance(x * 10.0 + 5, z * 10.0 + 5) <= 12 && EriceWalls.cell(data, ericePlan, w, x, z).postern();
		}
		for (int y = GROUND - Math.max(1, drop(i)); y <= crest; y++) {
			int over = y - GROUND, h = CityHash.at(x, z, y) % 5;
			if (postern && over >= 0 && over <= 3) {
				set(x, y, z, over == 0 ? ciottoli : over == 3 ? massi : AIR);
			} else {
				set(x, y, z, over <= 2 ? h == 0 ? conci : massi : over <= 5 ? h <= 1 ? massi : conci : h <= 1 ? conci : pietrame);
			}
		}
	}

	/** The top of a rampart that has no promenade on it: paved, with the same parapet towards the sea. */
	private void rampartColumn(int x, int z, int i, Road rd) {
		if (rd != null && rd.kind().carriesCars()) {
			return;
		}
		set(x, GROUND, z, lastre);
		if (parapet(i, false)) {
			set(x, GROUND + 1, z, it.trapanimafia.world.Materiali.PARAPETTO_MURA.defaultBlockState());
		}
	}

	/**
	 * Whether the parapet stands on column i: the ground, or the water, falls two blocks or more beside it (the diagonals
	 * too, so that it has no holes), or for a rampart without promenade the shore begins there; never in the way of whoever
	 * comes up the steps.
	 */
	private boolean parapet(int i, boolean promenade) {
		int dx = i % W, dz = i / W;
		if (promenade && walls.onWay(gx + dx, gz + dz)) {
			return false;
		}
		boolean edge = false;
		for (int oz = -1; oz <= 1; oz++) {
			for (int ox = -1; ox <= 1; ox++) {
				int nx = dx + ox, nz = dz + oz, j = nz * W + nx;
				if (ox == 0 && oz == 0 || nx < 0 || nz < 0 || nx >= W || nz >= W) {
					continue;
				}
				if (promenade && (ox == 0 || oz == 0) && deck[j] && Math.abs(lift[i] - lift[j]) <= 1 && walls.onWay(gx + nx, gz + nz)) {
					return false;
				}
				if (building[j] < 0 && plan[j] == null) {
					edge |= !land[j] || lift[i] - lift[j] >= 2 || !promenade && fore[j];
				}
			}
		}
		return edge;
	}

	/** True when one of the four neighbours of cell i is set in {@code mask}. */
	private boolean beside(int i, boolean[] mask) {
		int dx = i % W, dz = i / W;
		return (dx > 0 && mask[i - 1]) || (dx < W - 1 && mask[i + 1]) || (dz > 0 && mask[i - W]) || (dz < W - 1 && mask[i + W]);
	}

	/**
	 * A column of the sea walls (TF-20): solid masonry from the ground under it up to the paving of the promenade or of the
	 * steps, the full parapet wherever it falls away beside it, and the two gates that go through under it.
	 */
	private void wallColumn(int x, int z, int i) {
		int natural = Math.min(GROUND, it.trapanimafia.world.CityTerrain.terrainY(x, z) - lift[i]);
		set(x, minY, z, BEDROCK);
		fill(x, z, minY + 1, natural - 2, STONE);
		for (int y = natural - 1; y < GROUND; y++) {
			set(x, y, z, CityHash.at(x, z, y) % 8 == 0 ? calcarenite : it.trapanimafia.world.Materiali.TUFO.defaultBlockState());
		}
		set(x, GROUND, z, lastre);
		if (parapet(i, true)) {
			set(x, GROUND + 1, z, it.trapanimafia.world.Materiali.PARAPETTO_MURA.defaultBlockState());
		}
		double gate = walls.gate(x, z);
		int floor = gate < 0 ? GROUND : walls.gateFloor(x, z) - lift[i];
		if (floor + 4 > GROUND) {
			return;
		}
		// an arch three blocks high, its voussoirs of dressed stone, under the paving
		BlockState stone = it.trapanimafia.world.Materiali.PIETRA_DA_TAGLIO.defaultBlockState();
		if (gate > 1.5) {
			fill(x, z, floor + 1, Math.min(GROUND - 1, floor + 4), stone);
			return;
		}
		set(x, floor, z, lastre);
		fill(x, z, floor + 1, floor + (gate > 1 ? 2 : 3), AIR);
		if (gate > 1) {
			set(x, floor + 3, z, stone);
		} else if (floor + 4 < GROUND) {
			set(x, floor + 4, z, stone);
		}
	}

	/**
	 * A column of the shore under the sea walls, at the height of the terrain: honey-coloured rocks to the west, out to the
	 * bastions, sand along the beach to the east with the brown banks of Posidonia the sea leaves near the water, and the two
	 * mixed between them.
	 */
	private void shoreColumn(int x, int z, int i, Road rd) {
		set(x, minY, z, BEDROCK);
		fill(x, z, minY + 1, GROUND - 4, STONE);
		int h = CityHash.at(x, z, 13), patch = CityHash.at(Math.floorDiv(x + h % 3, 6), Math.floorDiv(z + h / 3 % 3, 5), 73) % 10;
		boolean rocks = x < -790 || x < -700 && patch < 5 || patch == 0;
		fill(x, z, GROUND - 3, GROUND - 1, rocks ? calcarenite : SAND);
		if (rocks) {
			set(x, GROUND, z, calcarenite);
			if (rd == null && h % 4 == 0) {
				set(x, GROUND + 1, z, h % 12 == 0 ? calcarenite : it.trapanimafia.world.Materiali.CALCARENITE_LASTRA.defaultBlockState());
			}
		} else {
			boolean weed = patch >= 5 && patch < 8 && waterWithin(x - gx, z - gz, 4) && rd == null;
			set(x, GROUND, z, weed ? Blocks.PODZOL.defaultBlockState() : h % 17 == 0 ? GRAVEL : SAND);
		}
	}

	/**
	 * A column of a promenade by the sea (Lungomare), as in the photographs of the Lungomare Dante Alighieri: the dark red pavers of
	 * the pavement behind its kerb; the wall of squared stone with the parapet on it, a pillar every three blocks; under it the boulders
	 * thrown there to break the waves, natural rocks and cubes of concrete, the lowest dark with weed.
	 */
	private void seafrontColumn(int x, int z, int i) {
		it.trapanimafia.world.Lungomare.Place p = seafront[i];
		set(x, minY, z, BEDROCK);
		switch (p.part()) {
			case PAVEMENT -> {
				fill(x, z, minY + 1, GROUND - 1, STONE);
				set(x, GROUND, z, carEdge[i] <= 0.6f ? it.trapanimafia.world.Materiali.CORDOLO.defaultBlockState() : it.trapanimafia.world.Materiali.MARCIAPIEDE_ROSSO.defaultBlockState());
			}
			case PARAPET -> {
				int foot = Math.min(GROUND - 1, SEA - 1 - lift[i]);
				fill(x, z, minY + 1, foot - 1, STONE);
				for (int y = foot; y < GROUND; y++) {
					set(x, y, z, CityHash.at(x, z, y) % 9 == 0 ? calcarenite : it.trapanimafia.world.Materiali.TUFO.defaultBlockState());
				}
				set(x, GROUND, z, it.trapanimafia.world.Materiali.PIETRA_DA_TAGLIO.defaultBlockState());
				BlockState rail = seaRail(i);
				if (rail != null) {
					set(x, GROUND + 1, z, rail);
				}
			}
			case ROCKS -> {
				int h = CityHash.at(x, z, 0x3A55), cube = CityHash.at(Math.floorDiv(x, 2), Math.floorDiv(z, 2), 0x3A56) % 10;
				BlockState rock = cube < 3 ? it.trapanimafia.world.Materiali.CEMENTO_VISTA.defaultBlockState() : BOULDERS[CityHash.at(x, z, 0x3A57) % BOULDERS.length];
				boolean wet = waterWithin(x - gx, z - gz, 2);
				fill(x, z, minY + 1, GROUND - 1, STONE);
				set(x, GROUND, z, wet && cube >= 3 ? Blocks.MOSSY_COBBLESTONE.defaultBlockState() : rock);
				// the whole cube stands higher, or a boulder here and there
				if (p.out() > 1.6 && (cube < 2 || cube >= 3 && h % 3 == 0)) {
					set(x, GROUND + 1, z, cube < 2 ? rock : h % 2 == 0 ? rock : h % 5 < 2 ? Blocks.STONE_SLAB.defaultBlockState() : Blocks.ANDESITE_SLAB.defaultBlockState());
				}
			}
		}
	}

	/** The parapet on column i of the wall: on towards those beside it on the same level, a pillar every three blocks, at the ends and at the steps. */
	private BlockState seaRail(int i) {
		Block block = BuiltInRegistries.BLOCK.getOptional(TrapaniIds.id("balaustra_lungomare")).orElse(null);
		if (block == null) {
			return it.trapanimafia.world.Materiali.PARAPETTO_MURA.defaultBlockState();
		}
		BlockState state = block.defaultBlockState();
		int dx = i % W, dz = i / W, on = 0;
		int third = (int) Math.floor(seafront[i].along() / 3);
		boolean pillar = false;
		for (Direction d : SIDES) {
			int nx = dx + d.getStepX(), nz = dz + d.getStepZ(), j = nz * W + nx;
			boolean goesOn = nx >= 0 && nz >= 0 && nx < W && nz < W && seafront[j] != null && seafront[j].part() == it.trapanimafia.world.Lungomare.Part.PARAPET && lift[j] == lift[i];
			if (goesOn) {
				on++;
				pillar |= (int) Math.floor(seafront[j].along() / 3) < third;
			}
			state = state.setValue(net.minecraft.world.level.block.PipeBlock.PROPERTY_BY_DIRECTION.get(d), goesOn);
		}
		@SuppressWarnings("unchecked")
		net.minecraft.world.level.block.state.properties.Property<Boolean> stands = (net.minecraft.world.level.block.state.properties.Property<Boolean>) block.getStateDefinition().getProperty("pilastro");
		return stands == null ? state : state.setValue(stands, pillar || on != 2);
	}

	private void waterColumn(int x, int z, int i, Road rd, AreaKind ak, int b) {
		boolean breakwater = ak == AreaKind.BREAKWATER || (rd != null && rd.kind() == RoadKind.BREAKWATER);
		int bed = seaBed(x, z);
		set(x, minY, z, BEDROCK);
		fill(x, z, minY + 1, bed - 1, STONE);
		if (breakwater) {
			int top = GROUND + (CityHash.at(x, z, 7) % 3) - 1;
			for (int y = bed; y <= top; y++) {
				set(x, y, z, BOULDERS[CityHash.at(x, z, y) % BOULDERS.length]);
			}
			return;
		}
		fill(x, z, bed + 1, SEA, WATER);
		seaFloor(x, z, bed);
		HarbourWorks harbour = HarbourWorks.of(data);
		if (b < 0) {
			deck(x, z);
		}
		if (b < 0 && (harbour.floor(x, z) > 0 || harbour.pile(x, z) || rd != null && rd.kind() == RoadKind.PIER)) {
			pier(x, z, rd, harbour, bed);
			return;
		}
		boolean deck = ak == AreaKind.PIER || (rd != null && (rd.hasFlag(CityEnums.FLAG_BRIDGE) || rd.layer() > 0 || rd.kind().carriesCars()));
		if (b >= 0 || deck) {
			set(x, GROUND, z, rd != null && rd.kind().carriesCars() ? asfalto : SIDEWALK);
			if (Math.floorMod(x, 4) == 0 && Math.floorMod(z, 4) == 0) {
				fill(x, z, bed + 1, GROUND - 1, QUAY);
			}
			if (b >= 0) {
				fill(x, z, GROUND - 1, GROUND - 1, QUAY);
				if (plan[i] == null) {
					buildingColumn(x, z, i, b);
				}
			}
		}
		if (barrier[i] >= 0 && b < 0) {
			Barrier br = data.barriers().get(barrier[i]);
			if (br.kind() == BarrierKind.CITY_WALL) {
				fill(x, z, bed, GROUND, it.trapanimafia.world.Materiali.TUFO.defaultBlockState());
				barrierColumn(x, z, br, GROUND + 1);
			}
		}
	}

	/**
	 * A column of a pier (TF-21): the boards of a floating pontoon, its gangway up to the quay and its piles, or the
	 * masonry of a mole, squared tufa under a kerb of dressed stone.
	 */
	private void pier(int x, int z, Road rd, HarbourWorks harbour, int bed) {
		int floor = harbour.floor(x, z);
		if (floor > 0) {
			// the boards, a half slab for the last half block
			BlockState boards = Blocks.SPRUCE_PLANKS.defaultBlockState(), half = Blocks.SPRUCE_SLAB.defaultBlockState();
			int y = SEA + 1 + (floor - 1) / 2;
			set(x, y, z, floor % 2 == 1 ? half : half.setValue(net.minecraft.world.level.block.SlabBlock.TYPE, net.minecraft.world.level.block.state.properties.SlabType.TOP));
			if (floor > 2 && floor % 2 == 1) {
				set(x, y - 1, z, boards);
			}
			return;
		}
		if (harbour.pile(x, z)) {
			fill(x, z, bed + 1, SEA + 3, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState());
			return;
		}
		if (HarbourWorks.floating(rd) || rd.osmRef() == HarbourWorks.SMALL_DOCK) {
			return; // the open water beside a pontoon, narrower than the way of OSM
		}
		for (int y = bed; y < GROUND; y++) {
			set(x, y, z, CityHash.at(x, z, y) % 5 == 0 ? calcarenite : it.trapanimafia.world.Materiali.TUFO.defaultBlockState());
		}
		boolean kerb = rd.line().distance(x * 10.0 + 5, z * 10.0 + 5) > rd.widthDm() / 2.0 - 9;
		set(x, GROUND, z, kerb ? it.trapanimafia.world.Materiali.PIETRA_DA_TAGLIO.defaultBlockState() : lastre);
		if (kerb && Math.floorMod(x + z, 9) == 0) {
			BlockState bollard = furniture("bitta", Direction.NORTH);
			if (bollard != null) {
				set(x, GROUND + 1, z, bollard);
			}
		}
	}

	private boolean isCoast(int i) {
		int dx = i % W, dz = i / W;
		return (dx > 0 && !land[i - 1]) || (dx < W - 1 && !land[i + 1]) || (dz > 0 && !land[i - W]) || (dz < W - 1 && !land[i + W]);
	}

	private boolean sameArea(int i, AreaKind kind) {
		int dx = i % W, dz = i / W;
		int[] n = {dx > 0 ? i - 1 : -1, dx < W - 1 ? i + 1 : -1, dz > 0 ? i - W : -1, dz < W - 1 ? i + W : -1};
		for (int j : n) {
			if (j < 0 || area[j] < 0 || data.areas().get(area[j]).kind() != kind) {
				return false;
			}
		}
		return true;
	}

	// the pavings of Trapani (TF-11), read when the chunk is built, after the blocks are registered
	private final BlockState asfalto = it.trapanimafia.world.Materiali.ASFALTO.defaultBlockState();
	private final BlockState lastre = it.trapanimafia.world.Materiali.LASTRE_GRIGIE.defaultBlockState();
	private final BlockState basole = it.trapanimafia.world.Materiali.BASOLE.defaultBlockState();
	private final BlockState basoleDiagonale = it.trapanimafia.world.Materiali.BASOLE_DIAGONALE.defaultBlockState();
	private final BlockState ciottoli = it.trapanimafia.world.Materiali.CIOTTOLI.defaultBlockState();
	private final BlockState riquadri = it.trapanimafia.world.Materiali.RIQUADRI_ERICE.defaultBlockState();
	private final BlockState marciapiede = it.trapanimafia.world.Materiali.MARCIAPIEDE.defaultBlockState();
	private final BlockState cordolo = it.trapanimafia.world.Materiali.CORDOLO.defaultBlockState();
	private final BlockState roccia = it.trapanimafia.world.Materiali.ROCCIA_ERICE.defaultBlockState();
	private final BlockState calcarenite = it.trapanimafia.world.Materiali.CALCARENITE.defaultBlockState();

	/** The town on the mountain: Erice and its lanes stand more than four hundred metres up. */
	private boolean erice(int i) {
		return data.city() && House.onTheMountain(GROUND + lift[i]);
	}

	/** Whether the cars go over a street between two pavements, a step lower than these: not the yards, the tracks, the streets shared with those on foot. */
	private static boolean carriageway(Road rd) {
		return rd.kind().carriesCars() && rd.kind() != RoadKind.SERVICE && rd.kind() != RoadKind.TRACK && rd.kind() != RoadKind.LIVING_STREET && rd.layer() == 0
				&& !rd.hasFlag(CityEnums.FLAG_BRIDGE);
	}

	/**
	 * The paving of a street or an open place (TF-11): the grained asphalt of the carriageways; the grey slabs of the
	 * Corso, Via Torrearsa and the squares (OSM paving_stones); the setts of Via Garibaldi and of the vicoli (OSM sett),
	 * a vicolo in three laid on the diagonal; the cobbles of the stepped lanes; the squares of Erice up on the mountain;
	 * the light slabs of the pavements of the new city.
	 */
	/**
	 * What is set in the asphalt of a street (ST-05, ST-08): the manholes in the lanes, the gullies along the kerb, here and there a
	 * trench filled again. Any other paving stays as it is.
	 */
	private BlockState asphalt(int x, int z, int i, Road rd, BlockState paving) {
		if (rd == null || paving != asfalto || !rd.kind().carriesCars()) {
			return paving;
		}
		int h = CityHash.at(x, z, 0x5708);
		double edge = rd.widthDm() / 20.0 - roadDist[i];
		if (edge < 0.9 && h % 29 == 0) {
			return it.trapanimafia.world.Materiali.ASFALTO_CADITOIA.defaultBlockState();
		}
		if (edge > 1.4 && h % 311 == 0) {
			return it.trapanimafia.world.Materiali.ASFALTO_TOMBINO.defaultBlockState();
		}
		// a trench two blocks wide across a piece of the street, in one square of the city out of some
		int cx = Math.floorDiv(x, 11), cz = Math.floorDiv(z, 11), t = CityHash.at(cx, cz, 0x5709);
		boolean dug = t % 13 == 0 && Math.floorMod(x, 11) >= 2 + t / 13 % 4 && Math.floorMod(x, 11) <= 3 + t / 13 % 4 + t / 52 % 3 && Math.floorMod(z, 11) >= 1 + t / 156 % 3 && Math.floorMod(z, 11) <= 4 + t / 468 % 6;
		return dug && edge > 0.9 ? it.trapanimafia.world.Materiali.ASFALTO_RATTOPPO.defaultBlockState() : paving;
	}

	private BlockState surface(int x, int z, int i, Road rd, AreaKind ak) {
		if (rd == null && building[i] < 0 && lignyRing(x, z) == 1) {
			return lastre; // the paved terrace round the Torre di Ligny
		}
		if (villa != null && ak == AreaKind.PARK && (rd == null || !rd.kind().carriesCars()) && villa.ground(x, z) == VillaMargherita.Ground.AVENUE) {
			return marciapiede; // whatever is not a bed is avenue, not only the two metres OSM gives the paths
		}
		if (use[i] > 0) {
			int h = CityHash.at(x, z, 0x541) % 100;
			if (carEdge[i] <= 1.3f) {
				return h < 34 ? GRAVEL : h < 70 ? COARSE : GRASS; // the verge of a country road
			}
			if (stream[i] < 1.3f) {
				return h < 55 ? GRAVEL : h < 80 ? COARSE : Blocks.CLAY.defaultBlockState();
			}
			return country.ground(x, z, USES[use[i] - 1], fieldOf(i));
		}
		if (country != null && rd == null && building[i] < 0 && land[i] && (ak == null || ak == AreaKind.RESIDENTIAL || ak == AreaKind.HARBOUR || ak == AreaKind.INDUSTRIAL)) {
			Piazzali.Ground quay = quayside(x, z);
			if (quay != null && (quay == Piazzali.Ground.QUAY || !town(x, z) && !nearBuilding[i])) {
				return quay == Piazzali.Ground.QUAY ? it.trapanimafia.world.Materiali.LASTRE_BANCHINA.defaultBlockState() : asfalto;
			}
		}
		boolean erice = erice(i);
		if (rd != null && rd.kind().carriesCars() && onFoot[i] >= 0) {
			rd = data.roads().get(onFoot[i]); // where a street of cars crosses the Corso it is the Corso that goes on
		}
		if (rd != null) {
			Surface s = rd.surface();
			boolean historic = rd.hasFlag(CityEnums.FLAG_HISTORIC_CENTRE);
			switch (rd.kind()) {
				case MOTORWAY, TRUNK, PRIMARY, SECONDARY, TERTIARY, UNCLASSIFIED, RESIDENTIAL, LIVING_STREET, SERVICE -> {
					if (s == Surface.UNPAVED || s == Surface.GRAVEL) {
						return COARSE;
					}
					if (erice && rd.kind() != RoadKind.PRIMARY && rd.kind() != RoadKind.SECONDARY && s != Surface.ASPHALT) {
						return riquadri;
					}
					if (s == Surface.SETT || (historic && s == Surface.DEFAULT && rd.kind() != RoadKind.PRIMARY)) {
						return basole;
					}
					if (s == Surface.PAVING_STONES) {
						return lastre;
					}
					return asfalto;
				}
				case PEDESTRIAN -> {
					if (erice) {
						return riquadri;
					}
					if (s == Surface.SETT) {
						return basole;
					}
					return historic || s == Surface.PAVING_STONES || s == Surface.DEFAULT ? lastre : marciapiede;
				}
				case FOOTWAY, CYCLEWAY, STEPS -> {
					if (s == Surface.UNPAVED || s == Surface.GRAVEL || s == Surface.GRASS) {
						return DIRT_PATH;
					}
					if (erice || rd.kind() == RoadKind.STEPS) {
						return ciottoli;
					}
					if (historic || s == Surface.SETT) {
						return Math.floorMod(rd.osmRef(), 3) == 0 ? basoleDiagonale : basole;
					}
					return marciapiede;
				}
				case PATH, TRACK -> {
					return s == Surface.ASPHALT ? asfalto : s == Surface.PAVING_STONES ? marciapiede : DIRT_PATH;
				}
				case RAIL -> {
					return GRAVEL;
				}
				default -> {
					return SIDEWALK;
				}
			}
		}
		if (ak != null) {
			switch (ak) {
				case PEDESTRIAN -> {
					return erice ? riquadri : lastre;
				}
				case PARKING -> {
					return asfalto;
				}
				case BEACH, SAND -> {
					return SAND;
				}
				case BARE_ROCK -> {
					return STONE;
				}
				case PIER -> {
					return it.trapanimafia.world.Materiali.LASTRE_BANCHINA.defaultBlockState();
				}
				case BREAKWATER -> {
					return SIDEWALK;
				}
				case INDUSTRIAL, COMMERCIAL, RETAIL -> {
					return piazzale(x, z, i);
				}
				case HARBOUR, RAILWAY, MILITARY -> {
					if (zonaMilitare(i)) {
						return CityHash.at(x, z, 0x28) % 13 == 0 ? COARSE : GRASS; // a meadow nobody walks on
					}
					return nearBuilding[i] || carEdge[i] < 6 ? it.trapanimafia.world.Materiali.BATTUTO.defaultBlockState() : COARSE;
				}
				case CONSTRUCTION, BROWNFIELD -> {
					return COARSE;
				}
				case FARMLAND, VINEYARD, ORCHARD -> {
					return CityHash.at(x, z, 3) % 9 == 0 ? COARSE : GRASS;
				}
				case PARK, GARDEN, GRASS, MEADOW, PLAYGROUND, PITCH, CEMETERY, FOREST, SCRUB, WETLAND -> {
					return GRASS;
				}
				default -> {
				}
			}
		}
		// the kerb of grey granite along the carriageway, then the pavement; in the town the paving goes on to the
		// facades, where the first cities had strips of grass (TF-11)
		boolean urban = ak == null || ak == AreaKind.RESIDENTIAL || ak == AreaKind.COMMERCIAL || ak == AreaKind.RETAIL;
		if (!town(x, z) && (ak == null || ak == AreaKind.RESIDENTIAL)) {
			// the yard of a house in the country: beaten earth, concrete, gravel, by the house
			int h = CityHash.at(Math.floorDiv(x, 24), Math.floorDiv(z, 24), 0x542) % 4;
			return h == 0 ? it.trapanimafia.world.Materiali.BATTUTO.defaultBlockState() : h == 1 ? GRAVEL : h == 2 ? it.trapanimafia.world.Materiali.COTTO.defaultBlockState() : COARSE;
		}
		if (carEdge[i] <= 0.6f && !erice) {
			return cordolo;
		}
		if (carEdge[i] <= 2.6f || urban && carEdge[i] <= 8f && Piazzali.house(data, houses(), x, z, 10 - carEdge[i]) <= 10 - carEdge[i]) {
			return erice ? riquadri : historicChunk ? basole : marciapiede;
		}
		if (nearBuilding[i]) {
			return erice ? ciottoli : historicChunk ? basole : marciapiede;
		}
		return !urban ? GRASS : switch (Piazzali.of(data, houses(), x, z)) {
			case EARTH -> GRASS;
			case ASPHALT -> asfalto;
			case PAVING -> historicChunk ? basole : marciapiede;
			case QUAY -> it.trapanimafia.world.Materiali.LASTRE_BANCHINA.defaultBlockState();
			case YARD -> it.trapanimafia.world.Materiali.BATTUTO.defaultBlockState();
			case PAVERS -> it.trapanimafia.world.Materiali.AUTOBLOCCANTI.defaultBlockState();
		};
	}

	/** The yard of the works (phase 19 [UL-30]): asphalt or concrete round the sheds and along the streets, with its old patches; beyond, gravel, and the weeds that nobody pulls up. */
	private BlockState piazzale(int x, int z, int i) {
		double far = nearBuilding[i] ? 0 : Math.min(carEdge[i] * 1.5, 99);
		if (sheds == null) {
			sheds = index.buildings(x0 - 20, z0 - 20, x0 + 35, z0 + 35);
		}
		int own = 0;
		for (int b : sheds) {
			Building bd = data.buildings().get(b);
			double px = x * 10.0 + 5, pz = z * 10.0 + 5;
			if (far > 0 && px > bd.shape().minX - 160 && px < bd.shape().maxX + 160 && pz > bd.shape().minZ - 160 && pz < bd.shape().maxZ + 160) {
				double d = bd.shape().distanceToEdge(px, pz) / 10;
				if (d < far) {
					far = d;
					own = (int) Math.floorMod(bd.osmRef(), 3L); // each has its own paving
				}
			}
		}
		double worn = macchia(x, z, 7, 0x5B), edge = 13 + 5 * macchia(x, z, 9, 0x5C);
		if (far < edge) {
			if (own == 0) {
				return worn > 0.86 ? it.trapanimafia.world.Materiali.ASFALTO_RATTOPPO.defaultBlockState() : asfalto;
			}
			return own == 1 && worn > 0.88 ? it.trapanimafia.world.Materiali.CEMENTO_VISTA.defaultBlockState() : it.trapanimafia.world.Materiali.BATTUTO.defaultBlockState();
		}
		double wild = macchia(x, z, 13, 0x5D) + 0.02 * Math.min(12, far - edge);
		return wild < 0.42 ? GRAVEL : wild < 0.54 ? COARSE : GRASS;
	}

	private int[] sheds;

	/** A stain as large as a scale, smooth, from 0 to 1. Pure. */
	private static double macchia(int x, int z, int scale, int salt) {
		int cx = Math.floorDiv(x, scale), cz = Math.floorDiv(z, scale);
		double u = Math.floorMod(x, scale) / (double) scale, v = Math.floorMod(z, scale) / (double) scale;
		u = u * u * (3 - 2 * u);
		v = v * v * (3 - 2 * v);
		double a = CityHash.at(cx, cz, salt) % 1000 / 1000.0, b = CityHash.at(cx + 1, cz, salt) % 1000 / 1000.0, c = CityHash.at(cx, cz + 1, salt) % 1000 / 1000.0, d = CityHash.at(cx + 1, cz + 1, salt) % 1000 / 1000.0;
		return (a * (1 - u) + b * u) * (1 - v) + (c * (1 - u) + d * u) * v;
	}

	private int[] houses;

	/** The buildings within ten blocks of the chunk. */
	private int[] houses() {
		if (houses == null) {
			houses = index.buildings(x0 - 10, z0 - 10, x0 + 25, z0 + 25);
		}
		return houses;
	}

	private void roadDetails(int x, int z, int i, Road rd) {
		if (rd.kind() == RoadKind.RAIL) {
			if (roadDist[i] <= 0.75f && !it.trapanimafia.world.live.treno.Ferrovia.binario(x + 0.5, z + 0.5)) {
				set(x, GROUND + 1, z, RAIL);
			}
			return;
		}
	}

	/**
	 * Whether an OSM wall (a garden or retaining wall, a fence, a hedge; never the city walls) has a gate at this
	 * column: where it passes within seven blocks of the door of a lot, the two or three blocks of it nearest to the door
	 * are left open, so that a door behind a wall still opens onto the way (OSM rarely maps the gates of the walls of
	 * Erice, and a door shut behind one was unreachable). From the data alone, so every chunk agrees.
	 */
	private boolean gate(int x, int z, Barrier br) {
		if (br.kind() == BarrierKind.CITY_WALL || br.kind() == BarrierKind.RECINTO) {
			return false;
		}
		if (br.kind() == BarrierKind.FENCE && it.trapanimafia.world.live.mare.Navigazione.gate(x, z)) {
			return true;
		}
		double cx = x * 10.0 + 5, cz = z * 10.0 + 5;
		for (int b : index.buildings(x - 8, z - 8, x + 8, z + 8)) {
			for (Lot l : data.buildings().get(b).lots()) {
				if (l.doorX() == Integer.MIN_VALUE || Math.abs(l.doorX() - x) > 8 || Math.abs(l.doorZ() - z) > 8) {
					continue;
				}
				double dx = l.doorX() * 10.0 + 5, dz = l.doorZ() * 10.0 + 5;
				double[] q = nearestOn(br.line(), dx, dz);
				if (Math.hypot(q[0] - dx, q[1] - dz) <= 70 && Math.hypot(q[0] - cx, q[1] - cz) <= 15) {
					return true;
				}
			}
		}
		return false;
	}

	/**
	 * Whether a street or a path goes through a fence, a hedge or a garden wall in column i: OSM draws the line of the fence
	 * whole, and leaves out the gate. A wall that only runs beside a street keeps off its middle, and stays.
	 */
	private boolean crossed(int i, Barrier br) {
		if (br.kind() == BarrierKind.RECINTO) { // only a street for everybody goes through, and the gate
			return road[i] >= 0 && it.trapanimafia.world.city.ZoneMilitari.pubblica(data.roads().get(road[i])) || portaZona(gx + i % W, gz + i / W);
		}
		return br.kind() != BarrierKind.CITY_WALL && (road[i] >= 0 && roadDist[i] <= 1.6f || villa != null && villa.gate(gx + i % W, gz + i / W) != 0);
	}

	/**
	 * A column of a wall or of a fence by a gate of the map ({@link Cancelli}): open for three blocks, with a leaf against each side, and a pillar where the wall begins again.
	 *
	 * @return whether the column has been drawn, or left open
	 */
	private boolean cancello(int x, int z, int i, Barrier br) {
		if (br.kind() == BarrierKind.CITY_WALL || br.kind() == BarrierKind.DRY_WALL || br.kind() == BarrierKind.STREAM || br.kind() == BarrierKind.RECINTO || villa != null && villa.ground(x, z) != VillaMargherita.Ground.OUTSIDE) {
			return false; // the gates of the Villa have a drawing of their own
		}
		Cancelli.Punto p = Cancelli.cancello(x, z);
		if (p == null) {
			return false;
		}
		// which way the wall runs here, on the grid
		int dx = i % W, dz = i / W;
		boolean alongX = dx > 0 && barrier[i - 1] >= 0 || dx < W - 1 && barrier[i + 1] >= 0, alongZ = dz > 0 && barrier[i - W] >= 0 || dz < W - 1 && barrier[i + W] >= 0;
		boolean ways = alongX == alongZ ? Math.abs(p.x() - x - 0.5) >= Math.abs(p.z() - z - 0.5) : alongX;
		double along = ways ? x + 0.5 - p.x() : z + 0.5 - p.z();
		if (Math.abs(along) <= Cancelli.VARCO && works(i)) {
			// the gate of a yard slides: open, one sees its end behind a pillar and the rail across the way
			Direction look = ways ? Direction.NORTH : Direction.EAST;
			boolean end = along > 0.5;
			for (int part = 0; part < 2; part++) {
				BlockState gate = end ? pezzo("cancello_scorrevole", ways ? Direction.NORTH : Direction.EAST, part) : part == 0 ? furniture("binario_cancello", look) : null;
				if (gate != null && get(x, GROUND + 1 + part, z).isAir()) {
					set(x, GROUND + 1 + part, z, gate);
				}
			}
			return true;
		}
		if (Math.abs(along) <= Cancelli.VARCO) {
			if (Math.abs(along) > 0.5) {
				Direction hangs = ways ? along < 0 ? Direction.NORTH : Direction.SOUTH : along < 0 ? Direction.EAST : Direction.WEST;
				for (int part = 0; part < 2; part++) {
					BlockState leaf = pezzo("anta_cancello", hangs, part);
					if (leaf != null && get(x, GROUND + 1 + part, z).isAir()) {
						set(x, GROUND + 1 + part, z, leaf);
					}
				}
			}
			return true;
		}
		for (int part = 0; part < 3; part++) {
			BlockState pillar = pezzo("pilastro_cancello", Direction.NORTH, part);
			if (pillar == null) {
				return false;
			}
			set(x, GROUND + 1 + part, z, pillar);
		}
		return true;
	}

	/** Whether a column is in a place of works, or beside one. */
	private boolean works(int i) {
		for (int j : new int[] {i, i - 1, i + 1, i - W, i + W}) {
			if (j >= 0 && j < W * W && area[j] >= 0 && data.areas().get(area[j]).kind() == AreaKind.INDUSTRIAL) {
				return true;
			}
		}
		return false;
	}

	/** A part of a piece of the furniture that is taller than a block. */
	private static BlockState pezzo(String name, Direction facing, int part) {
		BlockState whole = furniture(name, facing);
		if (whole != null && whole.getBlock().getStateDefinition().getProperty("part") instanceof net.minecraft.world.level.block.state.properties.IntegerProperty parts && parts.getPossibleValues().contains(part)) {
			return whole.setValue(parts, part);
		}
		return null;
	}

	/** The bars of the car parks (barrier=lift_gate), up, on the side of the way they close. */
	private void sbarre() {
		for (Cancelli.Punto p : Cancelli.sbarre(gx + 1, gz + 1, gx + W - 2, gz + W - 2)) {
			int bx = 0, bz = 0;
			double least = 9;
			for (int dz = 0; dz < W; dz++) {
				for (int dx = 0; dx < W; dx++) {
					int i = dz * W + dx;
					double d = Math.hypot(gx + dx + 0.5 - p.x(), gz + dz + 0.5 - p.z());
					if (d < least && d < 3.6 && openGround(i) && (road[i] < 0 || roadDist[i] > data.roads().get(road[i]).widthDm() / 20.0) && barrier[i] < 0) {
						least = d;
						bx = gx + dx;
						bz = gz + dz;
					}
				}
			}
			if (least < 9 && inChunk(bx, bz) && get(bx, GROUND + 1, bz).isAir()) {
				for (int part = 0; part < 3; part++) {
					BlockState bar = pezzo("sbarra_alzata", Direction.NORTH, part);
					if (bar != null) {
						set(bx, GROUND + 1 + part, bz, bar);
					}
				}
			}
		}
	}

	/** The point of a polyline nearest to (px, pz), in decimetres. */
	private static double[] nearestOn(Polyline2 l, double px, double pz) {
		double bestD = Double.MAX_VALUE, bx = l.x(0), bz = l.z(0);
		for (int s = 1; s < l.size(); s++) {
			double ax = l.x(s - 1), az = l.z(s - 1), ex = l.x(s) - ax, ez = l.z(s) - az;
			double len2 = ex * ex + ez * ez;
			double t = len2 == 0 ? 0 : Math.max(0, Math.min(1, ((px - ax) * ex + (pz - az) * ez) / len2));
			double qx = ax + t * ex, qz = az + t * ez, d = Math.hypot(qx - px, qz - pz);
			if (d < bestD) {
				bestD = d;
				bx = qx;
				bz = qz;
			}
		}
		return new double[] {bx, bz};
	}

	private void barrierColumn(int x, int z, Barrier br, int fromY) {
		switch (br.kind()) {
			case CITY_WALL -> {
				int top = GROUND + Math.max(3, br.height());
				fill(x, z, fromY, top, it.trapanimafia.world.Materiali.TUFO.defaultBlockState());
				if (Math.floorMod(x + z, 2) == 0) {
					set(x, top + 1, z, Blocks.SANDSTONE_WALL.defaultBlockState());
				}
			}
			case WALL, RETAINING_WALL -> {
				int top = GROUND + Math.min(3, Math.max(1, br.height())), dx = x - gx, dz = z - gz;
				if (dx < 0 || dz < 0 || dx >= W || dz >= W || !erice(dz * W + dx)) {
					if (waterWithin(dx, dz, M) || br.kind() == BarrierKind.WALL && br.height() == 1) {
						// along the shore a low parapet, as on the way to the Torre di Ligny, and where a photograph says so (Ritocchi)
						set(x, fromY, z, it.trapanimafia.world.Materiali.PARAPETTO_MURA.defaultBlockState());
						return;
					}
					// the garden walls of Trapani: blocks of tufa under a coping
					fill(x, z, fromY, top, it.trapanimafia.world.Materiali.TUFO.defaultBlockState());
					set(x, top + 1, z, it.trapanimafia.world.Materiali.TUFO_LASTRA.defaultBlockState());
					return;
				}
				// dry rubble with a coping; round the garden of the Balio and its castles, merlons
				fill(x, z, fromY, top, it.trapanimafia.world.Materiali.PIETRA_ERICE.defaultBlockState());
				boolean merlon = balio(x, z) && Math.floorMod(x + z, 2) == 0;
				set(x, top + 1, z, merlon ? it.trapanimafia.world.Materiali.CONCI_ERICE.defaultBlockState() : it.trapanimafia.world.Materiali.PIETRA_ERICE_LASTRA.defaultBlockState());
			}
			case FENCE -> {
				int i = (z - gz) * W + x - gx;
				fill(x, z, fromY, GROUND + 2, Blocks.IRON_BARS.defaultBlockState().setValue(net.minecraft.world.level.block.IronBarsBlock.NORTH, joins(i - W))
						.setValue(net.minecraft.world.level.block.IronBarsBlock.SOUTH, joins(i + W)).setValue(net.minecraft.world.level.block.IronBarsBlock.WEST, joins(i - 1))
						.setValue(net.minecraft.world.level.block.IronBarsBlock.EAST, joins(i + 1)));
			}
			case RECINTO -> {
				// the wire of a military zone on its low wall, a post every four blocks
				int i = (z - gz) * W + x - gx;
				BlockState wire = recinto(i);
				set(x, fromY, z, it.trapanimafia.world.Materiali.CEMENTO_VISTA.defaultBlockState());
				if (wire != null) {
					set(x, fromY + 1, z, wire);
				}
			}
			case DRY_WALL -> {
				int i = (z - gz) * W + x - gx;
				if (country != null) {
					set(x, fromY, z, country.joined(joins(i - W), joins(i + 1), joins(i + W), joins(i - 1)));
				}
			}
			// clipped at the knee round the beds of the Villa and of the squares of the town, at a man's height elsewhere
			case HEDGE -> {
				if (villa != null && villa.ground(x, z) != VillaMargherita.Ground.OUTSIDE || Piazzali.oldTown(x, z)) {
					set(x, fromY, z, it.trapanimafia.world.Verde.SIEPE.defaultBlockState());
				} else {
					fill(x, z, fromY, GROUND + 2, HEDGE);
				}
			}
		}
	}

	/** The signs on the fences of the military zones, on the side of who passes; on a pavement too, never over a carriageway. */
	private void cartelliZona() {
		for (it.trapanimafia.world.city.ZoneMilitari.Cartello c : it.trapanimafia.world.city.ZoneMilitari.cartelli(data)) {
			if (!inChunk(c.x(), c.z())) {
				continue;
			}
			int i = (c.z() - gz) * W + c.x() - gx;
			BlockState sign = !land[i] || building[i] >= 0 || road[i] >= 0 && data.roads().get(road[i]).kind().carriesCars() ? null : furniture("cartello_zona", Direction.from2DDataValue(c.verso() + 2 & 3));
			if (sign != null && get(c.x(), GROUND + 2, c.z()).isAir()) {
				set(c.x(), GROUND + 2, c.z(), sign);
			}
		}
	}

	/** Whether a column of the fence is in front of a gate, which is drawn with its yard (gen/monument/ZonaMilitare). */
	private static boolean portaZona(int x, int z) {
		it.trapanimafia.world.city.ZoneMilitari.Zona o = it.trapanimafia.world.city.ZoneMilitari.varco(x, z, 14);
		return o != null && Math.abs(o.u(x, z)) <= 9 && Math.abs(o.v(x, z)) <= 8;
	}

	/** The wire on column i: on towards those beside it on the same level, with a post every four, at the corners and at the ends. */
	private BlockState recinto(int i) {
		Block block = BuiltInRegistries.BLOCK.getOptional(TrapaniIds.id("recinto_militare")).orElse(null);
		if (block == null) {
			return null;
		}
		BlockState state = block.defaultBlockState();
		int dx = i % W, dz = i / W, on = 0;
		for (Direction d : SIDES) {
			int nx = dx + d.getStepX(), nz = dz + d.getStepZ(), j = nz * W + nx;
			boolean goesOn = nx >= 0 && nz >= 0 && nx < W && nz < W && barrier[j] >= 0 && data.barriers().get(barrier[j]).kind() == BarrierKind.RECINTO && building[j] < 0 && !crossed(j, data.barriers().get(barrier[j])) && Math.abs(lift[j] - lift[i]) <= 1;
			on += goesOn ? 1 : 0;
			state = state.setValue(net.minecraft.world.level.block.PipeBlock.PROPERTY_BY_DIRECTION.get(d), goesOn);
		}
		@SuppressWarnings("unchecked")
		net.minecraft.world.level.block.state.properties.Property<Boolean> stands = (net.minecraft.world.level.block.state.properties.Property<Boolean>) block.getStateDefinition().getProperty("pilastro");
		return stands == null ? state : state.setValue(stands, Math.floorMod(gx + dx + gz + dz, 4) == 0 || on != 2);
	}

	/** Whether the bars of a fence go on into column j: more of the fence, a garden wall, a house. */
	private boolean joins(int j) {
		if (j < 0 || j >= W * W) {
			return false;
		}
		if (building[j] >= 0) {
			return true;
		}
		if (barrier[j] < 0) {
			return false;
		}
		Barrier br = data.barriers().get(barrier[j]);
		return br.kind() != BarrierKind.HEDGE && !gate(gx + j % W, gz + j / W, br) && !crossed(j, br);
	}

	/** Round the Giardino del Balio, the Torri and the Castello di Venere, whose garden walls have merlons. */
	private static boolean balio(int x, int z) {
		return x >= 6710 && x <= 6945 && z >= -1962 && z <= -1755;
	}

	// ------------------------------------------------------------------ buildings

	private static final Direction[] SIDES = {Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};

	/** Geometry of one building column, shared by the column writer and the balcony pass. */
	private record Facade(Building building, Lot lot, int lotIndex, Palette palette, int levels, int height, int top,
						  boolean wall, Direction exterior, boolean corner, int along, int phase, boolean religious,
						  boolean monument, int[] floors) {
		/** The columns with an opening, for the buildings without a grammar of their own (Facades). */
		boolean windowColumn() {
			return Math.floorMod(along + phase, 3) == 0;
		}

		/** The paving of a storey, the roof after the last one. */
		int floorY(int k) {
			return GROUND + floors[Math.min(k, floors.length - 1)];
		}

		/** The storey a height over the street belongs to. */
		int storey(int rel) {
			int k = 0;
			while (k + 1 < levels && rel > floors[k + 1]) {
				k++;
			}
			return k;
		}
	}

	private static final Lot SINGLE = new Lot(0, 0, Integer.MIN_VALUE, Integer.MIN_VALUE, -1, -1, 0, 0, true);

	private Facade facade(int x, int z, int i) {
		int b = building[i];
		Building bd = data.buildings().get(b);
		int li = Math.max(0, lot[i]);
		Lot lt = bd.lots().isEmpty() ? SINGLE : bd.lots().get(li);
		int height = bd.lotHeight(li), levels = bd.lotLevels(li);
		int dx = i % W, dz = i / W;
		Direction exterior = null;
		boolean wall = false;
		boolean[] ext = new boolean[4];
		for (int s = 0; s < 4; s++) {
			Direction d = SIDES[s];
			int nx = dx + d.getStepX(), nz = dz + d.getStepZ();
			boolean inside = nx >= 0 && nz >= 0 && nx < W && nz < W;
			int nb = inside ? building[nz * W + nx] : -1;
			int nl = inside ? lot[nz * W + nx] : -1;
			if (nb != b || nl != lot[i]) {
				wall = true;
				if (nb < 0) {
					ext[s] = true;
					if (exterior == null) {
						exterior = d;
					}
				}
			}
		}
		boolean corner = (ext[0] || ext[1]) && (ext[2] || ext[3]);
		// the door of the lot opens onto the street, not onto a courtyard, where it has both (CityTerrain.doorSide)
		int freeSides = (ext[0] ? 1 : 0) + (ext[1] ? 1 : 0) + (ext[2] ? 1 : 0) + (ext[3] ? 1 : 0);
		if (freeSides > 1 && lt.doorX() == x && lt.doorZ() == z) {
			int[] out = it.trapanimafia.world.CityTerrain.doorSide(data, index, x, z);
			for (int s = 0; out != null && s < 4; s++) {
				if (ext[s] && x + SIDES[s].getStepX() == out[0] && z + SIDES[s].getStepZ() == out[1]) {
					exterior = SIDES[s];
				}
			}
		}
		int along = exterior == null ? 0 : (exterior.getAxis() == Direction.Axis.Z ? x : z);
		boolean religious = bd.kind().isReligious() || Palette.isChurch(bd.landmark());
		boolean monument = bd.landmark() != CityEnums.Landmark.NONE;
		// up on the mountain the houses of Erice are of its stone (TF-22); below, the plasters and the tufa of Trapani
		Palette palette = erice(i) ? Palette.erice(bd, lt.style()) : Palette.of(bd, it.trapanimafia.world.city.CaseViste.style(bd, li), bd.lotEpoch(li), li);
		if (country != null) {
			palette = Stili.dress(palette, Stili.of(data, b), bd, bd.lotEpoch(li), it.trapanimafia.world.city.CaseViste.style(bd, li)); // the materials of the town it stands in
		}
		return new Facade(bd, lt, li, palette, levels, height, GROUND + height, wall, exterior, corner, along,
				lt.style() % 3, religious, monument, it.trapanimafia.world.city.Storeys.floors(levels, height));
	}

	/**
	 * A column of the Torre di Ligny (TF-19, LignyTower): battered walls of tufa that draw in twice as they rise, each
	 * time with a sloping step; inside, three storeys with a ladder up to the terrace; round the terrace no merlons but a
	 * balustrade at waist height, and a garitta with its stone cap at each corner. The door goes through the thickness
	 * of the wall.
	 */
	private void ligny(int x, int z, Facade f, Palette p) {
		LignyTower tower = LignyTower.of(data, index);
		int ring = tower.ring(x, z), top = f.top();
		if (ring == LignyTower.INSIDE) {
			int[] ladder = tower.ladder(), middle = tower.middle();
			boolean climbs = x == ladder[0] && z == ladder[1];
			for (int y = GROUND; y <= top; y += 4) {
				set(x, y, z, y == top ? p.roof() : p.floor());
				if (x == middle[0] && z == middle[1] && y + 4 <= top) {
					set(x, y + 3, z, HANGING_LANTERN);
				}
			}
			for (int y = GROUND + 1; climbs && y <= top; y++) {
				set(x, y, z, Blocks.LADDER.defaultBlockState().setValue(net.minecraft.world.level.block.LadderBlock.FACING, Direction.SOUTH));
			}
			return;
		}
		int step = ring == 0 ? GROUND + LignyTower.FIRST_STEP : ring == 1 ? GROUND + LignyTower.SECOND_STEP : Integer.MAX_VALUE;
		set(x, GROUND, z, p.base());
		for (int y = GROUND + 1; y <= top && y < step; y++) {
			set(x, y, z, p.wall());
		}
		if (step <= top) {
			set(x, step, z, Blocks.SMOOTH_SANDSTONE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, side(tower.inward(x, z))));
		}
		if (tower.window(x, z) || tower.embrasure(x, z)) {
			BlockState pane = tower.window(x, z) ? GLASS : AIR;
			set(x, GROUND + LignyTower.WINDOW, z, pane);
			set(x, GROUND + LignyTower.WINDOW + 1, z, pane);
		}
		if (tower.garitta(x, z)) {
			// a man's height with the cap, so that they read as sentry boxes and not as posts
			set(x, top + 1, z, p.wall());
			set(x, top + 2, z, p.wall());
			set(x, top + 3, z, Blocks.SMOOTH_SANDSTONE_SLAB.defaultBlockState());
		} else if (tower.rail(x, z)) {
			boolean n = tower.rail(x, z - 1), s = tower.rail(x, z + 1), w = tower.rail(x - 1, z), e = tower.rail(x + 1, z);
			set(x, top + 1, z, Blocks.SANDSTONE_WALL.defaultBlockState()
					.setValue(net.minecraft.world.level.block.WallBlock.NORTH, n ? WallSide.LOW : WallSide.NONE)
					.setValue(net.minecraft.world.level.block.WallBlock.SOUTH, s ? WallSide.LOW : WallSide.NONE)
					.setValue(net.minecraft.world.level.block.WallBlock.WEST, w ? WallSide.LOW : WallSide.NONE)
					.setValue(net.minecraft.world.level.block.WallBlock.EAST, e ? WallSide.LOW : WallSide.NONE)
					.setValue(net.minecraft.world.level.block.WallBlock.UP, !((n && s && !w && !e) || (w && e && !n && !s))));
		}
		if (tower.onPassage(x, z)) {
			Direction out = side(tower.doorOut());
			boolean door = tower.door(x, z);
			set(x, GROUND, z, p.floor());
			set(x, GROUND + 1, z, door ? door(out, true) : AIR);
			set(x, GROUND + 2, z, door ? door(out, false) : AIR);
		}
	}

	/**
	 * A column of the old Mercato del Pesce (TF-19, FishMarket): the exedra of round arches on square pillars of dressed
	 * stone, plastered in cream over them, the porch paved with basole with the counters of the fish, the doors and
	 * windows of the rooms in its back wall; a cornice and a low parapet all round, a crest over the middle of the curve.
	 */
	private void fishMarket(FishMarket m, int x, int z, Facade f, Palette p) {
		FishMarket.Part part = m.part(x, z) == FishMarket.Part.NONE ? FishMarket.Part.OUTER_WALL : m.part(x, z);
		boolean front = part == FishMarket.Part.ARCH || part == FishMarket.Part.PILLAR, porch = part == FishMarket.Part.PORCH;
		int ceiling = FishMarket.CORNICE - 1;
		// from what height up the column is masonry
		int from = switch (part) {
			case ARCH -> FishMarket.IMPOST + m.archRise(x, z) + 1;
			case PORCH, ROOM -> ceiling;
			default -> 1;
		};
		set(x, GROUND, z, front || porch ? basole : part == FishMarket.Part.ROOM ? p.floor() : p.base());
		for (int y = 1; y <= ceiling; y++) {
			boolean pillar = part == FishMarket.Part.PILLAR && y <= FishMarket.IMPOST;
			set(x, GROUND + y, z, y < from ? AIR : !pillar ? p.wall() : y == FishMarket.IMPOST ? Blocks.SMOOTH_SANDSTONE.defaultBlockState() : p.trim());
		}
		if (part == FishMarket.Part.ARCH && from == FishMarket.CROWN) {
			set(x, GROUND + from, z, Blocks.SMOOTH_SANDSTONE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, side(m.towardsPillar(x, z)))
					.setValue(StairBlock.HALF, net.minecraft.world.level.block.state.properties.Half.TOP));
		}
		boolean edge = front || part == FishMarket.Part.OUTER_WALL;
		set(x, GROUND + FishMarket.CORNICE, z, edge ? Blocks.SMOOTH_SANDSTONE.defaultBlockState() : p.roof());
		if (edge) {
			set(x, GROUND + FishMarket.PARAPET, z, p.wall());
			int crest = front ? m.crest(x, z) : 0;
			for (int k = 1; k <= crest; k++) {
				set(x, GROUND + FishMarket.PARAPET + k, z, p.trim());
			}
		}
		if (porch && m.lantern(x, z) || part == FishMarket.Part.ROOM && Math.floorMod(x, 5) == 2 && Math.floorMod(z, 5) == 2) {
			set(x, GROUND + ceiling - 1, z, HANGING_LANTERN);
		}
		if (porch && m.stall(x, z) != null) {
			BlockState stall = furniture(m.stall(x, z) == FishMarket.Stall.COUNTER ? "banco_pesce" : "cassetta_pesce", side(m.towardsSquare(x, z)));
			if (stall != null) {
				set(x, GROUND + 1, z, stall);
			}
		}
		boolean lotDoor = part == FishMarket.Part.OUTER_WALL && isDoor(f, x, z);
		if (m.door(x, z) || lotDoor) {
			Direction out = lotDoor ? f.exterior() : side(m.towardsSquare(x, z));
			set(x, GROUND + 1, z, door(out, true));
			set(x, GROUND + 2, z, door(out, false));
			set(x, GROUND + 3, z, GLASS);
		} else if (m.window(x, z) || part == FishMarket.Part.OUTER_WALL && f.windowColumn() && !f.corner()) {
			for (int y = 2; y <= 4; y++) {
				set(x, GROUND + y, z, GLASS);
			}
		}
	}

	/** The moulding of the cornice of the Mercato del Pesce, which stands out over the square in front of its arches. */
	private void marketCornice(int x, int z, int i) {
		int dx = i % W, dz = i / W;
		for (Direction d : SIDES) {
			int nx = dx + d.getStepX(), nz = dz + d.getStepZ();
			if (nx < 0 || nz < 0 || nx >= W || nz >= W || building[nz * W + nx] < 0
					|| data.buildings().get(building[nz * W + nx]).landmark() != CityEnums.Landmark.MERCATO_PESCE) {
				continue;
			}
			FishMarket m = FishMarket.of(data);
			FishMarket.Part part = m == null ? FishMarket.Part.NONE : m.part(x + d.getStepX(), z + d.getStepZ());
			if (part != FishMarket.Part.ARCH && part != FishMarket.Part.PILLAR) {
				continue;
			}
			liftOverride = lift[nz * W + nx]; // level with the building, whatever the ground of the square does
			set(x, GROUND + FishMarket.CORNICE, z, Blocks.SMOOTH_SANDSTONE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, d)
					.setValue(StairBlock.HALF, net.minecraft.world.level.block.state.properties.Half.TOP));
			liftOverride = NO_LIFT;
			return;
		}
	}

	/** The direction of a step {dx, dz} along one axis. */
	private static Direction side(int[] d) {
		return d[0] > 0 ? Direction.EAST : d[0] < 0 ? Direction.WEST : d[1] > 0 ? Direction.SOUTH : Direction.NORTH;
	}

	private boolean isDoor(Facade f, int x, int z) {
		Lot l = f.lot();
		if (f.exterior() == null) {
			return false;
		}
		if (x == l.doorX() && z == l.doorZ()) {
			return true;
		}
		if (!f.religious()) {
			return false;
		}
		// three-bay portal for churches and monuments
		return f.exterior().getAxis() == Direction.Axis.Z ? (z == l.doorZ() && Math.abs(x - l.doorX()) == 1)
				: (x == l.doorX() && Math.abs(z - l.doorZ()) == 1);
	}

	/**
	 * The buildings of the country that are no houses: the greenhouses with their tunnels, the ruins, the silos, the houses left at their pillars.
	 *
	 * @return whether it was one of them
	 */
	// ------------------------------------------------------------------ the cemeteries

	/** The cemetery a column is of, or null. */
	private Camposanto camposanto(int x, int z) {
		for (Camposanto c : campi) {
			if (c.cosa(x, z) != Camposanto.Cosa.FUORI) {
				return c;
			}
		}
		return null;
	}

	/** Where each column is along the railway by Milo (LineaMilo), when it goes by here. */
	private it.trapanimafia.world.live.treno.LineaMilo.Posto[] rotaie;

	/** Whether the railway needs a column for itself, on the ground or over it: nothing grows there, no wall crosses it. */
	private boolean ferrovia(int i) {
		if (rotaie == null || rotaie[i] == null || rotaie[i].d() < -4.5 || rotaie[i].d() > (it.trapanimafia.world.live.treno.LineaMilo.marciapiede(rotaie[i]) != null ? 7.5 : 4.5)) {
			return false;
		}
		var what = it.trapanimafia.world.live.treno.LineaMilo.sezione(rotaie[i].s());
		return what == it.trapanimafia.world.live.treno.LineaMilo.Sezione.TERRA || what == it.trapanimafia.world.live.treno.LineaMilo.Sezione.VIADOTTO;
	}

	/** A column of the bed of the railway by Milo, or of the platform of one of its stations: the rails themselves are drawn by the screen (BinariRenderer). */
	private boolean massicciata(int x, int z, int i) {
		var p = rotaie[i];
		if (p == null || it.trapanimafia.world.live.treno.LineaMilo.sezione(p.s()) != it.trapanimafia.world.live.treno.LineaMilo.Sezione.TERRA) {
			return false;
		}
		if (it.trapanimafia.world.live.treno.LineaMilo.marciapiede(p) != null) {
			boolean edge = p.d() < it.trapanimafia.world.live.treno.LineaMilo.BANCHINA_DA + 1.1;
			set(x, GROUND, z, edge ? it.trapanimafia.world.Materiali.PIETRA_DA_TAGLIO.defaultBlockState() : it.trapanimafia.world.Materiali.LASTRE_GRIGIE.defaultBlockState());
			fill(x, z, GROUND - Math.max(2, drop(i)), GROUND - 1, it.trapanimafia.world.Materiali.PIETRA_DA_TAGLIO.defaultBlockState());
			return true;
		}
		if (p.lontano() > it.trapanimafia.world.live.treno.LineaMilo.LETTO) {
			return false;
		}
		BlockState ballast = it.trapanimafia.world.Materiali.PIETRISCO.defaultBlockState();
		set(x, GROUND, z, ballast);
		if (drop(i) > 0) {
			fill(x, z, GROUND - drop(i), GROUND - 1, COARSE);
		}
		int quarters = p.lontano() <= 2.4 ? it.trapanimafia.world.live.treno.LineaMilo.quarti(p.s()) : 0;
		if (quarters > 0) {
			set(x, GROUND + 1, z, it.trapanimafia.world.StradaBlock.at(ballast, quarters - 1));
		} else if (p.lontano() > 1.7 && CityHash.at(x, z, 0x3170) % 100 < 14) {
			set(x, GROUND + 1, z, Blocks.SHORT_DRY_GRASS.defaultBlockState()); // ten years without a train
		}
		return true;
	}

	/** What the railway builds where it does not lie on the ground: a viaduct on its piers, the bore of a tunnel with its mouth; and the bridge where a road goes over it or under it. */
	private void opere(int x, int z, int i) {
		var p = rotaie[i];
		if (p == null || p.lontano() > 7.5) {
			return;
		}
		var what = it.trapanimafia.world.live.treno.LineaMilo.sezione(p.s());
		int bed = it.trapanimafia.world.live.treno.LineaMilo.letto(p.s()), ground = GROUND + lift[i];
		double d = p.lontano();
		BlockState stone = it.trapanimafia.world.Materiali.PIETRA_DA_TAGLIO.defaultBlockState(), brick = it.trapanimafia.world.Materiali.TUFO.defaultBlockState(), ballast = it.trapanimafia.world.Materiali.PIETRISCO.defaultBlockState();
		int quarters = d <= 2.4 ? it.trapanimafia.world.live.treno.LineaMilo.quarti(p.s()) : 0;
		boolean road_ = road[i] >= 0 && data.roads().get(road[i]).kind() != RoadKind.RAIL;
		if (what == it.trapanimafia.world.live.treno.LineaMilo.Sezione.GALLERIA) {
			boolean mouth = it.trapanimafia.world.live.treno.LineaMilo.sezione(p.s() - 1.6) != what || it.trapanimafia.world.live.treno.LineaMilo.sezione(p.s() + 1.6) != what;
			int crown = bed + (d < 1.6 ? 7 : 6);
			if (mouth && d > 2.7 && d <= 6.5) { // the wall round the mouth
				for (int y = bed - 1; y <= Math.min(ground, bed + 10); y++) {
					setRaw(x, y, z, stone);
				}
				if (ground <= bed + 10) {
					setRaw(x, ground + 1, z, stone);
				}
			} else if (d <= 2.7) {
				setRaw(x, bed - 1, z, STONE);
				setRaw(x, bed, z, ballast);
				for (int y = bed + 1; y < crown; y++) {
					if (y <= maxY) {
						setRaw(x, y, z, y == bed + 1 && quarters > 0 ? it.trapanimafia.world.StradaBlock.at(ballast, quarters - 1) : AIR);
					}
				}
				setRaw(x, crown, z, stone);
				if (mouth) {
					for (int y = crown + 1; y <= Math.min(ground, bed + 10); y++) {
						setRaw(x, y, z, stone);
					}
				}
			} else if (d <= 3.7) {
				for (int y = bed - 1; y <= bed + 7; y++) {
					if (y <= ground) {
						setRaw(x, y, z, stone);
					}
				}
			}
			return;
		}
		boolean bridge = what == it.trapanimafia.world.live.treno.LineaMilo.Sezione.VIADOTTO || what == it.trapanimafia.world.live.treno.LineaMilo.Sezione.TERRA && road_ && ground <= bed - it.trapanimafia.world.live.treno.LineaMilo.SCAVALCA;
		if (bridge && d <= 3.4 && bed > ground) {
			boolean parapet = d > 2.6;
			setRaw(x, bed - 1, z, brick);
			setRaw(x, bed, z, parapet ? stone : ballast);
			if (parapet) {
				setRaw(x, bed + 1, z, stone);
			} else {
				for (int y = bed + 1; y <= bed + 5; y++) {
					setRaw(x, y, z, y == bed + 1 && quarters > 0 ? it.trapanimafia.world.StradaBlock.at(ballast, quarters - 1) : AIR);
				}
			}
			// piers every sixteen metres, the arches from one to the other
			double at = Math.abs(p.s() - 16 * Math.round(p.s() / 16));
			if (!road_) {
				int arch = at < 1.6 ? ground + 1 : bed - 1 - (int) Math.round(Math.max(0, 6 - 1.15 * (at - 1.6)) * Math.max(0, 1 - (at - 1.6) / 6.4));
				for (int y = Math.max(ground + 1, arch); y < bed - 1; y++) {
					setRaw(x, y, z, brick);
				}
			}
		} else if (what == it.trapanimafia.world.live.treno.LineaMilo.Sezione.TERRA && road_ && ground >= bed + it.trapanimafia.world.live.treno.LineaMilo.SCAVALCA && d <= 3.6) {
			// the road goes over on a bridge of its own: under it the trains have their room
			if (d <= 2.7) {
				setRaw(x, bed, z, ballast);
				for (int y = bed + 1; y <= Math.min(ground - 2, bed + 6); y++) {
					setRaw(x, y, z, y == bed + 1 && quarters > 0 ? it.trapanimafia.world.StradaBlock.at(ballast, quarters - 1) : AIR);
				}
				setRaw(x, ground - 1, z, stone);
			} else {
				for (int y = bed - 1; y < ground; y++) {
					setRaw(x, y, z, stone);
				}
			}
		}
	}

	/** The things of a station of the railway by Milo: the board with its name, a bench, a lamp, along the wall side of the platform. */
	private void stazioni() {
		if (rotaie == null) {
			return;
		}
		for (var q : it.trapanimafia.world.live.treno.LineaMilo.stazioni()) {
			double[] at = it.trapanimafia.world.live.treno.LineaMilo.at(q.s());
			if (Math.abs(at[0] - x0) > 80 || Math.abs(at[1] - z0) > 80 || it.trapanimafia.world.live.treno.LineaMilo.sezione(q.s()) != it.trapanimafia.world.live.treno.LineaMilo.Sezione.TERRA) {
				continue;
			}
			Direction rails = Direction.getApproximateNearest(at[3], 0, -at[2]);
			for (int k = -2; k <= 2; k++) {
				double[] p = it.trapanimafia.world.live.treno.LineaMilo.at(q.s() + k * 12);
				int x = (int) Math.floor(p[0] - p[3] * 5.4), z = (int) Math.floor(p[1] + p[2] * 5.4);
				if (!inChunk(x, z)) {
					continue;
				}
				if (k % 2 == 0 && k != 0) {
					if (post("palina_fermata", rails.getClockWise(), "", x, z, 3)) {
						words(x, GROUND + 3, z, List.of(q.nome()), 0, "");
					}
				} else if (k == 0) {
					lamp(x, z);
				} else {
					new it.trapanimafia.world.live.Pieces().add("panca_attesa", x, GROUND + liftOf(x, z) + 1, z, rails.get2DDataValue() == 2 ? 0 : rails.get2DDataValue() == 3 ? 1 : rails.get2DDataValue() == 0 ? 2 : 3).blocks()
							.forEach((c, state) -> {
								if (inChunk(c.getX(), c.getZ()) && getRaw(c.getX(), c.getY(), c.getZ()).isAir()) {
									setRaw(c.getX(), c.getY(), c.getZ(), state);
								}
							});
				}
			}
		}
	}

	private List<Cave.Cava> cave = List.of();

	private Cave.Cava cava(int x, int z) {
		for (Cave.Cava c : cave) {
			if (c.near(x, z, x, z) && c.shape().containsBlock(x, z)) {
				return c;
			}
		}
		return null;
	}

	/** A column of a quarry (Cave): the cut stone as far down as its side is seen, on it the dust, the gravel, what has grown where nobody works any more; false when it is none. */
	private boolean cava(int x, int z, int i) {
		Cave.Cava c = cava(x, z);
		if (c == null || barrier[i] >= 0) {
			return false;
		}
		BlockState stone = c.marmo() ? it.trapanimafia.world.Colture.PERLATO.defaultBlockState() : rock(i);
		boolean slope = Cave.pendio(c, x, z);
		int h = CityHash.at(x, z, 0xCA7C) % 100, patch = CityHash.at(Math.floorDiv(x + CityHash.at(z, 3, 0xCA7D) % 3, 5), Math.floorDiv(z + CityHash.at(x, 5, 0xCA7D) % 3, 4), 0xCA7E) % 100;
		fill(x, z, GROUND - Math.max(4, drop(i) + 1), GROUND - 1, stone);
		boolean green = slope ? h < (c.viva() ? 22 : 60) : !c.viva() && patch < 55 && h < 80;
		BlockState dust = c.marmo() ? Blocks.CALCITE.defaultBlockState() : GRAVEL; // what the wire leaves, and the lorries spread
		set(x, GROUND, z, green ? GRASS : slope ? h < 42 ? GRAVEL : h < 78 ? COARSE : dust : patch < 56 ? stone : patch < 80 ? dust : patch < 94 || h < 30 ? GRAVEL : COARSE);
		if (green && h % 5 == 0) {
			set(x, GROUND + 1, z, (h % 2 == 0 ? Blocks.SHORT_DRY_GRASS : Blocks.SHORT_GRASS).defaultBlockState());
		}
		int heap = slope ? 0 : Cave.mucchio(c, x, z);
		for (int y = 1; y <= heap; y++) {
			set(x, GROUND + y, z, CityHash.at(x, z, 0xCA80 + y) % 10 < 3 ? GRAVEL : stone);
		}
		return true;
	}

	/** What stands on the floors of the quarries, whole, also across the edge of the chunk. */
	private void coseDiCava() {
		for (Cave.Cava c : cave) {
			for (int cz = Math.floorDiv(z0 - 2, Cave.LATO); cz <= Math.floorDiv(z0 + 17, Cave.LATO); cz++) {
				for (int cx = Math.floorDiv(x0 - 2, Cave.LATO); cx <= Math.floorDiv(x0 + 17, Cave.LATO); cx++) {
					for (Cave.Cosa o : Cave.cose(c, cx, cz)) {
						new it.trapanimafia.world.live.Pieces().add(o.pezzo(), o.x(), o.y(), o.z(), o.verso()).blocks().forEach((at, state) -> {
							if (inChunk(at.getX(), at.getZ())) {
								setRaw(at.getX(), at.getY(), at.getZ(), state);
							}
						});
					}
				}
			}
		}
	}

	private static final String[] LOCULI = {"loculo_a", "loculo_b", "loculo_a", "loculo_c", "loculo_b", "loculo_d", "loculo_a"};
	private static final String[] TOMBE = {"tomba_marmo", "tomba_granito", "tomba_marmo", "tomba_edera", "tomba_marmo", "tomba_granito"};

	private BlockState loculo(int x, int y, int z, Direction facing) {
		return furniture(LOCULI[CityHash.at(x, z, 0x10C + y) % LOCULI.length], facing);
	}

	/** The stone of its walls: the tufa of the city, the rubble of Erice, the plaster of some chapels. */
	private BlockState pietra(int i) {
		return (erice(i) ? it.trapanimafia.world.Materiali.PIETRA_ERICE : it.trapanimafia.world.Materiali.TUFO).defaultBlockState();
	}

	private BlockState lastra(int i) {
		return (erice(i) ? it.trapanimafia.world.Materiali.PIETRA_ERICE_LASTRA : it.trapanimafia.world.Materiali.CALCARENITE_LASTRA).defaultBlockState();
	}

	/** A column of the ground of a cemetery (Camposanto); false when it is none, or the wall there is that of the map. */
	private boolean camposanto(int x, int z, int i) {
		Camposanto c = camposanto(x, z);
		if (c == null) {
			return false;
		}
		Camposanto.Cosa what = c.cosa(x, z);
		if (barrier[i] >= 0 && what != Camposanto.Cosa.VARCO && what != Camposanto.Cosa.PILASTRO) {
			return false; // the map has its wall here
		}
		Direction look = it.trapanimafia.world.live.Pieces.way(c.verso(x, z));
		BlockState paving = erice(i) ? ciottoli : it.trapanimafia.world.Materiali.LASTRE_GRIGIE.defaultBlockState();
		set(x, GROUND, z, switch (what) {
			case VIALE, VARCO, DENTRO, ALTARE, PORTA -> paving;
			case GHIAIA -> GRAVEL;
			case MURO, PILASTRO, LOCULO, CAPPELLA -> pietra(i);
			default -> GRASS;
		});
		if (drop(i) > 0 && (what == Camposanto.Cosa.VIALE || what == Camposanto.Cosa.MURO || what == Camposanto.Cosa.LOCULO)) {
			fill(x, z, GROUND - drop(i), GROUND - 1, what == Camposanto.Cosa.VIALE ? paving : pietra(i));
		}
		switch (what) {
			case MURO -> {
				fill(x, z, GROUND + 1, GROUND + 3, pietra(i));
				set(x, GROUND + 4, z, lastra(i));
			}
			case PILASTRO -> {
				for (int part = 0; part < 3; part++) {
					BlockState pillar = pezzo("pilastro_cancello", Direction.NORTH, part);
					if (pillar != null) {
						set(x, GROUND + 1 + part, z, pillar);
					}
				}
			}
			case VARCO -> {
				int[] g = c.cancello();
				int along = g[2] == 0 ? x - g[0] : z - g[1];
				if (along != 0 && c.cosa(x - g[2], z - g[3]) == Camposanto.Cosa.FUORI) {
					Direction hangs = g[2] == 0 ? along < 0 ? Direction.NORTH : Direction.SOUTH : along < 0 ? Direction.EAST : Direction.WEST;
					for (int part = 0; part < 2; part++) {
						BlockState leaf = pezzo("anta_cancello", hangs, part);
						if (leaf != null) {
							set(x, GROUND + 1 + part, z, leaf);
						}
					}
				}
			}
			case LOCULO -> {
				for (int y = 1; y <= 3; y++) {
					BlockState niche = loculo(x, y, z, look);
					set(x, GROUND + y, z, niche == null ? pietra(i) : niche);
				}
				set(x, GROUND + 4, z, lastra(i));
			}
			case TESTA, PIEDE -> {
				boolean head = what == Camposanto.Cosa.TESTA;
				int ox = x + (head ? -look.getStepX() : look.getStepX()), oz = z + (head ? -look.getStepZ() : look.getStepZ()), sx = head ? x : ox, sz = head ? z : oz;
				if (liftIn(ox, oz) == lift[i]) { // on a slope a tomb stands where both its ends are level
					BlockState tomb = pezzo(TOMBE[CityHash.at(sx, sz, 0x70C) % TOMBE.length], look, head ? 0 : 1);
					if (tomb != null) {
						set(x, GROUND + 1, z, tomb);
					}
				}
			}
			case CAPPELLA, PORTA, DENTRO, ALTARE -> cappella(c, x, z, i, what, look);
			default -> {
			}
		}
		return true;
	}

	/** A family chapel of ours: four walls of cut stone, the door of bronze on the avenue with a gable over it, three niches at the end. */
	private void cappella(Camposanto c, int x, int z, int i, Camposanto.Cosa what, Direction look) {
		BlockState stone = it.trapanimafia.world.Materiali.CALCARENITE.defaultBlockState();
		if (what == Camposanto.Cosa.DENTRO) {
			set(x, GROUND + 5, z, stone);
			return;
		}
		if (what == Camposanto.Cosa.ALTARE) {
			for (int y = 1; y <= 3; y++) {
				BlockState niche = loculo(x, y, z, look);
				set(x, GROUND + y, z, niche == null ? stone : niche);
			}
			fill(x, z, GROUND + 4, GROUND + 5, stone);
			return;
		}
		boolean front = c.cosa(x + look.getStepX(), z + look.getStepZ()) != Camposanto.Cosa.CAPPELLA && c.cosa(x + look.getStepX(), z + look.getStepZ()) != Camposanto.Cosa.DENTRO;
		int from = GROUND + 1;
		if (what == Camposanto.Cosa.PORTA) {
			for (int part = 0; part < 2; part++) {
				BlockState leaf = pezzo("porta_cappella", look, part);
				if (leaf != null) {
					set(x, GROUND + 1 + part, z, leaf);
				}
			}
			from = GROUND + 3;
		}
		fill(x, z, from, GROUND + 5, stone);
		// the gable: the door's column is the highest
		boolean beside = front && (c.cosa(x + look.getStepZ(), z + look.getStepX()) == Camposanto.Cosa.PORTA || c.cosa(x - look.getStepZ(), z - look.getStepX()) == Camposanto.Cosa.PORTA);
		if (what == Camposanto.Cosa.PORTA) {
			set(x, GROUND + 6, z, stone);
			set(x, GROUND + 7, z, it.trapanimafia.world.Materiali.CALCARENITE_LASTRA.defaultBlockState());
		} else {
			set(x, GROUND + 6, z, beside ? it.trapanimafia.world.Materiali.CALCARENITE_LASTRA.defaultBlockState() : AIR);
		}
	}

	/** What the map has in a cemetery: rows of niches read from both sides, chapels, larger houses of niches. */
	private void sepoltura(int x, int z, int b, Facade f) {
		int i = (z - gz) * W + x - gx;
		Camposanto.Sepoltura kind = Camposanto.sepoltura(f.building().shape());
		int top = GROUND + (kind == Camposanto.Sepoltura.CAPPELLA ? 5 : 4);
		BlockState stone = kind == Camposanto.Sepoltura.CAPPELLA ? switch ((int) Math.floorMod(f.building().osmRef(), 4L)) {
			case 0 -> it.trapanimafia.world.Materiali.CALCARENITE.defaultBlockState();
			case 1 -> it.trapanimafia.world.Materiali.INTONACO_BIANCO.defaultBlockState();
			case 2 -> it.trapanimafia.world.Materiali.PIETRA_DA_TAGLIO.defaultBlockState();
			default -> pietra(i);
		} : pietra(i);
		set(x, GROUND, z, stone);
		fill(x, z, GROUND + 1, top - 1, stone);
		if (f.wall() && f.exterior() != null && !f.corner()) {
			if (kind == Camposanto.Sepoltura.CAPPELLA) {
				if (Camposanto.porta(f.building().shape(), x, z, f.exterior())) {
					for (int part = 0; part < 2; part++) {
						BlockState leaf = pezzo("porta_cappella", f.exterior(), part);
						if (leaf != null) {
							set(x, GROUND + 1 + part, z, leaf);
						}
					}
				}
			} else {
				for (int y = 1; y <= 3; y++) {
					BlockState niche = loculo(x, y, z, f.exterior());
					if (niche != null) {
						set(x, GROUND + y, z, niche);
					}
				}
			}
		}
		set(x, top, z, kind == Camposanto.Sepoltura.CAPPELLA ? stone : lastra(i));
		if (kind == Camposanto.Sepoltura.CAPPELLA) {
			set(x, top + 1, z, f.wall() ? AIR : it.trapanimafia.world.Materiali.CALCARENITE_LASTRA.defaultBlockState());
		}
	}

	private boolean rural(int x, int z, int i, int b, Facade f) {
		int h = CityHash.at(x, z, 0x550);
		switch (f.building().kind()) {
			case GREENHOUSE -> {
				Rurali plan = Rurali.of(data);
				BlockState sheet = it.trapanimafia.world.Colture.TELO_SERRA.defaultBlockState();
				int top = GROUND + 2 + (int) Math.round(2.4 * Math.sin(Math.PI * Math.clamp(plan.across(b, x, z), 0.06, 0.94)));
				set(x, GROUND, z, it.trapanimafia.world.Colture.TERRA_BRUNA.defaultBlockState());
				boolean door = f.wall() && isDoor(f, x, z);
				if (f.wall()) {
					fill(x, z, door ? GROUND + 3 : GROUND + 1, top, sheet);
				} else {
					set(x, top, z, sheet);
					if (plan.row(b, x, z) % 2 == 0) {
						set(x, GROUND + 1, z, it.trapanimafia.world.Colture.POMODORO.defaultBlockState().setValue(it.trapanimafia.world.ColturaBlock.FASE, 2));
					}
				}
				return true;
			}
			case RUINS -> {
				boolean tall = CityHash.at(Math.floorDiv(x, 3), Math.floorDiv(z, 3), 0x551) % 5 == 0;
				int left = f.wall() ? 1 + CityHash.at(Math.floorDiv(x, 2), Math.floorDiv(z, 2), 0x552) % (tall ? 5 : 3) + h % 2 : 0;
				set(x, GROUND, z, h % 3 == 0 ? COARSE : f.wall() ? it.trapanimafia.world.Materiali.TUFO.defaultBlockState() : GRASS);
				for (int y = GROUND + 1; y <= GROUND + left; y++) {
					set(x, y, z, CityHash.at(x, z, y) % 4 == 0 ? it.trapanimafia.world.Colture.MURO_SECCO.defaultBlockState() : it.trapanimafia.world.Materiali.TUFO.defaultBlockState());
				}
				if (left == 0) {
					BlockState heap = h % 11 == 0 ? it.trapanimafia.world.Materiali.TUFO_LASTRA.defaultBlockState() : h % 11 == 1 ? it.trapanimafia.world.Colture.MURO_SECCO.defaultBlockState()
							: h % 11 < 5 ? Blocks.SHORT_GRASS.defaultBlockState() : h % 47 == 7 ? it.trapanimafia.world.Colture.FICODINDIA.now() : null;
					if (heap != null) {
						set(x, GROUND + 1, z, heap);
					}
				}
				return true;
			}
			case SILO -> {
				double in = f.building().shape().distanceToEdge(x * 10.0 + 5, z * 10.0 + 5) / 10;
				BlockState steel = it.trapanimafia.world.Materiali.ACCIAIO_BIANCO.defaultBlockState();
				int top = GROUND + Math.max(6, Math.min(12, f.height()));
				set(x, GROUND, z, it.trapanimafia.world.Materiali.BATTUTO.defaultBlockState());
				fill(x, z, GROUND + 1, top, steel);
				if (in > 1.4) {
					set(x, top + 1, z, in > 2.6 ? steel : it.trapanimafia.world.Materiali.ACCIAIO_BIANCO_LASTRA.defaultBlockState());
				}
				return true;
			}
			case CONSTRUCTION -> {
				// the pillars and the floors of a house nobody has finished, the bricks of a storey, the irons that wait for the next one
				BlockState concrete = it.trapanimafia.world.Materiali.CEMENTO_VISTA.defaultBlockState();
				int storeys = 1 + Math.floorMod(f.building().osmRef(), 3) % 2;
				boolean pillar = Math.floorMod(x, 5) == 0 && Math.floorMod(z, 5) == 0 || f.wall() && f.corner();
				set(x, GROUND, z, concrete);
				for (int s = 0; s < storeys; s++) {
					int floor = GROUND + 4 * s;
					if (pillar) {
						fill(x, z, floor + 1, floor + 3, concrete);
					} else if (f.wall() && s == 0 && Math.floorMod(f.along(), 7) > 2) {
						fill(x, z, floor + 1, floor + 3, it.trapanimafia.world.Materiali.MATTONI_FORATI.defaultBlockState());
					}
					set(x, floor + 4, z, concrete);
				}
				if (pillar) {
					set(x, GROUND + 4 * storeys + 1, z, Blocks.IRON_BARS.defaultBlockState());
				}
				return true;
			}
			default -> {
				return false;
			}
		}
	}

	/** A column of a lake with its bottom that goes down from the shore, of a tank of the fields between its walls of concrete, of a pool with its rim. */
	private void basin(int x, int z, int i, AreaKind ak) {
		boolean rim = false;
		for (int d : new int[] {-1, 1, -W, W}) {
			int j = i + d;
			rim |= j >= 0 && j < W * W && area[j] != area[i];
		}
		if (ak == AreaKind.POOL) {
			set(x, GROUND - 2, z, it.trapanimafia.world.Colture.MOSAICO_PISCINA.defaultBlockState());
			if (rim) {
				fill(x, z, GROUND - 1, GROUND, it.trapanimafia.world.Materiali.COTTO.defaultBlockState());
			} else {
				set(x, GROUND - 1, z, WATER);
			}
			return;
		}
		if (ak == AreaKind.TANK) {
			BlockState concrete = it.trapanimafia.world.Materiali.CEMENTO_VISTA.defaultBlockState();
			fill(x, z, GROUND - 1, rim ? GROUND + 1 : GROUND - 1, concrete);
			if (!rim) {
				set(x, GROUND, z, WATER);
			}
			return;
		}
		double out = data.areas().get(area[i]).shape().distanceToEdge(x * 10.0 + 5, z * 10.0 + 5) / 10;
		int deep = 2 + (int) Math.min(9, out / 4);
		int h = CityHash.at(x, z, 0x560) % 10;
		fill(x, z, GROUND - deep - 2, GROUND - deep - 1, STONE);
		set(x, GROUND - deep, z, h < 4 ? Blocks.MUD.defaultBlockState() : h < 7 ? GRAVEL : Blocks.CLAY.defaultBlockState());
		fill(x, z, GROUND - deep + 1, GROUND - 1, WATER);
		if (deep == 2 && h < 4) {
			set(x, GROUND, z, it.trapanimafia.world.Colture.CANNA.defaultBlockState());
		}
	}

	private void buildingColumn(int x, int z, int i, int b) {
		Facade f = facade(x, z, i);
		Building bd = f.building();
		Palette p = f.palette();
		int top = f.top();
		int levels = f.levels();
		BuildingKind kind = bd.kind();

		if (bd.landmark() == CityEnums.Landmark.TORRE_DI_LIGNY) {
			ligny(x, z, f, p);
			return;
		}
		if (bd.landmark() == CityEnums.Landmark.MERCATO_PESCE && FishMarket.of(data) != null) {
			fishMarket(FishMarket.of(data), x, z, f, p);
			return;
		}
		if (kind == BuildingKind.ROOF) {
			set(x, GROUND, z, PAVED);
			if (f.wall() && Math.floorMod(x, 4) == 0 && Math.floorMod(z, 4) == 0) {
				fill(x, z, GROUND + 1, top - 1, POST);
			}
			set(x, top, z, Blocks.SMOOTH_STONE_SLAB.defaultBlockState());
			return;
		}
		if (kind == BuildingKind.SEPOLTURA) {
			sepoltura(x, z, b, f);
			return;
		}
		if (country != null && rural(x, z, i, b, f)) {
			return;
		}
		House house = house(b);
		if (house != null) {
			houseColumn(x, z, i, f, house);
			return;
		}

		// churches without a plan of their own, towers, castles
		it.trapanimafia.world.gen.interior.Chiesa church = f.religious() ? Houses.church(data, index, b) : null;
		boolean masonry = church == null ? f.wall() : !church.plot.room(x, z);
		Prospetto front = country == null || !f.religious() ? null : Prospetto.of(data, index, b);
		boolean fronted = front != null && masonry && front.covers(x, z);
		set(x, GROUND, z, masonry ? p.base() : p.floor());
		if (masonry) {
			boolean door = isDoor(f, x, z);
			for (int y = GROUND + 1; y <= top; y++) {
				int rel = y - GROUND;
				BlockState state = rel == 1 ? p.base() : p.wall();
				if (f.exterior() != null && (!f.corner() || door)) {
					// churches with their high windows, towers with their loopholes; the door of a lot that falls on a corner opens
					// onto the first free side, where CityTerrain sets the level (NC-10)
					int k = f.storey(rel), in = rel - f.floors()[k];
					if (door && rel <= 2) {
						state = door(f.exterior(), rel == 1);
					} else if (f.religious()) {
						if (rel >= Math.max(4, f.height() / 2) && rel < Math.max(4, f.height() / 2) + 3 && rel < f.height() && Math.floorMod(f.along() + f.phase(), 5) == 2) {
							state = GLASS;
						}
					} else if ((in == 2 || in == 3) && rel < f.height() && f.windowColumn()) {
						state = GLASS;
					}
				} else if (f.corner() && f.religious() && rel > 1 && (country == null || corner(f.building().shape(), x, z))) {
					state = p.trim();
				}
				if (fronted && !(door && rel <= 2)) {
					BlockState drawn = front.at(x, z, rel, p);
					state = drawn != null ? drawn : rel == 1 ? p.base() : p.wall();
				}
				set(x, y, z, church == null ? state : it.trapanimafia.world.MuroBlock.lined(state, church.lining(x, z)));
			}
		} else if (church == null) {
			boolean lamp = stairStep(f, x, z, i) < 0 && Math.floorMod(x + f.phase(), 6) == 3 && Math.floorMod(z, 6) == 3;
			for (int k = 0; k < levels; k++) {
				int ceiling = f.floorY(k + 1);
				if (k + 1 < levels) {
					set(x, ceiling, z, p.floor());
				}
				if (lamp && ceiling - 1 > f.floorY(k) + 1) {
					set(x, ceiling - 1, z, HANGING_LANTERN);
				}
			}
		}
		if (flat(f)) {
			set(x, top, z, masonry ? p.wall() : p.roof());
			if (masonry) {
				parapetOf(x, z, top, p, kind == BuildingKind.TOWER || kind == BuildingKind.FORTIFICATION || kind == BuildingKind.CASTLE);
			}
		} else {
			set(x, top, z, fronted ? p.trim() : masonry ? p.wall() : p.floor());
			roofOf(x, z, i, f, p, top);
		}
		if (front != null) {
			BlockState[] over = front.over(x, z, p);
			for (int y = 0; y < over.length; y++) {
				if (over[y] != null || front.tower(x, z)) {
					set(x, top + 1 + y, z, over[y] == null ? AIR : over[y]);
				}
			}
		}
		if (church != null && !masonry) {
			BlockState[] blocks = blocks(church.blocks, p);
			int column = church.plot.column(x, z);
			for (int y = 0; y < f.height() + (flat(f) ? 0 : 1); y++) {
				BlockState state = blocks[church.blocks.id(column, y)];
				if (state != null) {
					set(x, GROUND + y, z, state);
				}
			}
		}
		int step = masonry || church != null ? -1 : stairStep(f, x, z, i);
		if (step >= 0) {
			stairs(f, x, z, step);
		}
		passage(f, p, x, z, i, null);
	}

	/** Whether a column stands at a corner of an outline, and not only at one of the steps a slanting wall goes down by. */
	private static boolean corner(Polygon2 p, int x, int z) {
		int[] xs = p.ringX(0), zs = p.ringZ(0);
		for (int i = 0, n = xs.length; i < n; i++) {
			if (Math.abs(xs[i] - x * 10 - 5) <= 11 && Math.abs(zs[i] - z * 10 - 5) <= 11) {
				double ax = xs[i] - xs[(i + n - 1) % n], az = zs[i] - zs[(i + n - 1) % n], bx = xs[(i + 1) % n] - xs[i], bz = zs[(i + 1) % n] - zs[i];
				if (Math.abs(ax * bz - az * bx) > 0.5 * Math.hypot(ax, az) * Math.hypot(bx, bz)) {
					return true;
				}
			}
		}
		return false;
	}

	/** The parapet of a terrace: a wall at waist height under a coping as thick as a hand (AR-17), or the merlons of a tower. */
	private void parapetOf(int x, int z, int top, Palette p, boolean crenel) {
		if (!crenel || Math.floorMod(x + z, 2) == 0) {
			set(x, top + 1, z, p.wall());
		}
		BlockState coping = crenel ? null : state("trapani_mafia:copertina");
		if (coping != null) {
			set(x, top + 2, z, coping);
		}
	}

	/** A dome, or a roof of tiles with its chimneys, over the line of the eaves. */
	private void roofOf(int x, int z, int i, Facade f, Palette p, int top) {
		Building bd = f.building();
		if (country != null && Stili.dammuso(bd)) {
			// the white vault of a dammuso, low, that brings the rain to the cistern
			double in = bd.shape().distanceToEdge(x * 10.0 + 5, z * 10.0 + 5) / 10;
			int halves = (int) Math.round(3.4 * Math.sin(Math.PI / 2 * Math.min(1, in / 4)));
			for (int y = 1; y <= halves / 2; y++) {
				set(x, top + y, z, p.tiles());
			}
			if (halves % 2 == 1) {
				set(x, top + 1 + halves / 2, z, Blocks.SMOOTH_QUARTZ_SLAB.defaultBlockState());
			}
			return;
		}
		if (bd.roof() == RoofShape.DOME) {
			set(x, top + 1 + (int) Math.min(10, Math.floor(bd.shape().distanceToEdge(x * 10.0 + 5, z * 10.0 + 5) / 10.0)), z, p.tiles());
		} else {
			tiles(x, z, top, bd, p.tiles());
			chimney(f, p, x, z, i, top);
		}
	}

	/**
	 * A column of a house (TF-5, TF-24): a wall with what its front has drawn in it, plastered on the sides that look into a
	 * room; or a column of the rooms, from the floor below the street door to what stands on the terrace, as the plan of the
	 * inside has it.
	 */
	private void houseColumn(int x, int z, int i, Facade f, House house) {
		Palette p = f.palette();
		House.Part part = house.lot(f.lotIndex());
		Interior in = part.at(x, z);
		int top = f.top(), levels = f.levels();
		boolean flat = part.flat();
		if (in != null) {
			set(x, GROUND, z, p.floor());
			set(x, top, z, flat ? p.roof() : p.floor());
			if (!flat) {
				roofOf(x, z, i, f, p, top);
			} else if (f.building().lotEpoch(f.lotIndex()) == CityEnums.Epoch.WORKS && f.building().shape().areaSquareMetres() > 300 && Math.floorMod(x, 5) == 2 && Math.floorMod(z, 9) < 5 && f.building().shape().distanceToEdge(x * 10.0 + 5, z * 10.0 + 5) > 25) {
				BlockState dome = furniture("lucernario", Direction.NORTH); // rows of skylights over the works
				if (dome != null) {
					set(x, top + 1, z, dome);
				}
			}
			BlockState[] blocks = blocks(in.blocks, p);
			int column = in.column(x, z);
			for (int y = 0; y <= in.blocks.top; y++) {
				BlockState state = blocks[in.blocks.id(column, y)];
				if (state != null) {
					set(x, GROUND + y, z, state);
				}
			}
			passage(f, p, x, z, i, in);
			return;
		}
		boolean unfinished = unfinished(f.building(), f.lotIndex());
		set(x, GROUND, z, p.base());
		for (int rel = 1; rel <= f.height(); rel++) {
			BlockState state = rel == 1 ? p.base() : unfinished && rel > f.floors()[levels - 1] ? it.trapanimafia.world.Materiali.MATTONI_FORATI.defaultBlockState() : p.wall();
			String piece = house.wall(x, z, rel);
			if (piece != null) {
				BlockState drawn = worn(state(piece), p.wall());
				state = drawn == null ? state : drawn;
			} else if (rel == f.height()) {
				state = p.wall();
			}
			set(x, GROUND + rel, z, it.trapanimafia.world.MuroBlock.lined(state, part.lining(x, z, rel)));
		}
		if (!flat) {
			roofOf(x, z, i, f, p, top);
		} else if (unfinished) {
			// no parapet yet: the stubs of the pillars that wait for another storey, every four blocks along the wall
			BlockState bars = Math.floorMod(f.exterior() != null && f.exterior().getAxis() == Direction.Axis.X ? z : x, 4) == 0 ? furniture("ferri_attesa", Direction.NORTH) : null;
			if (bars != null) {
				set(x, top + 1, z, bars);
			}
		} else {
			parapetOf(x, z, top, p, false);
		}
		// the cabin of the stairs may stand on the wall
		for (Interior wing : part.inside()) {
			int column = wing.column(x, z);
			for (int y = f.height() + 1; y <= wing.blocks.top; y++) {
				BlockState state = blocks(wing.blocks, p)[wing.blocks.id(column, y)];
				if (state != null) {
					set(x, GROUND + y, z, state);
				}
			}
		}
		passage(f, p, x, z, i, null);
	}

	/** The blocks a plan names, by their number in it, with the stuffs of the house in the place of those marked so. */
	private final java.util.Map<it.trapanimafia.world.gen.interior.Voxels, BlockState[]> blocksOf = new java.util.IdentityHashMap<>();

	private BlockState[] blocks(it.trapanimafia.world.gen.interior.Voxels in, Palette p) {
		return blocksOf.computeIfAbsent(in, k -> {
			List<String> names = in.names();
			BlockState[] out = new BlockState[names.size()];
			for (int n = 1; n < out.length; n++) {
				String name = names.get(n);
				out[n] = switch (name) {
					case "@wall" -> p.wall();
					case "@roof" -> p.roof();
					case "@trim" -> p.trim();
					case "@roof_thin" -> thinRoof(p.roof(), false);
					case "@roof_lamp" -> thinRoof(p.roof(), true);
					default -> state(name);
				};
			}
			return out;
		});
	}

	/** The terrace over a low storey, half as thick, with a lamp set into its plaster or without. */
	private static BlockState thinRoof(BlockState roof, boolean lamp) {
		Block slab = roof.is(it.trapanimafia.world.Materiali.TERRAZZA_COTTO) ? it.trapanimafia.world.Materiali.TERRAZZA_COTTO_LASTRA
				: roof.is(it.trapanimafia.world.Materiali.TERRAZZA_GUAINA) ? it.trapanimafia.world.Materiali.TERRAZZA_GUAINA_LASTRA : null;
		if (slab == null) {
			return roof;
		}
		return slab.defaultBlockState().setValue(net.minecraft.world.level.block.SlabBlock.TYPE, net.minecraft.world.level.block.state.properties.SlabType.TOP)
				.setValue(it.trapanimafia.world.PavimentoBlock.Lastra.LUCE, lamp);
	}

	/** Whether a building has a terrace instead of a roof of tiles: the little rooms down in the city, not the low houses of Erice. */
	private static boolean flat(Facade f) {
		RoofShape roof = f.building().roof();
		if (Stili.dammuso(f.building())) {
			return false;
		}
		return roof == RoofShape.FLAT || roof == RoofShape.NONE || f.height() < 4 || f.height() < 6 && f.palette().tiles().getBlock() != it.trapanimafia.world.Materiali.COPPI_VECCHI;
	}

	/** How steep the roofs of tiles are: half a block up for each step in, and never higher than this many half blocks. */
	private static final int ROOF_HALVES = 8;

	/**
	 * A roof of round tiles (AR-16) over a building: it rises half a block for each block from the eaves, whole blocks and
	 * half slabs in turn, so that it is a slope and not a flight of steps; the channels run the way the rain goes down.
	 */
	private void tiles(int x, int z, int top, Building bd, BlockState tiles) {
		Polygon2 shape = bd.shape();
		double px = x * 10.0 + 5, pz = z * 10.0 + 5, d = shape.distanceToEdge(px, pz) / 10.0;
		int halves = 1 + (int) Math.min(ROOF_HALVES, Math.floor(d));
		if (!(tiles.getBlock() instanceof it.trapanimafia.world.CoppiBlock)) {
			set(x, top + 1 + halves / 2, z, tiles); // a ruin, with the stones that are left of its roof
			return;
		}
		double alongX = Math.abs(shape.distanceToEdge(px + 10, pz) - shape.distanceToEdge(px - 10, pz));
		double alongZ = Math.abs(shape.distanceToEdge(px, pz + 10) - shape.distanceToEdge(px, pz - 10));
		Direction.Axis axis = alongX > alongZ ? Direction.Axis.X : Direction.Axis.Z;
		boolean old = tiles.getBlock() == it.trapanimafia.world.Materiali.COPPI_VECCHI;
		BlockState slab = (old ? it.trapanimafia.world.Materiali.COPPI_VECCHI_LASTRA : it.trapanimafia.world.Materiali.COPPI_LASTRA).defaultBlockState();
		BlockState state = halves % 2 != 0 ? slab : tiles;
		set(x, top + (halves + 1) / 2, z, state.setValue(it.trapanimafia.world.CoppiBlock.AXIS, axis));
	}

	/** The chimney of the houses of Erice, on two roofs in three: a little pillar of its stone, half way up the slope. */
	private void chimney(Facade f, Palette p, int x, int z, int i, int top) {
		if (!erice(i) || f.religious() || f.lot().style() % 3 == 0) {
			return;
		}
		int sx = Math.floorDiv(f.lot().seedXDm(), 10) + 1, sz = Math.floorDiv(f.lot().seedZDm(), 10) - 1;
		if (x == sx && z == sz && !f.wall()) {
			double d = f.building().shape().distanceToEdge(x * 10.0 + 5, z * 10.0 + 5) / 10.0;
			int y = top + (int) (2 + Math.min(ROOF_HALVES, Math.floor(d))) / 2;
			fill(x, z, y, y + 2, it.trapanimafia.world.Materiali.PIETRA_ERICE.defaultBlockState());
			set(x, y + 3, z, it.trapanimafia.world.Materiali.PIETRA_ERICE_LASTRA.defaultBlockState());
		}
	}

	/** The half width of an archway, in blocks: a way through a building is three blocks wide at most. */
	private static final double PASSAGE_HALF = 1.5;

	/** Whether column i is under the archway of a way through a building (FLAG_PASSAGE). */
	private boolean archway(int i) {
		return archRoad[i] >= 0 && archDist[i] <= PASSAGE_HALF;
	}

	/**
	 * A way through a building (FLAG_PASSAGE, the archways of Erice and of the old town): the ground storey of its
	 * columns is opened three blocks high and paved like the street, under the first floor (or the wall of the front,
	 * as the arch), a lantern hanging here and there; the inner columns of the same building beside it get a wall on
	 * the ground storey, so that its rooms do not open onto the passage.
	 */
	private void passage(Facade f, Palette p, int x, int z, int i, Interior in) {
		if (archway(i)) {
			Road rd = data.roads().get(archRoad[i]);
			BlockState paving = surface(x, z, i, rd, area[i] >= 0 ? data.areas().get(area[i]).kind() : null);
			// the way goes on as the street does, up or down, and not at the level of the house over it
			int over = f.floors()[1], step = Math.clamp(passo(i), -3, Math.max(0, over - 3)), top = step <= 0 ? Math.max(2, Math.min(3, over - 1)) : Math.max(step + 2, Math.min(step + 3, over - 1));
			for (int y = Math.min(0, step); y <= step; y++) {
				set(x, GROUND + y, z, paving);
			}
			set(x, GROUND + step, z, paving);
			for (int y = step + 1; y <= top; y++) {
				set(x, GROUND + y, z, AIR);
			}
			gradino(rd, x, z, i, step, paving);
			int spring = Math.max(3, step + 3);
			if (over > spring) {
				BlockState springing = volta(i);
				if (springing != null) {
					set(x, GROUND + spring, z, springing);
				} else if (Math.floorMod(x * 3 + z * 5, 7) == 0) {
					set(x, GROUND + spring, z, HANGING_LANTERN);
				}
			}
			return;
		}
		if (in == null ? f.wall() || stairStep(f, x, z, i) >= 0 : in.storey0(x, z)) {
			return;
		}
		int dx = i % W, dz = i / W;
		for (Direction d : SIDES) {
			int nx = dx + d.getStepX(), nz = dz + d.getStepZ();
			if (nx >= 0 && nz >= 0 && nx < W && nz < W && building[nz * W + nx] == building[i] && archway(nz * W + nx)) {
				for (int y = GROUND + 1; y < GROUND + Math.max(4, f.floors()[1]); y++) {
					set(x, y, z, p.wall());
				}
				return;
			}
		}
	}

	/** How much higher or lower than the ground floor of its building the way in a column goes: the level of the street it belongs to, as {@link StreetLevels} has it outside. */
	private int passo(int i) {
		int r = archRoad[i], x = gx + i % W, z = gz + i / W;
		StreetLevels.Pick pick = new StreetLevels.Pick();
		for (int s = 1; s < data.roads().get(r).line().size(); s++) {
			StreetLevels.consider(data, r, s, x, z, true, pick);
		}
		return pick.road() < 0 && pick.pavementOf() < 0 ? 0 : StreetLevels.level(data, pick, x, z, true) - GROUND - lift[i];
	}

	/** Where the way under a house climbs a block, half a step before it: a stair where the map has stairs. */
	private void gradino(Road rd, int x, int z, int i, int step, BlockState paving) {
		int here = lift[i] + step;
		for (Direction d : SIDES) {
			int j = i + d.getStepX() + d.getStepZ() * W;
			if (j < 0 || j >= W * W || Math.abs(j % W - i % W) > 1) {
				continue;
			}
			boolean up = building[j] < 0 ? land[j] && lift[j] == here + 1 : archway(j) && lift[j] + passo(j) == here + 1;
			if (!up) {
				continue;
			}
			BlockState half = rd.kind() == RoadKind.STEPS ? (paving.getBlock() == it.trapanimafia.world.Materiali.CIOTTOLI ? Blocks.COBBLESTONE_STAIRS : Blocks.POLISHED_ANDESITE_STAIRS).defaultBlockState()
					.setValue(StairBlock.FACING, d) : stepSlabMap().get(paving.getBlock());
			if (half != null) {
				set(x, GROUND + step + 1, z, half);
			}
			return;
		}
	}

	/** The palaces whose portal is known, and by which of their doors it stands ([TF-8]): the building, its lot, the piece. */
	private record Portale(long osm, int lot, String piece) {
	}

	private static final List<Portale> PORTALI = List.of(new Portale(-19971657L, 0, "portale_fontana"), new Portale(-20289569L, 2, "portale_staiti"), new Portale(-20289569L, 3, "portale_staiti"),
			new Portale(-19931067L, 0, "portale_catalano"));

	/** The portals of the known palaces on their walls, at the angle the walls have; the block that keeps one hangs over the door. */
	private void portali() {
		if (!data.city()) {
			return;
		}
		for (int b : index.buildings(x0 - 4, z0 - 4, x0 + 19, z0 + 19)) {
			long osm = data.buildings().get(b).osmRef();
			for (Portale p : PORTALI) {
				House h = p.osm == osm ? house(b) : null;
				Fronts.Front front = h == null ? null : h.fronts.all.stream().filter(f -> f.lot == p.lot && f.door >= 0).findFirst().orElse(null);
				if (front == null) {
					continue;
				}
				// the middle of the great door: between its column and the next one, where the leaves are two
				Fronts.Side side = front.side;
				int next = front.door + (side == Fronts.Side.NORTH || side == Fronts.Side.EAST ? 1 : -1);
				double at = front.level(front.door, next) ? Math.max(front.door, next) : front.door + 0.5;
				double[] plane = front.piano(at, 2.6);
				double x = side.alongX() ? front.from + at : plane[0], z = side.alongX() ? plane[0] : front.from + at, out = side.dx + side.dz;
				double nx = side.alongX() ? -plane[1] * out : out, nz = side.alongX() ? out : -plane[1] * out, len = Math.hypot(nx, nz);
				int bx = (int) Math.floor(x + nx / len * 0.45), bz = (int) Math.floor(z + nz / len * 0.45);
				BlockState piece = inChunk(bx, bz) ? furniture(p.piece, Direction.byName(side.id)) : null;
				if (piece == null) {
					continue;
				}
				int level = it.trapanimafia.world.CityTerrain.lotY(data, index, b, p.lot), y = level + 5;
				while (y < level + 8 && !getRaw(bx, y, bz).isAir() && !getRaw(bx, y, bz).is(it.trapanimafia.world.Materiali.CUNEO)) {
					y++;
				}
				setRaw(bx, y, bz, piece);
				CompoundTag tag = new CompoundTag();
				tag.putString("id", "trapani_mafia:statua");
				tag.putInt("x", bx);
				tag.putInt("y", y);
				tag.putInt("z", bz);
				tag.putFloat("gradi", (float) Math.toDegrees(Math.atan2(-nx, -nz)));
				tag.putFloat("dx", (float) (x - bx));
				tag.putFloat("dy", level + 1 - y);
				tag.putFloat("dz", (float) (z - bz));
				content(tag);
			}
		}
	}

	/** The springing of the vault over a column of an archway that has the wall on one side, or on two that meet; null under the middle of the vault, and where the way is one block wide. */
	private BlockState volta(int i) {
		int dx = i % W, dz = i / W, sides = 0;
		Direction first = null, second = null;
		for (Direction d : SIDES) {
			int nx = dx + d.getStepX(), nz = dz + d.getStepZ();
			if (nx < 0 || nz < 0 || nx >= W || nz >= W || building[nz * W + nx] < 0 || archway(nz * W + nx)) {
				continue;
			}
			sides++;
			second = first;
			first = d;
		}
		if (sides == 0 || sides > 2 || sides == 2 && first == second.getOpposite()) {
			return null;
		}
		BlockState s = (erice(i) ? it.trapanimafia.world.Materiali.VOLTA_ERICE : it.trapanimafia.world.Materiali.VOLTA_TUFO).defaultBlockState().setValue(StairBlock.HALF, net.minecraft.world.level.block.state.properties.Half.TOP)
				.setValue(StairBlock.FACING, first);
		if (sides == 2) { // where two walls meet: the groin, on the left of the first or on its right
			s = s.setValue(StairBlock.SHAPE, second == first.getCounterClockWise() ? net.minecraft.world.level.block.state.properties.StairsShape.INNER_LEFT : net.minecraft.world.level.block.state.properties.StairsShape.INNER_RIGHT);
		}
		return s;
	}

	/**
	 * The fronts that run askew climb the grid in steps: in the notch of each step a wedge of the wall's own stuff ({@link it.trapanimafia.world.CuneoBlock}) brings the wall up to the line of the house, so
	 * that the front is one plane (TF-6). Not where something opens, hangs or stands before the wall: there it stays a niche. The very last thing, when all the rest is in its place.
	 */
	private void cunei() {
		for (int dz = 1; dz < W - 1; dz++) {
			for (int dx = 1; dx < W - 1; dx++) {
				int i = dz * W + dx;
				if (building[i] < 0 || !land[i] || plan[i] != null) {
					continue;
				}
				House dressed = house(building[i]);
				if (dressed == null) {
					continue;
				}
				int x = gx + dx, z = gz + dz, top = 0;
				Facade plain = null;
				for (Fronts.Side side : SIDES_OF_FRONTS) {
					Fronts.Front front = dressed.fronts.at(x, z, side);
					int ox = x + side.dx, oz = z + side.dz;
					if (front == null || !inChunk(ox, oz) || building[(oz - gz) * W + ox - gx] >= 0) {
						continue;
					}
					Fronts.Front.Cuneo k = front.cuneo(front.column(x, z));
					if (k == null) {
						continue;
					}
					liftOverride = lift[i];
					top = top == 0 ? dressed.top(x, z) : top;
					// where one walks there must be room to go by, for the people too: in a lane less than four blocks wide only over their heads
					boolean narrow = false;
					for (int far = 1; far <= 3 && !narrow; far++) {
						int fx = dx + side.dx * (1 + far), fz = dz + side.dz * (1 + far);
						narrow = fx >= 0 && fz >= 0 && fx < W && fz < W && building[fz * W + fx] >= 0;
					}
					boolean filled = !narrow && !archway(i);
					for (int y = filled ? 1 : 4; y <= top; y++) {
						if (!get(ox, GROUND + y, oz).isAir()) {
							filled = filled && y > 1; // a step before a door keeps its headroom
							continue;
						}
						if (!filled && y < 4) {
							continue; // over a door, or over a step
						}
						// what the wall is made of there: as it has been laid, or as the chunk beside will lay it
						String piece = inChunk(x, z) ? null : dressed.wall(x, z, y);
						BlockState wall;
						if (inChunk(x, z)) {
							wall = get(x, GROUND + y, z);
						} else if (piece != null) {
							wall = state(piece);
						} else {
							plain = plain == null ? facade(x, z, i) : plain;
							wall = y == 1 ? plain.palette().base() : y > plain.floors()[plain.levels() - 1] && y < plain.height() && unfinished(plain.building(), plain.lotIndex()) ? null : plain.palette().wall();
						}
						var stuff = wall == null || !wall.canOcclude() ? null : it.trapanimafia.world.RivestimentoBlock.Muro.of(wall.getBlock());
						filled = stuff != null;
						if (stuff != null) {
							set(ox, GROUND + y, oz, it.trapanimafia.world.Materiali.CUNEO.defaultBlockState().setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, Direction.byName(side.id))
									.setValue(it.trapanimafia.world.CuneoBlock.MURO, stuff).setValue(it.trapanimafia.world.CuneoBlock.FORMA, it.trapanimafia.world.CuneoBlock.forma(k.lungo(), k.quale()))
									.setValue(it.trapanimafia.world.CuneoBlock.SPECCHIO, k.specchio()));
						}
					}
					liftOverride = NO_LIFT;
				}
			}
		}
	}

	// ------------------------------------------------------------------ staircases

	/** Facing of the four steps of a 2x2 spiral: each step faces the direction of travel into its column. */
	private static final Direction[] STEP_FACING = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};

	/**
	 * Step (0..3) of this column in its lot's 2x2 spiral staircase, or -1. The shaft starts two (or three) blocks
	 * inside the lot's door, towards the middle of the lot, and is used only when its four columns are interior
	 * columns of the lot. Every column that could belong to a shaft sees the whole shaft and its neighbours within
	 * the classification margin, so neighbouring chunks always agree.
	 */
	private int stairStep(Facade f, int x, int z, int i) {
		Lot l = f.lot();
		if (l.doorX() == Integer.MIN_VALUE || Math.abs(x - l.doorX()) > 5 || Math.abs(z - l.doorZ()) > 5) {
			return -1;
		}
		int[] shaft = shaft(f, i);
		if (shaft == null) {
			return -1;
		}
		int minX = shaft[0], minZ = shaft[1];
		if (x < minX || x > minX + 1 || z < minZ || z > minZ + 1) {
			return -1;
		}
		int cx = x - minX, cz = z - minZ;
		return cz == 0 ? (cx == 0 ? 0 : 1) : (cx == 1 ? 2 : 3);
	}

	/**
	 * The north-west column of the lot's spiral staircase, as seen from column i of the same lot, or null if the lot
	 * has none: two (or three) blocks inside the door, towards the middle of the lot.
	 */
	private int[] shaft(Facade f, int i) {
		Lot l = f.lot();
		if (l.doorX() == Integer.MIN_VALUE || f.levels() < 2 || f.religious() || f.monument()) {
			return null;
		}
		int ddx = Math.floorDiv(l.seedXDm(), 10) - l.doorX(), ddz = Math.floorDiv(l.seedZDm(), 10) - l.doorZ();
		int ix = 0, iz = 0;
		if (Math.abs(ddx) >= Math.abs(ddz)) {
			ix = Integer.signum(ddx);
		} else {
			iz = Integer.signum(ddz);
		}
		if (ix == 0 && iz == 0) {
			return null;
		}
		for (int depth = 2; depth <= 3; depth++) {
			int ax = l.doorX() + ix * depth, az = l.doorZ() + iz * depth;
			int bx = ax + (ix != 0 ? ix : 1), bz = az + (iz != 0 ? iz : 1);
			int minX = Math.min(ax, bx), minZ = Math.min(az, bz);
			if (shaftOk(minX, minZ, i)) {
				return new int[] {minX, minZ};
			}
		}
		return null;
	}

	/**
	 * Whether a lot waits for its last storey (docs/studi/TRAPANI_FEDELTA_VISIVA.md, the houses their owners built a bit at a
	 * time): one low house in nine of the new villages, its upper walls of bare hollow bricks and the iron bars of its pillars
	 * in the air.
	 */
	static boolean unfinished(Building b, int lot) {
		return ProfiliQuartiere.unfinished(b, lot);
	}

	/** Whether the column at x, z (inside the classification window) is of the same building and lot as column i. */
	private boolean sameLot(int x, int z, int i) {
		int wx = x - gx, wz = z - gz;
		if (wx < 0 || wz < 0 || wx >= W || wz >= W) {
			return false;
		}
		int j = wz * W + wx;
		return building[j] == building[i] && lot[j] == lot[i];
	}

	/** The four columns of a candidate shaft, and their neighbours, belong to the same lot as column i. */
	private boolean shaftOk(int minX, int minZ, int i) {
		for (int dz = 0; dz <= 1; dz++) {
			for (int dx = 0; dx <= 1; dx++) {
				int wx = minX + dx - gx, wz = minZ + dz - gz;
				if (wx < 1 || wz < 1 || wx >= W - 1 || wz >= W - 1) {
					return false;
				}
				int j = wz * W + wx;
				if (building[j] != building[i] || lot[j] != lot[i]) {
					return false;
				}
				for (Direction d : SIDES) {
					int n = (wz + d.getStepZ()) * W + wx + d.getStepX();
					if (building[n] != building[i] || lot[n] != lot[i]) {
						return false;
					}
				}
			}
		}
		return true;
	}

	/** One column of the spiral of a tower: it climbs a block a step, four steps a turn; the stairwell is open through every floor. */
	private void stairs(Facade f, int x, int z, int step) {
		BlockState stair = Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, STEP_FACING[step]);
		for (int k = 1; k < f.levels(); k++) {
			set(x, f.floorY(k), z, AIR);
		}
		for (int m = step; m < f.floors()[f.levels() - 1]; m += 4) {
			set(x, GROUND + 1 + m, z, stair);
		}
	}

	private static BlockState door(Direction facing, boolean lower) {
		return Blocks.SPRUCE_DOOR.defaultBlockState()
				.setValue(DoorBlock.FACING, facing)
				.setValue(DoorBlock.HALF, lower ? DoubleBlockHalf.LOWER : DoubleBlockHalf.UPPER);
	}

	// ------------------------------------------------------------------ decorations (may span chunk borders)

	// ------------------------------------------------------------------ traffic lights
	/**
	 * The paint of the streets (ST-06, Righe): lines between the lanes, stalls, zebra crossings, the line before the lights, each a layer
	 * on the asphalt where nothing else stands.
	 */
	private void paint() {
		for (it.trapanimafia.world.signals.Righe.Piece p : it.trapanimafia.world.signals.Righe.in(data, index, x0, z0, x0 + 15, z0 + 15)) {
			int i = (p.z() - gz) * W + p.x() - gx;
			if (!land[i] || building[i] >= 0 || !carPark(i) && (road[i] < 0 || !data.roads().get(road[i]).kind().carriesCars()) || !get(p.x(), GROUND + 1, p.z()).isAir() || !it.trapanimafia.world.Materiali.asphalted(get(p.x(), GROUND, p.z()))) {
				continue;
			}
			set(p.x(), GROUND + 1, p.z(), it.trapanimafia.world.Materiali.painted(p));
		}
	}

	/**
	 * The kerb ramps of the zebra crossings (phase 19 [UL-39]): at both ends of the stripes the kerb comes down to the carriageway, laid with the yellow tactile
	 * paving of the warning, and a strip of it on the pavement behind, so that a wheelchair, a pram, a stick find the way across.
	 */
	private void ramps() {
		for (it.trapanimafia.world.signals.Crossings.Crossing c : it.trapanimafia.world.signals.Crossings.of(data, index)) {
			if (!it.trapanimafia.world.signals.Crossings.touches(c, x0 - 2, z0 - 2, x0 + 17, z0 + 17)) {
				continue;
			}
			for (int x = x0; x <= x0 + 15; x++) {
				for (int z = z0; z <= z0 + 15; z++) {
					double px = x + 0.5 - c.x(), pz = z + 0.5 - c.z();
					double along = px * c.axisX() + pz * c.axisZ(), lateral = Math.abs(-px * c.axisZ() + pz * c.axisX());
					if (Math.abs(along) > it.trapanimafia.world.signals.Crossings.HALF_LENGTH || lateral < c.halfWidth() - 0.5 || lateral > c.halfWidth() + 1.7) {
						continue;
					}
					BlockState ground = get(x, GROUND, z);
					boolean kerb = ground.is(it.trapanimafia.world.Materiali.CORDOLO);
					boolean pavement = ground.is(it.trapanimafia.world.Materiali.MARCIAPIEDE) || ground.is(it.trapanimafia.world.Materiali.LASTRE_GRIGIE)
							|| ground.is(it.trapanimafia.world.Materiali.BASOLE) || ground.is(it.trapanimafia.world.Materiali.BASOLE_DIAGONALE);
					if ((kerb || pavement && !it.trapanimafia.world.StradaBlock.low(ground)) && get(x, GROUND + 1, z).isAir()) {
						set(x, GROUND, z, it.trapanimafia.world.StradaBlock.at(it.trapanimafia.world.Materiali.PAVIMENTO_TATTILE.defaultBlockState(),
								kerb ? it.trapanimafia.world.StradaBlock.LOW : it.trapanimafia.world.StradaBlock.WHOLE));
					}
				}
			}
		}
	}

	/** Puts up a piece of one column, its parts one over the other, where all its cells are free and it has ground to stand on. */
	private boolean post(String piece, Direction facing, String more, int x, int z, int parts) {
		if (!inChunk(x, z) || get(x, GROUND, z).isAir() || !get(x, GROUND, z).getFluidState().isEmpty()) {
			return false;
		}
		for (int y = 1; y <= parts; y++) {
			if (!get(x, GROUND + y, z).isAir()) {
				return false;
			}
		}
		for (int k = 0; k < parts; k++) {
			BlockState state = state("trapani_mafia:" + piece + "[facing=" + facing.getSerializedName() + more + (parts > 1 ? ",part=" + k : "") + "]");
			if (state == null) {
				return false;
			}
			set(x, GROUND + 1 + k, z, state);
		}
		raise(x, z);
		posts.add((long) x << 32 | z & 0xFFFFFFFFL);
		return true;
	}

	/** The columns with a pole of the street: what hangs on the wall beside leaves them alone. */
	private final java.util.Set<Long> posts = new java.util.HashSet<>();

	/**
	 * The traffic lights at the real OpenStreetMap positions (E-43), each looking at those it stops; dark until somebody is near
	 * and the vehicles feature gives them their phase.
	 */
	private void trafficLights() {
		for (SignalPlan.Signal s : SignalPlan.of(data, index)) {
			Direction facing = Direction.getApproximateNearest(-s.headX(), 0, -s.headZ());
			if (!overhead(s, facing)) {
				post("semaforo", facing, ",luce=spento", s.poleX(), s.poleZ(), 3);
			}
		}
	}

	/** The light with its arm over the carriageway (Via Fardella), where the street is wide and nothing is in the way; every chunk draws its part. */
	private boolean overhead(SignalPlan.Signal s, Direction facing) {
		Road street = SignalPlan.street(data, index, s);
		int x = s.poleX(), z = s.poleZ(), level = liftIn(x, z);
		if (street == null || street.widthDm() < 74 || level == NO_LIFT) {
			return false;
		}
		// nothing on the way of the arm: seen from the data, so that the chunks agree
		Direction over = facing.getClockWise();
		for (int k = 0; k <= 3; k++) {
			int ax = x + over.getStepX() * k, az = z + over.getStepZ() * k;
			if (it.trapanimafia.world.CityTerrain.built(data, index, ax, az) || index.trees(ax, az, ax, az).length > 0 && nearMappedTree(ax, az)) {
				return false;
			}
		}
		java.util.Map<net.minecraft.core.BlockPos, BlockState> cells = new it.trapanimafia.world.live.Pieces().add("semaforo_sbraccio", x, GROUND + 1, z, facing.get2DDataValue() + 2 & 3).blocks();
		if (cells.isEmpty()) {
			return false;
		}
		liftOverride = level;
		cells.forEach((at, state) -> {
			if (inChunk(at.getX(), at.getZ()) && get(at.getX(), at.getY(), at.getZ()).isAir()) {
				set(at.getX(), at.getY(), at.getZ(), state);
			}
		});
		liftOverride = NO_LIFT;
		posts.add((long) x << 32 | z & 0xFFFFFFFFL);
		return true;
	}

	// ------------------------------------------------------------------ benches

	/**
	 * Benches at the real benches of OpenStreetMap, facing the street: the bench of the Villa of the furniture (made in
	 * Blockbench), the one of sandstone on the sea walls; without the furniture, two dark oak seats with trapdoor armrests.
	 */
	private void benches() {
		for (it.trapanimafia.world.signals.Benches.Bench b : it.trapanimafia.world.signals.Benches.of(data, index)) {
			if (b.ax() < x0 - 3 || b.ax() > x0 + 18 || b.az() < z0 - 3 || b.az() > z0 + 18) {
				continue;
			}
			int ux = b.axisX(), uz = b.axisZ();
			Direction front = Direction.getApproximateNearest(b.fx(), 0, b.fz());
			// the bench of the Villa of the furniture, green cast iron and chestnut, its two halves on the two seats:
			// part 1 lies to the right of whoever sits (clockwise of the facing)
			BlockState villa = furniture(b.stone() ? "panchina_pietra" : "panchina_villa", front);
			// on the real terrain the two seats can stand a block apart: the bench in one piece needs them level
			boolean level = liftOf(b.ax(), b.az()) == liftOf(b.bx(), b.bz());
			if (level && villa != null && villa.getBlock().getStateDefinition().getProperty("part") instanceof IntegerProperty part) {
				Direction right = front.getClockWise();
				boolean aFirst = b.bx() - b.ax() == right.getStepX() && b.bz() - b.az() == right.getStepZ();
				benchCell(b.ax(), b.az(), villa.setValue(part, aFirst ? 0 : 1));
				benchCell(b.bx(), b.bz(), villa.setValue(part, aFirst ? 1 : 0));
				continue;
			}
			BlockState seat = Blocks.DARK_OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, front.getOpposite());
			benchCell(b.ax(), b.az(), seat);
			benchCell(b.bx(), b.bz(), seat);
			// an open trapdoor shows its panel on the side opposite to its facing: here, against the seats
			Direction outA = Direction.getApproximateNearest(-ux, 0, -uz);
			BlockState arm = Blocks.DARK_OAK_TRAPDOOR.defaultBlockState().setValue(net.minecraft.world.level.block.TrapDoorBlock.OPEN, true);
			benchCell(b.ax() - ux, b.az() - uz, arm.setValue(net.minecraft.world.level.block.TrapDoorBlock.FACING, outA));
			benchCell(b.bx() + ux, b.bz() + uz, arm.setValue(net.minecraft.world.level.block.TrapDoorBlock.FACING, outA.getOpposite()));
		}
	}

	private void benchCell(int x, int z, BlockState state) {
		if (!inChunk(x, z) || !get(x, GROUND + 1, z).isAir() || get(x, GROUND, z).isAir() || !get(x, GROUND, z).getFluidState().isEmpty()) {
			return;
		}
		set(x, GROUND + 1, z, state);
	}

	// ------------------------------------------------------------------ the salt pans

	/**
	 * A column of the salt pans (TF-22, SaltPans): on the embankments packed earth a block above the water, edged with squared
	 * blocks of tufa where it meets it, cut now and then by a sluice (SaltWorks), walked along by the salt makers; in the
	 * basins forty centimetres of water, as deep as they are, on the silt (the cold ones), on a bottom that shows pink
	 * (concentration) or on the salt (the caselle with their brine), the white crust of salt at the level of the water, with
	 * its little piles where it is being harvested, or the cracked clay of a basin left to dry.
	 */
	private void saltPond(int x, int z, SaltPans.Cell cell) {
		SaltWorks works = SaltPans.of(data).works(data);
		BlockState salt = it.trapanimafia.world.Materiali.SALE.defaultBlockState(), clay = Blocks.CLAY.defaultBlockState();
		set(x, GROUND - 3, z, clay);
		int h = CityHash.at(x, z, 0x5A1);
		if (cell.bank()) {
			SaltWorks.Sluice sluice = works.channel(x, z);
			if (sluice != null) {
				channel(x, z, sluice);
				return;
			}
			boolean shore = wet(x - 1, z) || wet(x + 1, z) || wet(x, z - 1) || wet(x, z + 1);
			set(x, GROUND - 2, z, shore ? calcarenite : DIRT);
			set(x, GROUND - 1, z, shore ? h % 3 == 0 ? calcarenite : it.trapanimafia.world.Materiali.TUFO.defaultBlockState() : DIRT);
			boolean grown = !shore && h % 19 == 0;
			set(x, GROUND, z, shore ? h % 6 == 0 ? calcarenite : it.trapanimafia.world.Materiali.TUFO.defaultBlockState()
					: grown || h % 6 == 0 ? COARSE : Blocks.DIRT_PATH.defaultBlockState());
			if (grown) {
				// the glasswort and the dry grass of the embankments
				set(x, GROUND + 1, z, (h % 4 == 0 ? Blocks.BUSH : h % 4 == 1 ? Blocks.TALL_DRY_GRASS : Blocks.SHORT_DRY_GRASS).defaultBlockState());
			}
			return;
		}
		switch (cell.pan().kind()) {
			case EVAPORATION -> {
				set(x, GROUND - 2, z, clay);
				set(x, GROUND - 1, z, shallow(it.trapanimafia.world.Materiali.FANGO_SALINA_LASTRA));
			}
			case CONCENTRATION -> {
				set(x, GROUND - 2, z, clay);
				set(x, GROUND - 1, z, shallow(h % 11 == 0 ? it.trapanimafia.world.Materiali.FANGO_SALINA_LASTRA : it.trapanimafia.world.Materiali.FANGO_ROSA_LASTRA));
			}
			case BRINE -> {
				set(x, GROUND - 2, z, salt);
				set(x, GROUND - 1, z, shallow(it.trapanimafia.world.Materiali.SALE_LASTRA));
			}
			case CRUST -> {
				set(x, GROUND - 2, z, salt);
				set(x, GROUND - 1, z, CityHash.at(x, z, 0x5A2) % 9 == 0 ? Blocks.CALCITE.defaultBlockState() : salt);
			}
			case DRY -> {
				set(x, GROUND - 2, z, clay);
				set(x, GROUND - 1, z, h % 7 == 0 ? Blocks.CALCITE.defaultBlockState() : h % 5 == 0 ? clay : Blocks.PACKED_MUD.defaultBlockState());
			}
		}
	}

	/** Water up to one's calf over a bottom: the half slab of it, under water. */
	private static BlockState shallow(net.minecraft.world.level.block.Block bottom) {
		return bottom.defaultBlockState().setValue(net.minecraft.world.level.block.SlabBlock.WATERLOGGED, true);
	}

	/** The channel of a sluice through an embankment: the water between two faces of rock, the gate, a slab of tufa to cross on. */
	private void channel(int x, int z, SaltWorks.Sluice sluice) {
		set(x, GROUND - 2, z, calcarenite);
		set(x, GROUND - 1, z, WATER);
		int step = sluice.step(x, z);
		if (step == sluice.gate()) {
			BlockState gate = furniture("paratoia", sluice.dx() != 0 ? Direction.EAST : Direction.NORTH);
			if (gate != null) {
				set(x, GROUND, z, gate);
			}
		} else if (step == sluice.gate() + 1) {
			set(x, GROUND, z, it.trapanimafia.world.Materiali.TUFO_LASTRA.defaultBlockState()
					.setValue(net.minecraft.world.level.block.SlabBlock.TYPE, net.minecraft.world.level.block.state.properties.SlabType.TOP));
		}
	}

	/** Whether column (x, z) is under the water or the salt of a basin, or in the channel of a sluice. */
	private boolean wet(int x, int z) {
		SaltPans pans = SaltPans.of(data);
		SaltPans.Cell c = pans.at(x, z);
		return c != null && (!c.bank() || pans.works(data).channel(x, z) != null);
	}

	/** Bus stop poles at the real stops (E-42), their two faces along the street, with the numbers of the real lines that stop there. */
	private void busStops() {
		for (BusStops.Stop stop : BusStops.of(data, index)) {
			Direction street = Direction.fromYRot(stop.rotation() * 22.5);
			if (post("palina_fermata", street.getClockWise(), "", stop.signX(), stop.signZ(), 3)) {
				String lines = Linee.terminal(stop.x(), stop.z()) ? Linee.TERMINAL_NAME : stop.lines().isEmpty() ? "Bus" : String.join(" · ", stop.lines());
				words(stop.signX(), GROUND + 3, stop.signZ(), List.of(lines), 0, "");
			}
		}
	}

	/** What stands along the streets (StreetThings): each piece whole, where all its cells are free and on the same level. */
	private void streetThings() {
		for (StreetThings.Thing t : StreetThings.in(data, index, x0 >> 4, z0 >> 4)) {
			if (state("trapani_mafia:" + t.piece() + "[facing=north]") == null) {
				continue;
			}
			java.util.Map<net.minecraft.core.BlockPos, BlockState> cells = new it.trapanimafia.world.live.Pieces().add(t.piece(), t.x(), GROUND + t.y(), t.z(), t.way()).blocks();
			int level = liftIn(t.x(), t.z());
			boolean fits = level != NO_LIFT;
			for (net.minecraft.core.BlockPos at : cells.keySet()) {
				if (fits && inChunk(at.getX(), at.getZ())) {
					BlockState ground = get(at.getX(), GROUND, at.getZ());
					fits = liftOf(at.getX(), at.getZ()) == level && get(at.getX(), at.getY(), at.getZ()).isAir() && !ground.isAir() && ground.getFluidState().isEmpty();
				} else {
					fits &= liftIn(at.getX(), at.getZ()) == level;
				}
			}
			if (!fits) {
				continue;
			}
			int k = 0;
			for (var cell : cells.entrySet()) {
				net.minecraft.core.BlockPos at = cell.getKey();
				BlockState piece = cell.getValue();
				if (t.state().equals("turni=true") && piece.hasProperty(it.trapanimafia.arredi.FontanellaBlock.TURNI)) {
					piece = piece.setValue(it.trapanimafia.arredi.FontanellaBlock.TURNI, true);
				}
				if (inChunk(at.getX(), at.getZ())) {
					raise(at.getX(), at.getZ());
					set(at.getX(), at.getY(), at.getZ(), piece);
					if (t.words() != null && k == t.part()) {
						words(at.getX(), at.getY(), at.getZ(), t.words(), 0, "");
					}
				}
				k++;
			}
		}
	}

	/** A carriageway comes up to what stands on it, or that would hang two pixels in the air. */
	private void raise(int x, int z) {
		BlockState ground = get(x, GROUND, z);
		if (it.trapanimafia.world.StradaBlock.low(ground)) {
			set(x, GROUND, z, it.trapanimafia.world.StradaBlock.at(ground, it.trapanimafia.world.StradaBlock.WHOLE));
		}
	}

	/** How much the ground of a column of the window is raised, NO_LIFT out of it. */
	private int liftIn(int x, int z) {
		int dx = x - gx, dz = z - gz;
		return dx < 0 || dz < 0 || dx >= W || dz >= W ? NO_LIFT : lift[dz * W + dx];
	}

	/** Writes on a piece of the furniture that has room for words (arredi, ScrittaEntity): its lines, their colour and typeface. */
	private void words(int x, int y, int z, List<String> lines, int ink, String font) {
		CompoundTag tag = new CompoundTag();
		tag.putString("id", "trapani_mafia:scritta");
		tag.putInt("x", x);
		tag.putInt("y", y + liftOf(x, z)); // where set() put the piece, raised with its column
		tag.putInt("z", z);
		net.minecraft.nbt.ListTag list = new net.minecraft.nbt.ListTag();
		for (String line : lines) {
			list.add(net.minecraft.nbt.StringTag.valueOf(line));
		}
		tag.put("righe", list);
		if (ink != 0) {
			tag.putInt("inchiostro", ink);
		}
		if (!font.isEmpty()) {
			tag.putString("carattere", font);
		}
		content(tag);
		GenerationStats.signs.incrementAndGet();
	}

	/** A plaque of marble with a name on it, in the cell before a wall. */
	private void marble(int x, int y, int z, Direction facing, String name) {
		BlockState plaque = state("trapani_mafia:targa_monumento[facing=" + facing.getSerializedName() + "]");
		if (plaque != null) {
			set(x, y, z, plaque);
			words(x, y, z, SignWords.fit(name, 12, 6.4, 0.68), 0, "");
		}
	}

	// ------------------------------------------------------------------ monuments

	/** How much the ground of a monument is raised: the street in front of its main door. */
	private int monumentLevel(Monument m) {
		return m.level(data, index) - GROUND;
	}

	private static final java.util.Map<String, BlockState> STATES = new java.util.concurrent.ConcurrentHashMap<>();

	/** The block state a plan names; null (and a line in the log, once) when a piece of the furniture is missing. */
	private static BlockState state(String text) {
		BlockState state = STATES.get(text);
		if (state == null) {
			try {
				state = net.minecraft.commands.arguments.blocks.BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK, text, false).blockState();
			} catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
				it.trapanimafia.TrapaniMafiaMod.LOGGER.warn("Monument block {} is unknown: {}", text, e.getMessage());
				state = Blocks.STRUCTURE_VOID.defaultBlockState();
			}
			STATES.put(text, state);
		}
		return state.is(Blocks.STRUCTURE_VOID) ? null : state;
	}

	/**
	 * The monuments built by hand (TF-19), column by column from their plans (gen/monument): each chunk writes its part.
	 * What stands out over the street takes the level of the monument and goes down to the ground where it starts at the
	 * foot; it never cuts into the house next door.
	 */
	private void monuments() {
		if (monuments.isEmpty()) {
			return;
		}
		Column column = new Column();
		for (Monument m : monuments) {
			int x1 = Math.min(x0 + 15, m.maxX()), z1 = Math.min(z0 + 15, m.maxZ());
			liftOverride = monumentLevel(m);
			try {
				for (int z = Math.max(z0, m.minZ()); z <= z1; z++) {
					for (int x = Math.max(x0, m.minX()); x <= x1; x++) {
						int i = (z - gz) * W + x - gx;
						if (m.plan(x, z, column).empty() || plan[i] != m && (plan[i] != null || building[i] >= 0)) {
							continue;
						}
						if (plan[i] != m && column.owned()) {
							fill(x, z, GROUND + 1, GROUND + Column.MAX - 1, AIR); // a front straighter than its outline
						}
						for (int y = Column.MIN; y < Column.MAX; y++) {
							BlockState s = column.get(y) == null ? null : state(column.get(y));
							if (s != null) {
								set(x, GROUND + y, z, s);
								blockEntity(x, GROUND + y, z, s);
							}
						}
						if (plan[i] != m && (column.owned() || column.solid(1))) {
							String lowest = column.solid(0) ? column.get(0) : column.get(1);
							BlockState foot = lowest == null ? null : state(lowest);
							for (int y = column.solid(0) ? -1 : 0; foot != null && y > -4 && get(x, GROUND + y, z).isAir(); y--) {
								set(x, GROUND + y, z, foot);
							}
						}
					}
				}
				plaque(m);
				liftOverride = NO_LIFT;
				serviceDoors(m);
			} finally {
				liftOverride = NO_LIFT;
			}
		}
	}

	/** Where something has a content of its own: words, a dial, the goods of a window. */
	private final java.util.List<net.minecraft.core.BlockPos> contents = new java.util.ArrayList<>();

	private void content(CompoundTag tag) {
		chunk.setBlockEntityNbt(tag);
		contents.add(new net.minecraft.core.BlockPos(tag.getIntOr("x", 0), tag.getIntOr("y", 0), tag.getIntOr("z", 0)));
	}

	/** What has been written over since (a plate in the way of a step of the street) leaves no content behind: the game would look for its block, and complain. */
	private void leftovers() {
		for (net.minecraft.core.BlockPos at : contents) {
			if (!(getRaw(at.getX(), at.getY(), at.getZ()).getBlock() instanceof net.minecraft.world.level.block.EntityBlock)) {
				chunk.removeBlockEntity(at);
			}
		}
	}

	/** Gives the block just written at (x, y, z) its block entity (a bell, the hands of a dial), as the game expects it in a new chunk. */
	private void blockEntity(int x, int y, int z, BlockState state) {
		if (!(state.getBlock() instanceof net.minecraft.world.level.block.EntityBlock block)) {
			return;
		}
		net.minecraft.core.BlockPos pos = new net.minecraft.core.BlockPos(x, y + liftOf(x, z), z);
		net.minecraft.world.level.block.entity.BlockEntity entity = block.newBlockEntity(pos, state);
		if (entity == null) {
			return;
		}
		CompoundTag tag = new CompoundTag();
		tag.putString("id", String.valueOf(BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(entity.getType())));
		tag.putInt("x", pos.getX());
		tag.putInt("y", pos.getY());
		tag.putInt("z", pos.getZ());
		content(tag);
	}

	/**
	 * The other doors of a monument with more than one lot (the Poste, Palazzo D'Alì): each keeps a plain way in where OSM
	 * has it, at the level of its own street, through the wall as far as the first room.
	 */
	private void serviceDoors(Monument m) {
		List<Lot> lots = m.building() == null ? List.of() : m.building().lots();
		for (int li = 1; m.whole() && li < lots.size(); li++) {
			Lot l = lots.get(li);
			if (l.doorX() == Integer.MIN_VALUE || !m.keepsDoor(l.doorX(), l.doorZ()) || l.doorX() < x0 - 4 || l.doorX() > x0 + 19 || l.doorZ() < z0 - 4 || l.doorZ() > z0 + 19) {
				continue;
			}
			int[] out = it.trapanimafia.world.CityTerrain.doorSide(data, index, l.doorX(), l.doorZ());
			if (out == null) {
				continue;
			}
			Direction outward = side(new int[]{out[0] - l.doorX(), out[1] - l.doorZ()});
			liftOverride = it.trapanimafia.world.CityTerrain.lotY(data, index, m.index(), li) - GROUND;
			for (int k = 0; k <= 3; k++) {
				int x = l.doorX() - k * outward.getStepX(), z = l.doorZ() - k * outward.getStepZ();
				if (!inChunk(x, z) || k > 0 && get(x, GROUND + 1, z).isAir() && get(x, GROUND + 2, z).isAir()) {
					continue;
				}
				set(x, GROUND, z, lastre);
				set(x, GROUND + 1, z, k == 0 ? door(outward, true) : AIR);
				set(x, GROUND + 2, z, k == 0 ? door(outward, false) : AIR);
				if (k == 0) {
					set(x, GROUND + 3, z, Blocks.SMOOTH_SANDSTONE.defaultBlockState());
				}
			}
			liftOverride = NO_LIFT;
		}
	}

	/** The plaque with the name of a monument, beside its main door. */
	private void plaque(Monument m) {
		Building bd = m.building();
		String name = m.plaqueText() != null ? m.plaqueText() : bd == null || bd.name() < 0 ? null : data.string(bd.name());
		Monument.Plaque at = name == null || name.isBlank() ? null : m.plaque();
		if (at != null && inChunk(at.x(), at.z()) && get(at.x(), GROUND + at.y(), at.z()).isAir()) {
			marble(at.x(), GROUND + at.y(), at.z(), Direction.byName(at.facing()), name);
		}
	}

	// ------------------------------------------------------------------ signs

	/** The plaque of the Torre di Ligny, over the door where the street arrives (LignyTower), not over the lot's. */
	private void lignyPlaque(Building bd) {
		LignyTower tower = LignyTower.of(data, index);
		String name = bd.name() < 0 ? null : data.string(bd.name());
		int[] out = tower.doorOut();
		int x = tower.doorX(), z = tower.doorZ(), dx = x - gx, dz = z - gz;
		if (x == Integer.MIN_VALUE || name == null || name.isBlank() || !inChunk(x + out[0], z + out[1]) || dx < 0 || dz < 0 || dx >= W || dz >= W) {
			return;
		}
		liftOverride = lift[dz * W + dx];
		try {
			marble(x + out[0], GROUND + 3, z + out[1], side(out), name);
		} finally {
			liftOverride = NO_LIFT;
		}
	}

	/**
	 * What hangs on the fronts of the houses (Insegne): the boards of the shops with their real names, the plaques of the streets at
	 * the corners, the numbers of the doors. On a facade, at the level of its lot.
	 */
	private void hangings() {
		it.unimi.dsi.fastutil.longs.LongOpenHashSet seen = new it.unimi.dsi.fastutil.longs.LongOpenHashSet();
		for (int i = 0; i < W * W; i++) {
			int b = building[i], li = Math.max(0, lot[i]);
			if (b < 0 || plan[i] != null || !seen.add((long) b << 20 | li)) {
				continue;
			}
			House house = house(b);
			if (house == null) {
				continue;
			}
			for (Insegne.Hung h : house.hung(li)) {
				if (!inChunk(h.x(), h.z())) {
					continue;
				}
				liftOverride = it.trapanimafia.world.CityTerrain.lotY(data, index, b, li) - GROUND;
				BlockState piece = state(h.state());
				if (piece != null && get(h.x(), GROUND + h.y(), h.z()).isAir()) {
					set(h.x(), GROUND + h.y(), h.z(), piece);
					if (h.words() != null) {
						words(h.x(), GROUND + h.y(), h.z(), h.words(), h.ink(), h.font());
					}
				}
				liftOverride = NO_LIFT;
			}
			shopWindows(house, b, li);
		}
	}

	/** The windows of a shop where one buys know whose they are, and their place in the row: the client asks what is for sale there and puts it behind the pane (VetrinaEntity, in the furniture). */
	private void shopWindows(House house, int b, int li) {
		it.trapanimafia.world.city.CityFeatures.Poi shop = house.sells(li) ? Houses.business(data, index, b, li) : null;
		if (shop == null) {
			return;
		}
		int place = 0;
		liftOverride = it.trapanimafia.world.CityTerrain.lotY(data, index, b, li) - GROUND;
		for (Fronts.Front front : house.fronts.all) {
			Facades.Sheet sheet = front.lot == li ? house.sheet(front) : null;
			for (int c = 0; sheet != null && c < front.length(); c++) {
				String piece = sheet.wall[c].length > 1 ? sheet.wall[c][1] : null;
				if (piece == null || !piece.startsWith("trapani_mafia:vetrina_strada_vera") || !piece.contains("part=0")) {
					continue;
				}
				int x = front.x(c), z = front.z(c), mine = place++;
				if (!inChunk(x, z) || !get(x, GROUND + 1, z).equals(state(piece))) {
					continue;
				}
				CompoundTag tag = new CompoundTag();
				tag.putString("id", "trapani_mafia:vetrina");
				tag.putInt("x", x);
				tag.putInt("y", GROUND + 1 + liftOf(x, z));
				tag.putInt("z", z);
				tag.putLong("negozio", shop.osmRef());
				tag.putString("tipo", shop.kind().name());
				tag.putInt("posto", mine);
				content(tag);
			}
		}
		liftOverride = NO_LIFT;
	}

	/** The names of the churches and of the monuments that have no plan and no grammar of their own, over their doors. */
	private void signs() {
		hangings();
		for (int b : index.buildings(x0 - 2, z0 - 2, x0 + 17, z0 + 17)) {
			Building bd = data.buildings().get(b);
			Monument monument = Monument.ofBuilding(data, b);
			if (bd.kind() == BuildingKind.ROOF || monument != null && monument.whole()) {
				continue;
			}
			if (bd.landmark() == CityEnums.Landmark.TORRE_DI_LIGNY) {
				lignyPlaque(bd);
				continue;
			}
			String name = bd.name() < 0 ? null : data.string(bd.name());
			if (name == null || name.isBlank() || Facades.grammar(bd.kind()) || !bd.kind().isReligious() && !Palette.isChurch(bd.landmark()) && bd.landmark() == CityEnums.Landmark.NONE) {
				continue;
			}
			for (int li = 0; li < bd.lots().size(); li++) {
				Lot l = bd.lots().get(li);
				int dx = l.doorX() - gx, dz = l.doorZ() - gz;
				if (l.doorX() == Integer.MIN_VALUE || dx < 1 || dz < 1 || dx >= W - 1 || dz >= W - 1 || building[dz * W + dx] != b || lot[dz * W + dx] != li) {
					continue; // the door cell was given to another building or lot: no door is drawn there
				}
				// the side the facade opens the door on, on the corners too (NC-10)
				Direction exterior = facade(l.doorX(), l.doorZ(), dz * W + dx).exterior();
				int fx = exterior == null ? 0 : l.doorX() + exterior.getStepX(), fz = exterior == null ? 0 : l.doorZ() + exterior.getStepZ();
				if (exterior == null || !inChunk(fx, fz)) {
					continue;
				}
				liftOverride = lift[dz * W + dx];
				if (get(fx, GROUND + 3, fz).isAir() && get(fx, GROUND + 2, fz).isAir()) {
					marble(fx, GROUND + 3, fz, exterior, name);
				}
				liftOverride = NO_LIFT;
			}
		}
	}

	private BlockState get(int x, int y, int z) {
		return getRaw(x, y + liftOf(x, z), z);
	}

	/** Reads at the real height, without the lift of the column. */
	private BlockState getRaw(int x, int y, int z) {
		if (y < minY || y > maxY) {
			return Blocks.AIR.defaultBlockState();
		}
		return sections[chunk.getSectionIndex(y)].getBlockState(x & 15, y & 15, z & 15);
	}

	// ------------------------------------------------------------------ steps of the streets (NC-9)

	private static volatile java.util.Map<Block, BlockState> stepSlabs;

	/** The half slab that matches each paving, laid on the lower side of a step (read after the blocks are registered). */
	private static java.util.Map<Block, BlockState> stepSlabMap() {
		java.util.Map<Block, BlockState> m = stepSlabs;
		if (m == null) {
			m = java.util.Map.ofEntries(
					java.util.Map.entry(ASPHALT.getBlock(), Blocks.DEEPSLATE_TILE_SLAB.defaultBlockState()),
					java.util.Map.entry(Blocks.POLISHED_ANDESITE, Blocks.POLISHED_ANDESITE_SLAB.defaultBlockState()),
					java.util.Map.entry(Blocks.SMOOTH_STONE, Blocks.SMOOTH_STONE_SLAB.defaultBlockState()),
					java.util.Map.entry(Blocks.STONE_BRICKS, Blocks.STONE_BRICK_SLAB.defaultBlockState()),
					java.util.Map.entry(Blocks.COBBLESTONE, Blocks.COBBLESTONE_SLAB.defaultBlockState()),
					java.util.Map.entry(Blocks.ANDESITE, Blocks.ANDESITE_SLAB.defaultBlockState()),
					java.util.Map.entry(Blocks.STONE, Blocks.STONE_SLAB.defaultBlockState()),
					java.util.Map.entry(Blocks.SANDSTONE, Blocks.SANDSTONE_SLAB.defaultBlockState()),
					java.util.Map.entry(Blocks.SMOOTH_SANDSTONE, Blocks.SMOOTH_SANDSTONE_SLAB.defaultBlockState()),
					java.util.Map.entry(Blocks.BRICKS, Blocks.BRICK_SLAB.defaultBlockState()),
					java.util.Map.entry(it.trapanimafia.world.Materiali.ASFALTO, it.trapanimafia.world.Materiali.ASFALTO_LASTRA.defaultBlockState()),
					java.util.Map.entry(it.trapanimafia.world.Materiali.LASTRE_GRIGIE, it.trapanimafia.world.Materiali.LASTRE_GRIGIE_LASTRA.defaultBlockState()),
					java.util.Map.entry(it.trapanimafia.world.Materiali.BASOLE, it.trapanimafia.world.Materiali.BASOLE_LASTRA.defaultBlockState()),
					java.util.Map.entry(it.trapanimafia.world.Materiali.BASOLE_DIAGONALE, it.trapanimafia.world.Materiali.BASOLE_LASTRA.defaultBlockState()),
					java.util.Map.entry(it.trapanimafia.world.Materiali.CIOTTOLI, it.trapanimafia.world.Materiali.CIOTTOLI_LASTRA.defaultBlockState()),
					java.util.Map.entry(it.trapanimafia.world.Materiali.RIQUADRI_ERICE, it.trapanimafia.world.Materiali.MARCIAPIEDE_LASTRA.defaultBlockState()),
					java.util.Map.entry(it.trapanimafia.world.Materiali.MARCIAPIEDE, it.trapanimafia.world.Materiali.MARCIAPIEDE_LASTRA.defaultBlockState()),
					java.util.Map.entry(it.trapanimafia.world.Materiali.ASFALTO_TOMBINO, it.trapanimafia.world.Materiali.ASFALTO_LASTRA.defaultBlockState()),
					java.util.Map.entry(it.trapanimafia.world.Materiali.ASFALTO_CADITOIA, it.trapanimafia.world.Materiali.ASFALTO_LASTRA.defaultBlockState()),
					java.util.Map.entry(it.trapanimafia.world.Materiali.ASFALTO_RATTOPPO, it.trapanimafia.world.Materiali.ASFALTO_LASTRA.defaultBlockState()),
					java.util.Map.entry(it.trapanimafia.world.Materiali.MARCIAPIEDE_ROSSO, it.trapanimafia.world.Materiali.MARCIAPIEDE_ROSSO_LASTRA.defaultBlockState()),
					java.util.Map.entry(it.trapanimafia.world.Materiali.AUTOBLOCCANTI, it.trapanimafia.world.Materiali.AUTOBLOCCANTI_LASTRA.defaultBlockState()),
					java.util.Map.entry(it.trapanimafia.world.Materiali.LASTRE_BANCHINA, it.trapanimafia.world.Materiali.LASTRE_BANCHINA_LASTRA.defaultBlockState()),
					java.util.Map.entry(it.trapanimafia.world.Materiali.BATTUTO, it.trapanimafia.world.Materiali.BATTUTO_LASTRA.defaultBlockState()),
					java.util.Map.entry(it.trapanimafia.world.Materiali.CORDOLO, it.trapanimafia.world.Materiali.MARCIAPIEDE_LASTRA.defaultBlockState()));
			stepSlabs = m;
		}
		return m;
	}

	/**
	 * A street that climbs with the terrain rises in steps of one block; on the lower side of each step, on paved
	 * ground with nothing above, a half slab of the same paving makes it two half steps that a walker takes without
	 * jumping (NC-9).
	 */
	private void stepSlabs() {
		boolean flat = true;
		for (int i = 1; i < lift.length && flat; i++) {
			flat = lift[i] == lift[0];
		}
		if (flat) {
			return; // nothing climbs here
		}
		for (int lz = 0; lz < 16; lz++) {
			for (int lx = 0; lx < 16; lx++) {
				int i = (lz + M) * W + lx + M;
				if (!openGround(i)) {
					continue;
				}
				int level = GROUND + lift[i];
				if (zoccolo(x0 + lx, z0 + lz, i, level) || slope(x0 + lx, z0 + lz, i, level) || rampa(x0 + lx, z0 + lz, i, level)) {
					continue;
				}
				Direction up = openGround(i - W) && lift[i - W] == lift[i] + 1 ? Direction.NORTH
						: openGround(i + W) && lift[i + W] == lift[i] + 1 ? Direction.SOUTH
						: openGround(i - 1) && lift[i - 1] == lift[i] + 1 ? Direction.WEST
						: openGround(i + 1) && lift[i + 1] == lift[i] + 1 ? Direction.EAST : null;
				if (up == null) {
					continue;
				}
				int x = x0 + lx, z = z0 + lz;
				// the stepped lanes of OSM (highway=steps), so many in Erice: a real stair, rising towards the next step
				if (road[i] >= 0 && data.roads().get(road[i]).kind() == RoadKind.STEPS) {
					Block surface = getRaw(x, level, z).getBlock();
					BlockState stair = (surface == it.trapanimafia.world.Materiali.CIOTTOLI ? Blocks.COBBLESTONE_STAIRS : Blocks.POLISHED_ANDESITE_STAIRS)
							.defaultBlockState().setValue(StairBlock.FACING, up);
					if (getRaw(x, level + 1, z).isAir() && getRaw(x, level + 2, z).isAir()) {
						setRaw(x, level + 1, z, stair);
						architrave(x, z, i, level);
						GenerationStats.stepSlabs.incrementAndGet();
					}
					continue;
				}
				BlockState slab = stepSlabMap().get(getRaw(x, level, z).getBlock());
				if (slab != null && getRaw(x, level + 1, z).isAir() && getRaw(x, level + 2, z).isAir()) {
					setRaw(x, level, z, it.trapanimafia.world.StradaBlock.at(getRaw(x, level, z), it.trapanimafia.world.StradaBlock.WHOLE)); // the half step rests on a whole block
					setRaw(x, level + 1, z, slab);
					architrave(x, z, i, level);
					GenerationStats.stepSlabs.incrementAndGet();
				}
			}
		}
	}

	/** A piece of slope under the lintel of a postern of the walls of Erice leaves less than the height of who walks through: the lintel is laid a block higher there. */
	private void architrave(int x, int z, int i, int level) {
		if (barrier[i] >= 0 && ericePlan.wall(barrier[i]) && getRaw(x, level + 2, z).isAir() && !getRaw(x, level + 3, z).isAir()) {
			setRaw(x, level + 3, z, AIR);
			if (!getRaw(x, level + 4, z).isAir()) {
				setRaw(x, level + 4, z, it.trapanimafia.world.Materiali.MEGALITI_ERICE.defaultBlockState());
			}
		}
	}

	/** Whether a column is in a car park, off the streets that go by it: it lies as low as they do. */
	private boolean carPark(int i) {
		return area[i] >= 0 && data.areas().get(area[i]).kind() == AreaKind.PARKING && !erice(i) && (road[i] < 0 || data.roads().get(road[i]).kind() == RoadKind.SERVICE);
	}

	/** Whether a column is of a street, or of a car park: what a carriageway climbs to. */
	private boolean carreggiata(int i) {
		return openGround(i) && (road[i] >= 0 || carPark(i));
	}

	/**
	 * A carriageway that climbs a block does it in three pieces, a quarter of a block each time, before the step; nothing else stands on it.
	 *
	 * @return whether the column is the carriageway of a street, climbing or not: its steps are no business of the half slabs
	 */
	private boolean slope(int x, int z, int i, int level) {
		BlockState paving = getRaw(x, level, z);
		if (!it.trapanimafia.world.StradaBlock.low(paving)) {
			return false;
		}
		int piece = getRaw(x, level + 1, z).isAir() ? pezzo(i, true) : -1;
		if (piece >= 0) {
			setRaw(x, level, z, it.trapanimafia.world.StradaBlock.at(paving, it.trapanimafia.world.StradaBlock.WHOLE));
			setRaw(x, level + 1, z, it.trapanimafia.world.StradaBlock.at(it.trapanimafia.world.Materiali.asphalted(paving) ? asfalto : paving, piece));
			architrave(x, z, i, level);
			GenerationStats.stepSlabs.incrementAndGet();
		}
		return true;
	}

	/** The piece of slope of a column: straight before the step, round the corner of it, or between two others that would leave it in a hole; -1 for none. */
	private int pezzo(int i, boolean cars) {
		int piece = salita(i, cars);
		return piece >= 0 ? piece : conca(i);
	}

	/** The same from the lie of the land alone, whatever is beside it: so high is the piece, or -1. */
	private int salita(int i, boolean cars) {
		java.util.function.IntPredicate street = cars ? this::carreggiata : this::openGround;
		for (int far = 1; far <= 3; far++) {
			for (Direction d : SIDES) {
				int step = d.getStepX() + d.getStepZ() * W;
				boolean same = street.test(i + far * step) && lift[i + far * step] == lift[i] + 1;
				for (int k = 1; k < far && same; k++) {
					same = street.test(i + k * step) && lift[i + k * step] == lift[i];
				}
				// off the carriageway a whole slope or none: the foot of it on ground as low as this
				for (int k = 1; !cars && k <= 3 - far && same; k++) {
					same = openGround(i - k * step) && lift[i - k * step] == lift[i];
				}
				if (same) {
					return 3 - far;
				}
			}
		}
		return ventaglio(i, street, !cars);
	}

	private static final int[] ACCANTO = {-1, 1, -W, W};

	/**
	 * A column between two slopes that face each other, or in the corner of two that are well over it: along the edge of a street neither the carriageway nor the pavement had a piece for it, and
	 * it was a trench a block wide (phase 33). It is raised as high as the lower of the two.
	 */
	private int conca(int i) {
		double[] over = new double[4];
		boolean[] slope = new boolean[4];
		for (int k = 0; k < 4; k++) {
			int j = i + ACCANTO[k];
			if (openGround(j) && Math.abs(lift[j] - lift[i]) <= 1) {
				int piece = salita(j, bassa(j));
				slope[k] = piece >= 0;
				over[k] = lift[j] - lift[i] + (piece + 1) / 4.0;
			}
		}
		double high = 0;
		for (int a = 0; a < 4; a++) {
			for (int b = a + 1; b < 4; b++) {
				double both = slope[a] || slope[b] ? Math.min(over[a], over[b]) : 0;
				high = Math.max(high, both >= (a / 2 == b / 2 ? 0.2 : 0.6) ? both : 0);
			}
		}
		return high < 0.2 ? -1 : Math.clamp(Math.round(high * 4) - 1, 0, 2);
	}

	/** Whether a column is laid as low as a carriageway, by the map. */
	private boolean bassa(int i) {
		return carPark(i) || road[i] >= 0 && carriageway(data.roads().get(road[i])) && onFoot[i] < 0 && !erice(i);
	}

	/** Round the corner of a terrace, the nearest first: how far it is one way and the other, and the piece of slope that goes there. */
	private static final int[][] VENTAGLIO = {{1, 1, 2}, {1, 2, 1}, {2, 1, 1}, {2, 2, 0}, {1, 3, 0}, {3, 1, 0}};

	/**
	 * The corner of a terrace, that is not straight ahead of any side: the slope goes round it like a fan. Between the two slopes there was a pit three quarters of a block deep, in every
	 * square that climbs (phase 33).
	 *
	 * @param street whether a column is paved as this one is
	 * @param foot   whether the slopes beside it are laid only where they have their whole foot
	 * @return how high the piece is there, -1 for none
	 */
	private int ventaglio(int i, java.util.function.IntPredicate street, boolean foot) {
		java.util.function.IntPredicate low = j -> street.test(j) && lift[j] == lift[i];
		for (int[] c : VENTAGLIO) {
			for (int s = 0; s < 4; s++) {
				int ux = (s & 1) == 0 ? 1 : -1, uz = (s & 2) == 0 ? W : -W, a = c[0], b = c[1], corner = i + a * ux + b * uz;
				boolean same = street.test(corner) && lift[corner] == lift[i] + 1;
				for (int k = 1; k <= a && same; k++) {
					same = low.test(i + k * ux) && (k == a || low.test(i + b * uz + k * ux));
				}
				for (int k = 1; k <= b && same; k++) {
					same = low.test(i + k * uz) && (k == b || low.test(i + a * ux + k * uz));
				}
				for (int k = 1; foot && k <= 3 - b && same; k++) {
					same = low.test(i + a * ux - k * uz);
				}
				for (int k = 1; foot && k <= 3 - a && same; k++) {
					same = low.test(i + b * uz - k * ux);
				}
				if (same) {
					return c[2];
				}
			}
		}
		return -1;
	}

	private static boolean lampione(BlockState state) {
		String name = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
		return name.startsWith("lampione_");
	}

	/**
	 * A lamp post half way up a slope stood in a hole: the slope went up all round it, and its own flag stayed as low as the foot of the climb. It has a plinth of the same paving, as those of
	 * the streets that climb have (phase 33).
	 */
	private boolean zoccolo(int x, int z, int i, int level) {
		BlockState paving = getRaw(x, level, z);
		if (!(paving.getBlock() instanceof it.trapanimafia.world.StradaBlock) || !lampione(getRaw(x, level + 1, z)) || pezzo(i, bassa(i)) < 1) {
			return false;
		}
		int top = 1;
		while (top < 10 && lampione(getRaw(x, level + top + 1, z))) {
			top++;
		}
		if (!getRaw(x, level + top + 1, z).isAir()) {
			return false; // under a balcony, or a branch
		}
		for (int k = top; k >= 1; k--) {
			setRaw(x, level + k + 1, z, getRaw(x, level + k, z));
		}
		BlockState whole = it.trapanimafia.world.StradaBlock.at(paving, it.trapanimafia.world.StradaBlock.WHOLE);
		setRaw(x, level, z, whole);
		setRaw(x, level + 1, z, whole);
		return true;
	}

	/**
	 * A pavement, or a square, that climbs a block does it as the carriageway beside it does (TF-11): in three pieces, a quarter of a block each time, where there is room for them.
	 *
	 * @return whether it has been done, here or by the piece before
	 */
	private boolean rampa(int x, int z, int i, int level) {
		BlockState paving = getRaw(x, level, z);
		if (!(paving.getBlock() instanceof it.trapanimafia.world.StradaBlock) || road[i] >= 0 && data.roads().get(road[i]).kind() == RoadKind.STEPS || !getRaw(x, level + 1, z).isAir()) {
			return false;
		}
		int piece = pezzo(i, false);
		if (piece >= 0) {
			setRaw(x, level + 1, z, it.trapanimafia.world.StradaBlock.at(paving, piece));
			architrave(x, z, i, level);
			GenerationStats.stepSlabs.incrementAndGet();
		}
		return piece >= 0;
	}


	/** Unbuilt land that follows the streets (not the rocks below the ramparts, which keep the sea level). */
	private boolean openGround(int i) {
		return building[i] < 0 && land[i] && !fore[i];
	}

	private void decorate() {
		fronts();
		for (int dz = 0; dz < W; dz++) {
			for (int dx = 0; dx < W; dx++) {
				int i = dz * W + dx;
				int x = gx + dx, z = gz + dz;
				if (!land[i] || fore[i] || building[i] >= 0 || road[i] >= 0 || barrier[i] >= 0 || seafront[i] != null) {
					continue; // on the promenade the poles stand on the side of the houses
				}
				AreaKind ak = area[i] >= 0 ? data.areas().get(area[i]).kind() : null;
				int h = CityHash.at(x, z, 11);
				// street lights along the carriageways, also where the land use is urban (before, only where it was
				// unmapped: the residential city had none, TF-12)
				boolean urban = ak == null || ak == AreaKind.RESIDENTIAL || ak == AreaKind.COMMERCIAL || ak == AreaKind.RETAIL
						|| ak == AreaKind.PEDESTRIAN || ak == AreaKind.PARKING || ak == AreaKind.HARBOUR;
				if (use[i] > 0) {
					Campagna.Uso u = USES[use[i] - 1];
					TreeKind kind = carEdge[i] <= 2 || stream[i] < 2 ? null : country.tree(x, z, u, fieldOf(i));
					if (kind != null && clearAround(dx, dz) && !nearMappedTree(x, z)) {
						Trees.build(kind, x, GROUND + lift[i], z, Campagna.height(kind, u, Trees.height(kind, 0, CityHash.at(x, z, 31))), M, treePlacer);
					}
				}
				if (urban && (country == null || lived.hamlet(x, z)) && carEdge[i] > 0.4f && carEdge[i] <= 1.8f && h % 23 == 0 && !besideBuilding(dx, dz) && !StreetThings.ownLamps(data, index, x, z)) {
					lamp(x, z);
				} else if (villa != null && ak == AreaKind.PARK) {
					villaBed(x, z, i, h);
				} else if (ak == AreaKind.INDUSTRIAL && inChunk(x, z)) {
					// the yard of the works: the weeds where there is earth, a pallet left along a wall
					BlockState ground = get(x, GROUND, z);
					if (!get(x, GROUND + 1, z).isAir()) {
						continue; // a stack of containers, a crane
					}
					if (ground == GRASS && h % 5 == 0) {
						set(x, GROUND + 1, z, h % 35 == 0 ? Blocks.TALL_GRASS.defaultBlockState() : Blocks.SHORT_GRASS.defaultBlockState());
						if (h % 35 == 0) {
							set(x, GROUND + 2, z, Blocks.TALL_GRASS.defaultBlockState().setValue(net.minecraft.world.level.block.DoublePlantBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER));
						}
					} else if (ground != GRASS && besideBuilding(dx, dz) && h % 41 == 0 && !nearDoor(dx, dz)) {
						BlockState pallet = furniture("pallet", SIDES[h % 4]);
						if (pallet != null) {
							set(x, GROUND + 1, z, pallet);
						}
					}
				} else if (!campi.isEmpty() && camposanto(x, z) != null && camposanto(x, z).cosa(x, z) == Camposanto.Cosa.CIPRESSO) {
					Trees.build(TreeKind.CIPRESSO, x, GROUND + lift[i], z, Trees.height(TreeKind.CIPRESSO, 0, h), M, treePlacer);
				} else if (ak != null && use[i] == 0) {
					if (villa != null && ak == AreaKind.GARDEN) {
						villaBed(x, z, i, h); // the Villa Pepoli: the hedges and the flowers here, the trees below, for the map has none
					}
					boolean up = erice(i) && (ak == AreaKind.PARK || ak == AreaKind.GARDEN);
					if (up) {
						balioBed(x, z, i, h);
					}
					int chance = switch (ak) {
						case FOREST -> 9;
						case PARK, GARDEN -> up ? 25 : 37;
						case ORCHARD -> 19;
						case SCRUB, MEADOW -> 61;
						case MILITARY -> plan[i] == null && zonaMilitare(i) ? 911 : 0;
						default -> 0;
					};
					if (chance > 0 && h % chance == 0 && clearAround(dx, dz) && !nearMappedTree(x, z) && !it.trapanimafia.world.live.funivia.Linea.under(x, z, 9)) {
						// the trees of Trapani by the kind of the place (TF-13), small enough for the window of the chunk
						TreeKind kind = up ? ERICE_TREES[h / 25 % ERICE_TREES.length] : parkTree(ak, h);
						Trees.build(kind, x, GROUND + lift[i], z, Trees.height(kind, 0, h), M, treePlacer);
					}
				}
			}
		}
	}

	private static final Fronts.Side[] SIDES_OF_FRONTS = Fronts.Side.values();

	/** The fronts and the rooms of a building, or null for those that have no grammar: churches, towers, ruins. */
	private House house(int b) {
		return Houses.of(data, index, b);
	}

	/**
	 * What stands before the walls (TF-5): balconies, pilasters, string courses, shutters of the shops, pipes; looked at over
	 * the margin, so that the houses of two chunks agree. It hangs on the facade, at the level of the lot and not of the
	 * street below.
	 */
	private void fronts() {
		for (int dz = 1; dz < W - 1; dz++) {
			for (int dx = 1; dx < W - 1; dx++) {
				int i = dz * W + dx;
				if (building[i] < 0 || !land[i] || plan[i] != null) {
					continue;
				}
				House dressed = house(building[i]);
				if (dressed == null) {
					continue;
				}
				int x = gx + dx, z = gz + dz;
				liftOverride = lift[i];
				for (Fronts.Side side : SIDES_OF_FRONTS) {
					Fronts.Front front = dressed.fronts.at(x, z, side);
					int ox = x + side.dx, oz = z + side.dz;
					if (front == null || !inChunk(ox, oz) || posts.contains((long) ox << 32 | oz & 0xFFFFFFFFL)) {
						continue;
					}
					Facades.Sheet sheet = dressed.sheet(front);
					int c = front.column(x, z);
					for (int y = archway(i) ? 4 : 1; y < sheet.out[c].length; y++) {
						BlockState piece = sheet.out[c][y] == null ? null : state(sheet.out[c][y]);
						if (piece != null && (monuments.isEmpty() || get(ox, GROUND + y, oz).isAir())) { // not over the arch or the fountain that leans on the house
							setSafe(ox, GROUND + y, oz, piece);
						}
					}
					if ((dressed.building.flags() & CityEnums.FLAG_HISTORIC_CENTRE) != 0 && !front.yard) {
						lane(dressed, sheet, front, c, ox, oz);
					}
					if (front.yard && CityHash.at(ox, oz, 83) % 6 == 0 && (sheet.wall[c][1] == null || !sheet.wall[c][1].contains("porta") && !sheet.wall[c][1].equals(Facades.AIR))
							&& get(ox, GROUND + 1, oz).isAir() && get(ox, GROUND, oz).canOcclude()) {
						// the pots of the courtyards, against the walls and out of the way
						BlockState pot = furniture("vaso_gerani", Direction.byName(side.id));
						if (pot != null) {
							set(ox, GROUND + 1, oz, pot);
						}
					}
				}
				flanks(dressed, x, z, i);
				liftOverride = NO_LIFT;
			}
		}
		cornices();
	}

	/** Where the plaster has let go there must have been some of that colour: a wall of bare tufa or a white one stays as it is. */
	private static BlockState worn(BlockState drawn, BlockState wall) {
		boolean ochre = wall.is(it.trapanimafia.world.Materiali.INTONACO_OCRA) || wall.is(it.trapanimafia.world.Materiali.INTONACO_PAGLIERINO) || wall.is(it.trapanimafia.world.Materiali.INTONACO_CREMA);
		return drawn != null && drawn.is(it.trapanimafia.world.Materiali.INTONACO_SCROSTATO) && !ochre ? wall : drawn;
	}

	/**
	 * The flanks of the openings that stand on the edge of a step (TF-6): a sheet of the wall's own plaster in the cell beside,
	 * so that nobody sees the room through the side of a window or walks in beside a door.
	 */
	private void flanks(House dressed, int x, int z, int i) {
		Facade f = null;
		int top = dressed.top(x, z);
		for (Fronts.Side side : SIDES_OF_FRONTS) {
			int ox = x + side.dx, oz = z + side.dz;
			if (top == 0 || !inChunk(ox, oz) || building[(oz - gz) * W + ox - gx] >= 0) {
				continue;
			}
			Fronts.Front own = dressed.fronts.at(x, z, side);
			String[] looking = own == null ? null : dressed.sheet(own).wall[own.column(x, z)];
			for (int y = archway(i) ? 4 : 1; y <= top; y++) {
				String piece = dressed.wall(x, z, y);
				// not where the opening itself looks out
				if (piece == null || looking != null && y < looking.length && looking[y] != null || !get(ox, GROUND + y, oz).isAir()) {
					continue;
				}
				BlockState drawn = state(piece);
				if (drawn == null || drawn.canOcclude() || drawn.isAir()) {
					continue;
				}
				f = f == null ? facade(x, z, i) : f;
				// the stuff of the wall over the opening
				BlockState wall = f.palette().wall();
				for (int up = y + 1; up <= Math.min(top, y + 4); up++) {
					String over = dressed.wall(x, z, up);
					BlockState above = over == null ? f.palette().wall() : state(over);
					if (above != null && above.canOcclude()) {
						wall = above;
						break;
					}
				}
				var lined = it.trapanimafia.world.RivestimentoBlock.Muro.of(wall.getBlock());
				if (lined != null) {
					set(ox, GROUND + y, oz, it.trapanimafia.world.Materiali.RIVESTIMENTO.defaultBlockState()
							.setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, Direction.byName(side.id))
							.setValue(it.trapanimafia.world.RivestimentoBlock.MURO, lined));
				}
			}
		}
	}

	/**
	 * The walls of the vicoli of the old town: the iron lantern three blocks over the paving (TF-12), about every nine blocks
	 * along a wall, never at an opening; the clothes rack under one window in ten of the upper floors (E-34). On the Corso, Via
	 * Garibaldi and the other wide streets of those on foot, where no photograph shows a lamp post, the lanterns hang from the fronts too,
	 * a block higher and farther apart, and no washing. Not over the traffic, which has its lamp posts.
	 */
	private void lane(House dressed, Facades.Sheet sheet, Fronts.Front front, int c, int ox, int oz) {
		int odx = ox - gx, odz = oz - gz;
		if (odx < 0 || odz < 0 || odx >= W || odz >= W || building[odz * W + odx] >= 0) {
			return;
		}
		boolean wide = footEdge[odz * W + odx] <= 5 && (road[odz * W + odx] < 0 || data.roads().get(road[odz * W + odx]).kind() == RoadKind.PEDESTRIAN);
		if (road[odz * W + odx] < 0 && !wide) {
			return;
		}
		Road rd = road[odz * W + odx] < 0 ? null : data.roads().get(road[odz * W + odx]);
		if (rd != null && !pedestrian(rd.kind()) && rd.widthDm() > 50) {
			return;
		}
		Direction d = Direction.byName(front.side.id);
		int up = wide ? 4 : 3, every = wide ? 12 : 9, place = Math.floorMod(front.from + c, every);
		boolean first = place >= 4 && lantern(sheet, front, c, up) && !dressed.hangs(front.lot, ox, up, oz);
		for (int before = 4; before < place && first; before++) {
			first = !(c - place + before >= 0 && lantern(sheet, front, c - place + before, up)); // one for each length of wall, at its first free place
		}
		if (first) {
			BlockState lantern = furniture(wide ? "lanterna_braccio" : "lanterna_a_muro", d);
			if (lantern != null && get(ox, GROUND + up, oz).isAir() && get(ox, GROUND + up - 1, oz).isAir()) {
				set(ox, GROUND + up, oz, lantern);
			}
		}
		if (wide) {
			return;
		}
		for (int y = 5; y < sheet.top; y++) {
			String window = sheet.wall[c][y];
			if (window != null && window.startsWith("trapani_mafia:finestra_") && window.endsWith("part=0]") && CityHash.at(ox, oz, 61 + y) % 10 == 0
					&& get(ox, GROUND + y - 1, oz).isAir() && get(ox, GROUND + y, oz).isAir() && get(ox, GROUND + y - 2, oz).isAir()) {
				BlockState rack = furniture("stendibiancheria", d);
				if (rack != null) {
					set(ox, GROUND + y - 1, oz, rack);
				}
			}
		}
	}

	/** Whether a lantern may hang at a column of a front, {@code up} blocks over the paving: bare wall, no door under it, nothing before it. */
	private static boolean lantern(Facades.Sheet sheet, Fronts.Front front, int c, int up) {
		return c != front.door && sheet.top > up + 1 && bare(sheet.wall[c][up - 1]) && bare(sheet.wall[c][up]) && sheet.out[c][up] == null;
	}

	private static final java.util.List<String> BARE = java.util.List.of("trapani_mafia:bugnato_", "trapani_mafia:pietra_", "trapani_mafia:intonaco_", "trapani_mafia:tufo", "trapani_mafia:graffiato_",
			"trapani_mafia:klinker", "trapani_mafia:cemento_", "trapani_mafia:conci_");

	/** Whether what a front has in a cell is wall: its own plaster, or another stone; not an opening. */
	private static boolean bare(String piece) {
		return piece == null || BARE.stream().anyMatch(piece::startsWith);
	}

	/** The real height of the roof of the lot of a column: of any building, or only where a cornice runs along it; MIN_VALUE for none. */
	private int roofLine(int dx, int dz, boolean cornice) {
		int i = dz * W + dx;
		if (dx < 0 || dz < 0 || dx >= W || dz >= W || building[i] < 0 || plan[i] != null) {
			return Integer.MIN_VALUE;
		}
		Building bd = data.buildings().get(building[i]);
		int li = Math.max(0, lot[i]);
		if (cornice && (!(bd.roof() == RoofShape.FLAT || bd.roof() == RoofShape.NONE) || !Facades.cornice(bd, li))) {
			return Integer.MIN_VALUE;
		}
		return GROUND + lift[i] + bd.lotHeight(li);
	}

	/**
	 * The cornices of the palazzi (AR-04) at the line of their roofs: a moulding in every cell of the street that touches the
	 * wall, carried round the corners and along the steps of the walls that run askew, so that it never breaks.
	 */
	private void cornices() {
		for (int lz = 0; lz < 16; lz++) {
			for (int lx = 0; lx < 16; lx++) {
				int dx = lx + M, dz = lz + M;
				if (building[dz * W + dx] >= 0) {
					continue;
				}
				int line = Integer.MIN_VALUE;
				for (int oz = -1; oz <= 1; oz++) {
					for (int ox = -1; ox <= 1; ox++) {
						line = Math.max(line, roofLine(dx + ox, dz + oz, true));
					}
				}
				if (line == Integer.MIN_VALUE) {
					continue;
				}
				String facing = null, shape = "straight";
				for (Fronts.Side side : SIDES_OF_FRONTS) {
					if (facing == null && roofLine(dx + side.dx, dz + side.dz, true) == line) {
						facing = side.id;
						for (Fronts.Side other : SIDES_OF_FRONTS) {
							if (other.alongX() != side.alongX() && roofLine(dx + other.dx, dz + other.dz, false) >= line) {
								shape = clockwise(side) == other ? "inner_right" : "inner_left";
							}
						}
					}
				}
				for (int oz = -1; oz <= 1 && facing == null; oz += 2) {
					for (int ox = -1; ox <= 1 && facing == null; ox += 2) {
						if (roofLine(dx + ox, dz + oz, true) == line && roofLine(dx + ox, dz, false) < line && roofLine(dx, dz + oz, false) < line) {
							Fronts.Side side = oz < 0 ? Fronts.Side.NORTH : Fronts.Side.SOUTH;
							facing = side.id;
							shape = (clockwise(side) == Fronts.Side.EAST) == ox > 0 ? "outer_right" : "outer_left";
						}
					}
				}
				BlockState moulding = facing == null ? null : state("trapani_mafia:cornicione[facing=" + facing + ",half=top,shape=" + shape + "]");
				if (moulding != null && getRaw(x0 + lx, line, z0 + lz).isAir()) {
					setRaw(x0 + lx, line, z0 + lz, moulding);
				}
			}
		}
	}

	private static Fronts.Side clockwise(Fronts.Side side) {
		return switch (side) {
			case NORTH -> Fronts.Side.EAST;
			case EAST -> Fronts.Side.SOUTH;
			case SOUTH -> Fronts.Side.WEST;
			case WEST -> Fronts.Side.NORTH;
		};
	}

	/** The facade of column (x, z) of the window, or null where no building stands. */
	private Facade facadeAt(int x, int z) {
		int dx = x - gx, dz = z - gz;
		if (dx < 0 || dz < 0 || dx >= W || dz >= W || building[dz * W + dx] < 0) {
			return null;
		}
		return facade(x, z, dz * W + dx);
	}

	/** The ways of people on foot: the vicoli and the paved streets and squares of the old town. */
	private static boolean pedestrian(RoadKind k) {
		return k == RoadKind.PEDESTRIAN || k == RoadKind.FOOTWAY || k == RoadKind.PATH || k == RoadKind.LIVING_STREET || k == RoadKind.STEPS;
	}

	/**
	 * The cast-iron lamp posts of the wide paved streets of the old town (TF-12: the Corso, Via Garibaldi, Via
	 * Torrearsa): on the edge of the paving, about every twenty blocks on each side, never in front of a door.
	 */
	private void pedestrianLamps() {
		for (int lz = 0; lz < 16; lz++) {
			for (int lx = 0; lx < 16; lx++) {
				int dx = lx + M, dz = lz + M, i = dz * W + dx, x = x0 + lx, z = z0 + lz;
				if (!oldTown(x) || road[i] < 0 || !land[i] || building[i] >= 0) {
					continue;
				}
				Road rd = data.roads().get(road[i]);
				if (!pedestrian(rd.kind()) || rd.widthDm() < 60) {
					continue;
				}
				double hw = Math.max(1.0, rd.widthDm() / 20.0);
				if (roadDist[i] < hw - 1.5 || roadDist[i] > hw - 0.5 || CityHash.at(x, z, 47) % 23 != 0 || nearDoor(dx, dz)) {
					continue;
				}
				lamp(x, z);
			}
		}
	}

	/** A door of a lot (or the cell beside it, for the three-bay portals of the churches) next to this cell. */
	private boolean nearDoor(int dx, int dz) {
		for (Direction d : SIDES) {
			int nx = dx + d.getStepX(), nz = dz + d.getStepZ();
			if (nx < 0 || nz < 0 || nx >= W || nz >= W || building[nz * W + nx] < 0) {
				continue;
			}
			Building bd = data.buildings().get(building[nz * W + nx]);
			if (bd.lots().isEmpty()) {
				continue;
			}
			Lot l = bd.lots().get(Math.max(0, Math.min(lot[nz * W + nx], bd.lots().size() - 1)));
			if (l.doorX() != Integer.MIN_VALUE && Math.abs(l.doorX() - (gx + nx)) + Math.abs(l.doorZ() - (gz + nz)) <= 1) {
				return true;
			}
		}
		return false;
	}

	/**
	 * Bare rock: natural open land that stands two blocks or more above a neighbour, as on the steep limestone flanks of
	 * Monte Erice, where no grass holds; the gentle slopes keep their grass.
	 */
	private boolean rocky(int i, Road rd, AreaKind ak) {
		if (rd == null && building[i] < 0 && lignyRing(gx + i % W, gz + i / W) == 2) {
			return true; // the calcarenite rocks round the Torre di Ligny
		}
		if (rd != null || building[i] >= 0 || (ak != null && ak != AreaKind.MEADOW && ak != AreaKind.SCRUB && ak != AreaKind.FOREST
				&& ak != AreaKind.GRASS && ak != AreaKind.BARE_ROCK)) {
			return false;
		}
		int dx = i % W, dz = i / W;
		for (Direction d : SIDES) {
			int nx = dx + d.getStepX(), nz = dz + d.getStepZ();
			if (nx < 0 || nz < 0 || nx >= W || nz >= W) {
				continue;
			}
			int j = nz * W + nx;
			if (land[j] && building[j] < 0 && lift[i] - lift[j] >= 2) {
				return true;
			}
		}
		return false;
	}

	/**
	 * Round the Torre di Ligny (TF-19, docs/studi/TRAPANI_FEDELTA_VISIVA.md section 4: "intorno lastricato e scogli di
	 * calcarenite, non prato"): 1 within four blocks of its walls, the paving of its terrace; 2 out to fourteen, the
	 * rocks it stands on; 0 elsewhere. Paths keep their own surface.
	 */
	private int lignyRing(int x, int z) {
		LignyTower tower = LignyTower.of(data, index);
		if (tower == null || !tower.near(x, z, 15)) {
			return 0;
		}
		double out = tower.outside(x, z);
		return out <= 0 ? 0 : out <= 4 ? 1 : out <= 14 ? 2 : 0;
	}

	/** A cell next to a building: a lamp post there could stand in front of a door. */
	private boolean besideBuilding(int dx, int dz) {
		for (Direction d : SIDES) {
			int nx = dx + d.getStepX(), nz = dz + d.getStepZ();
			if (nx >= 0 && nz >= 0 && nx < W && nz < W && building[nz * W + nx] >= 0) {
				return true;
			}
		}
		return false;
	}

	private boolean clearAround(int dx, int dz) {
		for (int oz = -2; oz <= 2; oz++) {
			for (int ox = -2; ox <= 2; ox++) {
				int nx = dx + ox, nz = dz + oz;
				if (nx < 0 || nz < 0 || nx >= W || nz >= W) {
					continue;
				}
				int j = nz * W + nx;
				if (building[j] >= 0 || road[j] >= 0 || !land[j]) {
					return false;
				}
			}
		}
		return true;
	}

	/**
	 * The street lamp: the historic cast-iron lamp post of the furniture (arredi, made in Blockbench), five blocks with
	 * the lantern on top, looked up by name so that the world does not depend on that feature; the old post of stone
	 * wall and lantern only if the furniture is missing.
	 */
	private void lamp(int x, int z) {
		if (!inChunk(x, z) || beforeDoor(x, z)) {
			return;
		}
		// the old town (west of Via Trenta Gennaio) has the cast-iron lamp posts; the new city, and the seafront from one end to the
		// other (E-05), the steel poles with their arm and lamp reaching out over the carriageway
		BlockState[] parts = oldTown(x) && !it.trapanimafia.world.Lungomare.of(data).by(x, z) ? historicLamp() : modernLamp(towardRoad(x, z));
		if (parts.length > 0) {
			if (x < x0 || x >= x0 + 16 || z < z0 || z >= z0 + 16) {
				return;
			}
			// never through a balcony or anything else already standing there
			for (int k = 0; k < parts.length; k++) {
				if (!get(x, GROUND + 1 + k, z).isAir()) {
					return;
				}
			}
			for (int k = 0; k < parts.length; k++) {
				set(x, GROUND + 1 + k, z, parts[k]);
			}
			return;
		}
		for (int y = GROUND + 1; y <= GROUND + 3; y++) {
			setSafe(x, y, z, POST);
		}
		setSafe(x, GROUND + 4, z, LANTERN);
	}

	/** Whether a column is on the way out of a door: no post stands right in front of a house, nor in the first blocks before the door of a church or of a palace. */
	private boolean beforeDoor(int x, int z) {
		for (Monument m : monuments) {
			int[] door = m.entrance();
			if (straightOut(door[0], door[1], x, z, 6, 1)) {
				return true;
			}
		}
		for (int b : index.buildings(x - 2, z - 2, x + 2, z + 2)) {
			for (Lot l : data.buildings().get(b).lots()) {
				if (l.doorX() != Integer.MIN_VALUE && straightOut(l.doorX(), l.doorZ(), x, z, 2, 0)) {
					return true;
				}
			}
		}
		return false;
	}

	private boolean straightOut(int doorX, int doorZ, int x, int z, int far, int wide) {
		if (Math.abs(doorX - x) > far || Math.abs(doorZ - z) > far) {
			return false;
		}
		int[] out = it.trapanimafia.world.CityTerrain.doorSide(data, index, doorX, doorZ);
		if (out == null) {
			return false;
		}
		int ox = out[0] - doorX, oz = out[1] - doorZ, ahead = (x - doorX) * ox + (z - doorZ) * oz;
		return ahead >= 1 && ahead <= far && Math.abs((x - doorX) * oz) + Math.abs((z - doorZ) * ox) <= wide;
	}

	/**
	 * A piece of the furniture (arredi) facing {@code facing}, looked up by name so that the world does not depend on
	 * that feature; null if it is not registered.
	 */
	private static BlockState furniture(String name, Direction facing) {
		Block block = BuiltInRegistries.BLOCK.getOptional(TrapaniIds.id(name)).orElse(null);
		if (block == null || !(block.getStateDefinition().getProperty("facing") instanceof net.minecraft.world.level.block.state.properties.EnumProperty<?> property)
				|| !property.getPossibleValues().contains(facing)) {
			return null;
		}
		@SuppressWarnings("unchecked")
		net.minecraft.world.level.block.state.properties.EnumProperty<Direction> facingProperty =
				(net.minecraft.world.level.block.state.properties.EnumProperty<Direction>) property;
		return block.defaultBlockState().setValue(facingProperty, facing);
	}

	/** Whether column x is of an old town: in the city what is west of Via Trenta Gennaio, in the towns of the province the streets between old houses. */
	private boolean oldTown(int x) {
		return data.city() ? x < oldTownEastX() : historicChunk;
	}

	private static volatile Integer oldTownEastX;

	/** Where the old town ends to the east: the line of Via Trenta Gennaio (no limit if the data lacks it). */
	private static int oldTownEastX() {
		Integer limit = oldTownEastX;
		if (limit == null) {
			CityRepository.Loaded city = CityRepository.get();
			int[] street = city == null ? null : city.streetMidpoint("Via Trenta Gennaio");
			limit = street == null ? Integer.MAX_VALUE : street[0];
			oldTownEastX = limit;
		}
		return limit;
	}

	/** The side of the nearest carriageway, within two cells (north if none). */
	private Direction towardRoad(int x, int z) {
		for (int k = 1; k <= 2; k++) {
			for (Direction d : SIDES) {
				int dx = x - gx + d.getStepX() * k, dz = z - gz + d.getStepZ() * k;
				if (dx >= 0 && dz >= 0 && dx < W && dz < W && road[dz * W + dx] >= 0) {
					return d;
				}
			}
		}
		return Direction.NORTH;
	}

	private static final java.util.Map<Direction, BlockState[]> MODERN_LAMPS = new java.util.concurrent.ConcurrentHashMap<>();

	/** The parts of the modern street light facing {@code facing} from the bottom (none if the furniture is missing). */
	private static BlockState[] modernLamp(Direction facing) {
		return MODERN_LAMPS.computeIfAbsent(facing, f -> {
			BlockState state = furniture("lampione_moderno", f);
			if (state == null || !(state.getBlock().getStateDefinition().getProperty("part") instanceof IntegerProperty part)) {
				return new BlockState[0];
			}
			BlockState[] parts = new BlockState[part.getPossibleValues().size()];
			for (int k = 0; k < parts.length; k++) {
				parts[k] = state.setValue(part, k);
			}
			return parts;
		});
	}

	/** The parts of the historic lamp post from the bottom (none if the furniture is not registered). */
	private static volatile BlockState[] historicLamp;

	private static BlockState[] historicLamp() {
		BlockState[] parts = historicLamp;
		if (parts == null) {
			parts = new BlockState[0];
			Block block = BuiltInRegistries.BLOCK.getOptional(TrapaniIds.id("lampione_storico")).orElse(null);
			if (block != null && block.getStateDefinition().getProperty("part") instanceof IntegerProperty part) {
				parts = new BlockState[part.getPossibleValues().size()];
				for (int k = 0; k < parts.length; k++) {
					parts[k] = block.defaultBlockState().setValue(part, k);
				}
			}
			historicLamp = parts;
		}
		return parts;
	}

	/**
	 * The fountain of the Venere Anadiomene in the middle of Piazza Mercato del Pesce (TF-19), where OSM has it: the five
	 * blocks of cast iron made in Blockbench, the statue looking away from the exedra, on a step of stone five blocks wide
	 * with its corners cut, all at the ground of its middle.
	 */
	private void marketFountain() {
		FishMarket market = FishMarket.of(data);
		int[] at = market == null ? null : market.fountain();
		if (at == null || at[0] < x0 - 2 || at[0] > x0 + 17 || at[1] < z0 - 2 || at[1] > z0 + 17) {
			return;
		}
		Block block = BuiltInRegistries.BLOCK.getOptional(TrapaniIds.id("fontana_venere")).orElse(null);
		BlockState iron = furniture("fontana_venere", Direction.SOUTH);
		IntegerProperty part = block != null && block.getStateDefinition().getProperty("part") instanceof IntegerProperty p ? p : null;
		liftOverride = it.trapanimafia.world.CityTerrain.streetY(at[0], at[1]) - GROUND;
		try {
			for (int dz = -2; dz <= 2; dz++) {
				for (int dx = -2; dx <= 2; dx++) {
					int x = at[0] + dx, z = at[1] + dz;
					if (!inChunk(x, z) || Math.abs(dx) == 2 && Math.abs(dz) == 2) {
						continue;
					}
					set(x, GROUND - 1, z, STONE);
					set(x, GROUND, z, lastre);
					for (int y = 1; y <= 5; y++) {
						set(x, GROUND + y, z, AIR);
					}
					if (dx != 0 || dz != 0 || iron == null || part == null) {
						set(x, GROUND + 1, z, Blocks.SMOOTH_STONE_SLAB.defaultBlockState());
					} else {
						for (int k = 0; k < part.getPossibleValues().size(); k++) {
							set(x, GROUND + 1 + k, z, iron.setValue(part, k));
						}
					}
				}
			}
		} finally {
			liftOverride = NO_LIFT;
		}
	}

	private static volatile BlockState[] harbourLamp;

	/** The ten parts of the great lamp standard of the harbour (E-03), looked up by name; empty if it is missing. */
	private static BlockState[] harbourLampParts() {
		BlockState[] parts = harbourLamp;
		if (parts == null) {
			parts = new BlockState[0];
			Block block = BuiltInRegistries.BLOCK.getOptional(TrapaniIds.id("lampione_grande")).orElse(null);
			if (block != null && block.getStateDefinition().getProperty("part") instanceof IntegerProperty part) {
				parts = new BlockState[part.getPossibleValues().size()];
				for (int k = 0; k < parts.length; k++) {
					parts[k] = block.defaultBlockState().setValue(part, k);
				}
			}
			harbourLamp = parts;
		}
		return parts;
	}

	/**
	 * The great lamp standards of the quays (TF-12, E-03): on the land of the harbour, two blocks back from the edge of
	 * the water, off the roads, about one every thirty blocks of quay, where all ten blocks are free.
	 */
	private void harbourLamps() {
		BlockState[] parts = harbourLampParts();
		if (parts.length == 0) {
			return;
		}
		for (int lz = 0; lz < 16; lz++) {
			for (int lx = 0; lx < 16; lx++) {
				int dx = lx + M, dz = lz + M, i = dz * W + dx, x = x0 + lx, z = z0 + lz;
				if (!land[i] || fore[i] || building[i] >= 0 || road[i] >= 0 || isCoast(i) || !waterWithin(dx, dz, 2)
						|| CityHash.at(x, z, 53) % 31 != 0 || otherLamp(x, z)
						|| !(area[i] >= 0 && data.areas().get(area[i]).kind() == AreaKind.HARBOUR || nearPier(x, z, 24))) {
					continue;
				}
				boolean free = true;
				for (int k = 0; k < parts.length && free; k++) {
					free = get(x, GROUND + 1 + k, z).isAir();
				}
				if (free) {
					for (int k = 0; k < parts.length; k++) {
						set(x, GROUND + 1 + k, z, parts[k]);
					}
				}
			}
		}
	}

	/** Whether another lamp of the quays may stand within ten blocks: of two so near only the first by its number stays. */
	private static boolean otherLamp(int x, int z) {
		int own = CityHash.at(x, z, 53);
		for (int oz = -10; oz <= 10; oz++) {
			for (int ox = -10; ox <= 10; ox++) {
				int h = CityHash.at(x + ox, z + oz, 53);
				if (h % 31 == 0 && (h < own || h == own && (oz < 0 || oz == 0 && ox < 0)) && ox * ox + oz * oz <= 100) {
					return true;
				}
			}
		}
		return false;
	}

	/** The ground the quays of the harbour are made of, not a beach nor a basin of the salt pans. */
	private boolean quay(int i, int x, int z) {
		AreaKind ak = area[i] >= 0 ? data.areas().get(area[i]).kind() : null;
		return land[i] && !fore[i] && !deck[i] && HarbourWorks.harbour(x, z) && building[i] < 0 && plan[i] == null && ak != AreaKind.BEACH && ak != AreaKind.SAND
				&& ak != AreaKind.SALT_POND && ak != AreaKind.BREAKWATER;
	}

	/**
	 * The edge of the quays of the harbour (MA-03, E-50 to E-55): the kerb of dressed stone, a bollard every eight metres with
	 * a rope coiled by some of them, old tyres on the face between one and the next, a ladder now and then; and where the
	 * fishermen are, a step back from the edge, their nets, their traps and their crates.
	 */
	private void quays() {
		for (int lz = 0; lz < 16; lz++) {
			for (int lx = 0; lx < 16; lx++) {
				int dx = lx + M, dz = lz + M, i = dz * W + dx, x = x0 + lx, z = z0 + lz;
				if (!HarbourWorks.harbour(x, z)) {
					continue;
				}
				for (Direction d : SIDES) {
					int nx = dx + d.getStepX(), nz = dz + d.getStepZ(), j = nz * W + nx, along = d.getStepX() != 0 ? z : x;
					if (!land[i] && quay(j, gx + nx, gz + nz)) {
						face(x, z, d, along, GROUND + lift[j]);
						break;
					}
					if (quay(i, x, z) && !land[j]) {
						edge(x, z, i, d, along);
						break;
					}
					if (HarbourWorks.fishermen(x, z) && road[i] < 0 && quay(i, x, z) && !isCoast(i) && quay(j, gx + nx, gz + nz) && isCoast(j)) {
						gear(x, z, d);
						break;
					}
				}
			}
		}
	}

	private void edge(int x, int z, int i, Direction sea, int along) {
		if (road[i] < 0 || !data.roads().get(road[i]).kind().carriesCars()) {
			set(x, GROUND, z, it.trapanimafia.world.Materiali.PIETRA_DA_TAGLIO.defaultBlockState());
		}
		int k = Math.floorMod(along, 8);
		if (!get(x, GROUND + 1, z).isAir() || k > 1 || k == 1 && CityHash.at(x, z, 71) % 3 != 0 || it.trapanimafia.world.live.mare.Navigazione.landing(x, z)) {
			return;
		}
		BlockState piece = furniture(k == 0 ? "bitta" : "cima_avvolta", sea);
		if (piece != null) {
			set(x, GROUND + 1, z, piece);
		}
	}

	/** The water before a quay, whose wall is towards {@code wall} and goes up to the real height {@code top}. */
	private void face(int x, int z, Direction wall, int along, int top) {
		Direction out = wall.getOpposite();
		if (Math.floorMod(along, 16) == 4) {
			BlockState tyre = furniture("parabordo", out);
			if (tyre != null && getRaw(x, SEA + 1, z).isAir()) {
				setRaw(x, SEA + 1, z, tyre);
			}
		} else if (Math.floorMod(along, 48) == 20) {
			BlockState ladder = Blocks.LADDER.defaultBlockState().setValue(net.minecraft.world.level.block.LadderBlock.FACING, out);
			for (int y = SEA - 1; y <= top; y++) {
				if (y > SEA ? getRaw(x, y, z).isAir() : getRaw(x, y, z).is(Blocks.WATER)) {
					setRaw(x, y, z, ladder.setValue(net.minecraft.world.level.block.LadderBlock.WATERLOGGED, y <= SEA));
				}
			}
		}
	}

	private void gear(int x, int z, Direction sea) {
		int h = CityHash.at(x, z, 72) % 64;
		if (h >= 8 || !get(x, GROUND + 1, z).isAir()) {
			return;
		}
		BlockState piece = furniture(h < 3 ? "rete_pesca" : h < 5 ? "nassa" : h < 7 ? "cassetta_pesce" : "ancora", SIDES[CityHash.at(x, z, 73) % 4]);
		if (piece != null) {
			set(x, GROUND + 1, z, piece);
		}
	}

	/** A pier or a breakwater of OSM within {@code r} blocks: the quays of the harbour. */
	private boolean nearPier(int x, int z, int r) {
		for (int ri : index.roads(x - r, z - r, x + r, z + r)) {
			Road rd = data.roads().get(ri);
			if ((rd.kind() == RoadKind.PIER || rd.kind() == RoadKind.BREAKWATER) && rd.line().distance(x * 10.0 + 5, z * 10.0 + 5) <= r * 10.0) {
				return true;
			}
		}
		return false;
	}

	/** The water within {@code r} cells (the quay's edge). */
	private boolean waterWithin(int dx, int dz, int r) {
		for (int oz = -r; oz <= r; oz++) {
			for (int ox = -r; ox <= r; ox++) {
				int nx = dx + ox, nz = dz + oz;
				if (nx >= 0 && nz >= 0 && nx < W && nz < W && !land[nz * W + nx]) {
					return true;
				}
			}
		}
		return false;
	}

	/** The tree of a park, a garden, a grove, a wood or a cemetery of Trapani, by the kind of the place. */
	private static TreeKind parkTree(AreaKind ak, int h) {
		return switch (ak) {
			case FOREST -> h % 4 == 0 ? TreeKind.CONIFERA : TreeKind.PINO;
			case ORCHARD -> h % 3 == 0 ? TreeKind.AGRUMI : TreeKind.OLIVO;
			case CEMETERY -> TreeKind.CIPRESSO;
			case MILITARY -> h % 5 == 0 ? TreeKind.OLIVO : TreeKind.PINO;
			case SCRUB, MEADOW -> h % 2 == 0 ? TreeKind.OLIVO : TreeKind.OLEANDRO;
			default -> switch ((h / 3) % 7) {
				case 0, 5 -> TreeKind.ERITRINA;
				case 1, 6 -> TreeKind.FICUS_TONDO;
				case 2 -> TreeKind.PHOENIX_CANARIENSIS;
				case 3 -> TreeKind.WASHINGTONIA;
				default -> TreeKind.OLEANDRO;
			};
		};
	}

	/** The trees of the gardens of Erice, in the fog and the wind of 750 metres: pines, cedars, cypresses; no palms up there but a few. */
	private static final TreeKind[] ERICE_TREES = {TreeKind.PINO, TreeKind.PINO, TreeKind.PINO, TreeKind.CONIFERA, TreeKind.CONIFERA, TreeKind.CIPRESSO,
			TreeKind.LATIFOGLIA, TreeKind.LATIFOGLIA, TreeKind.OLEANDRO, TreeKind.PHOENIX_CANARIENSIS};

	/** The ground of the Giardino del Balio between its winding paths (TF-23): a low hedge here and there along them, flowers in patches, ferns under the trees. */
	private void balioBed(int x, int z, int i, int h) {
		if (!inChunk(x, z) || !get(x, GROUND + 1, z).isAir() || !get(x, GROUND, z).is(Blocks.GRASS_BLOCK)) {
			return;
		}
		int patch = CityHash.at(Math.floorDiv(x, 5), Math.floorDiv(z, 5), 67), path = steps(i, 4);
		if (path == 1 && patch % 3 == 0) {
			set(x, GROUND + 1, z, it.trapanimafia.world.Verde.SIEPE.defaultBlockState());
		} else if (path <= 4 && patch % 5 == 1 && h % 2 == 0) {
			set(x, GROUND + 1, z, VILLA_FLOWERS[patch / 5 % VILLA_FLOWERS.length].defaultBlockState());
		} else if (h % 7 == 0) {
			set(x, GROUND + 1, z, (h % 3 == 0 ? Blocks.FERN : Blocks.SHORT_GRASS).defaultBlockState());
		} else if (h % 41 == 0) {
			set(x, GROUND + 1, z, Blocks.AZALEA.defaultBlockState());
		}
	}

	/** How many steps from column i the nearest street or path is, looking no further than {@code reach} (at most the margin). */
	private int steps(int i, int reach) {
		int dx = i % W, dz = i / W, best = reach + 1;
		for (int oz = -reach; oz <= reach; oz++) {
			for (int ox = -reach; ox <= reach; ox++) {
				int nx = dx + ox, nz = dz + oz;
				if (nx >= 0 && nz >= 0 && nx < W && nz < W && road[nz * W + nx] >= 0) {
					best = Math.min(best, Math.max(Math.abs(ox), Math.abs(oz)));
				}
			}
		}
		return best;
	}

	private static final Block[] VILLA_FLOWERS = {Blocks.POPPY, Blocks.AZURE_BLUET, Blocks.OXEYE_DAISY, Blocks.PINK_TULIP, Blocks.ALLIUM, Blocks.DANDELION};

	/** A bed of the Villa: its trees are the ones OSM has; here grass, flowers and a few low bushes. */
	private void villaBed(int x, int z, int i, int h) {
		if (!inChunk(x, z) || villa.ground(x, z) != VillaMargherita.Ground.BED || !get(x, GROUND + 1, z).isAir() || !get(x, GROUND, z).is(Blocks.GRASS_BLOCK)) {
			return;
		}
		if (villa.rim(x, z)) {
			set(x, GROUND + 1, z, it.trapanimafia.world.Verde.SIEPE.defaultBlockState());
			return;
		}
		// the flowers in patches of one kind, as gardeners plant them
		int patch = CityHash.at(Math.floorDiv(x, 4), Math.floorDiv(z, 4), 61);
		if (h % 43 == 0) {
			set(x, GROUND + 1, z, Blocks.FLOWERING_AZALEA.defaultBlockState());
		} else if (patch % 4 == 0 && h % 3 != 0) {
			set(x, GROUND + 1, z, VILLA_FLOWERS[patch / 4 % VILLA_FLOWERS.length].defaultBlockState());
		} else if (h % 9 == 0) {
			set(x, GROUND + 1, z, Blocks.SHORT_GRASS.defaultBlockState());
		}
	}

	/** The lamps, the benches and the busts of the Villa, each on the ground it finds. */
	private void villaFurniture() {
		if (villa == null) {
			return;
		}
		for (VillaMargherita.Piece p : villa.pieces()) {
			Direction facing = Direction.byName(p.facing());
			BlockState state = p.x() < x0 - 2 || p.x() > x0 + 17 || p.z() < z0 - 2 || p.z() > z0 + 17 ? null : furniture(p.id(), facing);
			if (state == null || !(state.getBlock().getStateDefinition().getProperty("part") instanceof IntegerProperty part)) {
				continue;
			}
			boolean bench = p.id().startsWith("panchina");
			Direction right = facing.getClockWise();
			for (int k = 0; k < part.getPossibleValues().size(); k++) {
				int x = p.x() + (bench ? k * right.getStepX() : 0), z = p.z() + (bench ? k * right.getStepZ() : 0), y = GROUND + 1 + (bench ? 0 : k);
				if (inChunk(x, z) && get(x, y, z).isAir() && !get(x, GROUND, z).isAir()) {
					liftOverride = liftOf(p.x(), p.z()); // a bench in one piece, even where the ground steps
					set(x, y, z, state.setValue(part, k));
					liftOverride = NO_LIFT;
				}
			}
		}
	}

	/** The plants seen in the photographs and missing from the map (Giardini). */
	private void seenPlants() {
		for (Giardini.Pianta p : Giardini.near(x0, z0, x0 + 15, z0 + 15, 5)) {
			int ground = treeGround(p.x(), p.z());
			if (ground != Integer.MIN_VALUE) {
				Trees.build(p.kind(), p.x(), ground, p.z(), p.metres(), 5, treePlacer);
			}
		}
	}

	/** The palms along the Viale delle Palme, where OSM has only a few of them: the Canary palm and, one in three, the Washingtonia. */
	private void villaPalms() {
		if (villa == null) {
			return;
		}
		int m = CityIndex.TREE_MARGIN;
		for (int[] p : villa.palms()) {
			if (p[0] < x0 - m || p[0] > x0 + 15 + m || p[1] < z0 - m || p[1] > z0 + 15 + m || nearMappedTree(p[0], p[1])) {
				continue;
			}
			int ground = treeGround(p[0], p[1]);
			if (ground == Integer.MIN_VALUE) {
				continue;
			}
			TreeKind kind = CityHash.at(p[0], p[1], 83) % 3 == 0 ? TreeKind.WASHINGTONIA : TreeKind.PHOENIX_CANARIENSIS;
			Trees.build(kind, p[0], ground, p[1], Trees.height(kind, 0, CityHash.at(p[0], p[1], 31)), m, treePlacer);
		}
	}

	/** Builds a tree inside this chunk only, where nothing stands yet. */
	private final Trees.Placer treePlacer = this::plant;

	private void plant(int x, int y, int z, BlockState state) {
		if (!inChunk(x, z)) {
			return;
		}
		int i = (z - gz) * W + x - gx;
		if (y <= GROUND + lift[i] + 2 && (deck[i] || road[i] >= 0) && state.getBlock() instanceof net.minecraft.world.level.block.LeavesBlock && !state.is(it.trapanimafia.world.Verde.FOGLIE_OLEANDRO)) {
			return; // a crown that comes up from the street below never closes the way of who walks up here
		}
		if (getRaw(x, y, z).isAir() || !(state.getBlock() instanceof net.minecraft.world.level.block.LeavesBlock) && planted(getRaw(x, y, z))) {
			setRaw(x, y, z, state);
		}
	}

	/** What gives way to a trunk: the grass, the flowers and the hedges of a bed. A tree whose foot was a daisy hung in the air. */
	private static boolean planted(BlockState s) {
		return s.canBeReplaced() && s.getFluidState().isEmpty() || s.getBlock() instanceof net.minecraft.world.level.block.FlowerBlock || s.is(it.trapanimafia.world.Verde.SIEPE) || s.is(Blocks.FLOWERING_AZALEA);
	}

	/** A tree of OpenStreetMap stands within five blocks, or the great ficus over the place: the park does not add one of its own. */
	private boolean nearMappedTree(int x, int z) {
		for (int t : index.trees(x - 5, z - 5, x + 5, z + 5)) {
			CityFeatures.Tree tree = data.trees().get(t);
			int far = Math.max(Math.abs(tree.blockX() - x), Math.abs(tree.blockZ() - z));
			if (far <= 5 || far <= 11 && TreeKind.of(data.string(tree.species())) == TreeKind.FICUS_GRANDE) {
				return true;
			}
		}
		return false;
	}

	/**
	 * The trees of OpenStreetMap with their species (TF-13): the coral trees of the avenues, the ficus of the Villa, the
	 * palms of the harbour. Each chunk builds its share of every crown that reaches it.
	 */
	private void mappedTrees() {
		for (int t : index.trees(x0, z0, x0 + 15, z0 + 15)) {
			CityFeatures.Tree tree = data.trees().get(t);
			int tx = tree.blockX(), tz = tree.blockZ();
			int ground = treeGround(tx, tz);
			if (ground == Integer.MIN_VALUE) {
				continue;
			}
			TreeKind kind = TreeKind.of(data.string(tree.species()), (tree.flags() & CityFeatures.Tree.ROW) != 0, inPark(tx, tz));
			if (kind == TreeKind.FICUS && it.trapanimafia.world.Viali.of(data).at(tx, tz) == null) {
				kind = TreeKind.FICUS_TONDO; // only those of the avenues are pruned flat
			}
			if (villa != null && data.string(tree.species()) == null && villa.palm(tx, tz)) {
				kind = CityHash.at(tx, tz, 83) % 3 == 0 ? TreeKind.WASHINGTONIA : TreeKind.PHOENIX_CANARIENSIS; // the Viale delle Palme, where the map only says that there is a tree
			}
			int height = Trees.height(kind, tree.heightDm(), CityHash.at(tx, tz, 31));
			if (kind == TreeKind.FICUS_GRANDE) {
				ficusBed(tx, ground, tz);
			}
			Trees.build(kind, tx, ground, tz, height, CityIndex.TREE_MARGIN, treePlacer);
			if (inChunk(tx, tz)) {
				GenerationStats.trees.incrementAndGet();
				if (stepSlabMap().containsKey(getRaw(tx, ground, tz).getBlock())) {
					setRaw(tx, ground, tz, it.trapanimafia.world.Materiali.FORMELLA_ALBERO.defaultBlockState()); // a square of earth in the paving
				}
			}
		}
	}

	/** The round bed of a great ficus: earth and roots, as far as its buttresses go, without hedges and flowers; never over a path. */
	private void ficusBed(int tx, int ground, int tz) {
		for (int z = Math.max(z0, tz - 7); z <= Math.min(z0 + 15, tz + 7); z++) {
			for (int x = Math.max(x0, tx - 7); x <= Math.min(x0 + 15, tx + 7); x++) {
				int i = (z - gz) * W + x - gx, d = (x - tx) * (x - tx) + (z - tz) * (z - tz);
				if (d <= 50 && road[i] < 0 && building[i] < 0 && plan[i] == null && land[i] && getRaw(x, ground, z).canOcclude()) {
					if (planted(getRaw(x, ground + 1, z))) {
						setRaw(x, ground + 1, z, AIR);
					}
					setRaw(x, ground, z, (CityHash.at(x, z, 77) % 3 == 0 ? Blocks.ROOTED_DIRT : CityHash.at(x, z, 78) % 4 == 0 ? Blocks.PODZOL : Blocks.COARSE_DIRT).defaultBlockState());
				}
			}
		}
	}

	/**
	 * The flowers of Erice (TF-23): pots of geraniums beside the doors of its houses and along the walls of its little
	 * courtyards, on the cobbles, never in the way of who walks by.
	 */
	private void geraniums() {
		if (GROUND + lift[(M + 8) * W + M + 8] < SEA + 380) {
			return; // not up there
		}
		for (int b : index.buildings(x0 - 3, z0 - 3, x0 + 18, z0 + 18)) {
			Building bd = data.buildings().get(b);
			if (bd.kind().isReligious() || Monument.ofBuilding(data, b) != null) {
				continue;
			}
			for (Lot l : bd.lots()) {
				int[] out = l.doorX() == Integer.MIN_VALUE ? null : it.trapanimafia.world.CityTerrain.doorSide(data, index, l.doorX(), l.doorZ());
				if (out == null) {
					continue;
				}
				int dx = out[0] - l.doorX(), dz = out[1] - l.doorZ();
				for (int side = -1; side <= 1; side += 2) {
					int x = out[0] + side * dz, z = out[1] + side * dx;
					if (CityHash.at(x, z, 41) % 3 == 0) {
						pot(x, z, side(new int[] {dx, dz}));
					}
				}
			}
		}
		for (int z = z0; z < z0 + 16; z++) {
			for (int x = x0; x < x0 + 16; x++) {
				int i = (z - gz) * W + x - gx;
				if (road[i] < 0 && carEdge[i] > 3 && erice(i) && CityHash.at(x, z, 43) % 9 == 0 && besideBuilding(x - gx, z - gz)
						&& (area[i] < 0 || data.areas().get(area[i]).kind() == AreaKind.RESIDENTIAL)) {
					pot(x, z, Direction.NORTH);
				}
			}
		}
	}

	private void pot(int x, int z, Direction facing) {
		BlockState pot = inChunk(x, z) ? furniture(CityHash.at(x, z, 45) % 4 == 0 ? "vaso_basilico" : "vaso_gerani", facing) : null;
		int i = (z - gz) * W + x - gx;
		if (pot == null || building[i] >= 0 || plan[i] != null || barrier[i] >= 0 || !land[i] || road[i] >= 0 && roadDist[i] < 1.6f) {
			return;
		}
		if (get(x, GROUND + 1, z).isAir() && get(x, GROUND, z).isSolidRender()) {
			set(x, GROUND + 1, z, pot);
		}
	}

	/** Whether column (x, z) lies in a park (the Villa Margherita, the gardens of the squares). */
	private boolean inPark(int x, int z) {
		for (int a : index.areas(x, z, x, z)) {
			CityFeatures.Area area = data.areas().get(a);
			if (area.kind() == AreaKind.PARK && area.shape().containsBlock(x, z)) {
				return true;
			}
		}
		return false;
	}

	/** The ground under a tree of OSM, or MIN_VALUE where none can stand: the water, a building, a carriageway. */
	private int treeGround(int x, int z) {
		if (!it.trapanimafia.world.CityTerrain.land(data, x, z)) {
			return Integer.MIN_VALUE;
		}
		for (int b : index.buildings(x, z, x, z)) {
			if (data.buildings().get(b).shape().containsBlock(x, z)) {
				return Integer.MIN_VALUE;
			}
		}
		var rails = rotaie == null ? null : it.trapanimafia.world.live.treno.LineaMilo.proietta(x + 0.5, z + 0.5);
		if (rails != null && rails.lontano() < 5 && it.trapanimafia.world.live.treno.LineaMilo.sezione(rails.s()) != it.trapanimafia.world.live.treno.LineaMilo.Sezione.GALLERIA) {
			return Integer.MIN_VALUE;
		}
		StreetLevels.Pick pick = StreetLevels.pick(data, index, x, z, true);
		if (pick.road() >= 0 && StreetLevels.carriageway(data.roads().get(pick.road()))) {
			return Integer.MIN_VALUE;
		}
		return StreetLevels.level(data, pick, x, z, true);
	}
}
