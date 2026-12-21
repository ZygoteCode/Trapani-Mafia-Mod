package it.trapanimafia.importer;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.InflaterInputStream;

/**
 * How high everything stands over the ground, block by block (TF-15): the LiDAR survey of the Ministry of the Environment
 * over the coast and the town, the technical map of the Region inland. Written by tools/build_altezze.py, which says what
 * the file is made of; it stays out of the mod.
 */
final class HeightGrid {
	private static final int MAGIC = 0x54504148; // "TPAH"

	private final int minX, minZ, cols, rows, side;
	/** The laser's and the map's grid, each by tiles of {@link #side} blocks, row by row: null where nobody has measured anything. */
	private final byte[][][] layers;

	private HeightGrid(int minX, int minZ, int cols, int rows, int side, byte[][][] layers) {
		this.minX = minX;
		this.minZ = minZ;
		this.cols = cols;
		this.rows = rows;
		this.side = side;
		this.layers = layers;
	}

	/** A grid with the heights of the technical map only, a byte a block: quarters of a metre plus one, 0 where there is nothing (a square of the province). */
	static HeightGrid drawn(int minX, int minZ, int cols, int rows, byte[] eaves) {
		int side = Math.max(cols, rows);
		return new HeightGrid(minX, minZ, cols, rows, side, new byte[][][] {{null}, {eaves}});
	}

	/** The grid, or null when the file has not been built: the importer then estimates every height as before. */
	static HeightGrid read(Path file) throws IOException {
		if (file == null || !Files.isRegularFile(file)) {
			return null;
		}
		try (InputStream raw = Files.newInputStream(file); DataInputStream in = new DataInputStream(new java.io.BufferedInputStream(raw, 1 << 16))) {
			if (in.readInt() != MAGIC || in.readInt() != 2) {
				throw new IOException("Not a height grid: " + file);
			}
			int minX = in.readInt(), minZ = in.readInt(), cols = in.readInt(), rows = in.readInt(), side = in.readInt();
			int across = (cols + side - 1) / side, down = (rows + side - 1) / side;
			byte[][][] layers = new byte[2][across * down][];
			for (byte[][] tiles : layers) {
				for (int t = 0; t < tiles.length; t++) {
					int length = in.readInt();
					if (length > 0) {
						int w = Math.min(side, cols - t % across * side), h = Math.min(side, rows - t / across * side);
						tiles[t] = new InflaterInputStream(new java.io.ByteArrayInputStream(in.readNBytes(length))).readNBytes(w * h);
					}
				}
			}
			return new HeightGrid(minX, minZ, cols, rows, side, layers);
		}
	}

	/** Metres over the ground at the block column as the laser saw it, NaN where it has not been. */
	float laser(int x, int z) {
		return at(layers[0], x, z);
	}

	/** Metres from the ground to the eaves of the unit of the technical map there, NaN where it has none. */
	float map(int x, int z) {
		return at(layers[1], x, z);
	}

	private float at(byte[][] tiles, int x, int z) {
		int cx = x - minX, cz = z - minZ;
		if (cx < 0 || cz < 0 || cx >= cols || cz >= rows) {
			return Float.NaN;
		}
		int across = (cols + side - 1) / side, tx = cx / side, tz = cz / side;
		byte[] tile = tiles[tz * across + tx];
		if (tile == null) {
			return Float.NaN;
		}
		int v = tile[(cz - tz * side) * Math.min(side, cols - tx * side) + cx - tx * side] & 0xFF;
		return v == 0 ? Float.NaN : (v - 1) / 4f;
	}
}
