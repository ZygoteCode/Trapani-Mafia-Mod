package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.city.CityFeatures.Building;

import java.util.List;
import java.util.Set;

/**
 * The huts on the sand of San Giuliano (E-62), five in the technical map of the Region, with no name there: one room of boards painted
 * white and blue, its counter open on the sea, a roof of reeds on poles over the little tables. How the real ones look is not
 * measured: this is the way such a place is made, not a portrait; no name is written on it.
 */
public final class Lido extends Monument {
	private static final Set<Long> HUTS = Set.of(1000000000383958L, 1000000000380605L, 1000000000380606L, 1000000000391339L, 1000000000391338L);
	private static final String WHITE = "minecraft:pale_oak_planks", BLUE = "minecraft:stripped_warped_hyphae[axis=y]", BOARDS = "minecraft:pale_oak_planks", POLE = "minecraft:pale_oak_fence",
			REEDS = "minecraft:bamboo_mosaic_slab[type=top,waterlogged=false]", ROOF = "minecraft:bamboo_mosaic_slab[type=bottom,waterlogged=false]";
	/** Towards the sea: the beach looks north-west. */
	private static final double SX = -Math.sqrt(0.5), SZ = -Math.sqrt(0.5);
	/** How far the terrace comes out. */
	private static final double TERRACE = 5.2;

	private final double cx, cz, front, half;

	private Lido(List<Building> buildings, int index) {
		super(buildings, index);
		double[] c = shape.centroid();
		cx = c[0] / 10;
		cz = c[1] / 10;
		double most = 0, wide = 0;
		int[] xs = shape.ringX(0), zs = shape.ringZ(0);
		for (int i = 0; i < xs.length; i++) {
			double dx = xs[i] / 10.0 - cx, dz = zs[i] / 10.0 - cz;
			most = Math.max(most, dx * SX + dz * SZ);
			wide = Math.max(wide, Math.abs(dz * SX - dx * SZ));
		}
		front = most;
		half = wide;
	}

	static Lido of(List<Building> buildings, int b) {
		return HUTS.contains(buildings.get(b).osmRef()) ? new Lido(buildings, b) : null;
	}

	@Override
	public String name() {
		return "lido_" + index;
	}

	@Override
	public boolean minor() {
		return true;
	}

	@Override
	public int margin() {
		return 7;
	}

	@Override
	public int[] entrance() {
		var door = building.lots().isEmpty() ? null : building.lots().getFirst();
		return door == null || door.doorX() == Integer.MIN_VALUE ? new int[] {(int) Math.floor(cx), (int) Math.floor(cz)} : new int[] {door.doorX(), door.doorZ()};
	}

	/** Whether something of the hut or of its terrace is on a column: the umbrellas keep off it. */
	public boolean takes(int x, int z) {
		double dx = x + 0.5 - cx, dz = z + 0.5 - cz, out = dx * SX + dz * SZ;
		return inside(x, z) || out > 0 && out < front + TERRACE && Math.abs(dz * SX - dx * SZ) < half + 1.5;
	}

	@Override
	protected void column(int x, int z, Column c) {
		double dx = x + 0.5 - cx, dz = z + 0.5 - cz, out = dx * SX + dz * SZ, along = dz * SX - dx * SZ;
		if (inside(x, z)) {
			c.set(0, BOARDS);
			int[] door = entrance();
			boolean seaward = out > front - 2.4 && (!inside(x - 1, z) || !inside(x, z - 1));
			if (x == door[0] && z == door[1]) {
				c.clear(1, 3);
			} else if (seaward) {
				c.set(1, BOARDS).clear(2, 3); // the counter, open on the sea
			} else if (edge(x, z)) {
				c.fill(1, 3, Math.floorMod(x - z, 4) != 0 ? WHITE : BLUE);
			} else {
				c.clear(1, 3);
				if (out < -front + 3.4 && Math.abs(along) < half - 2) {
					c.set(1, "trapani_mafia:frigo_bibite[facing=west,part=0]").set(2, "trapani_mafia:frigo_bibite[facing=west,part=1]");
				}
			}
			c.set(4, ROOF);
			return;
		}
		if (!takes(x, z)) {
			return;
		}
		// the terrace: boards on the sand, poles, reeds over it, tables with two chairs
		int a = (int) Math.floor(along + 100), v = (int) Math.floor(out - front + 100);
		boolean pole = Math.floorMod(a, 4) == 1 && v == 103;
		if (pole) {
			c.fill(1, 2, POLE).set(3, POLE);
		} else {
			c.set(3, REEDS);
			// a table every seven steps in one row of three, a chair on each side of it
			int seat = Math.floorMod(z, 3) == 0 ? Math.floorMod(x + Math.floorDiv(z, 3) * 3, 7) : 3;
			if (v <= 102 && seat == 0) {
				c.set(1, "trapani_mafia:tavolino_bar[facing=north]");
			} else if (v <= 102 && seat == 1) {
				c.set(1, "trapani_mafia:sedia_impagliata[facing=west]");
			} else if (v <= 102 && seat == 6) {
				c.set(1, "trapani_mafia:sedia_impagliata[facing=east]");
			} else {
				c.set(1, "trapani_mafia:pedana_lido[facing=north]");
			}
		}
	}
}
