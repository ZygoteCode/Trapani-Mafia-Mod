package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.city.Polygon2;
import it.trapanimafia.world.city.Polyline2;

/**
 * The open-air theatre of the Villa Margherita, where the Luglio Musicale gives its operas, in the great round of the
 * avenues: the stage at the southern end with its back wall, the two towers of the lights and the black wings, and before it
 * the rows of benches in arcs, with three aisles.
 */
final class TeatroVilla extends Monument {
	/** The avenue that goes round it. */
	static final long OSM = 424273378L;
	private static final int STAGE = 11, STAGE_FROM = 11, STAGE_TO = 19;

	private final double cx, cz, radius;

	TeatroVilla(Polyline2 round) {
		super(outline(round));
		cx = (shape.minX + shape.maxX) / 20.0;
		cz = (shape.minZ + shape.maxZ) / 20.0;
		radius = (shape.maxX - shape.minX) / 20.0 - 1.6;
	}

	private static Polygon2 outline(Polyline2 l) {
		int n = l.size() - 1; // a closed way: the last point is the first
		int[] xs = new int[n], zs = new int[n];
		for (int k = 0; k < n; k++) {
			xs[k] = l.x(k);
			zs[k] = l.z(k);
		}
		return new Polygon2(new int[][] {xs}, new int[][] {zs});
	}

	@Override
	public int[] entrance() {
		return new int[] {(int) Math.floor(cx), (int) Math.floor(cz - radius - 1.6)}; // the Viale delle Palme arrives here
	}

	@Override
	public int margin() {
		return 0;
	}

	@Override
	public boolean covers(int x, int z) {
		return Math.hypot(x + 0.5 - cx, z + 0.5 - cz) < radius;
	}

	@Override
	protected void column(int x, int z, Column c) {
		if (!covers(x, z)) {
			return;
		}
		int dx = x - (int) Math.floor(cx), dz = z - (int) Math.floor(cz), ax = Math.abs(dx);
		c.own().set(0, LASTRE);
		if (dz >= STAGE_FROM && dz <= STAGE_TO && ax <= STAGE) {
			stage(dx, dz, ax, c);
			return;
		}
		if (dz > STAGE_TO) {
			return; // behind the scenes
		}
		// the benches: arcs round the middle of the stage, every third block, between the aisles
		double far = Math.hypot(dx, dz - STAGE_FROM), angle = Math.toDegrees(Math.atan2(dx, STAGE_FROM - dz));
		int row = (int) Math.round(far);
		boolean aisle = ax <= 1 || Math.abs(Math.abs(angle) - 34) * far * Math.PI / 180 < 1.2;
		if (row >= 7 && row <= 31 && row % 3 == 1 && Math.abs(angle) < 62 && !aisle && Math.hypot(dx + 0.5, dz + 0.5) < radius - 2) {
			c.set(1, stairs("minecraft:spruce", Math.abs(angle) <= 45 ? "north" : dx > 0 ? "east" : "west", false));
		} else if (aisle && row % 9 == 4 && ax == 1) {
			c.set(1, "minecraft:lantern[hanging=false]"); // the little lights of the aisles
		}
	}

	private void stage(int dx, int dz, int ax, Column c) {
		c.set(1, "minecraft:dark_oak_planks");
		if (dz == STAGE_FROM && (ax == 8 || ax == 9)) {
			c.set(1, stairs("minecraft:dark_oak", "south", false)); // the steps up to it
		}
		boolean tower = ax >= STAGE - 1 && dz >= STAGE_FROM + 1 && dz <= STAGE_FROM + 2;
		if (tower) {
			c.fill(2, 7, SBARRE).set(8, "minecraft:iron_block");
			if (ax == STAGE - 1 && dz == STAGE_FROM + 1) {
				c.set(7, "minecraft:lantern[hanging=true]").set(6, AIR);
			}
		} else if (dz == STAGE_TO) {
			c.fill(2, 7, "minecraft:black_wool").set(8, "minecraft:iron_block");
		} else if (ax == STAGE && dz >= STAGE_FROM + 4 && dz % 2 == 1) {
			c.fill(2, 6, "minecraft:black_wool"); // the wings
		}
	}
}
