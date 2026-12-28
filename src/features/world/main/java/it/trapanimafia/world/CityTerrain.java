package it.trapanimafia.world;

import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Lot;
import it.trapanimafia.world.geo.TrapaniGrid;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;

import java.util.concurrent.ConcurrentHashMap;

/**
 * Where the ground is in the city built on the real terrain (docs/studi/TRAPANI_FEDELTA_VISIVA.md, TF-16, and NC-9).
 * <p>
 * The first cities stood all at one level, {@link TrapaniGrid#GROUND_Y}, two metres above the sea. Now the land follows
 * {@link TerrainModel}: the ground block of a column is the sea level plus the height in metres, at least one metre
 * above the water, so the old town is about five metres up and Erice about 750. Streets are cut into the hillside
 * ({@link StreetLevels}): level across, following the terrain along their axis, with their pavements. A building does
 * not follow the slope block by block: every lot of it (a palazzina) stands at the level of the street in front of its
 * door, so its walls and floors stay straight, its entrance is level with the pavement, and on a slope it sinks into
 * the hill on one side and rests on its base on the other. The sea keeps its level.
 * <p>
 * The generator builds with these same functions, so whoever places a citizen, a car, a sign or a check uses
 * {@link #groundY(int, int)} or {@link #standY(int, int)} and finds the ground where the generator put it.
 */
public final class CityTerrain {
	private CityTerrain() {
	}

	/** The ground block of the land at column (x, z) from the terrain alone (the flat ground outside the terrain). */
	public static int terrainY(int x, int z) {
		return terrainAt(x + 0.5, z + 0.5);
	}

	/** The ground block of the land under point (x, z) in block units (the flat ground outside the terrain). */
	public static int terrainAt(double x, double z) {
		return TerrainModel.groundBlock(x, z);
	}

	// ------------------------------------------------------------------ lots

	private static final Derivato<ConcurrentHashMap<Long, Integer>> LEVELS = new Derivato<>((data, index) -> new ConcurrentHashMap<>());

	/**
	 * The ground block of lot {@code lot} of building {@code b}: the level of the street in front of its door (the
	 * first side of the door, north, south, west, east, that is outside every building, as the generator opens the
	 * door); without a door, the terrain at the seed of the lot or at the middle of the building.
	 */
	public static int lotY(CityData data, CityIndex index, int b, int lot) {
		ConcurrentHashMap<Long, Integer> levels = LEVELS.of(data);
		long key = ((long) b << 20) | (lot & 0xFFFFF);
		Integer level = levels.get(key);
		if (level == null) {
			level = computeLotY(data, index, b, lot);
			levels.put(key, level);
		}
		return level;
	}

	private static final int[][] SIDES = {{0, -1}, {0, 1}, {-1, 0}, {1, 0}}; // north, south, west, east

	private static int computeLotY(CityData data, CityIndex index, int b, int lot) {
		Building building = data.buildings().get(b);
		int levelled = Spianate.casa(building.osmRef());
		if (levelled != Integer.MIN_VALUE) {
			return levelled;
		}
		double x, z;
		if (!building.lots().isEmpty()) {
			Lot l = building.lots().get(Math.max(0, Math.min(lot, building.lots().size() - 1)));
			if (l.doorX() != Integer.MIN_VALUE) {
				int[] out = doorSide(data, index, l.doorX(), l.doorZ());
				if (out != null) {
					return StreetLevels.at(data, index, out[0], out[1], land(data, out[0], out[1]));
				}
			}
			x = l.seedXDm() / 10.0;
			z = l.seedZDm() / 10.0;
		} else {
			x = (building.shape().minX + building.shape().maxX) / 20.0;
			z = (building.shape().minZ + building.shape().maxZ) / 20.0;
		}
		return terrainY((int) Math.floor(x), (int) Math.floor(z));
	}

	/**
	 * The side a door opens onto (NC-10): among its sides outside every building, the first one (north, south, west,
	 * east) on a street or its pavement; failing that, the first one outside every building, a courtyard maybe; null
	 * when the door is walled in. The generator, the level of the lot and the checks all use it.
	 */
	public static int[] doorSide(CityData data, CityIndex index, int x, int z) {
		int[] free = null;
		for (int[] s : SIDES) {
			int nx = x + s[0], nz = z + s[1];
			if (built(data, index, nx, nz)) {
				continue;
			}
			boolean landHere = land(data, nx, nz);
			StreetLevels.Pick pick = StreetLevels.pick(data, index, nx, nz, landHere);
			if (pick.road() >= 0 || pick.pavementOf() >= 0) {
				return new int[]{nx, nz};
			}
			if (free == null) {
				free = new int[]{nx, nz};
			}
		}
		return free;
	}

	/** Whether some building stands on column (x, z). */
	public static boolean built(CityData data, CityIndex index, int x, int z) {
		for (int b : index.buildings(x, z, x, z)) {
			if (data.buildings().get(b).shape().containsBlock(x, z)) {
				return true;
			}
		}
		return false;
	}

	// ------------------------------------------------------------------ open ground

	/**
	 * Whether column (x, z) is land as the generator decides it: the land mask inside the imported region; beyond it
	 * the west and north are open sea, the east and south inland.
	 */
	public static boolean land(CityData data, int x, int z) {
		if (data.inRegion(x, z)) {
			return data.landMask().isLand(x, z);
		}
		return x > data.regionMaxX() || z > data.regionMaxZ();
	}

	public static boolean land(CityRepository.Loaded city, int x, int z) {
		return land(city.data(), x, z);
	}

	/**
	 * The ground block of the open ground at column (x, z), as if no building stood there: a street at the level of its
	 * axis, a pavement at its carriageway's, other land at the terrain, the water at the deck level of piers and
	 * bridges. No building is looked up (vehicles, poles, benches).
	 */
	public static int streetY(int x, int z) {
		CityRepository.Loaded city = CityRepository.at(x, z);
		if (city == null) {
			return terrainY(x, z);
		}
		return StreetLevels.at(city.data(), city.index(), x, z, land(city.data(), x, z));
	}

	/**
	 * The ground block at column (x, z) as the generator builds it: the base of the lot inside a building, the open
	 * ground elsewhere. Looks the building up in the city data (the flat ground without data).
	 */
	public static int groundY(int x, int z) {
		CityRepository.Loaded city = CityRepository.at(x, z);
		if (city != null) {
			for (int b : city.index().buildings(x, z, x, z)) {
				Building building = city.data().buildings().get(b);
				if (building.shape().containsBlock(x, z)) {
					it.trapanimafia.world.gen.monument.Monument m = it.trapanimafia.world.gen.monument.Monument.ofBuilding(city.data(), b);
					if (m != null && m.whole() && !m.covers(x, z)) {
						break; // the open ground inside a castle: the generator leaves it to the terrain
					}
					return lotY(city.data(), city.index(), b, building.lotAt(x, z));
				}
			}
		}
		return streetY(x, z);
	}

	/** Where the feet of someone, or the wheels of something, on the street at column (x, z) are. */
	public static int streetStandY(double x, double z) {
		return streetY((int) Math.floor(x), (int) Math.floor(z)) + 1;
	}

	/**
	 * Where a wheel on the street at (x, z) rests: half a block higher on the half slab that the generator lays on the
	 * lower side of a step (NC-9) or as high as the piece of a slope, two pixels lower on a carriageway between its pavements
	 * ({@link StradaBlock}).
	 */
	public static double surfaceY(Level level, double x, double z) {
		int y = streetStandY(x, z);
		BlockPos pos = BlockPos.containing(x, y, z);
		if (!level.isLoaded(pos)) {
			return y; // never loads a chunk to find out
		}
		BlockState at = level.getBlockState(pos);
		return at.getBlock() instanceof SlabBlock && at.getValue(SlabBlock.TYPE) == SlabType.BOTTOM || StradaBlock.slope(at) ? y + Pendio.sotto(level, x, y, z, at) : y - 1 + Pendio.sotto(level, x, y - 1, z, level.getBlockState(pos.below()));
	}

	/** Whether the columns as far as some blocks from one can be looked at without loading a chunk for it. */
	public static boolean intorno(Level level, int x, int z, int far) {
		int u = x & 15, v = z & 15;
		return u >= far && u < 16 - far && v >= far && v < 16 - far
				|| level.hasChunk(x - far >> 4, z - far >> 4) && level.hasChunk(x + far >> 4, z - far >> 4) && level.hasChunk(x - far >> 4, z + far >> 4) && level.hasChunk(x + far >> 4, z + far >> 4);
	}

	/**
	 * The block the bottom of the sea is made of at a column of water: the depth of the real sea (EMODnet, through the terrain), at least two metres; twelve beyond the terrain; before a beach
	 * one wades in. The generator builds it with this.
	 */
	public static int fondale(CityData data, int x, int z, int minY) {
		TerrainModel t = TerrainModel.get();
		double h = t == null ? Double.NaN : t.heightAt(x + 0.5, z + 0.5);
		int sea = TrapaniGrid.SEA_SURFACE_Y, bed = Double.isNaN(h) ? TrapaniGrid.SEA_BED_Y : Math.max(minY + 2, Math.min(sea - 2, sea + (int) Math.round(h)));
		int wade = data == null ? 0 : Beaches.depth(data, x, z);
		return wade > 0 ? Math.max(bed, sea - wade) : bed;
	}

	/** Where the feet of someone standing at column (x, z) are: one block above the ground. */
	public static int standY(int x, int z) {
		return groundY(x, z) + 1;
	}

	public static int standY(double x, double z) {
		return standY((int) Math.floor(x), (int) Math.floor(z));
	}

	/** How many blocks the ground of column (x, z) stands above the flat ground of the first cities. */
	public static int lift(int x, int z) {
		return groundY(x, z) - TrapaniGrid.GROUND_Y;
	}
}
