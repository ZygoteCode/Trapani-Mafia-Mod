package it.trapanimafia.world.gen.interior;

import it.trapanimafia.world.city.CityEnums.Epoch;

/**
 * The vaults of the palaces (IN-05): where a room is tall enough, the ceiling springs from the walls on a moulding and curves up, along a hall like a barrel, round a room like the inside of a lid. In the
 * entrance halls of the old palaces and in the rooms of their noble floor; in some of their shops. Not under wooden beams, nor over the well of the stairs.
 */
final class Volte {
	/** The rows of air a vault needs: one is its own. */
	private static final int ROOM = 4;

	private Volte() {
	}

	/** Whether the rooms of a storey are vaulted at all. */
	private static boolean vaulted(Plot p, int storey) {
		return switch (p.epoch) {
			case BAROQUE -> storey <= 1 || storey == 2 && p.pick(331, 3) == 0;
			case NINETEENTH -> storey == 0 || storey == 1 && p.pick(331, 3) != 0;
			case MEDIEVAL -> storey == 0 && p.pick(331, 2) == 0;
			default -> false;
		};
	}

	private static boolean vaulted(Plot p, Space s) {
		return switch (s.use) {
			case HALL -> true;
			case LIVING, DINING, LIVING_KITCHEN, BEDROOM, STUDY, MEETING, COUNCIL, WAITING, OFFICE, CORRIDOR -> s.storey > 0 || p.epoch == Epoch.BAROQUE;
			case SHOP -> p.pick(333, 2) == 0;
			default -> false;
		};
	}

	/** @param loft whether boards are up in the shop: there the ceiling stays as it is */
	static void write(Interior in, Voxels out, String ceiling, boolean loft) {
		Plot p = in.plot;
		if (ceiling.equals("travi")) {
			return;
		}
		for (Space s : in.spaces) {
			int base = p.floors[s.storey], next = p.floors[s.storey + 1];
			if (next - base - 1 < ROOM || s.size() < 4 || !vaulted(p, s.storey) || !vaulted(p, s) || loft && s.use == Use.SHOP) {
				continue;
			}
			for (int i : s.cells) {
				String piece = in.stairs.role[i] == 0 ? spring(in, s, i) : null;
				if (piece != null && out.empty(i, next - 1)) {
					out.set(i, next - 1, piece);
				}
			}
		}
	}

	/** Whether a wall stands on a side of a column: of the house, or between two rooms, its doors too, which are lower. */
	private static boolean wall(Interior in, Space s, int i) {
		Plot p = in.plot;
		return p.kind[i] != Plot.ROOM || in.rooms[s.storey][i] < 0;
	}

	/** The piece over a column: along one wall, where two meet, round a corner; null in the middle of the room, and where it is as narrow as a block. */
	private static String spring(Interior in, Space s, int i) {
		Plot p = in.plot;
		boolean[] wall = new boolean[4];
		for (int d = 0; d < 4; d++) {
			wall[d] = wall(in, s, i + p.step[d]);
		}
		if (wall[0] && wall[2] || wall[1] && wall[3]) {
			return null;
		}
		for (int d = 0; d < 4; d++) {
			if (wall[d]) {
				// towards the wall, as the stairs of the game count it: the other wall on the right hand or on the left
				boolean right = wall[d + 1 & 3], left = wall[d + 3 & 3];
				return piece(d, right ? "inner_right" : left ? "inner_left" : "straight");
			}
		}
		for (int d = 0; d < 4; d++) {
			if (wall(in, s, i + p.step[d] + p.step[d + 1 & 3])) {
				return piece(d, "outer_right");
			}
		}
		return null;
	}

	private static String piece(int way, String shape) {
		return "trapani_mafia:volta[facing=" + Plot.WAY[way] + ",half=top,shape=" + shape + "]";
	}
}
