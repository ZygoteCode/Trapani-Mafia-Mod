package it.trapanimafia.world.gen;

import it.trapanimafia.world.TerrainModel;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * What the salt makers built and heaped on the embankments of the salt pans (TF-22): the sluices that let the brine from a
 * basin into the next one (E-68), where the bank between them is narrowest; the heaps of salt (E-64, E-65) on the yards
 * beside the white basins and the mills, some of them already under their round tiles; and the little piles in rows in the
 * basins where the harvest has begun, which come and go with the year (live/SaltYear). Where each of them is, is a guess of ours: the map has the basins and the mills.
 * <p>
 * Pure function of the dataset and of the terrain.
 */
public final class SaltWorks {
	/** The widest embankment a sluice goes through, in blocks. */
	private static final int LONGEST = 8;
	/** Sluices nearer than this to another one are left out, and heaps, in blocks. */
	private static final int SLUICES_APART = 6, HEAPS_APART = 15;

	/** A channel a block wide through an embankment, {@code length} blocks from (x, z) along (dx, dz), with its gate in the middle. */
	public record Sluice(int x, int z, int dx, int dz, int length) {
		/** The block of the channel the gate stands in, from the first one. */
		public int gate() {
			return length / 2;
		}

		/** How far along the channel a column of it is. */
		public int step(int bx, int bz) {
			return (bx - x) * dx + (bz - z) * dz;
		}
	}

	/**
	 * A heap of salt five blocks wide: a ridge, or a cone when it is as long as wide.
	 *
	 * @param half    blocks from its middle to its ends
	 * @param forward whether its open end, with the tools, is on the side of the growing coordinate
	 * @param covered whether it is already under the tiles
	 */
	public record Heap(int x, int z, boolean alongX, int half, boolean forward, boolean covered) {
	}

	private final SaltPans pans;
	private final CityData data;
	private final List<Sluice> sluices = new ArrayList<>();
	private final Map<Long, Sluice> channels = new HashMap<>();
	private final List<Heap> heaps = new ArrayList<>();
	private final List<Poi> mills = new ArrayList<>();
	/** What stands in and near the salt pans. */
	private final Built built;

	SaltWorks(SaltPans pans, CityData data) {
		this.pans = pans;
		this.data = data;
		this.built = new Built(data, pans::near);
		for (Poi p : data.pois()) {
			if (p.kind() == PoiKind.WINDMILL) {
				mills.add(p);
			}
		}
		for (SaltPans.Pan p : pans.all()) {
			if (!p.whole() && p.size() >= 400 && p.kind() != SaltPans.Basin.DRY) {
				sluice(p);
			}
		}
		for (Poi mill : mills) {
			byMill(mill.blockX(), mill.blockZ());
		}
		for (SaltPans.Pan p : pans.all()) {
			if (!p.whole() && p.size() >= 250 && (p.kind() == SaltPans.Basin.CRUST || p.kind() == SaltPans.Basin.BRINE)) {
				byBasin(p);
			}
		}
	}

	private static long key(int a, int b) {
		return (long) a << 32 | b & 0xFFFFFFFFL;
	}

	public List<Sluice> sluices() {
		return sluices;
	}

	public List<Heap> heaps() {
		return heaps;
	}

	/** The sluice whose channel goes through column (x, z), or null. */
	public Sluice channel(int x, int z) {
		return channels.get(key(x, z));
	}

	// ------------------------------------------------------------------ the sluices

	private void sluice(SaltPans.Pan p) {
		Sluice best = null;
		int rank = Integer.MAX_VALUE;
		for (double[] side : sides(p, 1.5)) {
			int dx = (int) side[2], dz = (int) side[3];
			int x = (int) Math.floor(side[0] - dx * 1.5), z = (int) Math.floor(side[1] - dz * 1.5), k = 0;
			for (; k < 6 && same(pans.at(x, z), p); k++) {
				x += dx;
				z += dz;
			}
			if (k == 0) {
				continue;
			}
			int ground = ground(x - dx, z - dz), sx = x, sz = z, length = 0;
			boolean level = true;
			for (; length <= LONGEST && bank(x, z); length++) {
				level &= ground(x, z) == ground && bank(x + dz, z + dx) && bank(x - dz, z - dx) && !built(x, z, 0.4);
				x += dx;
				z += dz;
			}
			SaltPans.Cell beyond = pans.at(x, z);
			if (length == 0 || length > LONGEST || !level || beyond == null || beyond.bank() || beyond.pan() == p || ground(x, z) != ground
					|| beyond.pan().kind() == SaltPans.Basin.CRUST || beyond.pan().kind() == SaltPans.Basin.DRY) {
				continue;
			}
			int r = length * 1000 + CityHash.at(sx, sz, 0x5A3) % 1000;
			if (r < rank) {
				rank = r;
				best = new Sluice(sx, sz, dx, dz, length);
			}
		}
		if (best == null) {
			return;
		}
		for (Sluice s : sluices) {
			if (Math.hypot(s.x() - best.x(), s.z() - best.z()) < SLUICES_APART) {
				return;
			}
		}
		sluices.add(best);
		for (int k = 0; k < best.length(); k++) {
			channels.put(key(best.x() + k * best.dx(), best.z() + k * best.dz()), best);
		}
	}

	private static boolean same(SaltPans.Cell c, SaltPans.Pan p) {
		return c != null && c.pan() == p;
	}

	/** Dry ground between two basins: an embankment, or the strip that the map leaves out of them. */
	private boolean bank(int x, int z) {
		SaltPans.Cell c = pans.at(x, z);
		return c == null ? data.landMask().isLand(x, z) : c.bank();
	}

	private static int ground(int x, int z) {
		return TerrainModel.groundBlock(x + 0.5, z + 0.5);
	}

	/** Points along the outline of a basin, {x, z, dx, dz}: the way out of it along the blocks, where the outline runs with them. */
	private static List<double[]> sides(SaltPans.Pan p, double every) {
		List<double[]> found = new ArrayList<>();
		int[] xs = p.shape().ringX(0), zs = p.shape().ringZ(0);
		for (int k = 0; k < xs.length; k++) {
			int n = (k + 1) % xs.length;
			double ax = xs[k] / 10.0, az = zs[k] / 10.0, ex = xs[n] / 10.0 - ax, ez = zs[n] / 10.0 - az, length = Math.hypot(ex, ez);
			if (length < 4) {
				continue;
			}
			double nx = ez / length, nz = -ex / length;
			if (p.shape().contains((ax + ex / 2 + nx * 0.4) * 10, (az + ez / 2 + nz * 0.4) * 10)) {
				nx = -nx;
				nz = -nz;
			}
			if (Math.max(Math.abs(nx), Math.abs(nz)) < 0.8) {
				continue;
			}
			int dx = Math.abs(nx) > Math.abs(nz) ? (int) Math.signum(nx) : 0, dz = dx == 0 ? (int) Math.signum(nz) : 0;
			for (double t = 2; t <= length - 2; t += every) {
				found.add(new double[] {ax + ex * t / length, az + ez * t / length, dx, dz});
			}
		}
		return found;
	}

	// ------------------------------------------------------------------ the heaps

	/** One heap on the bank of a white basin, the longest there is room for; two where the basin is a large one. */
	private void byBasin(SaltPans.Pan p) {
		List<Heap> found = new ArrayList<>();
		for (double[] side : sides(p, 2)) {
			boolean alongX = side[2] == 0;
			for (int off = 4; off <= 6; off++) {
				int x = (int) Math.floor(side[0] + side[2] * off), z = (int) Math.floor(side[1] + side[3] * off);
				Heap heap = longest(x, z, alongX, 6);
				if (heap != null) {
					found.add(heap);
				}
			}
		}
		found.sort(Comparator.comparingInt((Heap h) -> -h.half()).thenComparingInt(h -> CityHash.at(h.x(), h.z(), 0x5A5)));
		int wanted = p.size() > 2500 ? 2 : 1;
		for (Heap h : found) {
			if (wanted > 0 && apart(h)) {
				heaps.add(h);
				wanted--;
			}
		}
	}

	/** Two heaps beside a mill, one white and one under its tiles. */
	private void byMill(int cx, int cz) {
		List<Heap> found = new ArrayList<>();
		for (int dz = -22; dz <= 22; dz++) {
			for (int dx = -22; dx <= 22; dx++) {
				double d = Math.hypot(dx, dz);
				if (d < 9 || d > 22) {
					continue;
				}
				Heap along = longest(cx + dx, cz + dz, true, 4), across = longest(cx + dx, cz + dz, false, 4);
				if (along != null) {
					found.add(along);
				}
				if (across != null) {
					found.add(across);
				}
			}
		}
		found.sort(Comparator.comparingDouble((Heap h) -> Math.hypot(h.x() - cx, h.z() - cz) - 3 * h.half()).thenComparingInt(h -> CityHash.at(h.x(), h.z(), 0x5A5)));
		int placed = 0;
		for (Heap h : found) {
			if (placed < 2 && apart(h)) {
				heaps.add(new Heap(h.x(), h.z(), h.alongX(), h.half(), h.forward(), placed == 1));
				placed++;
			}
		}
	}

	private boolean apart(Heap h) {
		for (Heap o : heaps) {
			if (Math.hypot(o.x() - h.x(), o.z() - h.z()) < HEAPS_APART) {
				return false;
			}
		}
		return true;
	}

	/** The longest heap with its middle at (x, z) that the ground has room for, with a path round it and its tools at the open end. */
	private Heap longest(int x, int z, boolean alongX, int most) {
		if (!free(x, z)) {
			return null;
		}
		int ground = ground(x, z);
		for (int half = most; half >= 2; half--) {
			boolean fits = true;
			// the corners first: that is where most of them fail
			for (int v = 3; v >= 0 && fits; v--) {
				for (int u = half + 2; u >= 0 && fits; u--) {
					for (int s = 0; s < 4 && fits; s++) {
						int du = (s & 1) == 0 ? u : -u, dv = (s & 2) == 0 ? v : -v, bx = x + (alongX ? du : dv), bz = z + (alongX ? dv : du);
						fits = free(bx, bz) && ground(bx, bz) == ground;
					}
				}
			}
			if (fits) {
				int h = CityHash.at(x, z, 0x5A4);
				return new Heap(x, z, alongX, half, (h & 1) == 0, (h & 6) != 0);
			}
		}
		return null;
	}

	/** Dry ground with nothing on it: an embankment, or the land beside a salina. */
	private boolean free(int x, int z) {
		SaltPans.Cell c = pans.at(x, z);
		return (c == null ? data.landMask().isLand(x, z) : c.bank()) && channel(x, z) == null && !built(x, z, 1.5);
	}

	/** Whether a building, a way, a wall or a mill takes column (x, z), or stands nearer than {@code room} blocks. */
	private boolean built(int x, int z, double room) {
		for (Poi m : mills) {
			if (Math.max(Math.abs(m.blockX() - x), Math.abs(m.blockZ() - z)) < 8) {
				return true;
			}
		}
		return built.at(x, z, room);
	}

	// ------------------------------------------------------------------ the harvest

	/**
	 * Whether one of the little piles of salt stands on column (x, z) of a white basin: two basins in three are being
	 * harvested, the salt raked up in rows over a part of each, the rest of the crust still whole.
	 *
	 * @param harvested how much of the basin has been done, 0 to 1
	 */
	public boolean pile(SaltPans.Pan pan, int x, int z, double harvested) {
		int h = (int) Math.floorMod(CityHash.mix(pan.area() * 31L + 7), 360);
		if (pan.kind() != SaltPans.Basin.CRUST || h % 3 == 0 || Math.floorMod(x + pan.area(), 3) != 0 || Math.floorMod(z, 4) != 0) {
			return false;
		}
		double[] middle = pan.shape().centroid();
		double angle = Math.toRadians(h), along = (x - middle[0] / 10) * Math.cos(angle) + (z - middle[1] / 10) * Math.sin(angle);
		return along > Math.sqrt(pan.size()) * (0.62 - harvested) && same(pans.at(x + 2, z), pan) && same(pans.at(x - 2, z), pan) && same(pans.at(x, z + 2), pan) && same(pans.at(x, z - 2), pan);
	}
}
