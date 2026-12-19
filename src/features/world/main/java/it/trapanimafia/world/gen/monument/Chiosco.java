package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.city.Polygon2;
import it.trapanimafia.world.city.Polyline2;

import java.util.List;

/**
 * A newsstand, or the kiosk of the granita, that stands by itself on a pavement: where OpenStreetMap has a newsagent or a bar without
 * a house. Three blocks wide, two deep, its counter towards the nearest street. The piece is the one drawn in Blockbench; no name of a
 * real business is on it.
 */
public final class Chiosco extends Monument {
	/** The newsstand OSM draws as a building of nine square metres, and the bar without a name by the walls of Tramontana. */
	static final long STAND = 223113367L, GRANITA = 14287355349L;

	private final String piece;
	/** The place of the map it belongs to, and the middle of its back row. */
	public final int x, z;
	public final long ref;
	/** The way its counter looks: 0 north, 1 east, 2 south, 3 west. */
	public final int way;

	private Chiosco(List<Building> buildings, int index, String piece, int x, int z, int way, long ref) {
		super(buildings, index);
		this.piece = piece;
		this.x = x;
		this.z = z;
		this.way = way;
		this.ref = ref;
	}

	private Chiosco(Polygon2 shape, String piece, int x, int z, int way, long ref) {
		super(shape);
		this.piece = piece;
		this.x = x;
		this.z = z;
		this.way = way;
		this.ref = ref;
	}

	/** The one OSM draws as a building, or null for every other building. */
	static Chiosco of(List<Building> buildings, int b) {
		Building bd = buildings.get(b);
		if (bd.osmRef() != STAND) {
			return null;
		}
		double[] c = bd.shape().centroid();
		return new Chiosco(buildings, b, "edicola_giornali", (int) Math.floor(c[0] / 10), (int) Math.floor(c[1] / 10), 2, STAND);
	}

	/** The stand of a newsagent, or of a bar, that has no house; null for the others. */
	static Chiosco of(CityData data, Poi p) {
		boolean news = p.kind() == it.trapanimafia.world.city.CityEnums.PoiKind.NEWSAGENT;
		if (p.building() >= 0 || !news && p.osmRef() != GRANITA) {
			return null;
		}
		int x = p.blockX(), z = p.blockZ(), way = towardsStreet(data, x, z);
		int r = way + 1 & 3, x0 = x - dx(r), z0 = z - dz(r), x1 = x + dx(r) + dx(way), z1 = z + dz(r) + dz(way);
		int ax = Math.min(x0, x1) * 10, bx = (Math.max(x0, x1) + 1) * 10, az = Math.min(z0, z1) * 10, bz = (Math.max(z0, z1) + 1) * 10;
		return new Chiosco(new Polygon2(new int[][] {{ax, bx, bx, ax}}, new int[][] {{az, az, bz, bz}}), news ? "edicola_giornali" : "chiosco", x, z, way, p.osmRef());
	}

	private static int dx(int way) {
		return way == 1 ? 1 : way == 3 ? -1 : 0;
	}

	private static int dz(int way) {
		return way == 2 ? 1 : way == 0 ? -1 : 0;
	}

	/** The side of the blocks the nearest street is on. */
	private static int towardsStreet(CityData data, int x, int z) {
		double best = Double.MAX_VALUE, px = x * 10.0 + 5, pz = z * 10.0 + 5, qx = px, qz = pz + 10;
		for (Road r : data.roads()) {
			Polyline2 l = r.line();
			for (int s = 1; s < l.size(); s++) {
				double ax = l.x(s - 1), az = l.z(s - 1), ex = l.x(s) - ax, ez = l.z(s) - az, len = ex * ex + ez * ez;
				double t = len == 0 ? 0 : Math.clamp(((px - ax) * ex + (pz - az) * ez) / len, 0, 1);
				double d = Math.hypot(ax + t * ex - px, az + t * ez - pz);
				if (d < best) {
					best = d;
					qx = ax + t * ex;
					qz = az + t * ez;
				}
			}
		}
		double ux = qx - px, uz = qz - pz;
		return Math.abs(ux) > Math.abs(uz) ? ux > 0 ? 1 : 3 : uz > 0 ? 2 : 0;
	}

	@Override
	public String name() {
		return piece + "_" + ref;
	}

	@Override
	public boolean minor() {
		return true;
	}

	/** Where who sells stands, behind the counter: the middle of the back row. */
	@Override
	public int[] entrance() {
		return index >= 0 ? new int[] {building.lots().isEmpty() ? x : building.lots().getFirst().doorX(), building.lots().isEmpty() ? z : building.lots().getFirst().doorZ()}
				: new int[] {x + 2 * dx(way), z + 2 * dz(way)};
	}

	@Override
	protected void column(int px, int pz, Column c) {
		int r = way + 1 & 3, along = (px - x) * dx(r) + (pz - z) * dz(r), ahead = (px - x) * dx(way) + (pz - z) * dz(way);
		if (inside(px, pz)) {
			c.own().set(0, "trapani_mafia:marciapiede");
		}
		if (Math.abs(along) > 1 || ahead < 0 || ahead > 1) {
			return;
		}
		c.set(0, "trapani_mafia:marciapiede");
		for (int y = 0; y < 3; y++) {
			c.set(1 + y, "trapani_mafia:" + piece + "[facing=" + new String[] {"north", "east", "south", "west"}[way] + ",part=" + (ahead * 9 + y * 3 + along + 1) + "]");
		}
	}
}
