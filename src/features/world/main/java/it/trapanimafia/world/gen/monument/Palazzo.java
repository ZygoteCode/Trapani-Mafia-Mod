package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.city.CityFeatures.Building;

import java.util.List;

/**
 * What the civil buildings share behind their fronts: storeys one over the other with their floors, rooms and lamps, the
 * plainer walls of the other sides with a window every four blocks, the terrace on top; a front in rows of blocks.
 */
abstract class Palazzo extends Monument {
	protected Front front;

	protected Palazzo(List<Building> buildings, int index) {
		super(buildings, index);
	}

	@Override
	public int[] entrance() {
		return front.column(0, 0);
	}

	/**
	 * @param floors the height of each floor over the ground one, the last the terrace
	 * @param wall   the plaster or the stone of the walls
	 * @param base   the stone of the foot, up to {@code foot}
	 * @param course the stone of the string courses, one at each floor
	 */
	protected record Storeys(int[] floors, String wall, String base, int foot, String course) {
		int top() {
			return floors[floors.length - 1];
		}
	}

	/** The colour of the shutters of the other sides. */
	protected String shutters() {
		return "verde";
	}

	/** Which way the outer wall of a column looks. */
	private String outside(int x, int z) {
		return !inside(x - 1, z) ? "west" : !inside(x + 1, z) ? "east" : !inside(x, z - 1) ? "north" : "south";
	}

	/** A column behind the front: the outer walls with their windows, the floors, a wall between two rooms every nine blocks. */
	protected final void storeys(int x, int z, Storeys s, Column c) {
		boolean wall = distance(x, z) < 1.3, edge = edge(x, z);
		int mx = Math.floorMod(x, 9), mz = Math.floorMod(z, 9), below = 0;
		c.own().set(0, wall ? s.base : "minecraft:polished_andesite");
		for (int y = 1; y < s.top(); y++) {
			c.set(y, wall ? y <= s.foot ? s.base : s.wall : AIR);
		}
		boolean alongZ = !inside(x - 1, z) || !inside(x + 1, z);
		boolean window = edge && Math.floorMod(alongZ ? z : x, 4) == 1;
		for (int floor : s.floors) {
			c.set(floor, wall ? s.course : floor == s.top() ? "minecraft:smooth_stone" : SOLAIO);
			if (window && floor - below >= 6) {
				for (int k = 0; k < 3; k++) {
					c.set(below + 2 + k, "trapani_mafia:finestra_palazzo_" + shutters() + "[facing=" + outside(x, z) + ",part=" + k + "]");
				}
			} else if (window) {
				c.fill(below + 2, Math.min(below + 4, floor - 2), VETRO);
			} else if (wall && !edge && Math.floorMod(alongZ ? z : x, 4) == 1) {
				c.clear(below + 2, Math.min(below + 4, floor - 2));
			} else if (!wall) {
				if (mx == 0 && mz != 4 || mz == 0 && mx != 4) {
					c.fill(below + 1, floor - 1, BIANCO); // the walls between the rooms, a door in the middle of each
				} else if (mx == 4 && mz == 4) {
					c.set(floor - 1, LANTERNA);
				}
			}
			below = floor;
		}
		if (edge) {
			c.set(s.top() + 1, cap());
		}
	}
}
