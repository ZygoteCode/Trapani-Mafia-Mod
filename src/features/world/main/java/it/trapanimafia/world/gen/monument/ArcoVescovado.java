package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.Polygon2;

/**
 * The covered bridge over Via Giovanni XXIII, between the bishop's palace and the cathedral, from a photograph and from the laser, which finds it nine metres high and seven deep: a great round arch over the
 * street, a gallery of three windows on each side, a cornice with its finials. In OSM it is a footway on the first level: the street goes on under it.
 */
final class ArcoVescovado extends Monument {
	/** The footway over the street, and the two buildings it joins. */
	static final long OSM = 128918455L;
	private static final long PALACE = 128918451L, CATHEDRAL = 105137673L;
	private static final int WEST = -498, EAST = -488, NORTH = 196, SOUTH = 202, WIDE = 5;
	/** Where the arch begins, the floor of the gallery, the last of its rows. */
	private static final int SPRING = 3, FLOOR = 6, TOP = 9;

	private final Polygon2 palace, cathedral;

	ArcoVescovado(CityData data) {
		super(new Polygon2(new int[][] {{WEST * 10, EAST * 10, EAST * 10, WEST * 10}}, new int[][] {{NORTH * 10, NORTH * 10, SOUTH * 10 + 10, SOUTH * 10 + 10}}));
		Polygon2 a = null, b = null;
		for (Building building : data.buildings()) {
			a = building.osmRef() == PALACE ? building.shape() : a;
			b = building.osmRef() == CATHEDRAL ? building.shape() : b;
		}
		palace = a;
		cathedral = b;
	}

	@Override
	public String title() {
		return "Arco del Vescovado";
	}

	@Override
	public String name() {
		return "arco_vescovado";
	}

	/** A column of the street before it, at whose level it stands. */
	@Override
	public int[] entrance() {
		return new int[] {-494, SOUTH + 3};
	}

	@Override
	public int margin() {
		return 0;
	}

	/** The ground is of the street. */
	@Override
	public boolean covers(int x, int z) {
		return false;
	}

	private boolean street(int x, int z) {
		return (palace == null || !palace.containsBlock(x, z)) && (cathedral == null || !cathedral.containsBlock(x, z));
	}

	@Override
	protected void column(int x, int z, Column c) {
		if (z < NORTH || z > SOUTH || x < WEST || x > EAST || !street(x, z)) {
			return;
		}
		int first = x;
		while (first > WEST && street(first - 1, z)) {
			first--;
		}
		int k = x - first;
		if (k >= WIDE) { // where the street is a little wider than the arch
			c.fill(1, TOP, TUFO);
			return;
		}
		boolean face = z == NORTH || z == SOUTH;
		String facing = z == NORTH ? "north" : "south";
		int part = facing.equals("south") ? WIDE - 1 - k : k;
		for (int row = 0; row < 3; row++) { // one ring of the vault after the other
			c.set(SPRING + row, "trapani_mafia:arco_vescovado[facing=" + facing + ",part=" + (WIDE * row + part) + "]");
		}
		if (face) {
			for (int row = 0; row < 4; row++) {
				c.set(FLOOR + row, "trapani_mafia:loggia_vescovado[facing=" + facing + ",part=" + (WIDE * row + part) + "]");
			}
			if (k % 2 == 0) {
				c.set(TOP + 1, urn(facing));
			}
			return;
		}
		c.set(FLOOR, "trapani_mafia:pavimento_cotto").clear(FLOOR + 1, TOP - 1).set(TOP, "trapani_mafia:terrazza_cotto");
		if (k == 2 && z % 3 == 0) {
			c.set(TOP - 1, LANTERNA);
		}
	}
}
