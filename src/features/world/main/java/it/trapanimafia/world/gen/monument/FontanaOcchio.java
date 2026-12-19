package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.city.Polygon2;
import it.trapanimafia.world.city.Polyline2;

/** The Fontana dell'Occhio in the Giardino del Balio: the little oval basin inside the ring of its path, like an eye. */
final class FontanaOcchio extends Monument {
	/** The path round it: OSM has no outline of the water. */
	static final long OSM = 721674721L;

	private FontanaOcchio(Polygon2 ring) {
		super(ring);
	}

	static FontanaOcchio of(Polyline2 path) {
		int n = path.size() - 1; // it closes on its first point
		return new FontanaOcchio(new Polygon2(new int[][] {java.util.Arrays.copyOf(path.xs(), n)}, new int[][] {java.util.Arrays.copyOf(path.zs(), n)}));
	}

	@Override
	public int[] entrance() {
		double[] c = shape.centroid();
		return new int[] {(int) Math.floor(c[0] / 10), Math.floorDiv(shape.maxZ, 10) + 1};
	}

	@Override
	public int margin() {
		return 0;
	}

	@Override
	public boolean covers(int x, int z) {
		return inside(x, z) && distance(x, z) > 0.9;
	}

	@Override
	protected void column(int x, int z, Column c) {
		if (!covers(x, z)) {
			return;
		}
		c.own().set(-1, CONCI);
		if (distance(x, z) < 1.9) {
			c.set(0, CONCI).set(1, slab(CONCI, false));
		} else {
			c.set(0, "minecraft:water");
		}
	}
}
