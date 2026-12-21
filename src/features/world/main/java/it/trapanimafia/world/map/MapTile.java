package it.trapanimafia.world.map;

import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TerrainModel;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums;
import it.trapanimafia.world.city.CityEnums.Landmark;
import it.trapanimafia.world.city.CityEnums.RoadKind;
import it.trapanimafia.world.city.CityFeatures.Area;
import it.trapanimafia.world.city.CityFeatures.Barrier;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.city.Polygon2;
import it.trapanimafia.world.city.Polyline2;
import it.trapanimafia.world.gen.SaltPans;

/**
 * A square of the map of the city, drawn from the same data the city is built from: sea with its depths, fields and parks, the
 * basins of the salt pans, streets by importance, houses, monuments in red, the relief of Monte Erice (NC-13). Pure: it runs on
 * any thread and the tests look at it as a picture. {@link MapView} puts the tiles together, for the minimap and for the phone.
 */
public final class MapTile {
	/** Pixels along a side of a tile. */
	public static final int SIZE = 128;
	/** The levels: level 0 has two pixels for each block, every next one half as many. */
	public static final int LEVELS = 6;
	/** Samples along a side of each pixel: edges are smooth. */
	private static final int SS = 2;
	private static final int N = SIZE * SS;

	private static final int LAND = 0xF1EADB, WALLS = 0x8E7B63, ROCKS = 0xCFC8BC, RAIL = 0x8A8683;
	private static final int HOUSE = 0xDAC5A8, HOUSE_EDGE = 0xB49C7E, CHURCH = 0xC9986A, PUBLIC = 0xCDB4C6, SHED = 0xCFC8C1, MONUMENT = 0xC4523E;

	private final CityData data;
	/** Blocks for each sample, and the corner of the tile in blocks. */
	private final double step, ox, oz;
	private final int[] px = new int[N * N];
	private final double[][] holder = {new double[32]};

	private MapTile(CityData data, double step, double ox, double oz) {
		this.data = data;
		this.step = step;
		this.ox = ox;
		this.oz = oz;
	}

	/** How many blocks a pixel of a level covers: 0.5, 1, 2, 4... */
	public static double blocks(int level) {
		return Math.scalb(0.5, level);
	}

	/**
	 * The tile (tx, tz) of a level wherever it is: the city, the squares of the province it touches, each for its own part, and by the terrain alone the sea and
	 * the hills nobody has drawn.
	 */
	public static int[] draw(int level, int tx, int tz) {
		double blocks = blocks(level), side = SIZE * blocks;
		int x0 = (int) Math.floor(tx * side), z0 = (int) Math.floor(tz * side), x1 = (int) Math.ceil((tx + 1) * side) - 1, z1 = (int) Math.ceil((tz + 1) * side) - 1;
		CityRepository.Loaded whole = CityRepository.get();
		if (whole != null && whole.data().inRegion(x0, z0) && whole.data().inRegion(x1, z1)) {
			return draw(whole.data(), whole.index(), level, tx, tz);
		}
		java.util.Map<Object, int[]> drawn = new java.util.IdentityHashMap<>();
		int[] out = new int[SIZE * SIZE];
		Object nothing = new Object();
		for (int j = 0; j < SIZE; j++) {
			for (int i = 0; i < SIZE; i++) {
				CityRepository.Loaded at = CityRepository.at((int) Math.floor((tx * SIZE + i + 0.5) * blocks), (int) Math.floor((tz * SIZE + j + 0.5) * blocks));
				int[] tile = drawn.get(at == null ? nothing : at);
				if (tile == null) {
					tile = at == null ? blank(blocks, tx * side, tz * side) : draw(at.data(), at.index(), level, tx, tz);
					drawn.put(at == null ? nothing : at, tile);
				}
				out[j * SIZE + i] = tile[j * SIZE + i];
			}
		}
		return out;
	}

	/** A tile with the heights and the depths only. */
	private static int[] blank(double blocks, double ox, double oz) {
		MapTile t = new MapTile(null, blocks / SS, ox, oz);
		t.ground();
		t.relief();
		return t.shrink();
	}

	/** The tile (tx, tz) of a level: {@link #SIZE} x {@link #SIZE} opaque colours, row by row from the north-west. */
	public static int[] draw(CityData data, CityIndex index, int level, int tx, int tz) {
		double blocks = blocks(level), side = SIZE * blocks;
		MapTile t = new MapTile(data, blocks / SS, tx * side, tz * side);
		int x0 = (int) Math.floor(t.ox) - 2, z0 = (int) Math.floor(t.oz) - 2, x1 = (int) Math.ceil(t.ox + side) + 2, z1 = (int) Math.ceil(t.oz + side) + 2;
		t.ground();
		for (int a : index.areas(x0, z0, x1, z1)) {
			t.area(data.areas().get(a));
		}
		t.salt(index, x0, z0, x1, z1);
		t.relief();
		int[] roads = index.roads(x0, z0, x1, z1);
		for (int pass = 0; pass < 2; pass++) {
			// first every edge, then every carriageway: the streets open into each other
			for (int rank = 0; rank <= 5; rank++) {
				for (int r : roads) {
					Road road = data.roads().get(r);
					if (rank(road.kind()) == rank) {
						t.road(road, blocks, pass == 0);
					}
				}
			}
		}
		for (int b : index.buildings(x0, z0, x1, z1)) {
			t.building(data.buildings().get(b), blocks);
		}
		if (blocks <= 4) {
			for (int b : index.barriers(x0, z0, x1, z1)) {
				Barrier wall = data.barriers().get(b);
				if (wall.kind() == CityEnums.BarrierKind.CITY_WALL) {
					t.line(wall.line(), Math.max(1.1, blocks * 0.8), WALLS, 0, 0);
				}
			}
		}
		return t.shrink();
	}

	private static int rank(RoadKind kind) {
		return switch (kind) {
			case MOTORWAY, TRUNK -> 5;
			case PRIMARY -> 4;
			case SECONDARY -> 3;
			case TERTIARY -> 2;
			case RESIDENTIAL, UNCLASSIFIED, LIVING_STREET, PEDESTRIAN -> 1;
			default -> 0;
		};
	}

	// ------------------------------------------------------------------ layers

	private void ground() {
		TerrainModel terrain = TerrainModel.get();
		for (int j = 0; j < N; j++) {
			double z = oz + (j + 0.5) * step;
			for (int i = 0; i < N; i++) {
				double x = ox + (i + 0.5) * step;
				double h = terrain == null ? Double.NaN : terrain.heightAt(x, z);
				if (data == null ? h > 0.5 : CityTerrain.land(data, (int) Math.floor(x), (int) Math.floor(z))) {
					px[j * N + i] = LAND;
					continue;
				}
				double depth = Double.isNaN(h) ? 30 : Math.max(0, -h);
				px[j * N + i] = mix(0xB4DDEA, 0x5E9DC8, Math.min(1, Math.sqrt(depth / 45)));
			}
		}
	}

	private void area(Area area) {
		int c = switch (area.kind()) {
			case RESIDENTIAL, COMMERCIAL, RETAIL -> 0xEFE5D3;
			case INDUSTRIAL, RAILWAY, CONSTRUCTION, BROWNFIELD, HARBOUR -> 0xE6E0D8;
			case MILITARY -> 0xE8DCD2;
			case FARMLAND -> 0xEFEACB;
			case VINEYARD, ORCHARD -> 0xDEE7B8;
			case OLIVE_GROVE, CITRUS_GROVE -> 0xCFDDB0;
			case SOLAR -> 0xB9C4D6;
			case QUARRY -> 0xE4DED2;
			case POOL -> 0x8FD3E8;
			case TANK -> 0xA9CDDC;
			case MEADOW, GRASS -> 0xD2E5B2;
			case SCRUB -> 0xD0DDAD;
			case FOREST -> 0xAFD097;
			case WETLAND -> 0xC3DBD2;
			case BARE_ROCK -> 0xDBD4C7;
			case SAND, BEACH -> 0xF7E5AC;
			case CEMETERY -> 0xBCD2B2;
			case PARK, GARDEN -> 0xBCDF9F;
			case PLAYGROUND -> 0xD0EAB5;
			case PITCH -> 0xA2D293;
			case PARKING -> 0xE5E2DE;
			case PEDESTRIAN -> 0xF4E7DC;
			case PIER, BREAKWATER -> ROCKS;
			case WATER -> 0x93C5E4;
			case SALT_POND -> -1; // basin by basin (salt)
		};
		if (c >= 0) {
			fill(area.shape(), c);
		}
	}

	private void salt(CityIndex index, int x0, int z0, int x1, int z1) {
		boolean any = false;
		for (int a : index.areas(x0, z0, x1, z1)) {
			any |= data.areas().get(a).kind() == CityEnums.AreaKind.SALT_POND;
		}
		if (!any) {
			return;
		}
		SaltPans pans = SaltPans.of(data);
		int block = Math.max(1, (int) Math.round(1 / step)), lastX = Integer.MIN_VALUE, lastZ = Integer.MIN_VALUE, c = -1;
		for (int j = 0; j < N; j++) {
			int z = (int) Math.floor(oz + (j + 0.5) * step);
			if (j > 0 && block > 1 && z == lastZ) {
				// the samples of the same row of blocks
				for (int i = 0; i < N; i++) {
					if (salted[i] >= 0) {
						px[j * N + i] = salted[i];
					}
				}
				continue;
			}
			lastZ = z;
			lastX = Integer.MIN_VALUE;
			for (int i = 0; i < N; i++) {
				int x = (int) Math.floor(ox + (i + 0.5) * step);
				if (x != lastX) {
					lastX = x;
					SaltPans.Cell cell = pans.at(x, z);
					c = cell == null ? -1 : cell.bank() ? 0xDCCFB2 : switch (cell.pan().kind()) {
						case EVAPORATION -> 0x97CED2;
						case CONCENTRATION -> 0xE6BDBE;
						case BRINE -> 0xB2E0DB;
						case CRUST -> 0xF9F7F3;
						case DRY -> 0xDDD2BA;
					};
				}
				salted[i] = c;
				if (c >= 0) {
					px[j * N + i] = c;
				}
			}
		}
	}

	private final int[] salted = new int[N];

	/** The light from the north-west on the slopes of the hills, worked out every few metres and melted in between. */
	private void relief() {
		TerrainModel terrain = TerrainModel.get();
		if (terrain == null) {
			return;
		}
		double d = Math.max(6, step * 2);
		int cell = Math.max(1, (int) (4 / step)), n = N / cell + 2; // the terrain has a height every four metres
		float[] light = new float[n * n];
		boolean any = false;
		for (int j = 0; j < n; j++) {
			for (int i = 0; i < n; i++) {
				double x = ox + i * cell * step, z = oz + j * cell * step;
				double e = terrain.heightAt(x + d, z), w = terrain.heightAt(x - d, z), no = terrain.heightAt(x, z - d), s = terrain.heightAt(x, z + d);
				if (Double.isNaN(e + w + no + s) || Math.min(Math.min(e, w), Math.min(no, s)) < 1) {
					continue;
				}
				double slope = ((e - w) + (s - no)) / (2 * d); // a slope that looks to the north-west rises to the south-east
				if (Math.abs(slope) > 0.06) {
					light[j * n + i] = (float) Math.clamp(slope * 0.32, -0.28, 0.12);
					any = true;
				}
			}
		}
		if (!any) {
			return;
		}
		for (int j = 0; j < N; j++) {
			int gj = j / cell;
			float v = (j % cell) / (float) cell;
			for (int i = 0; i < N; i++) {
				int gi = i / cell, at = gj * n + gi;
				float u = (i % cell) / (float) cell;
				float l = (light[at] * (1 - u) + light[at + 1] * u) * (1 - v) + (light[at + n] * (1 - u) + light[at + n + 1] * u) * v;
				if (l != 0) {
					px[j * N + i] = scale(px[j * N + i], 1 + l);
				}
			}
		}
	}

	private void road(Road road, double blocks, boolean casing) {
		RoadKind kind = road.kind();
		int rank = rank(kind);
		if (blocks >= 4 && rank == 0 || blocks >= 8 && rank <= 1 || blocks >= 16 && rank <= 2) {
			return;
		}
		double real = road.widthDm() / 20.0;
		if (kind == RoadKind.RAIL) {
			if (!casing) {
				line(road.line(), Math.max(0.5, blocks * 0.7), RAIL, 3.0 * Math.max(1, blocks), 2.0 * Math.max(1, blocks));
			}
			return;
		}
		int fill, edge;
		double least;
		switch (kind) {
			case MOTORWAY, TRUNK -> {
				fill = 0xF0A48E;
				edge = 0xC7705A;
				least = 1.5;
			}
			case PRIMARY -> {
				fill = 0xFBD488;
				edge = 0xD7A751;
				least = 1.4;
			}
			case SECONDARY -> {
				fill = 0xFDEBAE;
				edge = 0xD5BD78;
				least = 1.15;
			}
			case TERTIARY -> {
				fill = 0xFFFFFF;
				edge = 0xC7BCA8;
				least = 0.9;
			}
			case PEDESTRIAN, LIVING_STREET -> {
				fill = 0xFBF1E6;
				edge = 0xD6C2AC;
				least = 0.6;
			}
			case PIER, BREAKWATER -> {
				fill = ROCKS;
				edge = 0xA79F92;
				least = 0.5;
			}
			case STEPS -> {
				if (!casing) {
					line(road.line(), Math.max(real, blocks * 0.6), 0xFBF1E6, 0, 0);
					line(road.line(), Math.max(real, blocks * 0.6), 0xC58F7C, 1.0 * Math.max(1, blocks), 1.0 * Math.max(1, blocks));
				}
				return;
			}
			case FOOTWAY, PATH, CYCLEWAY -> {
				if (!casing) {
					line(road.line(), Math.max(0.5, blocks * 0.5), 0xC69E78, 2.4 * Math.max(1, blocks), 1.6 * Math.max(1, blocks));
				}
				return;
			}
			case TRACK -> {
				if (!casing) {
					line(road.line(), Math.max(0.9, blocks * 0.5), 0xD9C69A, 0, 0);
				}
				return;
			}
			default -> {
				fill = 0xFFFFFF;
				edge = 0xCFC4B1;
				least = 0.7;
			}
		}
		double half = Math.max(real, blocks * least);
		if (casing) {
			line(road.line(), half + Math.max(0.5, blocks * 0.6), edge, 0, 0);
		} else {
			line(road.line(), half, fill, 0, 0);
		}
	}

	private void building(Building b, double blocks) {
		int c = b.landmark() != Landmark.NONE ? MONUMENT : b.kind().isReligious() ? CHURCH : switch (b.kind()) {
			case SCHOOL, UNIVERSITY, HOSPITAL, PUBLIC, GOVERNMENT, CIVIC, TRAIN_STATION, TRANSPORTATION -> PUBLIC;
			case INDUSTRIAL, WAREHOUSE, GARAGE, SHED, ROOF, GREENHOUSE, SERVICE, STADIUM, SPORTS -> SHED;
			case FORTIFICATION, CASTLE, TOWER, RUINS -> MONUMENT;
			default -> HOUSE;
		};
		fill(b.shape(), blocks >= 4 && c == HOUSE ? mix(HOUSE, HOUSE_EDGE, 0.2) : c);
		if (blocks <= 1) {
			int edge = c == HOUSE ? HOUSE_EDGE : scale(c, 0.78);
			for (int ring = 0; ring < b.shape().ringCount(); ring++) {
				int[] xs = b.shape().ringX(ring), zs = b.shape().ringZ(ring);
				for (int v = 0; v < xs.length; v++) {
					int w = (v + 1) % xs.length;
					segment(xs[v] / 10.0, zs[v] / 10.0, xs[w] / 10.0, zs[w] / 10.0, blocks * 0.45, edge, 0, 0, 0);
				}
			}
		}
	}

	// ------------------------------------------------------------------ drawing

	private void fill(Polygon2 shape, int c) {
		for (int j = Math.max(0, (int) ((shape.minZ / 10.0 - oz) / step) - 1); j < N; j++) {
			double z = (oz + (j + 0.5) * step) * 10;
			if (z < shape.minZ) {
				continue;
			}
			if (z > shape.maxZ) {
				break;
			}
			int n = shape.crossings(z, holder);
			for (int k = 0; k + 1 < n; k += 2) {
				int i0 = (int) Math.ceil((holder[0][k] / 10.0 - ox) / step - 0.5), i1 = (int) Math.ceil((holder[0][k + 1] / 10.0 - ox) / step - 0.5) - 1;
				for (int i = Math.max(0, i0); i <= Math.min(N - 1, i1); i++) {
					px[j * N + i] = c;
				}
			}
		}
	}

	/** A line of a given half width, in blocks, with dashes when {@code on} is more than 0. */
	private void line(Polyline2 l, double half, int c, double on, double off) {
		double s = 0;
		for (int v = 1; v < l.size(); v++) {
			double ax = l.x(v - 1) / 10.0, az = l.z(v - 1) / 10.0, bx = l.x(v) / 10.0, bz = l.z(v) / 10.0;
			segment(ax, az, bx, bz, half, c, on, off, s);
			s += Math.hypot(bx - ax, bz - az);
		}
	}

	private void segment(double ax, double az, double bx, double bz, double half, int c, double on, double off, double from) {
		int i0 = (int) Math.max(0, Math.floor((Math.min(ax, bx) - half - ox) / step)), i1 = (int) Math.min(N - 1, Math.ceil((Math.max(ax, bx) + half - ox) / step));
		int j0 = (int) Math.max(0, Math.floor((Math.min(az, bz) - half - oz) / step)), j1 = (int) Math.min(N - 1, Math.ceil((Math.max(az, bz) + half - oz) / step));
		double dx = bx - ax, dz = bz - az, len2 = dx * dx + dz * dz, len = Math.sqrt(len2);
		for (int j = j0; j <= j1; j++) {
			double z = oz + (j + 0.5) * step;
			for (int i = i0; i <= i1; i++) {
				double x = ox + (i + 0.5) * step;
				double t = len2 == 0 ? 0 : Math.clamp(((x - ax) * dx + (z - az) * dz) / len2, 0, 1);
				double ex = ax + t * dx - x, ez = az + t * dz - z;
				if (ex * ex + ez * ez <= half * half && (on <= 0 || (from + t * len) % (on + off) < on)) {
					px[j * N + i] = c;
				}
			}
		}
	}

	/** The samples of each pixel put together. */
	private int[] shrink() {
		int[] out = new int[SIZE * SIZE];
		for (int j = 0; j < SIZE; j++) {
			for (int i = 0; i < SIZE; i++) {
				int r = 0, g = 0, b = 0;
				for (int v = 0; v < SS; v++) {
					for (int u = 0; u < SS; u++) {
						int c = px[(j * SS + v) * N + i * SS + u];
						r += c >> 16 & 0xFF;
						g += c >> 8 & 0xFF;
						b += c & 0xFF;
					}
				}
				int n = SS * SS;
				out[j * SIZE + i] = 0xFF000000 | r / n << 16 | g / n << 8 | b / n;
			}
		}
		return out;
	}

	static int mix(int a, int b, double t) {
		int r = (int) Math.round((a >> 16 & 0xFF) * (1 - t) + (b >> 16 & 0xFF) * t), g = (int) Math.round((a >> 8 & 0xFF) * (1 - t) + (b >> 8 & 0xFF) * t);
		return r << 16 | g << 8 | (int) Math.round((a & 0xFF) * (1 - t) + (b & 0xFF) * t);
	}

	private static int scale(int c, double k) {
		int r = (int) Math.min(255, (c >> 16 & 0xFF) * k), g = (int) Math.min(255, (c >> 8 & 0xFF) * k), b = (int) Math.min(255, (c & 0xFF) * k);
		return r << 16 | g << 8 | b;
	}
}
