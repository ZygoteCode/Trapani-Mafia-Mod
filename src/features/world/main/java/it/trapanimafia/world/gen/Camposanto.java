package it.trapanimafia.world.gen;

import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.Derivato;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums.AreaKind;
import it.trapanimafia.world.city.CityEnums.BarrierKind;
import it.trapanimafia.world.city.CityEnums.BuildingKind;
import it.trapanimafia.world.city.CityEnums.RoadKind;
import it.trapanimafia.world.city.CityFeatures.Area;
import it.trapanimafia.world.city.CityFeatures.Barrier;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.city.Polygon2;
import it.trapanimafia.world.city.Polyline2;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The cemeteries of the city and of the towns (phase 19 [UL-32]). The map has their outline, sometimes their walls, sometimes the chapels and the long rows of niches; the rest is as they are here: a wall round it, a gate on the street, the
 * avenue with its cypresses and another across it, the walls of niches along the inside, some family chapels where the map has none, and the tombs in rows, turned to who comes from the gate. Everything keeps off what the map does have. No name is
 * on anything. Pure, from the city data alone.
 */
public final class Camposanto {
	/** What a column of a cemetery is. */
	public enum Cosa {
		/** Not in it, or something the map has there: a building, a street. */
		FUORI,
		PRATO, GHIAIA, VIALE,
		/** The wall round it; the opening of the gate and its pillars. */
		MURO, VARCO, PILASTRO,
		/** A row of niches against the wall; a cypress. */
		LOCULO, CIPRESSO,
		/** The two columns of a tomb, the stone and the foot. */
		TESTA, PIEDE,
		/** A family chapel: its walls, its door, its floor and the niches at the end of it. */
		CAPPELLA, PORTA, DENTRO, ALTARE
	}

	/** What a building of the map in a cemetery is: a row of niches, a chapel, a larger house of niches. */
	public enum Sepoltura {
		LOCULARIO, CAPPELLA, COLOMBARIO
	}

	private static final Cosa[] COSE = Cosa.values();
	/** The four ways: north, east, south, west, as those of the pieces. */
	private static final int[] DX = {0, 1, 0, -1}, DZ = {-1, 0, 1, 0};
	/** With fewer buildings than this on the map the family chapels are ours. */
	private static final int CAPPELLE = 14;
	private static final Derivato<List<Camposanto>> KEPT = new Derivato<>(Camposanto::tutti);

	private final int x0, z0, w, h;
	private final byte[] cosa, verso;
	/** The middle of the gate, and the way in. */
	private int gx, gz, dentro = -1;
	/** How long the avenue is. */
	private int viale;

	/** The cemeteries of a dataset. */
	public static List<Camposanto> of(CityData data, CityIndex index) {
		List<Camposanto> all = KEPT.of(data, index);
		return all == null ? List.of() : all;
	}

	private static List<Camposanto> tutti(CityData data, CityIndex index) {
		List<Camposanto> out = new ArrayList<>();
		for (Area a : data.areas()) {
			if (a.kind() == AreaKind.CEMETERY && index != null) {
				out.add(new Camposanto(data, index, a.shape()));
			}
		}
		return List.copyOf(out);
	}

	/** Those that touch a rectangle. */
	static List<Camposanto> near(CityData data, CityIndex index, int x0, int z0, int x1, int z1) {
		List<Camposanto> all = of(data, index), out = List.of();
		for (Camposanto c : all) {
			if (c.x0 <= x1 && c.x0 + c.w > x0 && c.z0 <= z1 && c.z0 + c.h > z0) {
				out = out.isEmpty() ? new ArrayList<>() : out;
				out.add(c);
			}
		}
		return out;
	}

	/** Whether a building of the map is one of a cemetery: its middle is in the outline. Many towns draw every tomb as a chapel; the church of the cemetery is the one that has a name, or is called a church. */
	public static boolean funebre(Building b, List<Area> areas) {
		boolean church = b.kind() == BuildingKind.CHAPEL ? b.name() >= 0 && b.shape().areaSquareMetres() > 70 : b.kind().isReligious();
		if (church || b.landmark() != it.trapanimafia.world.city.CityEnums.Landmark.NONE) {
			return false;
		}
		double x = (b.shape().minX + b.shape().maxX) / 2.0, z = (b.shape().minZ + b.shape().maxZ) / 2.0;
		for (Area a : areas) {
			if (a.kind() == AreaKind.CEMETERY && x >= a.shape().minX && x <= a.shape().maxX && z >= a.shape().minZ && z <= a.shape().maxZ && a.shape().contains(x, z)) {
				return true;
			}
		}
		return false;
	}

	/** What one of them is, by its shape: thin and long, small, large. */
	public static Sepoltura sepoltura(Polygon2 s) {
		double area = s.areaSquareMetres(), round = 0;
		int[] xs = s.ringX(0), zs = s.ringZ(0);
		for (int k = 0, j = xs.length - 1; k < xs.length; j = k++) {
			round += Math.hypot(xs[k] - xs[j], zs[k] - zs[j]) / 10;
		}
		double thick = 2 * area / Math.max(1, round), long_ = round / 2 - thick;
		return area > 12 && (thick < 2.4 || long_ > 3 * thick) ? Sepoltura.LOCULARIO : area <= 95 ? Sepoltura.CAPPELLA : Sepoltura.COLOMBARIO;
	}

	/** Whether the door of a chapel of the map is in a column of its wall that looks that way: one door, in the middle of the side that has the longest front on the south or on the east, or on the others. */
	static boolean porta(Polygon2 s, int x, int z, net.minecraft.core.Direction look) {
		double cx = (s.minX + s.maxX) / 20.0, cz = (s.minZ + s.maxZ) / 20.0;
		boolean wide = s.maxX - s.minX >= s.maxZ - s.minZ;
		// on a long side
		return wide ? look == net.minecraft.core.Direction.SOUTH && x == (int) Math.floor(cx) : look == net.minecraft.core.Direction.EAST && z == (int) Math.floor(cz);
	}

	public int minX() {
		return x0;
	}

	public int minZ() {
		return z0;
	}

	public int maxX() {
		return x0 + w - 1;
	}

	public int maxZ() {
		return z0 + h - 1;
	}

	/** The middle of its gate and the way in: {x, z, dx, dz}; null when it has none. */
	public int[] cancello() {
		return dentro < 0 ? null : new int[] {gx, gz, DX[dentro], DZ[dentro]};
	}

	/** Where somebody stands who keeps the gate: just inside, beside the avenue; null without a gate. */
	public int[] custode() {
		for (int u = 3; dentro >= 0 && u < 20; u++) {
			for (int t : new int[] {2, -2, 3, -3, 4, -4}) {
				int x = gx + DX[dentro] * u + DX[dentro + 1 & 3] * t, z = gz + DZ[dentro] * u + DZ[dentro + 1 & 3] * t;
				Cosa c = cosa(x, z);
				if (c == Cosa.PRATO || c == Cosa.GHIAIA || c == Cosa.VIALE) {
					return new int[] {x, z};
				}
			}
		}
		return cancello();
	}

	/** Whether a column is inside its outline and open to the sky, for who walks there. */
	public boolean aperto(int x, int z) {
		Cosa c = cosa(x, z);
		return c == Cosa.PRATO || c == Cosa.GHIAIA || c == Cosa.VIALE || c == Cosa.VARCO;
	}

	public int viale() {
		return viale;
	}

	public Cosa cosa(int x, int z) {
		int k = at(x, z);
		return k < 0 ? Cosa.FUORI : COSE[cosa[k]];
	}

	/** The way something looks or lies, 0 to 3 as those of the pieces: a niche the way of who reads it, a tomb with its stone that way, a leaf of the gate the way it is hung. */
	public int verso(int x, int z) {
		int k = at(x, z);
		return k < 0 ? 0 : verso[k];
	}

	private int at(int x, int z) {
		return x < x0 || z < z0 || x >= x0 + w || z >= z0 + h ? -1 : (z - z0) * w + x - x0;
	}

	// ------------------------------------------------------------------ the plan

	private Camposanto(CityData data, CityIndex index, Polygon2 shape) {
		x0 = Math.floorDiv(shape.minX, 10) - 1;
		z0 = Math.floorDiv(shape.minZ, 10) - 1;
		w = Math.floorDiv(shape.maxX, 10) + 2 - x0;
		h = Math.floorDiv(shape.maxZ, 10) + 2 - z0;
		int n = w * h;
		cosa = new byte[n];
		verso = new byte[n];
		boolean[] in = new boolean[n], built = new boolean[n], street = new boolean[n], cars = new boolean[n], wall = new boolean[n];
		for (int k = 0; k < n; k++) {
			in[k] = shape.containsBlock(x0 + k % w, z0 + k / w);
		}
		int buildings = 0;
		for (int b : index.buildings(x0 - 2, z0 - 2, x0 + w + 1, z0 + h + 1)) {
			Building bd = data.buildings().get(b);
			buildings += bd.kind() == BuildingKind.SEPOLTURA ? 1 : 0;
			Polygon2 s = bd.shape();
			for (int z = Math.max(z0, Math.floorDiv(s.minZ, 10)); z <= Math.min(z0 + h - 1, Math.floorDiv(s.maxZ, 10)); z++) {
				for (int x = Math.max(x0, Math.floorDiv(s.minX, 10)); x <= Math.min(x0 + w - 1, Math.floorDiv(s.maxX, 10)); x++) {
					built[at(x, z)] |= s.containsBlock(x, z);
				}
			}
		}
		for (int r : index.roads(x0 - 6, z0 - 6, x0 + w + 6, z0 + h + 6)) {
			Road rd = data.roads().get(r);
			if (rd.kind() != RoadKind.RAIL && rd.layer() == 0) {
				double half = Math.max(1, rd.widthDm() / 20.0);
				strip(rd.line(), half + 0.3, street);
				if (rd.kind().carriesCars()) {
					strip(rd.line(), half + 0.3, cars);
				}
			}
		}
		for (int b : index.barriers(x0 - 3, z0 - 3, x0 + w + 3, z0 + h + 3)) {
			Barrier br = data.barriers().get(b);
			if (br.kind() != BarrierKind.STREAM && br.kind() != BarrierKind.HEDGE && br.kind() != BarrierKind.DRY_WALL) {
				strip(br.line(), 0.9, wall);
			}
		}
		boolean[] rim = new boolean[n];
		for (int k = 0; k < n; k++) {
			rim[k] = in[k] && (!in(in, k, 0) || !in(in, k, 1) || !in(in, k, 2) || !in(in, k, 3));
			cosa[k] = (byte) (in[k] && !built[k] && !street[k] ? Cosa.PRATO : Cosa.FUORI).ordinal();
		}
		int[] edge = far(in, false, 5), house = far(built, true, 4), way = far(street, true, 4), kept = far(wall, true, 4);
		for (int[] want : new int[][] {{4, 6}, {3, 4}, {1, 2}}) { // the smallest ones, all corners, take what there is
			if (dentro < 0) {
				gate(data, index, in, rim, built, cars, street, want[0], want[1]);
			}
		}
		// the wall, where the map has neither a wall of its own nor a row of niches there
		for (int k = 0; k < n; k++) {
			if (rim[k] && cosa[k] == Cosa.PRATO.ordinal() && house[k] > 1 && kept[k] > 3) {
				put(k, Cosa.MURO, 0);
			}
		}
		if (dentro < 0) {
			return;
		}
		int side = dentro + 1 & 3;
		if (street[at(gx, gz)]) {
			// a way of the map is the opening: a pillar where the wall begins again on either side of it
			for (int s = -1; s <= 1; s += 2) {
				int best = -1;
				double least = 9;
				for (int k = 0; k < n; k++) {
					double away = Math.hypot(x0 + k % w - gx, z0 + k / w - gz);
					if (is(k, Cosa.MURO) && away < least && way[k] == 1 && s * (DX[side] * (x0 + k % w - gx) + DZ[side] * (z0 + k / w - gz)) > 0) {
						least = away;
						best = k;
					}
				}
				if (best >= 0) {
					put(best, Cosa.PILASTRO, 0);
				}
			}
		}
		for (int t = -2; t <= 2 && !street[at(gx, gz)]; t++) {
			// the opening goes through whatever wall is there, ours or that of the map
			for (int u = -3; u <= 1; u++) {
				int k = at(gx + DX[side] * t + DX[dentro] * u, gz + DZ[side] * t + DZ[dentro] * u);
				if (k < 0 || built[k] || street[k] || !(rim[k] || wall[k])) {
					continue;
				}
				if (Math.abs(t) == 2) {
					put(k, Cosa.PILASTRO, 0);
				} else {
					put(k, Cosa.VARCO, t < 0 ? 3 : t > 0 ? 1 : 0);
				}
			}
		}
		avenue(in, built, street, side);
		niches(in, edge, house, way);
		if (buildings < CAPPELLE) {
			chapels(edge, house, way, side);
		}
		tombs(edge, house, way, side);
	}

	private void put(int k, Cosa what, int look) {
		cosa[k] = (byte) what.ordinal();
		verso[k] = (byte) look;
	}

	private boolean is(int k, Cosa what) {
		return k >= 0 && cosa[k] == what.ordinal();
	}

	/** Whether the column beside k, that way, is one of a mask. */
	private boolean in(boolean[] mask, int k, int way) {
		int x = k % w + DX[way], z = k / w + DZ[way];
		return x >= 0 && z >= 0 && x < w && z < h && mask[z * w + x];
	}

	/** The columns within so many blocks of a line. */
	private void strip(Polyline2 l, double half, boolean[] out) {
		for (int s = 1; s < l.size(); s++) {
			double ax = l.x(s - 1) / 10.0, az = l.z(s - 1) / 10.0, bx = l.x(s) / 10.0, bz = l.z(s) / 10.0;
			for (int z = Math.max(z0, (int) Math.floor(Math.min(az, bz) - half)); z <= Math.min(z0 + h - 1, (int) Math.ceil(Math.max(az, bz) + half)); z++) {
				for (int x = Math.max(x0, (int) Math.floor(Math.min(ax, bx) - half)); x <= Math.min(x0 + w - 1, (int) Math.ceil(Math.max(ax, bx) + half)); x++) {
					if (Polygon2.segmentDistance(x + 0.5, z + 0.5, ax, az, bx, bz) <= half) {
						out[at(x, z)] = true;
					}
				}
			}
		}
	}

	/** How many columns away, diagonals too, the nearest one of a mask is (or the nearest one that is not of it), up to a most. */
	private int[] far(boolean[] mask, boolean of, int most) {
		int[] out = new int[mask.length];
		for (int k = 0; k < out.length; k++) {
			out[k] = mask[k] == of ? 0 : most;
		}
		for (int d = 1; d < most; d++) {
			for (int k = 0; k < out.length; k++) {
				if (out[k] <= d) {
					continue;
				}
				int x = k % w, z = k / w;
				for (int oz = -1; oz <= 1 && out[k] > d; oz++) {
					for (int ox = -1; ox <= 1; ox++) {
						int nx = x + ox, nz = z + oz;
						boolean out_ = nx < 0 || nz < 0 || nx >= w || nz >= h;
						if (out_ ? !of && d == 1 : out[nz * w + nx] == d - 1) {
							out[k] = d;
							break;
						}
					}
				}
			}
		}
		return out;
	}

	// ------------------------------------------------------------------ the gate

	/** Where one comes in: where a street of the map crosses the outline, by a gate of the map, or else the stretch of the outline nearest to a street. */
	private void gate(CityData data, CityIndex index, boolean[] in, boolean[] rim, boolean[] built, boolean[] cars, boolean[] street, int run, int deep) {
		double best = Double.MAX_VALUE;
		List<Cancelli.Punto> gates = Cancelli.vicini(x0 + w / 2, z0 + h / 2, Math.max(w, h));
		List<Road> about = new ArrayList<>();
		for (int r : index.roads(x0 - 60, z0 - 60, x0 + w + 60, z0 + h + 60)) {
			Road rd = data.roads().get(r);
			if (rd.kind().carriesCars() && rd.layer() == 0) {
				about.add(rd);
			}
		}
		for (int k = 0; k < rim.length; k++) {
			if (!rim[k] || built[k]) {
				continue;
			}
			for (int d = 0; d < 4; d++) {
				int back = d + 2 & 3, side = d + 1 & 3;
				if (in(in, k, back) || !in(in, k, d)) {
					continue;
				}
				// how straight the outline is here, and whether there is room inside
				int straight = 0;
				for (int t = -3; t <= 3; t++) {
					int j = at(x0 + k % w + DX[side] * t, z0 + k / w + DZ[side] * t);
					straight += j >= 0 && rim[j] && !built[j] && !in(in, j, back) ? 1 : 0;
				}
				int room = 0;
				for (int u = 1; u <= 10; u++) {
					int j = at(x0 + k % w + DX[d] * u, z0 + k / w + DZ[d] * u);
					room += j >= 0 && in[j] && !built[j] ? 1 : 0;
				}
				if (straight < (cars[k] || street[k] ? Math.min(2, run) : run) || room < deep) {
					continue;
				}
				double x = x0 + k % w + 0.5, z = z0 + k / w + 0.5, cost = 60;
				if (cars[k] || street[k]) {
					cost = cars[k] ? -30 : -22; // a way of the map goes through here
				} else {
					for (Road r : about) {
						for (int s = 1; s < r.line().size(); s++) {
							cost = Math.min(cost, Polygon2.segmentDistance(x, z, r.line().x(s - 1) / 10.0, r.line().z(s - 1) / 10.0, r.line().x(s) / 10.0, r.line().z(s) / 10.0) - (r.name() >= 0 ? 2 : 0));
						}
					}
				}
				for (Cancelli.Punto p : gates) {
					double away = Math.hypot(p.x() - x, p.z() - z);
					cost = away < 5 ? Math.min(cost, -40 + away) : cost;
				}
				// between two as good, the one that has more of the cemetery straight before it
				cost += (7 - straight) * 0.8 + 0.01 * Math.abs(DX[side] * (x - x0 - w / 2.0) + DZ[side] * (z - z0 - h / 2.0));
				if (cost < best) {
					best = cost;
					gx = (int) Math.floor(x);
					gz = (int) Math.floor(z);
					dentro = d;
				}
			}
		}
	}

	// ------------------------------------------------------------------ the avenues, the niches, the chapels, the tombs

	/** The avenue from the gate, three blocks wide, as far as it goes; at half its way another across it; the cypresses on both sides. */
	private void avenue(boolean[] in, boolean[] built, boolean[] street, int side) {
		viale = 0;
		for (int u = 1; u < w + h; u++) {
			boolean free = true;
			for (int t = -1; t <= 1; t++) {
				int k = at(gx + DX[side] * t + DX[dentro] * u, gz + DZ[side] * t + DZ[dentro] * u);
				free &= k >= 0 && in[k] && !built[k];
			}
			if (!free) {
				break;
			}
			viale = u;
		}
		viale = Math.max(0, viale - 2);
		for (int u = 1; u <= viale; u++) {
			for (int t = -1; t <= 1; t++) {
				lay(at(gx + DX[side] * t + DX[dentro] * u, gz + DZ[side] * t + DZ[dentro] * u));
			}
		}
		if (viale >= 34) {
			int u = viale / 2 / 4 * 4 + 2;
			for (int s = -1; s <= 1; s += 2) {
				for (int t = 2; t < w + h; t++) {
					boolean free = true;
					for (int q = -1; q <= 1; q++) {
						int k = at(gx + DX[side] * s * t + DX[dentro] * (u + q), gz + DZ[side] * s * t + DZ[dentro] * (u + q));
						free &= k >= 0 && in[k] && !built[k];
					}
					if (!free) {
						break;
					}
					for (int q = -1; q <= 1; q++) {
						lay(at(gx + DX[side] * s * t + DX[dentro] * (u + q), gz + DZ[side] * s * t + DZ[dentro] * (u + q)));
					}
				}
			}
		}
		for (int u = 2; u <= viale; u++) {
			if (u % 12 == 2 || u % 12 == 6) {
				for (int s = -1; s <= 1; s += 2) {
					int k = at(gx + DX[side] * s * 3 + DX[dentro] * u, gz + DZ[side] * s * 3 + DZ[dentro] * u);
					if (is(k, Cosa.PRATO)) {
						put(k, Cosa.CIPRESSO, 0);
					}
				}
			}
		}
	}

	private void lay(int k) {
		if (is(k, Cosa.PRATO)) {
			put(k, Cosa.VIALE, 0);
		}
	}

	/** The rows of niches along the inside of our wall, where it runs straight: twelve blocks and a gap of two. */
	private void niches(boolean[] in, int[] edge, int[] house, int[] way) {
		for (int k = 0; k < cosa.length; k++) {
			if (!is(k, Cosa.PRATO) || edge[k] != 2 || house[k] < 4 || way[k] < 3) {
				continue;
			}
			for (int d = 0; d < 4; d++) {
				int x = k % w, z = k / w, back = d + 2 & 3, side = d + 1 & 3;
				boolean straight = true;
				for (int t = -1; t <= 1 && straight; t++) {
					int here = at(x0 + x + DX[side] * t, z0 + z + DZ[side] * t), behind = at(x0 + x + DX[side] * t + DX[back], z0 + z + DZ[side] * t + DZ[back]),
							before = at(x0 + x + DX[side] * t + DX[d] * 4, z0 + z + DZ[side] * t + DZ[d] * 4);
					straight = here >= 0 && edge[here] == 2 && is(behind, Cosa.MURO) && before >= 0 && in[before];
				}
				int along = d % 2 == 0 ? x0 + x : z0 + z;
				boolean gate = Math.abs(x0 + x - gx) + Math.abs(z0 + z - gz) < 8;
				if (straight && !gate && Math.floorMod(along, 14) < 12) {
					put(k, Cosa.LOCULO, d);
					break;
				}
			}
		}
	}

	/** The family chapels along the avenue, five blocks by five, their doors on it. */
	private void chapels(int[] edge, int[] house, int[] way, int side) {
		for (int s = -1; s <= 1; s += 2) {
			for (int u0 = 8; u0 + 5 <= viale - 2; u0 += 12) {
				boolean free = CityHash.at(gx + u0 * 7, gz + s * 31, 0xCA7) % 5 != 0;
				for (int u = u0 - 1; u <= u0 + 5 && free; u++) {
					for (int v = 3; v <= 8; v++) {
						int k = at(gx + DX[side] * s * v + DX[dentro] * u, gz + DZ[side] * s * v + DZ[dentro] * u);
						free &= is(k, Cosa.PRATO) && edge[k] >= 4 && house[k] >= 2 && way[k] >= 2;
					}
				}
				if (!free) {
					continue;
				}
				int out = s > 0 ? side + 2 & 3 : side; // from the chapel to the avenue
				for (int u = 0; u < 5; u++) {
					for (int v = 3; v < 8; v++) {
						int k = at(gx + DX[side] * s * v + DX[dentro] * (u0 + u), gz + DZ[side] * s * v + DZ[dentro] * (u0 + u));
						boolean rim = u == 0 || u == 4 || v == 3 || v == 7;
						put(k, v == 3 && u == 2 ? Cosa.PORTA : rim ? Cosa.CAPPELLA : v == 6 ? Cosa.ALTARE : Cosa.DENTRO, out);
					}
				}
			}
		}
	}

	/** The tombs in rows on both sides, fourteen blocks of them and a path, each with its stone at the far end from the gate and its plate to who comes from there. */
	private void tombs(int[] edge, int[] house, int[] way, int side) {
		for (int k = 0; k < cosa.length; k++) {
			if (!is(k, Cosa.PRATO)) {
				continue;
			}
			int x = x0 + k % w - gx, z = z0 + k / w - gz, u = x * DX[dentro] + z * DZ[dentro], v = Math.abs(x * DX[side] + z * DZ[side]), a = Math.floorMod(v - 4, 16), b = Math.floorMod(u - 4, 4);
			if (a == 15 && Math.floorMod(u, 16) == 7 && edge[k] > 4 && house[k] > 3 && way[k] > 2) {
				put(k, Cosa.CIPRESSO, 0);
				continue;
			}
			if (edge[k] <= 4 && edge[k] >= 3 || house[k] <= 2 || a >= 14 || b >= 2) {
				put(k, Cosa.GHIAIA, 0); // before the niches, round the buildings, between the rows
				continue;
			}
			if (edge[k] < 4 || way[k] < 2 || v < 4 || a % 2 != 0 || b != 1) {
				continue;
			}
			int foot = at(x0 + k % w - DX[dentro], z0 + k / w - DZ[dentro]);
			// some fields are only grass; here and there a place is still free
			boolean lawn = CityHash.at(Math.floorDiv(x + 8, 16), Math.floorDiv(z + 8, 16), 0x7A) % 6 == 0;
			if (!lawn && is(foot, Cosa.PRATO) && edge[foot] >= 4 && house[foot] > 2 && way[foot] >= 2 && CityHash.at(x0 + k % w, z0 + k / w, 0x70B) % 100 >= 8) {
				put(k, Cosa.TESTA, dentro);
				put(foot, Cosa.PIEDE, dentro);
			}
		}
	}

	/** How many of each thing there are, for the tests. */
	Map<Cosa, Integer> conto() {
		Map<Cosa, Integer> out = new HashMap<>();
		for (byte c : cosa) {
			out.merge(COSE[c], 1, Integer::sum);
		}
		return out;
	}
}
