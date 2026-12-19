package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.city.CityFeatures.Building;

import java.util.List;

/**
 * The two bastions of the Mura di Tramontana (TF-20), of the first half of the sixteenth century: the Bastione Conca, whose
 * ochre plaster catches the last light of the day, two palms on its terrace; and the larger Bastione Imperiale, or di
 * Sant'Anna, at the other end of the wall. Solid, with their foot spread out (a scarpa), a cordon of stone at the level of
 * the terrace and over it the parapet with its embrasures; steps cut in the gorge go up from the street. The laser has the
 * terrace of the first ten metres over the sea, a couple of steps over the rampart behind it, and that of the second nearly
 * thirteen; the outline of OSM takes in, to the west of this one, the open ground where its steps start.
 */
final class Bastione extends Rocca {
	static final long CONCA = 105136483L, IMPERIALE = 105131380L;

	/** Where the walls of the Bastione Imperiale start, behind its forecourt. */
	private static final int COURT = -1004;

	private final boolean conca;
	/** The terrace over the street at the foot of the steps. */
	private final int terrace;
	private final int[] door;
	/** The way the steps go up. */
	private final int sx, sz;

	private Bastione(List<Building> buildings, int index) {
		super(buildings, index);
		conca = building.osmRef() == CONCA;
		terrace = conca ? 2 : 9;
		sx = conca ? 0 : 1;
		sz = conca ? -1 : 0;
		int x = conca ? -788 : -1014, z = conca ? -8 : 22;
		for (int k = 0; k < 16 && !inside(x, z); k++) {
			x += sx;
			z += sz;
		}
		door = new int[] {x, z};
	}

	static Bastione of(List<Building> buildings, int index) {
		long ref = buildings.get(index).osmRef();
		return ref == CONCA || ref == IMPERIALE ? new Bastione(buildings, index) : null;
	}

	@Override
	public String name() {
		return conca ? "bastioneconca" : "bastioneimperiale";
	}

	@Override
	public String title() {
		return conca ? "Bastione Conca" : "Bastione Imperiale";
	}

	@Override
	public int[] entrance() {
		return door;
	}

	@Override
	public Plaque plaque() {
		return conca ? new Plaque(door[0] + 2, 2, door[1] + 1, "south") : new Plaque(COURT - 1, 3, door[1] + 4, "west");
	}

	/** Whether the bastion itself stands on a column. */
	private boolean body(int x, int z) {
		return inside(x, z) && (conca || x >= COURT);
	}

	@Override
	public boolean covers(int x, int z) {
		return body(x, z) || inside(x, z) && Math.abs(z - door[1]) <= 2;
	}

	private boolean rim(int x, int z) {
		return body(x, z) && !(body(x + 1, z) && body(x - 1, z) && body(x, z + 1) && body(x, z - 1));
	}

	@Override
	protected void column(int x, int z, Column c) {
		int g = ground(x, z);
		// the steps: how far up the gorge, how far from their axis
		int up = (x - door[0]) * sx + (z - door[1]) * sz, off = Math.abs((x - door[0]) * sz) + Math.abs((z - door[1]) * sx);
		if (!body(x, z)) {
			if (inside(x, z) && off <= 2) {
				// up from the forecourt on a ramp of its own, between two low walls
				c.own().fill(Math.min(g - 1, 0), up, TUFO);
				if (off <= 1) {
					c.set(up, up == 0 ? LASTRE : stairs(TUFO, "east", false)).clear(up + 1, up + 3);
				} else {
					c.set(up + 1, slab(TUFO, false));
				}
				return;
			}
			foot(x, z, g, c);
			return;
		}
		boolean edge = rim(x, z), corner = edge && corner(x, z);
		c.own().fill(Math.min(g - 1, 0), terrace, TUFO);
		if (edge) {
			for (int y = Math.min(g - 1, 0); y <= terrace; y++) {
				c.set(y, corner ? PIETRA : face(x, y, z));
			}
		}
		if (off <= 1 && up <= terrace) {
			// the threshold is level with the street, then a step to each block, up to the paving of the terrace
			c.set(up, up == 0 ? LASTRE : stairs(TUFO, conca ? "north" : "east", false)).clear(up + 1, terrace + 2);
			return;
		}
		if (edge) {
			boolean embrasure = !corner && Math.floorMod(x + z, 6) < 2;
			c.set(terrace + 1, embrasure ? slab(TUFO, false) : face(x, terrace + 1, z));
			if (!embrasure) {
				c.set(terrace + 2, slab(TUFO, false));
			}
			return;
		}
		c.set(terrace, distance(x, z) < 2.2 ? LASTRE : hash(x, z, 4) % 5 == 0 ? "minecraft:coarse_dirt" : "minecraft:dirt_path");
		if (off == 2 && up >= 0 && up <= terrace) {
			c.set(terrace, TUFO).set(terrace + 1, TUFO); // the sides of the steps
		}
		if (conca) {
			palm(x, z, -789, -21, 7, c);
			palm(x, z, -784, -20, 9, c);
		}
	}

	/** The plaster, worn down to the stone in patches. */
	private String face(int x, int y, int z) {
		int patch = hash(Math.floorDiv(x + z, 3), Math.floorDiv(y, 2), 21) % 5;
		return conca ? patch == 0 ? TUFO : patch == 1 && hash(x, z, y) % 2 == 0 ? "trapani_mafia:calcarenite" : OCRA : patch < 2 ? OCRA : TUFO;
	}

	private boolean corner(int x, int z) {
		int n = 0;
		for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
			n += body(x + d[0], z + d[1]) ? 0 : 1;
		}
		return n >= 2 && near(x, z);
	}

	/** Whether a corner of the outline is here: the steps of a slanting side are no corners. */
	private boolean near(int x, int z) {
		double[] c = cornerNear(x + 0.5, z + 0.5);
		return Math.hypot(c[0] - x - 0.5, c[1] - z - 0.5) < 1.6;
	}

	/** Round the walls: the spread foot up to half their height, the cordon at the level of the terrace. */
	private void foot(int x, int z, int g, Column c) {
		String wall = null;
		for (String d : new String[] {"north", "south", "west", "east"}) {
			int[] s = Frame.step(d);
			wall = body(x + s[0], z + s[1]) ? d : wall;
		}
		int off = Math.abs((x - door[0]) * sz) + Math.abs((z - door[1]) * sx), before = (door[0] - x) * sx + (door[1] - z) * sz;
		if (wall == null || off <= 2 && before > 0) {
			return;
		}
		c.set(terrace, slab(TUFO, true));
		int low = terrace - 4;
		if (g < low - 1) {
			for (int y = g; y < low; y++) {
				c.set(y, face(x, y, z));
			}
			c.set(low, stairs(TUFO, wall, false));
		}
	}

	/** A Washingtonia on the terrace: what of its trunk and of its crown stands in this column. */
	private void palm(int x, int z, int px, int pz, int tall, Column c) {
		int top = terrace + tall;
		if (x == px && z == pz) {
			c.fill(terrace + 1, top, "trapani_mafia:tronco_washingtonia[axis=y]");
		}
		net.minecraft.core.Direction facing = net.minecraft.core.Direction.from2DDataValue(Math.floorMod(px + pz, 4));
		for (int k = 0; k < it.trapanimafia.world.gen.Chiome.WASHINGTONIA.length; k++) {
			int[] o = it.trapanimafia.world.gen.Chiome.turned(it.trapanimafia.world.gen.Chiome.WASHINGTONIA[k], facing);
			if (px + o[0] == x && pz + o[2] == z) {
				c.set(top + 1 + o[1], "trapani_mafia:chioma_washingtonia[facing=" + facing.getSerializedName() + ",parte=" + k + "]");
			}
		}
	}
}
