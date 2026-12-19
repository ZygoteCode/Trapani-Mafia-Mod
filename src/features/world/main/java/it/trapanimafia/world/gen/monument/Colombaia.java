package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.city.CityFeatures.Building;

import java.util.ArrayList;
import java.util.List;

/**
 * The Castello di Mare, or Colombaia, on its islet at the mouth of the harbour, from its photographs: the octagonal Torre
 * Peliade, 32 metres of bare tufa to the top of its little turret, with pointed windows, no battlements, where OSM has it, half
 * out of the northern wall; round it the fortress, high walls with their terraces to the west, closed by the round
 * bastion, and the low pointed bastion towards the harbour to the east; two courtyards open to the sky.
 * <p>
 * The way in is from the quay, through the low bastion into the eastern courtyard and from there into the western one; an
 * archway leads into the tower, whose ground floor is the old cistern; ladders go up to the terraces.
 */
final class Colombaia extends Monument {
	/** The tower has an outline of its own in OSM. */
	private static final long TORRE_PELIADE = 108546412L;
	private static final int TOWER = 28, FLOOR = 7, STOREY = 8, HIGH = 15, LOW = 8, RADIUS = 7;

	private final int towerIndex, cx, cz;
	private final int[] door;
	private final double[][] ways;
	private final List<int[]> ladders = new ArrayList<>();

	Colombaia(List<Building> buildings, int index) {
		super(buildings, index);
		int tower = -1;
		for (int b = 0; b < buildings.size() && tower < 0; b++) {
			tower = buildings.get(b).osmRef() == TORRE_PELIADE ? b : -1;
		}
		towerIndex = tower;
		double[] c = tower < 0 ? new double[] {-15549, 6458} : buildings.get(tower).shape().centroid();
		cx = (int) Math.floor(c[0] / 10);
		cz = (int) Math.floor(c[1] / 10);
		// the quay of OSM reaches the outline at this corner
		double[] quay = cornerNear(shape.maxX / 10.0 - 24, shape.maxZ / 10.0 - 9), east = middle(1), west = middle(2);
		double out = Math.hypot(quay[0] - east[0], quay[1] - east[1]);
		double[] before = {quay[0] + (quay[0] - east[0]) / out * 3, quay[1] + (quay[1] - east[1]) / out * 3};
		ways = new double[][] {{before[0], before[1], east[0], east[1]}, {east[0], east[1], west[0], west[1]}, {cx + 0.5, cz + 4, cx + 0.5, west[1]}};
		int[] first = null;
		for (double k = 0; first == null && k < out; k += 0.25) {
			int x = (int) Math.floor(before[0] + (east[0] - quay[0]) / out * k), z = (int) Math.floor(before[1] + (east[1] - quay[1]) / out * k);
			first = inside(x, z) ? new int[] {x, z} : null;
		}
		door = first == null ? new int[] {(int) quay[0], (int) quay[1] - 1} : first;
		ladderNear(cx - 24, cz + 18);
		ladderNear(cx + 6, cz + 26);
		ladderNear(cx + 30, cz - 2);
		ladderNear(cx + 58, cz + 8);
	}

	private double[] middle(int ring) {
		if (shape.ringCount() <= ring) {
			return new double[] {cx, cz + 20};
		}
		int[] xs = shape.ringX(ring), zs = shape.ringZ(ring);
		double x = 0, z = 0;
		for (int k = 0; k < xs.length; k++) {
			x += xs[k] / 10.0;
			z += zs[k] / 10.0;
		}
		return new double[] {x / xs.length, z / xs.length};
	}

	/** A ladder against the southern side of a wall between two rooms, as near as possible to a point. */
	private void ladderNear(double x, double z) {
		int[] best = null;
		for (int bz = (int) z - 20; bz <= z + 20; bz++) {
			for (int bx = (int) x - 20; bx <= x + 20; bx++) {
				if (Math.floorMod(bx, 9) == 3 && Math.floorMod(bz, 9) == 1 && inside(bx, bz) && distance(bx, bz) > 2.5 && tower(bx, bz) > RADIUS + 2 && way(bx, bz) > 3
						&& way(bx, bz - 1) > 3 && (best == null || Math.hypot(bx - x, bz - z) < Math.hypot(best[0] - x, best[1] - z))) {
					best = new int[] {bx, bz};
				}
			}
		}
		if (best != null) {
			ladders.add(best);
		}
	}

	@Override
	public int[] entrance() {
		return door;
	}

	@Override
	public int[] also() {
		return towerIndex < 0 ? new int[0] : new int[] {towerIndex};
	}

	@Override
	public int margin() {
		return 1;
	}

	@Override
	public boolean covers(int x, int z) {
		return inside(x, z) || tower(x, z) <= RADIUS || courtyard(x, z);
	}

	/** Blocks from the axis of the tower along the nearest of its eight sides. */
	private double tower(int x, int z) {
		int ax = Math.abs(x - cx), az = Math.abs(z - cz);
		return Math.max(Math.max(ax, az), (ax + az) * 0.7);
	}

	/** Blocks from the axis of the nearest way through the walls. */
	private double way(int x, int z) {
		double best = Double.MAX_VALUE;
		for (double[] g : ways) {
			double dx = g[2] - g[0], dz = g[3] - g[1], t = Math.max(0, Math.min(1, ((x + 0.5 - g[0]) * dx + (z + 0.5 - g[1]) * dz) / (dx * dx + dz * dz)));
			best = Math.min(best, Math.hypot(g[0] + t * dx - x - 0.5, g[1] + t * dz - z - 0.5));
		}
		return best;
	}

	/** Outside the building but within its outer outline. */
	private boolean courtyard(int x, int z) {
		int[] xs = shape.ringX(0), zs = shape.ringZ(0);
		double px = x * 10.0 + 5, pz = z * 10.0 + 5;
		boolean odd = false;
		for (int k = 0, j = xs.length - 1; k < xs.length; j = k++) {
			if ((zs[k] > pz) != (zs[j] > pz) && px < (double) (xs[j] - xs[k]) * (pz - zs[k]) / (zs[j] - zs[k]) + xs[k]) {
				odd = !odd;
			}
		}
		return odd && !inside(x, z);
	}

	/** The building site (phase 9 [14]): the restoration paid by the PNRR that will make a museum of it. */
	@Override
	protected void column(int x, int z, Column c) {
		castle(x, z, c);
		works(x, z, c);
	}

	/**
	 * The scaffolding round the eastern half of the tower, from the courtyard to under the turret, in columns that stand on the ground as scaffolding does; the
	 * fence of the site and its cabin in the eastern courtyard.
	 */
	private void works(int x, int z, Column c) {
		double d = Math.hypot(x + 0.5 - cx, z + 0.5 - cz);
		if (d > RADIUS + 0.6 && d < RADIUS + 2.1 && x + 0.5 - cx > 1.5) {
			int floor = 0;
			while (floor < TOWER && c.solid(floor + 1)) {
				floor++;
			}
			for (int y = floor + 1; y < TOWER - 2; y++) {
				if (!c.solid(y)) {
					c.set(y, "minecraft:scaffolding[bottom=false,distance=0,waterlogged=false]");
				}
			}
		}
	}

	private void castle(int x, int z, Column c) {
		double o = tower(x, z);
		if (o <= RADIUS) {
			peliade(x - cx, z - cz, o, way(x, z) <= 1.6, c);
		} else if (inside(x, z)) {
			fortress(x, z, c);
		} else if (courtyard(x, z)) {
			c.own().set(0, CIOTTOLI);
		}
	}

	private void peliade(int dx, int dz, double o, boolean way, Column c) {
		boolean wall = o > RADIUS - 2, face = o > RADIUS - 1;
		c.own().set(0, "minecraft:stone_bricks");
		for (int y = 1; y <= TOWER; y++) {
			boolean floor = y % FLOOR == 0;
			c.set(y, wall ? floor && face ? PIETRA : TUFO : floor ? "minecraft:stone_bricks" : AIR);
		}
		if (!wall) {
			int a = Math.max(Math.abs(dx), Math.abs(dz));
			if (a <= 1) {
				c.set(0, "minecraft:water"); // the cistern, with its rim
			} else if (a == 2) {
				c.set(1, cap());
			}
			if (Math.abs(dx) == 3 && Math.abs(dz) == 3) {
				for (int floor = FLOOR; floor <= TOWER; floor += FLOOR) {
					c.set(floor - 1, LANTERNA);
				}
			}
		} else if (dx == 0 || dz == 0) {
			// the pointed windows on the four sides that look at the compass, one over the other
			for (int floor = FLOOR; floor < TOWER; floor += FLOOR) {
				c.clear(floor + 3, floor + 4).set(floor + 5, face ? AIR : TUFO);
			}
		} else if (Math.min(Math.abs(dx), Math.abs(dz)) == 1 && face && Math.max(Math.abs(dx), Math.abs(dz)) == RADIUS) {
			for (int floor = FLOOR; floor < TOWER; floor += FLOOR) {
				c.set(floor + 5, PIETRA);
			}
		}
		if (wall && way) {
			c.clear(1, 3).set(4, PIETRA);
		}
		if (dx == 2 && dz == -RADIUS + 2) {
			c.fill(1, TOWER, "minecraft:ladder[facing=south]");
		}
		// a low parapet, and the turret at the head of the stair
		if (face) {
			c.set(TOWER + 1, TUFO);
		}
		int r = Math.max(Math.abs(dx), Math.abs(dz));
		if (r <= 1) {
			c.fill(TOWER + 1, TOWER + 3, r == 1 ? TUFO : AIR).set(TOWER + 4, PIETRA);
			if (dx == 0 && dz == 1) {
				c.clear(TOWER + 1, TOWER + 2);
			}
		}
	}

	/** The fortress: two storeys and a terrace to the west and round the tower, one storey in the pointed bastion to the east. */
	private void fortress(int x, int z, Column c) {
		boolean low = x > cx + 33, step = x == cx + 33, wall = distance(x, z) < 1.6 || step, edge = edge(x, z), way = way(x, z) <= 1.6;
		int top = low ? LOW : HIGH, mx = Math.floorMod(x, 9), mz = Math.floorMod(z, 9);
		c.own().set(0, "minecraft:stone_bricks");
		for (int y = 1; y < top; y++) {
			c.set(y, wall ? TUFO : y == STOREY ? "minecraft:stone_bricks" : AIR);
		}
		c.set(top, wall ? PIETRA : LASTRE);
		if (edge) {
			if (low) {
				c.set(top + 1, Math.floorMod(x + z, 5) < 2 ? cap() : TUFO); // the embrasures of the guns
			} else if (hash(x / 3, z / 3, 5) % 6 != 0) {
				c.set(top + 1, TUFO); // a plain parapet, broken here and there by the years
			}
		}
		if (wall) {
			// the windows: small, with a pointed head and a grille
			if (!low && !way && edge && Math.floorMod(x * 2 + z * 3, 11) == 0) {
				String grille = bars(!inside(x - 1, z) || !inside(x + 1, z));
				c.fill(3, 4, grille).set(5, PIETRA).fill(STOREY + 3, STOREY + 4, grille).set(STOREY + 5, PIETRA);
			}
			if (step && mz == 4 && distance(x, z) > 3) {
				c.clear(1, 2).clear(LOW + 1, LOW + 2); // from the terrace of the bastion into the first floor
			}
		} else {
			if (mx == 0 && mz < 7 || mz == 0 && mx < 7) {
				c.fill(1, top - 1, TUFO); // the walls between the rooms, with their gaps
			}
			if (mx == 4 && mz == 4) {
				c.set((low ? LOW : STOREY) - 1, LANTERNA);
				if (!low) {
					c.set(HIGH - 1, LANTERNA);
				}
			}
			for (int[] l : ladders) {
				if (x == l[0] && z == l[1]) {
					c.fill(1, top, "minecraft:ladder[facing=south]");
				}
			}
		}
		if (way) {
			c.clear(1, 4).set(5, PIETRA);
			if (Math.floorMod(x + z, 7) == 0) {
				c.set(4, LANTERNA);
			}
		}
	}
}
