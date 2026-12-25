package it.trapanimafia.provincia.client.fuoco;

import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums.AreaKind;
import it.trapanimafia.world.city.CityEnums.RoadKind;
import it.trapanimafia.world.city.CityEnums.RoofShape;
import it.trapanimafia.world.city.CityEnums.Surface;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.city.TreeKind;
import it.trapanimafia.world.gen.Campagna;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.TerrainModel;
import it.trapanimafia.world.geo.TrapaniGrid;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;

/**
 * The country as the camera of the drone sees it (phase 26 [VF-48]): the ground of the map with its fields, the trees where the generator plants them, the streets and the houses. In tiles worked out aside, of small cells near the drone
 * and of large ones far from it; what is not ready yet is fog. The world itself is not needed: nobody loads the country three hundred metres from the player only to look at it. Pure.
 */
final class Rilievo {
	/** Cells a side of a tile; the blocks of a cell near the drone and far from it, as powers of two; how many tiles are kept in mind round it. */
	static final int LATO = 64, FINE = 1, GROSSO = 3, INTORNO = 5;
	static final byte TERRA = 0, VERDE = 1, CASA = 2, STRADA = 3, ACQUA = 4;

	/** A tile: how high the top of each cell is, in tenths of a block, its colour in the light of the afternoon, what it is. */
	static final class Tessera {
		final short[] alto = new short[LATO * LATO];
		final int[] colore = new int[LATO * LATO];
		final byte[] cosa = new byte[LATO * LATO];
	}

	private final Map<Long, Tessera> vicine = new ConcurrentHashMap<>(), lontane = new ConcurrentHashMap<>();
	private final Set<Long> chieste = ConcurrentHashMap.newKeySet();
	private final Executor aside;
	private final boolean verde;

	/** @param month the month: the grass is green from the first rains to April */
	Rilievo(int month, Executor aside) {
		verde = month >= 11 || month < 5;
		this.aside = aside;
	}

	private static long key(int tx, int tz, int shift) {
		return ((long) tx << 34) ^ ((long) (tz & 0xFFFFFFFFL) << 2) ^ shift;
	}

	/** The tiles round a point, for a picture: those that are there; the others are asked for. */
	static final class Finestra {
		final Tessera[] fini = new Tessera[INTORNO * INTORNO], grosse = new Tessera[INTORNO * INTORNO];
		int fx, fz, gx, gz;

		/** How high the top is at a column, in blocks, and where it is written: -1 where nothing is known yet. */
		int trova(int x, int z) {
			int tx = (x >> 7) - fx, tz = (z >> 7) - fz;
			if (tx >= 0 && tz >= 0 && tx < INTORNO && tz < INTORNO) {
				Tessera t = fini[tz * INTORNO + tx];
				if (t != null) {
					ora = t;
					return ((z & 127) >> 1) * LATO + ((x & 127) >> 1);
				}
			}
			tx = (x >> 9) - gx;
			tz = (z >> 9) - gz;
			if (tx >= 0 && tz >= 0 && tx < INTORNO && tz < INTORNO) {
				Tessera t = grosse[tz * INTORNO + tx];
				if (t != null) {
					ora = t;
					return ((z & 511) >> 3) * LATO + ((x & 511) >> 3);
				}
			}
			return -1;
		}

		/** The tile {@link #trova} has found it in. */
		Tessera ora;

		boolean pronta() {
			return grosse[INTORNO * INTORNO / 2] != null;
		}
	}

	Finestra intorno(double x, double z) {
		Finestra w = new Finestra();
		int bx = (int) Math.floor(x), bz = (int) Math.floor(z), half = INTORNO / 2;
		w.fx = (bx >> 7) - half;
		w.fz = (bz >> 7) - half;
		w.gx = (bx >> 9) - half;
		w.gz = (bz >> 9) - half;
		// from the middle out: what is under it first
		for (int ring = 0; ring <= half; ring++) {
			for (int k = 0; k < INTORNO * INTORNO; k++) {
				int i = k % INTORNO, j = k / INTORNO;
				if (Math.max(Math.abs(i - half), Math.abs(j - half)) == ring) {
					w.grosse[k] = tessera(lontane, w.gx + i, w.gz + j, GROSSO);
					w.fini[k] = tessera(vicine, w.fx + i, w.fz + j, FINE);
				}
			}
		}
		return w;
	}

	private Tessera tessera(Map<Long, Tessera> kept, int tx, int tz, int shift) {
		long at = key(tx, tz, shift);
		Tessera t = kept.get(at);
		if (t == null && chieste.add(at)) {
			aside.execute(() -> {
				Tessera made = fai(tx * (LATO << shift), tz * (LATO << shift), shift);
				if (kept.size() > 220) {
					kept.clear(); // it has come a long way: what is behind is worked out again if it goes back
				}
				kept.put(at, made);
				chieste.remove(at);
			});
		}
		return t;
	}

	/** How high the top of what stands at a column is, in blocks: from the tiles that are there, else from the ground. For who flies. */
	double alto(double x, double z) {
		int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
		Tessera t = vicine.get(key(bx >> 7, bz >> 7, FINE));
		if (t != null) {
			return t.alto[((bz & 127) >> 1) * LATO + ((bx & 127) >> 1)] / 10.0;
		}
		return CityTerrain.terrainY(bx, bz) + 1 + 9; // there may be trees
	}

	// ------------------------------------------------------------------ a tile

	private static final int[] CREMA = {0xD8CEB8, 0xCFC3A8, 0xE2DAC8, 0xC9BDA6}, COPPI = {0xB0694A, 0xA8603F, 0xBC7855, 0x9E5B40};

	/** Works out a tile, from its corner. */
	Tessera fai(int x0, int z0, int shift) {
		Tessera t = new Tessera();
		int cell = 1 << shift, side = LATO * cell;
		TerrainModel model = TerrainModel.get();
		for (int i = 0; i < LATO * LATO; i++) {
			int x = x0 + i % LATO * cell + cell / 2, z = z0 + i / LATO * cell + cell / 2;
			CityRepository.Loaded data = CityRepository.at(x, z);
			int ground = CityTerrain.terrainY(x, z);
			if (data == null || !CityTerrain.land(data, x, z)) {
				t.alto[i] = (short) ((TrapaniGrid.SEA_SURFACE_Y + 1) * 10);
				t.colore[i] = tinta(0x2F6684, 1 + 0.05 * rumore(x >> 2, z >> 2, 1));
				t.cosa[i] = ACQUA;
				continue;
			}
			Campagna.Colonna c = Campagna.colonna(data.data(), data.index(), x, z, ripido(x, z, ground));
			double light = luce(model, x, z, Math.max(3, cell));
			t.alto[i] = (short) ((ground + 1) * 10);
			terra(t, i, c, x, z, light, cell, data.data());
		}
		CityRepository.Loaded data = CityRepository.at(x0 + side / 2, z0 + side / 2);
		if (data != null) {
			if (cell <= 2) {
				alberi(t, data, x0, z0, cell);
			}
			strade(t, data, x0, z0, cell);
			case_(t, data, x0, z0, cell);
		}
		return t;
	}

	private static boolean ripido(int x, int z, int ground) {
		return Math.abs(CityTerrain.terrainY(x + 2, z) - ground) >= 2 || Math.abs(CityTerrain.terrainY(x - 2, z) - ground) >= 2 || Math.abs(CityTerrain.terrainY(x, z + 2) - ground) >= 2 || Math.abs(CityTerrain.terrainY(x, z - 2) - ground) >= 2;
	}

	/** Between -1 and 1. */
	private static double rumore(int x, int z, int salt) {
		return (CityHash.at(x, z, 0x7D0 + salt) & 1023) / 511.5 - 1;
	}

	/** How much sun a slope takes, from the south-west and from above. */
	private static double luce(TerrainModel model, int x, int z, int d) {
		if (model == null) {
			return 1;
		}
		double dx = (model.heightAt(x + d, z) - model.heightAt(x - d, z)) / (2.0 * d), dz = (model.heightAt(x, z + d) - model.heightAt(x, z - d)) / (2.0 * d);
		if (Double.isNaN(dx) || Double.isNaN(dz)) {
			return 1;
		}
		double n = Math.sqrt(dx * dx + dz * dz + 1), dot = (dx * 0.42 + 0.78 - dz * 0.46) / n;
		return Math.clamp(0.42 + 0.76 * dot, 0.4, 1.22);
	}

	private static int tinta(int rgb, double light) {
		return 0xFF000000 | canale(rgb >> 16 & 255, light) << 16 | canale(rgb >> 8 & 255, light) << 8 | canale(rgb & 255, light);
	}

	private static int canale(int v, double light) {
		return Math.clamp((int) Math.round(v * light), 0, 255);
	}

	/** What the ground of a cell looks like, by what is grown on it. */
	private void terra(Tessera t, int i, Campagna.Colonna c, int x, int z, double light, int cell, CityData data) {
		double grain = 0.06 * rumore(x / 2, z / 2, 2) + 0.05 * rumore(x >> 3, z >> 3, 3);
		int earth = c.rossa() ? 0xA2603E : 0x8C6C4C, grass = verde ? 0x7C9A4E : 0xBFAE70, up = 0;
		int rgb;
		if (c.uso() == null) {
			AreaKind k = c.area();
			if (k == AreaKind.WATER || k == AreaKind.TANK || k == AreaKind.POOL || k == AreaKind.SALT_POND) {
				t.cosa[i] = ACQUA;
				rgb = k == AreaKind.SALT_POND ? 0xB59A98 : k == AreaKind.POOL ? 0x58B4C8 : 0x3C6E7C;
			} else if (it.trapanimafia.world.Beaches.sand(data, x, z) || k == AreaKind.SAND || k == AreaKind.BEACH) {
				rgb = 0xDCCB9E;
			} else {
				rgb = k == AreaKind.PARK || k == AreaKind.GARDEN || k == AreaKind.PITCH ? 0x7F9C56 : k == AreaKind.BARE_ROCK ? 0xB4AEA0 : k == AreaKind.INDUSTRIAL || k == AreaKind.PARKING || k == AreaKind.PEDESTRIAN ? 0xA8A59E : 0xB2A488;
			}
			t.colore[i] = tinta(rgb, light * (1 + grain));
			return;
		}
		boolean far = cell > 2;
		switch (c.uso()) {
			case BOSCO -> {
				rgb = far ? mischia(0x4A6236, 0x6B7C46, 0.5 + 0.5 * rumore(x >> 3, z >> 3, 4)) : 0x7E6E48;
				up = far ? 85 + (int) (18 * rumore(x >> 3, z >> 3, 5)) : 0;
				t.cosa[i] = VERDE;
			}
			case MACCHIA -> {
				boolean bush = CityHash.at(x >> 1, z >> 1, 0x7E1) % 100 < 46;
				rgb = far ? 0x8A8A54 : bush ? 0x66743E : verde ? 0x90944E : 0xB09E64;
				up = far ? 8 : bush ? 9 + CityHash.at(x >> 1, z >> 1, 0x7E2) % 10 : 0;
				t.cosa[i] = VERDE;
			}
			case PASCOLO -> rgb = grass;
			case INCOLTO -> rgb = mischia(grass, 0x98834E, 0.3 + 0.2 * rumore(x >> 2, z >> 2, 6));
			case GRANO -> rgb = verde ? 0x86A650 : 0xD6BA6C;
			case SULLA -> rgb = verde ? 0x8C9A5A : 0xA89C62;
			case MAGGESE -> rgb = mischia(earth, 0xC2A67C, 0.18 + 0.1 * ((far ? 0 : (x + z >> 1) & 1)));
			case MELONI, POMODORI -> rgb = !far && ((x >> 1) + (z >> 1) & 1) == 0 ? 0x6F8C46 : mischia(earth, 0xC2A67C, 0.25);
			case VIGNA, ALBERELLO -> {
				boolean row = !far && Math.floorMod(x, 6) < 3;
				rgb = far ? mischia(earth, 0x6E8A40, 0.42) : row ? 0x5F8238 : mischia(earth, 0xC2A67C, 0.3);
				up = row ? 13 : 0;
			}
			case ULIVETO, FRUTTETO, AGRUMETO -> rgb = far ? mischia(mischia(earth, grass, 0.5), c.uso() == Campagna.Uso.ULIVETO ? 0x7F8C68 : 0x46703A, 0.4) : mischia(earth, grass, 0.5 + 0.3 * rumore(x >> 2, z >> 2, 7));
			case PALUDE -> rgb = 0x74804E;
			case NUDO -> rgb = 0xB6B0A2;
			case GIARDINO -> rgb = mischia(grass, 0x7F9C56, 0.5);
			case SOLARE -> {
				rgb = Math.floorMod(z, 4) < 2 ? 0x28344E : 0x9C947A;
				up = Math.floorMod(z, 4) < 2 ? 14 : 0;
			}
			default -> rgb = 0xDCD6CA;
		}
		t.alto[i] += (short) up;
		t.colore[i] = tinta(rgb, light * (1 + grain));
	}

	private static int mischia(int a, int b, double part) {
		double k = Math.clamp(part, 0, 1);
		int out = 0;
		for (int s = 16; s >= 0; s -= 8) {
			out |= (int) Math.round((a >> s & 255) * (1 - k) + (b >> s & 255) * k) << s;
		}
		return out;
	}

	/** The crowns of the trees, each round its trunk: where the generator has them. */
	private void alberi(Tessera t, CityRepository.Loaded data, int x0, int z0, int cell) {
		int side = LATO * cell;
		for (int z = z0 - 4; z < z0 + side + 4; z++) {
			for (int x = x0 - 4; x < x0 + side + 4; x++) {
				int h = CityHash.at(x, z, 0x530) % 10_000;
				boolean grid = Math.floorMod(x, 8) >= 4 && Math.floorMod(x, 8) <= 5 && Math.floorMod(z, 8) >= 4 && Math.floorMod(z, 8) <= 5 || Math.floorMod(x, 6) >= 3 && Math.floorMod(x, 6) <= 4 && Math.floorMod(z, 6) >= 3 && Math.floorMod(z, 6) <= 4;
				if (h >= 210 && !grid || !CityTerrain.land(data, x, z)) { // no tree can stand there: it is not worth asking
					continue;
				}
				int ground = CityTerrain.terrainY(x, z);
				Campagna.Colonna c = Campagna.colonna(data.data(), data.index(), x, z, ripido(x, z, ground));
				if (c.albero() != null && data.index().buildings(x - 2, z - 2, x + 2, z + 2).length == 0) {
					chioma(t, c.albero(), c.uso(), x, z, ground + 1, x0, z0, cell);
				}
			}
		}
	}

	private static void chioma(Tessera t, TreeKind kind, Campagna.Uso use, int x, int z, int ground, int x0, int z0, int cell) {
		boolean orchard = use == Campagna.Uso.FRUTTETO || use == Campagna.Uso.AGRUMETO;
		double wide, high, dome;
		int rgb;
		switch (kind) {
			case PINO -> {
				wide = 3.9;
				high = 11.5;
				dome = 2.2;
				rgb = 0x4F6B36;
			}
			case CONIFERA -> {
				wide = 2.8;
				high = 12;
				dome = 6;
				rgb = 0x3C5A34;
			}
			case CIPRESSO -> {
				wide = 1.5;
				high = 12;
				dome = 5;
				rgb = 0x35502F;
			}
			case OLIVO -> {
				wide = 2.5;
				high = orchard ? 4 : 5.2;
				dome = 1.8;
				rgb = 0x7C8A62;
			}
			case AGRUMI -> {
				wide = 2.1;
				high = 4;
				dome = 1.6;
				rgb = 0x3F6A34;
			}
			case LATIFOGLIA -> {
				wide = 3.2;
				high = orchard ? 4 : 8;
				dome = 3;
				rgb = 0x5E7F3C;
			}
			default -> {
				wide = 2.6;
				high = 8;
				dome = 2;
				rgb = 0x64803E;
			}
		}
		double tall = high * (0.86 + (CityHash.at(x, z, 0x7F1) & 255) / 900.0), shade = 0.92 + (CityHash.at(x, z, 0x7F2) & 255) / 1500.0;
		int reach = (int) Math.ceil(wide / cell);
		int ci = Math.floorDiv(x - x0, cell), cj = Math.floorDiv(z - z0, cell);
		for (int j = Math.max(0, cj - reach); j <= Math.min(LATO - 1, cj + reach); j++) {
			for (int i = Math.max(0, ci - reach); i <= Math.min(LATO - 1, ci + reach); i++) {
				double dx = x0 + (i + 0.5) * cell - x - 0.5, dz = z0 + (j + 0.5) * cell - z - 0.5, d = Math.hypot(dx, dz) / wide;
				if (d > 1.05) {
					continue;
				}
				int at = j * LATO + i;
				short top = (short) Math.round((ground + tall - dome * d * d) * 10);
				if (top > t.alto[at]) {
					t.alto[at] = top;
					// the side of the sun, from the south-west, is lighter
					t.colore[at] = tinta(rgb, shade * (1 + 0.24 * (dz - dx) / wide * 0.7 - 0.1 * d) * (1 + 0.07 * rumore(x0 + i * cell, z0 + j * cell, 8)));
					t.cosa[at] = VERDE;
				}
			}
		}
	}

	/** The streets, walked along their middle. */
	private static void strade(Tessera t, CityRepository.Loaded data, int x0, int z0, int cell) {
		int side = LATO * cell;
		CityIndex index = data.index();
		for (int r : index.roads(x0 - 6, z0 - 6, x0 + side + 6, z0 + side + 6)) {
			Road road = data.data().roads().get(r);
			boolean cars = road.kind().carriesCars(), wide = road.kind().ordinal() <= RoadKind.TERTIARY.ordinal();
			if (cell > 2 && !wide || road.kind() == RoadKind.PIER || road.kind() == RoadKind.BREAKWATER) {
				continue;
			}
			boolean dirt = road.kind() == RoadKind.TRACK || road.kind() == RoadKind.PATH || road.surface() == Surface.UNPAVED || road.surface() == Surface.GRAVEL || road.surface() == Surface.GRASS;
			int rgb = road.kind() == RoadKind.RAIL ? 0x8A7E70 : dirt ? 0xCDB88E : cars ? 0x6E6E70 : 0xB4AA98;
			double half = Math.max(cell * 0.6, (cars ? Math.max(24, road.widthDm()) : Math.max(12, road.widthDm())) / 20.0);
			for (int s = 1; s < road.line().size(); s++) {
				double ax = road.line().x(s - 1) / 10.0, az = road.line().z(s - 1) / 10.0, bx = road.line().x(s) / 10.0, bz = road.line().z(s) / 10.0, len = Math.hypot(bx - ax, bz - az);
				if (Math.max(ax, bx) < x0 - 6 || Math.min(ax, bx) > x0 + side + 6 || Math.max(az, bz) < z0 - 6 || Math.min(az, bz) > z0 + side + 6) {
					continue;
				}
				for (double d = 0; d <= len; d += cell * 0.5) {
					double x = ax + (bx - ax) * d / Math.max(0.01, len), z = az + (bz - az) * d / Math.max(0.01, len);
					int i0 = Math.max(0, (int) Math.floor((x - half - x0) / cell)), i1 = Math.min(LATO - 1, (int) Math.floor((x + half - x0) / cell)), j0 = Math.max(0, (int) Math.floor((z - half - z0) / cell)), j1 = Math.min(LATO - 1, (int) Math.floor((z + half - z0) / cell));
					for (int j = j0; j <= j1; j++) {
						for (int i = i0; i <= i1; i++) {
							int at = j * LATO + i, cx = x0 + i * cell + cell / 2, cz = z0 + j * cell + cell / 2;
							if (t.cosa[at] == ACQUA || t.cosa[at] == STRADA || Math.hypot(cx - x, cz - z) > half + cell * 0.35) {
								continue;
							}
							t.cosa[at] = STRADA;
							t.alto[at] = (short) ((CityTerrain.terrainY(cx, cz) + 1) * 10);
							t.colore[at] = tinta(rgb, 0.96 + 0.05 * rumore(cx, cz, 9));
						}
					}
				}
			}
		}
	}

	/** The houses: their roofs, flat or of tiles. */
	private static void case_(Tessera t, CityRepository.Loaded data, int x0, int z0, int cell) {
		int side = LATO * cell;
		for (int b : data.index().buildings(x0, z0, x0 + side - 1, z0 + side - 1)) {
			Building house = data.data().buildings().get(b);
			var shape = house.shape();
			int i0 = Math.max(0, Math.floorDiv(Math.floorDiv(shape.minX, 10) - x0, cell)), i1 = Math.min(LATO - 1, Math.floorDiv(Math.floorDiv(shape.maxX, 10) - x0, cell));
			int j0 = Math.max(0, Math.floorDiv(Math.floorDiv(shape.minZ, 10) - z0, cell)), j1 = Math.min(LATO - 1, Math.floorDiv(Math.floorDiv(shape.maxZ, 10) - z0, cell));
			int pick = CityHash.at(b, 17, 0x7F3) & 3;
			boolean tiles = house.roof() == RoofShape.HIPPED || house.roof() == RoofShape.GABLED;
			for (int j = j0; j <= j1; j++) {
				for (int i = i0; i <= i1; i++) {
					int x = x0 + i * cell + cell / 2, z = z0 + j * cell + cell / 2;
					if (!shape.containsBlock(x, z)) {
						continue;
					}
					int at = j * LATO + i, lot = house.lotAt(x, z);
					t.alto[at] = (short) ((CityTerrain.lotY(data.data(), data.index(), b, lot) + 1 + house.lotHeight(lot)) * 10);
					t.cosa[at] = CASA;
					t.colore[at] = tinta(tiles ? COPPI[pick] : CREMA[pick], 0.98 + 0.05 * rumore(x, z, 10) - (tiles && (x >> 1 & 1) == 0 ? 0.08 : 0));
				}
			}
		}
	}
}
