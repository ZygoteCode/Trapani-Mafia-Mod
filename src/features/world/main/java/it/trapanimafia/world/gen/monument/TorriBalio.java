package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.Polygon2;

import java.util.List;

/**
 * The Torri del Balio, where the bailiff of the king gave justice, restored by the count Agostino Pepoli: to the west the
 * great tower, square at the foot with its parapet on corbels, and on it the five-sided one with its point to the north;
 * to the south the plain square tower over its battlemented outwork; to the north a lower tower under a roof of tiles and
 * the long house on the edge of the cliff, with its rows of windows. Curtain walls join them round a courtyard with its
 * trees, and the pointed gate opens in the one towards the belvedere.
 */
final class TorriBalio extends Rocca {
	static final long OSM = 721674763L;
	/** The walls have an outline of their own in OSM, inside the one that takes in the garden too. */
	private static final long MURA = 721674772L;
	private static final int GATE_X = 6851, GATE_Z = -1834;

	private final Polygon2 walls;
	private final int wallsIndex;
	private final Torre ovest, sud, nord;
	private final Frame house;

	TorriBalio(List<Building> buildings, int index) {
		super(buildings, index);
		int found = -1;
		for (int b = 0; b < buildings.size() && found < 0; b++) {
			found = buildings.get(b).osmRef() == MURA ? b : -1;
		}
		wallsIndex = found;
		walls = found < 0 ? shape : buildings.get(found).shape();
		ovest = new Torre(6831, -1830, 6843, -1818, 0, 15, 2, true, "east");
		sud = new Torre(6845, -1809, 6855, -1799, ground(6856, -1804), ground(6856, -1804) + 18, 2, false, "east");
		nord = new Torre(6858, -1845, 6866, -1837, ground(6862, -1836), 11, 2, false, "south");
		house = frame(6878.1, -1824.2, 6867.9, -1844.5, 5);
	}

	@Override
	protected int base() {
		return terrain(GATE_X, GATE_Z);
	}

	@Override
	public int[] entrance() {
		int[] e = {GATE_X, GATE_Z};
		while (e[1] > GATE_Z - 6 && walled(e[0], e[1] - 1)) {
			e[1]--;
		}
		return e;
	}

	@Override
	public int[] also() {
		return wallsIndex < 0 ? new int[0] : new int[] {wallsIndex};
	}

	@Override
	public Plaque plaque() {
		int[] e = entrance();
		return new Plaque(e[0] + 2, 3, e[1] - 2, "north");
	}

	/** The walls between the towers; not the corners of the great tower, which stands at an angle in OSM and straight here. */
	private boolean walled(int x, int z) {
		return walls.containsBlock(x, z) && !(x <= 6843 && z < -1830) && !(x < 6839 && z < -1812);
	}

	@Override
	public boolean covers(int x, int z) {
		return ovest.depth(x, z) >= 0 || sud.depth(x, z) >= 0 || nord.depth(x, z) >= 0 || walled(x, z);
	}

	private boolean wallEdge(int x, int z) {
		return !(covers(x - 1, z) && covers(x + 1, z) && covers(x, z - 1) && covers(x, z + 1));
	}

	@Override
	protected void column(int x, int z, Column c) {
		if (torre(x, z, ovest, c)) {
			cinque(x - 6837, z + 1824, c);
		} else if (!torre(x, z, sud, c)) {
			if (torre(x, z, nord, c)) {
				int in = nord.depth(x, z);
				if (in > 0) {
					c.set(12, AIR);
					tiled(c, 12, in, x - 6858 == in || 6866 - x == in, COPPI_VECCHI, CONCI); // a roof of four slopes inside the merlons
				}
			} else if (walled(x, z)) {
				if (x >= 6861) {
					house(x, z, c);
				} else {
					curtain(x, z, c);
				}
			} else {
				open(x, z, c);
			}
		}
		corbels(x, z, ovest, c);
	}

	/** The five-sided tower on the terrace of the great one: two blocks of wall, two storeys, a terrace of its own. */
	private void cinque(int dx, int dz, Column c) {
		int foot = ovest.top(), top = foot + 13;
		double in = Math.min(Math.min(5 - Math.abs(dx), 5 - dz), dz + 5.5 - 0.7 * Math.abs(dx));
		if (in < 0) {
			return;
		}
		boolean edge = false;
		for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
			int a = dx + d[0], b = dz + d[1];
			edge |= Math.min(Math.min(5 - Math.abs(a), 5 - b), b + 5.5 - 0.7 * Math.abs(a)) < 0;
		}
		if (edge || in < 2) {
			c.fill(foot, top, edge && (Math.abs(dx) == 5 && dz == 5 || dz == -5) ? CONCI : hash(dx, dz, 2) % 4 == 0 ? ERICE : CONCI);
			boolean west = dz == 0 && Math.abs(dx) >= 4, south = dx == 0 && dz >= 4;
			if (west || south) {
				c.fill(foot + 5, foot + 6, AIR).set(foot + 7, CONCI); // a small arched window to a side
				if (edge) {
					c.set(foot + 5, bars(west));
				}
			}
			if (dx == 0 && dz >= 4) {
				c.clear(foot + 1, foot + 2);
			}
			if (edge) {
				merlon(c, top, even(dx, dz), CONCI);
			}
		} else {
			c.clear(foot + 1, top - 1).set(foot, LASTRE).set(foot + 6, SOLAIO).set(top, LASTRE);
			if (dx == 0 && dz == 0) {
				c.set(foot + 5, LANTERNA).set(top - 1, LANTERNA);
			}
			if (dx == -3 && dz == 3) {
				c.fill(foot + 1, top, "minecraft:ladder[facing=north]");
			}
		}
	}

	/** The curtains: to the belvedere with the gate, between the two towers, and the outwork under the southern one. */
	private void curtain(int x, int z, Column c) {
		int top = z < -1826 ? 7 : z < -1809 ? 6 : 1;
		wall(x, z, top, ERICE, c);
		if (wallEdge(x, z)) {
			merlon(c, top, even(x, z), ERICE);
		} else {
			c.set(top, LASTRE);
		}
		double u = gate(x, z);
		if (z < -1826 && u <= 1.6) {
			c.set(0, CIOTTOLI).clear(1, 3).set(4, u <= 0.6 ? AIR : CONCI).set(5, CONCI);
			if (u <= 0.6) {
				c.set(6, "minecraft:chiseled_stone_bricks");
			}
		} else if (wallEdge(x, z) && Math.floorMod(x * 2 + z, 11) == 0 && top > 3 && top - 4 > ground(x, z)) {
			c.set(top - 3, AIR); // a loophole here and there
		}
	}

	/** Blocks from the axis of the gate, which goes through its wall at a right angle. */
	private static double gate(int x, int z) {
		return Polygon2.segmentDistance(x + 0.5, z + 0.5, GATE_X + 0.5 - 2.5, GATE_Z + 0.5 - 5.4, GATE_X + 0.5 + 2.1, GATE_Z + 0.5 + 4.5);
	}

	/** The long house over the cliff: a wall with three rows of windows outside, a single slope of tiles towards the courtyard. */
	private void house(int x, int z, Column c) {
		double u = house.u(x, z), v = house.v(x, z);
		int g = ground(x, z), eaves = 5;
		boolean outer = wallEdge(x, z) && v < 2.5, wall = outer || v < 1.3 || wallEdge(x, z), end = u < 1.5;
		int floor = -1;
		c.own().fill(Math.min(g - 1, floor), floor, wall ? ERICE : ROCCIA);
		if (v < 1.3 || outer) {
			c.fill(floor, eaves + 3, ERICE);
			double at = 2.5 + 4 * Math.rint((u - 2.5) / 4);
			if (Math.abs(u - at) <= 0.5 && at > 2 && at < 21) {
				for (int y : new int[] {floor + 3, floor + 7}) {
					c.set(y, outer ? VETRO : AIR).set(y + 1, outer ? CONCI : AIR);
				}
				if (outer && g < floor - 4) {
					c.set(floor - 2, AIR);
				}
			}
			if (outer) {
				merlon(c, eaves + 3, even(x, z), ERICE);
			}
			return;
		}
		int halves = 2 + (int) Math.round(Math.max(0, 5 - v));
		if (wall || end) {
			c.fill(floor, eaves, ERICE);
			if (!end && Math.floorMod((int) Math.floor(u), 6) == 3) {
				c.clear(floor + 1, floor + 2).set(floor + 3, CONCI);
			}
		} else {
			c.set(floor, LASTRE).clear(floor + 1, eaves - 1).set(eaves, SOLAIO);
			if (Math.floorMod((int) Math.floor(u), 5) == 2) {
				c.set(eaves - 1, LANTERNA);
			}
		}
		tiled(c, eaves + 1, halves, true, COPPI_VECCHI, ERICE);
	}

	/** What is not built: the paving of the belvedere before the gate, the trees and the palm of the courtyard. */
	private void open(int x, int z, Column c) {
		int g = ground(x, z);
		boolean belvedere = gate(x, z) < 1.7 && z < GATE_Z || z < -1832 && z > -1849 && x > 6838 && x < 6866 && z < -1830 - (x - 6842) * 0.47 && g > -3;
		if (belvedere) {
			c.set(g, RIQUADRI);
			return;
		}
		boolean court = x > 6842 && x < 6874 && z > -1836 && z < -1806;
		if (!court) {
			return;
		}
		if (gate(x, z) < 1.7 || way(x, z, 1.4, 6853, -1829, 6857, -1818, 6857, -1804) || way(x, z, 1.2, 6855, -1824, 6862.5, -1834)) {
			c.set(g, CIOTTOLI);
			return;
		}
		tree(x, z, 6860, -1826, 4, "minecraft:spruce_log[axis=y]", "foglie_pino", c);
		tree(x, z, 6867, -1818, 5, "minecraft:spruce_log[axis=y]", "foglie_pino", c);
		tree(x, z, 6850, -1823, 3, "minecraft:oak_log[axis=y]", "foglie_agrumi", c);
	}
}
