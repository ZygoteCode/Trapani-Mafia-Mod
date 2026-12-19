package it.trapanimafia.world.gen.interior;

import java.util.ArrayList;
import java.util.List;

/**
 * The loft of the tall shops (IN-07): boards along a wall of the room, the far one if it can be, two blocks and a half from the floor, where one keeps what does not fit below; a railing towards the shop,
 * boxes and crates behind it, a ladder against a wall where there is room for one. Where the room is taller than most, one can stand up there.
 */
final class Soppalco {
	private static final String MOD = "trapani_mafia:", BOARDS = "minecraft:spruce_slab[type=top]";
	/** The row of the boards over the floor, how deep they are at most, how much of the shop is left before them, the shortest there is. */
	private static final int ROW = 3, DEEP = 2, OPEN = 2, SHORT = 3;

	/** Boards along a wall: their columns against it, one after the other to the right of who turns their back on it; the way they look; how deep they are; the column of the ladder or -1, the wall it is on. */
	private record Palco(List<Integer> wall, int way, int deep, int ladder, int against) {
		double worth(Plot p) {
			return wall.size() * deep + (ladder >= 0 ? 4 : 0) + (way == p.out ? 3 : 0);
		}
	}

	private final Interior in;
	private final Plot p;
	private final Voxels out;
	private final Space s;
	private final int rows;

	private Soppalco(Interior in, Voxels out, Space s) {
		this.in = in;
		this.p = in.plot;
		this.out = out;
		this.s = s;
		this.rows = p.floors[1] - 1;
	}

	/** What is kept up there, by the trade; null for those that have nothing to keep. */
	private static String[] kept(Trade trade) {
		return switch (trade) {
			case GROCERY, FRUIT -> new String[] {"scatoloni", "cassette_vuote", "damigiana", "scatoloni"};
			case BAKERY, PASTRY, GELATERIA -> new String[] {"scatoloni", "cesta_pane", "scatoloni"};
			case BAR, RESTAURANT, TAKEAWAY -> new String[] {"scatoloni", "damigiana", "cassa_legno"};
			case TOBACCO, BOOKS -> new String[] {"pila_giornali", "scatoloni", "scatoloni"};
			case CLOTHES, VARIOUS, ELECTRONICS, FURNITURE, JEWELS, CRAFT, PHARMACY, LAUNDRY, FLOWERS -> new String[] {"scatoloni", "scatoloni", "cassa_legno"};
			case HARDWARE, WORKSHOP -> new String[] {"cassa_legno", "scatoloni", "cassette_vuote"};
			default -> null;
		};
	}

	/** Puts up the loft of a shop that is tall enough for one. @return whether there is one */
	static boolean write(Interior in, Voxels out) {
		Plot p = in.plot;
		String[] goods = in.trade == null ? null : kept(in.trade);
		if (goods == null || p.floors[1] < ROW + 2) {
			return false;
		}
		for (Space s : in.spaces) {
			if (s.storey == 0 && s.use == Use.SHOP) {
				Soppalco here = new Soppalco(in, out, s);
				Palco best = here.best();
				if (best != null) {
					here.build(best, goods);
				}
				return best != null;
			}
		}
		return false;
	}

	private Palco best() {
		Palco best = null;
		for (int way = 0; way < 4; way++) {
			for (int deep = DEEP; deep >= 1; deep--) {
				int side = p.step[way + 1 & 3];
				for (int i : s.cells) {
					if (!along(i, way, deep) || along(i - side, way, deep)) {
						continue;
					}
					List<Integer> run = new ArrayList<>();
					for (int c = i; along(c, way, deep); c += side) {
						run.add(c);
					}
					if (run.size() < SHORT) {
						continue;
					}
					Palco found = with(run, way, deep);
					best = best == null || found.worth(p) > best.worth(p) ? found : best;
				}
			}
		}
		return best;
	}

	/** The boards with a ladder before them at one end, or none. */
	private Palco with(List<Integer> run, int way, int deep) {
		int first = run.getFirst() + deep * p.step[way], last = run.getLast() + deep * p.step[way];
		return stands(first, way + 3 & 3) ? new Palco(run, way, deep, first, way + 3 & 3) : stands(last, way + 1 & 3) ? new Palco(run, way, deep, last, way + 1 & 3) : new Palco(run, way, deep, -1, 0);
	}

	private void build(Palco b, String[] goods) {
		int ahead = p.step[b.way], end = b.ladder < 0 ? -1 : b.ladder - b.deep * ahead;
		for (int k = 0; k < b.wall.size(); k++) {
			int c = b.wall.get(k);
			for (int d = 0; d < b.deep; d++) {
				out.set(c + d * ahead, ROW, BOARDS);
			}
			int roll = p.pick(341 + k, 10);
			if (b.deep > 1 && c != end) { // where the ladder comes up the railing is open
				out.set(c + (b.deep - 1) * ahead, ROW + 1, MOD + "ringhiera_vano[facing=" + Plot.WAY[b.way] + "]");
			}
			if (roll < 8 && c != end) {
				out.set(c, ROW + 1, MOD + goods[roll % goods.length] + "[facing=" + Plot.WAY[b.way] + "]");
			}
		}
		for (int y = 1; y <= ROW && b.ladder >= 0; y++) {
			out.set(b.ladder, y, "minecraft:ladder[facing=" + Plot.WAY[b.against + 2 & 3] + "]");
		}
	}

	private boolean in(int i) {
		return i >= 0 && i < p.kind.length && p.kind[i] == Plot.ROOM && in.rooms[0][i] == s.id && in.stairs.role[i] == 0;
	}

	/** Whether a wall without windows stands at a column; the door of the room behind, lower than the boards, does no harm. */
	private boolean blind(int i) {
		return p.kind[i] == Plot.WALL ? in.openings[0][i] == Layout.NOTHING : p.kind[i] == Plot.ROOM && in.rooms[0][i] < 0;
	}

	/** Whether the boards can lie from a column against a wall so far towards a way: nothing up there, no window cut in two, and enough of the shop before them. */
	private boolean along(int i, int way, int deep) {
		if (!in(i) || !blind(i + p.step[way + 2 & 3])) {
			return false;
		}
		for (int d = 0; d < deep + OPEN; d++) {
			int c = i + d * p.step[way];
			if (!in(c)) {
				return false;
			}
			for (int y = ROW; d < deep && y <= rows; y++) {
				if (!out.empty(c, y)) {
					return false;
				}
			}
			for (int w = 0; w < 4 && d < deep; w++) {
				int n = c + p.step[w];
				if (p.kind[n] == Plot.WALL && in.openings[0][n] != Layout.NOTHING) {
					return false;
				}
			}
		}
		return true;
	}

	/** Whether a ladder can stand at a column, against the wall on a side: nothing there, no door beside. */
	private boolean stands(int i, int wall) {
		if (!in(i) || i == s.entry) {
			return false;
		}
		for (int y = 1; y <= ROW; y++) {
			if (!out.empty(i, y)) {
				return false;
			}
		}
		for (List<int[]> people : List.of(in.posts, in.customers)) { // nor where somebody works, or waits to be served
			for (int[] who : people) {
				if (who[0] == p.x(i) && who[1] == p.z(i)) {
					return false;
				}
			}
		}
		int n = i + p.step[wall];
		boolean solid = p.kind[n] == Plot.WALL ? in.openings[0][n] == Layout.NOTHING : p.kind[n] == Plot.ROOM && in.rooms[0][n] == -1;
		for (int d = 0; d < 4; d++) {
			int m = i + p.step[d];
			solid &= p.kind[m] == Plot.WALL ? in.openings[0][m] == Layout.NOTHING : in.rooms[0][m] != -2;
		}
		return solid;
	}
}
