package it.trapanimafia.world;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.util.zip.DataFormatException;
import java.util.zip.Inflater;

/**
 * The land and the sea out to 45 km from the city (TF-17), coarse: the height and what covers the ground in cells of a
 * hundred metres (trapani_orizzonte.tphz, written by tools/build_horizon.py from the Copernicus DEM). Only for what one sees
 * beyond the chunks of the game; the ground one walks on is {@link TerrainModel}'s.
 */
public final class HorizonModel {
	/** What covers the ground of a cell, in the order of the file, with its colour in daylight. */
	public enum Cover {
		SEA(0x2A6FA6), FIELDS(0xA9A06A), BUILT(0xC4B496), WOOD(0x56683E), MAQUIS(0x7F8056), ROCK(0xA69E8C), SAND(0xDECEA0), SALT_COLD(0x5B93B3), SALT_PINK(0xCF8C9E),
		SALT_WHITE(0xECECE4), VINES(0x8C9254);

		public final int colour;

		Cover(int colour) {
			this.colour = colour;
		}

		public boolean water() {
			return this == SEA || this == SALT_COLD || this == SALT_PINK;
		}
	}

	private static final String FILE = "/data/trapani_mafia/city/trapani_orizzonte.tphz";
	private static final Cover[] COVERS = Cover.values();

	private static volatile HorizonModel loaded;
	private static volatile boolean missing;

	public final int cell, minX, minZ, cols, rows;
	private final short[] heights;
	private final byte[] covers;

	private HorizonModel(DataInputStream in) throws IOException {
		byte[] magic = in.readNBytes(4);
		if (magic.length != 4 || magic[0] != 'T' || magic[1] != 'P' || magic[2] != 'H' || magic[3] != 'Z' || in.readInt() != 1) {
			throw new IOException("not a horizon file");
		}
		cell = in.readInt();
		minX = in.readInt();
		minZ = in.readInt();
		cols = in.readInt();
		rows = in.readInt();
		ByteBuffer values = ByteBuffer.wrap(inflate(in, cols * rows * 2));
		heights = new short[cols * rows];
		for (int z = 0; z < rows; z++) {
			for (int x = 0; x < cols; x++) {
				int i = z * cols + x, left = x > 0 ? heights[i - 1] : 0, up = z > 0 ? heights[i - cols] : 0, corner = x > 0 && z > 0 ? heights[i - cols - 1] : 0;
				heights[i] = (short) (values.getShort() + left + up - corner);
			}
		}
		covers = inflate(in, cols * rows);
	}

	private static byte[] inflate(DataInputStream in, int size) throws IOException {
		byte[] out = new byte[size];
		Inflater inflater = new Inflater();
		try {
			inflater.setInput(in.readNBytes(in.readInt()));
			int n = 0;
			while (n < size) {
				int read = inflater.inflate(out, n, size - n);
				if (read == 0) {
					throw new IOException("horizon file cut short");
				}
				n += read;
			}
		} catch (DataFormatException e) {
			throw new IOException("horizon file damaged", e);
		} finally {
			inflater.end();
		}
		return out;
	}

	/** The horizon, read the first time it is asked for; null when the mod has no such file. */
	public static HorizonModel get() {
		HorizonModel h = loaded;
		if (h == null && !missing) {
			synchronized (HorizonModel.class) {
				h = loaded;
				if (h == null && !missing) {
					try (InputStream in = HorizonModel.class.getResourceAsStream(FILE)) {
						loaded = h = in == null ? null : new HorizonModel(new DataInputStream(new java.io.BufferedInputStream(in)));
					} catch (IOException e) {
						it.trapanimafia.TrapaniMafiaMod.LOGGER.warn("The far horizon cannot be read: {}", e.getMessage());
					}
					missing = h == null;
				}
			}
		}
		return h;
	}

	/** Metres over the sea at (x, z), between the cells; 0 at sea and beyond the data. */
	public double heightAt(double x, double z) {
		double fx = (x - minX) / cell - 0.5, fz = (z - minZ) / cell - 0.5;
		int ix = (int) Math.floor(fx), iz = (int) Math.floor(fz);
		if (ix < 0 || iz < 0 || ix >= cols - 1 || iz >= rows - 1) {
			return 0;
		}
		double tx = fx - ix, tz = fz - iz;
		int i = iz * cols + ix;
		return (heights[i] * (1 - tx) + heights[i + 1] * tx) * (1 - tz) + (heights[i + cols] * (1 - tx) + heights[i + cols + 1] * tx) * tz;
	}

	public Cover cover(double x, double z) {
		int ix = (int) Math.floor((x - minX) / cell), iz = (int) Math.floor((z - minZ) / cell);
		return ix < 0 || iz < 0 || ix >= cols || iz >= rows ? Cover.SEA : COVERS[covers[iz * cols + ix]];
	}
}
