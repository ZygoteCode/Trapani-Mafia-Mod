package it.trapanimafia.world;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.util.zip.DataFormatException;
import java.util.zip.Inflater;

/**
 * The real terrain of the city region (docs/studi/TRAPANI_FEDELTA_VISIVA.md, TF-16 and TF-18): the land from the
 * LiDAR terrain at 2 m of the Regione Siciliana (SITR, MDT 2013), the INGV's TINITALY at 10 m where that has no data,
 * and the depth of the sea from EMODnet, built by tools/build_terrain.py into
 * {@code data/trapani_mafia/city/trapani_terrain.tpth}. Heights are kept in quarters of a metre on cells of four
 * blocks and interpolated between the centres of the cells; the tiles of the file are inflated the first time they
 * are needed. The old town lies about 5 m above the sea, the top of Monte Erice at about 750 m.
 * <p>
 * The generator does not use it yet: the city is still built on the flat ground of TrapaniGrid.GROUND_Y, and moving
 * every feature to the real ground is roadmap phase 14 (TF-16).
 */
public final class TerrainModel {
	public static final String RESOURCE = "/data/trapani_mafia/city/trapani_terrain.tpth";
	private static final int MAGIC = 0x54505448; // "TPTH"
	private static final int VERSION = 2;

	private final int cell, minX, minZ, cols, rows, tile, tilesX, tilesZ;
	private final byte[][] packed;
	/** Tiles already inflated, published safely to the threads that generate chunks. */
	private final java.util.concurrent.atomic.AtomicReferenceArray<short[]> decoded;

	private static volatile TerrainModel instance;
	private static volatile boolean missing;

	private TerrainModel(int cell, int minX, int minZ, int cols, int rows, int tile, byte[][] packed) {
		this.cell = cell;
		this.minX = minX;
		this.minZ = minZ;
		this.cols = cols;
		this.rows = rows;
		this.tile = tile;
		this.tilesX = (cols + tile - 1) / tile;
		this.tilesZ = (rows + tile - 1) / tile;
		this.packed = packed;
		this.decoded = new java.util.concurrent.atomic.AtomicReferenceArray<>(packed.length);
	}

	/** The terrain bundled with the mod, read once; null if the file is missing. */
	public static TerrainModel get() {
		TerrainModel t = instance;
		if (t == null && !missing) {
			synchronized (TerrainModel.class) {
				if (instance == null && !missing) {
					try (InputStream in = TerrainModel.class.getResourceAsStream(RESOURCE)) {
						if (in == null) {
							missing = true;
						} else {
							instance = load(in);
						}
					} catch (IOException e) {
						missing = true;
					}
				}
				t = instance;
			}
		}
		return t;
	}

	public static TerrainModel load(InputStream source) throws IOException {
		DataInputStream in = new DataInputStream(source);
		if (in.readInt() != MAGIC) {
			throw new IOException("not a terrain file");
		}
		int version = in.readInt();
		if (version != VERSION) {
			throw new IOException("terrain version " + version + ", expected " + VERSION);
		}
		int cell = in.readInt(), minX = in.readInt(), minZ = in.readInt(), cols = in.readInt(), rows = in.readInt(), tile = in.readInt();
		int count = ((cols + tile - 1) / tile) * ((rows + tile - 1) / tile);
		byte[][] packed = new byte[count][];
		for (int k = 0; k < count; k++) {
			packed[k] = new byte[in.readInt()];
			in.readFully(packed[k]);
		}
		return new TerrainModel(cell, minX, minZ, cols, rows, tile, packed);
	}

	/** Whether block (x, z) lies inside the region the terrain covers. */
	public boolean covers(double x, double z) {
		return x >= minX && z >= minZ && x < minX + (double) cols * cell && z < minZ + (double) rows * cell;
	}

	/** The height in metres above the sea at block (x, z), negative at sea; NaN outside the region. */
	public double heightAt(double x, double z) {
		if (!covers(x, z)) {
			return Double.NaN;
		}
		double fx = (x - minX - cell / 2.0) / cell, fz = (z - minZ - cell / 2.0) / cell;
		int ix = (int) Math.floor(fx), iz = (int) Math.floor(fz);
		ix = Math.max(0, Math.min(cols - 2, ix));
		iz = Math.max(0, Math.min(rows - 2, iz));
		double tx = Math.max(0, Math.min(1, fx - ix)), tz = Math.max(0, Math.min(1, fz - iz));
		double a = quarters(ix, iz), b = quarters(ix + 1, iz), c = quarters(ix, iz + 1), d = quarters(ix + 1, iz + 1);
		return ((a * (1 - tx) + b * tx) * (1 - tz) + (c * (1 - tx) + d * tx) * tz) / 4.0;
	}

	/**
	 * The ground block of the land under point (x, z): the sea level plus the height in metres, at least one; the flat
	 * ground outside the terrain. Here, and not in {@link CityTerrain}, because the importer uses it without the game.
	 */
	public static int groundBlock(double x, double z) {
		TerrainModel t = get();
		double h = t == null ? Double.NaN : t.heightAt(x, z);
		return Double.isNaN(h) ? it.trapanimafia.world.geo.TrapaniGrid.GROUND_Y : it.trapanimafia.world.geo.TrapaniGrid.SEA_SURFACE_Y + Math.max(1, (int) Math.round(h));
	}

	/** The value of cell (col, row) in quarters of a metre. */
	int quarters(int col, int row) {
		int tx = col / tile, tz = row / tile;
		short[] values = decoded.get(tz * tilesX + tx); // no lock once the tile is there
		if (values == null) {
			values = tile(tz * tilesX + tx);
		}
		return values[(row - tz * tile) * tile + (col - tx * tile)];
	}

	/** A tile inflated and undone from its planar prediction (left + up - up-left), the first time it is needed. */
	private synchronized short[] tile(int k) {
		short[] values = decoded.get(k);
		if (values != null) {
			return values;
		}
		byte[] raw = new byte[tile * tile * 2];
		Inflater inflater = new Inflater();
		try {
			inflater.setInput(packed[k]);
			int n = 0;
			while (n < raw.length && !inflater.finished()) {
				n += inflater.inflate(raw, n, raw.length - n);
			}
		} catch (DataFormatException e) {
			throw new IllegalStateException("terrain tile " + k + " is damaged", e);
		} finally {
			inflater.end();
		}
		ByteBuffer buffer = ByteBuffer.wrap(raw);
		values = new short[tile * tile];
		for (int y = 0; y < tile; y++) {
			for (int x = 0; x < tile; x++) {
				int residual = buffer.getShort();
				int prediction;
				if (y == 0 && x == 0) {
					prediction = 0;
				} else if (y == 0) {
					prediction = values[x - 1];
				} else if (x == 0) {
					prediction = values[(y - 1) * tile];
				} else {
					prediction = values[y * tile + x - 1] + values[(y - 1) * tile + x] - values[(y - 1) * tile + x - 1];
				}
				values[y * tile + x] = (short) (prediction + residual);
			}
		}
		decoded.set(k, values);
		return values;
	}

	public int cellSize() {
		return cell;
	}

	public int tilesX() {
		return tilesX;
	}

	public int tilesZ() {
		return tilesZ;
	}
}
