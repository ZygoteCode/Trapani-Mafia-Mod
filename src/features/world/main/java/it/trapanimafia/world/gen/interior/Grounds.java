package it.trapanimafia.world.gen.interior;

import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.city.Polygon2;
import it.trapanimafia.world.city.Polyline2;

import java.util.Arrays;

/**
 * Who stands on each column round a building: the generator asks the same questions chunk by chunk, so the rules are here once.
 * Where two outlines overlap the taller building wins; a well of one column between houses goes to the one west of it.
 */
public final class Grounds {
	/** How far from the axis of a way through a building its ground storey is open, in blocks. */
	public static final double PASSAGE_HALF = 1.5;
	private static final int FRAME = 2;

	public final int b, x0, z0, w, h;
	/** The building on each column of the window, or -1; the lot of this building there, or -1. */
	final int[] owner, lot;
	/** Whether a way runs under the building there (FLAG_PASSAGE). */
	final boolean[] arch;

	private Grounds(CityData data, CityIndex index, int b) {
		this.b = b;
		Building bd = data.buildings().get(b);
		Polygon2 p = bd.shape();
		x0 = Math.floorDiv(p.minX, 10) - FRAME;
		z0 = Math.floorDiv(p.minZ, 10) - FRAME;
		w = Math.floorDiv(p.maxX, 10) + FRAME + 1 - x0;
		h = Math.floorDiv(p.maxZ, 10) + FRAME + 1 - z0;
		owner = new int[w * h];
		lot = new int[w * h];
		arch = new boolean[w * h];
		Arrays.fill(owner, -1);
		double[][] holder = {new double[64]};
		for (int other : index.buildings(x0, z0, x0 + w - 1, z0 + h - 1)) {
			raster(data, data.buildings().get(other).shape(), other, owner, x0, z0, w, h, true, holder);
		}
		wells(owner, w, h);
		for (int i = 0; i < owner.length; i++) {
			lot[i] = owner[i] == b ? bd.lotAt(x0 + i % w, z0 + i / w) : -1;
		}
		for (int r : index.roads(x0, z0, x0 + w - 1, z0 + h - 1)) {
			Road rd = data.roads().get(r);
			if (rd.hasFlag(CityEnums.FLAG_PASSAGE) && !rd.hasFlag(CityEnums.FLAG_TUNNEL)) {
				passage(rd.line());
			}
		}
	}

	public static Grounds of(CityData data, CityIndex index, int b) {
		return new Grounds(data, index, b);
	}

	private void passage(Polyline2 l) {
		for (int s = 1; s < l.size(); s++) {
			for (int i = 0; i < arch.length; i++) {
				if (owner[i] >= 0 && Polygon2.segmentDistance((x0 + i % w) * 10.0 + 5, (z0 + i / w) * 10.0 + 5, l.x(s - 1), l.z(s - 1), l.x(s), l.z(s)) <= PASSAGE_HALF * 10) {
					arch[i] = true;
				}
			}
		}
	}

	/** Writes {@code value} on the columns of a window whose middle is inside a shape; a building only over the lower ones. */
	public static void raster(CityData data, Polygon2 shape, int value, int[] target, int gx, int gz, int w, int h, boolean tallestWins, double[][] holder) {
		for (int dz = 0; dz < h; dz++) {
			double pz = (gz + dz) * 10.0 + 5.0;
			if (pz < shape.minZ || pz > shape.maxZ) {
				continue;
			}
			int n = shape.crossings(pz, holder);
			double[] xs = holder[0];
			for (int k = 0; k + 1 < n; k += 2) {
				int from = Math.max((int) Math.ceil((xs[k] - 5.0) / 10.0), gx);
				int to = Math.min((int) Math.ceil((xs[k + 1] - 5.0) / 10.0) - 1, gx + w - 1);
				for (int x = from; x <= to; x++) {
					int i = dz * w + (x - gx);
					if (tallestWins && target[i] >= 0 && data.buildings().get(target[i]).height() >= data.buildings().get(value).height()) {
						continue;
					}
					target[i] = value;
				}
			}
		}
	}

	/** Two outlines that miss one another by a hand leave a well of one column between the houses: it goes to one of them. */
	public static void wells(int[] building, int w, int h) {
		for (int dz = 1; dz < h - 1; dz++) {
			for (int dx = 1; dx < w - 1; dx++) {
				int i = dz * w + dx;
				if (building[i] < 0 && building[i - 1] >= 0 && building[i + 1] >= 0 && building[i - w] >= 0 && building[i + w] >= 0) {
					building[i] = building[i - 1];
				}
			}
		}
	}
}
