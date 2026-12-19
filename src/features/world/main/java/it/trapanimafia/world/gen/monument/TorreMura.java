package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.city.CityFeatures.Building;

import java.util.List;
import java.util.Map;

/**
 * A tower of the Elymian and Punic walls of Erice (TF-23): of the twenty-five there were, those OSM still has. It stands
 * out of the curtain towards the slope, its back in line with the walls: great blocks without mortar at the foot, squared
 * stones over them, a broken crest; inside, the dark little room of the guard, open to the town, and a ladder to the top.
 */
final class TorreMura extends Rocca {
	/** Where the back of each tower is: the middle of its side towards the town, in decimetres. */
	private static final Map<Long, int[]> BACKS = Map.of(
			721771214L, new int[] {63912, -20793}, 721771223L, new int[] {64128, -21082}, 721771226L, new int[] {64324, -21371},
			721771504L, new int[] {64573, -21693}, 721771508L, new int[] {64798, -21982}, 721771509L, new int[] {65036, -22273},
			721771506L, new int[] {65252, -22604}, 721674591L, new int[] {65198, -23090}, 722379295L, new int[] {62072, -19040},
			722065806L, new int[] {62975, -20331});
	private static final int TOP = 7;

	private final int[] door;
	private final double bx, bz, ix, iz;
	private final int lx, lz;

	private TorreMura(List<Building> buildings, int index, int[] back) {
		super(buildings, index);
		bx = back[0] / 10.0;
		bz = back[1] / 10.0;
		double[] c = shape.centroid();
		double dx = c[0] / 10.0 - bx, dz = c[1] / 10.0 - bz, d = Math.hypot(dx, dz);
		ix = dx / d;
		iz = dz / d;
		int[] found = null;
		for (double k = -1.5; found == null && k < 4; k += 0.25) {
			int x = (int) Math.floor(bx + ix * k), z = (int) Math.floor(bz + iz * k);
			found = inside(x, z) ? new int[] {x, z} : null;
		}
		door = found == null ? new int[] {(int) Math.floor(c[0] / 10), (int) Math.floor(c[1] / 10)} : found;
		// the ladder in the room, against a wall to its north
		int[] ladder = null;
		for (int z = minZ(); z <= maxZ() && ladder == null; z++) {
			for (int x = minX(); x <= maxX() && ladder == null; x++) {
				ladder = room(x, z) && !room(x, z - 1) && passage(x, z) > 1.2 ? new int[] {x, z} : null;
			}
		}
		lx = ladder == null ? Integer.MIN_VALUE : ladder[0];
		lz = ladder == null ? Integer.MIN_VALUE : ladder[1];
	}

	static TorreMura of(List<Building> buildings, int index) {
		int[] back = BACKS.get(buildings.get(index).osmRef());
		return back == null ? null : new TorreMura(buildings, index, back);
	}

	@Override
	public String name() {
		return "torremura" + building.osmRef() % 1000;
	}

	@Override
	public boolean minor() {
		return true;
	}

	@Override
	public int[] entrance() {
		return door;
	}

	private boolean room(int x, int z) {
		return inside(x, z) && distance(x, z) > 1.9;
	}

	/** Blocks from the axis of the way in, which stops in the middle of the tower. */
	private double passage(int x, int z) {
		double[] c = shape.centroid();
		return it.trapanimafia.world.city.Polygon2.segmentDistance(x + 0.5, z + 0.5, bx - ix, bz - iz, c[0] / 10.0, c[1] / 10.0);
	}

	@Override
	protected void column(int x, int z, Column c) {
		if (!inside(x, z)) {
			return;
		}
		int g = ground(x, z), top = TOP - (edge(x, z) ? crest(x, z, 0, 2) - 1 : 1);
		c.own().fill(Math.min(g - 1, 0), top, ERICE);
		for (int y = Math.min(g - 1, 0); y <= top; y++) {
			int over = y - Math.min(g, 0), h = hash(x, z, y) % 4;
			c.set(y, over <= 3 ? MASSI : over <= 6 ? h == 0 ? MASSI : CONCI : h == 0 ? CONCI : ERICE);
		}
		boolean open = passage(x, z) <= 0.72;
		if (room(x, z) || open) {
			c.set(0, CIOTTOLI).clear(1, open && !room(x, z) ? 2 : 3);
			if (open && !room(x, z)) {
				c.set(3, MASSI); // the lintel, one great stone
			}
		}
		if (x == lx && z == lz) {
			c.fill(1, top, "minecraft:ladder[facing=south]").clear(top + 1, top + 2);
		}
	}
}
