package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.city.CityFeatures.Building;

import java.util.ArrayList;
import java.util.List;

/**
 * The police headquarters on Piazza Vittorio Veneto, from its photograph and from the laser, which finds its tower twice as high as the rest: a block of thirty metres by twenty-eight, slabs of pinkish
 * travertine with narrow windows two by two, behind tall piers of bare concrete that carry the roof, the last floor drawn back under it like a loggia; along the square a low wing with the same piers
 * before it, where one goes in; on Via Palmerio Abate a plainer arm of four storeys. All of it is turned on the grid, so it is planned in its own metres ({@link Frame}): along the square, and into the
 * building.
 */
final class Questura extends Monument {
	static final long OSM = 105517830L;
	private static final String TRAVERTINO = "trapani_mafia:travertino", CEMENTO = "trapani_mafia:cemento_vista", VETRI = "minecraft:gray_stained_glass", PAVIMENTO = "minecraft:polished_andesite";
	/** The tower: how far it goes along the square and into the building, its floors, where the last one draws back, the slab of the roof. */
	private static final double WIDE = 30, DEEP = 28.5, BAY = 3.75;
	private static final int[] FLOORS = {4, 7, 10, 13, 16, 19};
	private static final int LOGGIA = 19, ROOF = 23;
	/** The low wing: its roof; how far into the building it goes. The arm on the side street: where it begins, its floors. */
	private static final int LOW = 5;
	private static final double WING = 13.6, ARM = 66;
	private static final int[] ARM_FLOORS = {4, 7, 10, 13};
	/** The well of light of the tower, over the first floor. */
	private static final double WELL_U = 14.5, WELL_V = 14, WELL = 3.4;
	/** The door, along the square. */
	private static final double DOOR = 36.5;

	private final Frame f;
	/** The columns where a pier stands, a block out of the walls. */
	private final java.util.Map<Long, Integer> piers = new java.util.HashMap<>();
	private final List<int[]> posts = new ArrayList<>(), guests = new ArrayList<>();
	private final java.util.Map<Long, String> things = new java.util.HashMap<>();
	/** The window of the licences, with the machine of the numbers (phase 29 [AR-10]). */
	private final Mobilia licenze = new Mobilia();

	Questura(List<Building> buildings, int index) {
		super(buildings, index);
		f = frame(91, -100, 162, -132, 38);
		for (double a = 0; a <= WIDE + 0.1; a += BAY) {
			pier(a, -1, ROOF - 1);
			pier(a, DEEP + 1, ROOF - 1);
		}
		for (double b = BAY; b < DEEP; b += BAY) {
			pier(-1, b, ROOF - 1);
			pier(WIDE + 1, b, ROOF - 1);
		}
		for (double a = WIDE + BAY; a < f.width() - 1; a += BAY) {
			if (Math.abs(a - DOOR) > 1.2) {
				pier(a, -1, LOW + 1);
			}
		}
		furnish();
	}

	private static long key(int x, int z) {
		return (long) x << 32 | z & 0xFFFFFFFFL;
	}

	private void pier(double u, double v, int top) {
		int[] c = f.column(u, v);
		piers.merge(key(c[0], c[1]), top, Math::max);
	}

	@Override
	public String title() {
		return "Questura di Trapani";
	}

	@Override
	public int margin() {
		return 3;
	}

	@Override
	public int[] entrance() {
		return f.column(DOOR, 0.5);
	}

	@Override
	public Plaque plaque() {
		int[] c = f.column(DOOR + 2.4, -0.6);
		return new Plaque(c[0], 2, c[1], f.outward());
	}

	private boolean tower(double u, double v) {
		return u >= 0 && u <= WIDE && v >= 0 && v <= DEEP;
	}

	@Override
	public boolean covers(int x, int z) {
		return inside(x, z) || tower(f.u(x, z), f.v(x, z));
	}

	@Override
	protected void column(int x, int z, Column c) {
		double u = f.u(x, z), v = f.v(x, z);
		Integer pier = piers.get(key(x, z));
		boolean tower = tower(u, v);
		if (tower) {
			tower(x, z, u, v, c);
		} else if (inside(x, z)) {
			if (u >= ARM && v >= 2.5 || v > WING && u > 50) {
				arm(x, z, u, v, c);
			} else {
				low(x, z, u, v, c);
			}
		}
		if (pier != null && (!tower || pier > LOGGIA)) {
			c.fill(tower || inside(x, z) ? LOW + 1 : 0, pier, CEMENTO);
		}
		// the slab of the roof stands out over the piers
		if (!tower && u >= -2.2 && u <= WIDE + 2.2 && v >= -2.2 && v <= DEEP + 2.2) {
			c.set(ROOF, CEMENTO);
		} else if (!tower && !inside(x, z) && v >= -2.2 && v < 0.6 && u > WIDE && u < f.width() + 0.5) {
			c.set(LOW + 1, "trapani_mafia:cemento_vista_lastra[type=top]");
		}
		String thing = things.get(key(x, z));
		if (thing != null) {
			c.set(1, thing);
			if (thing.startsWith("trapani_mafia:bandiere_ufficio")) {
				c.set(2, thing.replace("part=0", "part=1"));
			}
		}
		licenze.column(x, z, c);
	}

	/** Whether a column is on the outside of a shape given by who is in it. */
	private interface In {
		boolean at(int x, int z);
	}

	private static boolean border(int x, int z, In in) {
		return !(in.at(x - 1, z) && in.at(x + 1, z) && in.at(x, z - 1) && in.at(x, z + 1));
	}

	private static String side(int x, int z, In in) {
		return !in.at(x, z + 1) ? "south" : !in.at(x + 1, z) ? "east" : !in.at(x, z - 1) ? "north" : "west";
	}

	/** The railing along the edge of a shape, joined to the pieces beside it: on a slanting side they go by steps. */
	private static String rail(int x, int z, In in) {
		boolean n = in.at(x, z - 1) && border(x, z - 1, in), s = in.at(x, z + 1) && border(x, z + 1, in), w = in.at(x - 1, z) && border(x - 1, z, in), e = in.at(x + 1, z) && border(x + 1, z, in);
		return "minecraft:iron_bars[north=" + n + ",south=" + s + ",west=" + w + ",east=" + e + "]";
	}

	private static void slits(Column c, int floor, int next, String facing) {
		for (int part = 0; part < 2 && floor + 1 + part < next; part++) {
			c.set(floor + 1 + part, "trapani_mafia:finestra_questura[facing=" + facing + ",part=" + part + "]");
		}
	}

	private void tower(int x, int z, double u, double v, Column c) {
		In in = (a, b) -> tower(f.u(a, b), f.v(a, b));
		boolean wall = border(x, z, in), well = Math.abs(u - WELL_U) < WELL && Math.abs(v - WELL_V) < WELL;
		// along the wall: how far from the pier before it, to put the windows two by two between one pier and the next
		double along = u < 1.6 || u > WIDE - 1.6 ? v : u;
		int bay = (int) Math.floor((along % BAY) / BAY * 4);
		String facing = wall ? side(x, z, in) : null;
		c.own().set(0, wall ? TRAVERTINO : PAVIMENTO);
		for (int k = 0; k < FLOORS.length; k++) {
			int from = k == 0 ? 0 : FLOORS[k - 1], to = FLOORS[k];
			if (wall) {
				c.fill(from + 1, to, TRAVERTINO);
				if ((bay == 1 || bay == 2) && (k > 0 || v < 1.6)) {
					slits(c, from + (k == 0 ? 1 : 0), to, facing);
				}
			} else {
				room(x, z, from, to, c);
				c.set(to, k == FLOORS.length - 1 ? "trapani_mafia:terrazza_guaina" : SOLAIO);
			}
		}
		if (well) {
			c.fill(LOW, ROOF, AIR).set(LOW - 1, "trapani_mafia:terrazza_guaina");
			return;
		}
		boolean shaft = Math.abs(u - WELL_U) < WELL + 1.1 && Math.abs(v - WELL_V) < WELL + 1.1;
		if (shaft) {
			c.fill(LOW, LOGGIA - 1, TRAVERTINO);
			if (Math.floorMod(x + z, 3) == 0) {
				for (int floor : FLOORS) {
					if (floor >= 7 && floor < LOGGIA) {
						c.fill(floor + 1, floor + 2, VETRI);
					}
				}
			}
		}
		// the last floor: glass three blocks behind the piers, and the slab over it
		In inner = (a, b) -> {
			double p = f.u(a, b), q = f.v(a, b);
			return p >= 3 && p <= WIDE - 3 && q >= 3 && q <= DEEP - 3;
		};
		if (inner.at(x, z)) {
			boolean glass = border(x, z, inner);
			c.fill(LOGGIA + 1, ROOF - 1, glass ? VETRI : AIR);
			if (!glass && Math.floorMod(x, 6) == 2 && Math.floorMod(z, 6) == 2) {
				c.set(ROOF - 1, LANTERNA);
			}
			if (shaft) {
				c.fill(LOGGIA, ROOF - 1, TRAVERTINO);
			}
		} else {
			c.clear(LOGGIA + 1, ROOF - 1);
			if (wall) {
				c.set(LOGGIA + 1, rail(x, z, in));
			}
		}
		c.set(ROOF, CEMENTO);
		if (wall) {
			c.set(ROOF + 1, rail(x, z, in));
		}
	}

	/** A floor of offices: walls every seven blocks with a door in the middle, a lamp in each room. */
	private static void room(int x, int z, int from, int to, Column c) {
		int mx = Math.floorMod(x, 7), mz = Math.floorMod(z, 7);
		c.clear(from + 1, to - 1);
		if (mx == 0 && mz != 3 || mz == 0 && mx != 3) {
			c.fill(from + 1, to - 1, BIANCO);
		} else if (mx == 3 && mz == 3) {
			c.set(to - 1, LANTERNA);
		}
	}

	/** The wing along the square and the one on Passo Castel di Terra: one storey, slabs below and a band of glass over them, a flat roof with its parapet. */
	private void low(int x, int z, double u, double v, Column c) {
		boolean wall = edge(x, z), front = wall && v < 1.4;
		c.own().set(0, wall ? TRAVERTINO : PAVIMENTO).set(LOW, wall ? CEMENTO : "trapani_mafia:terrazza_guaina");
		if (!wall) {
			c.clear(1, LOW - 1);
			boolean hall = Math.abs(u - DOOR) < 7.5 && v < WING;
			if (!hall && !divided(u, v)) {
				return;
			}
			if (!hall) {
				c.fill(1, LOW - 1, BIANCO);
			} else if (Math.floorMod(x, 5) == 2 && Math.floorMod(z, 5) == 2) {
				c.set(LOW - 1, LANTERNA);
			}
			return;
		}
		c.fill(1, LOW - 1, TRAVERTINO).set(LOW + 1, CEMENTO);
		if (front && Math.abs(u - DOOR) < 1.3) {
			leaf(c, 1, f.outward(), u - DOOR).set(3, VETRI).set(4, CEMENTO);
		} else if (v < WING + 0.5 || u < 0) {
			c.fill(3, 4, VETRI);
		}
	}

	/** Whether a wall stands between two offices of the low wing: across it every eight metres, with a way through along the back. */
	private static boolean divided(double u, double v) {
		return Math.abs(u % 8) < 0.5 && !(v > WING - 3.4 && v < WING - 1.6);
	}

	/** The arm on Via Palmerio Abate: four storeys of straw plaster, windows two by two, a terrace. */
	private void arm(int x, int z, double u, double v, Column c) {
		In in = (a, b) -> inside(a, b) && (f.u(a, b) >= ARM && f.v(a, b) >= 2.5 || f.v(a, b) > WING && f.u(a, b) > 50) && !tower(f.u(a, b), f.v(a, b));
		boolean wall = border(x, z, in);
		c.own().set(0, wall ? TRAVERTINO : PAVIMENTO);
		for (int k = 0; k < ARM_FLOORS.length; k++) {
			int from = k == 0 ? 0 : ARM_FLOORS[k - 1], to = ARM_FLOORS[k];
			if (wall) {
				c.fill(from + 1, to, k == 0 ? TRAVERTINO : "trapani_mafia:intonaco_paglierino");
				if (Math.floorMod(x + z * 2, 4) < 2) {
					slits(c, from + (k == 0 ? 1 : 0), to, side(x, z, in));
				}
			} else {
				room(x, z, from, to, c);
				c.set(to, k == ARM_FLOORS.length - 1 ? "trapani_mafia:terrazza_guaina" : SOLAIO);
			}
		}
		if (wall) {
			c.set(ARM_FLOORS[ARM_FLOORS.length - 1] + 1, cap());
		}
	}

	// ------------------------------------------------------------------ the hall, and who is in it

	@Override
	public List<int[]> posts() {
		return posts;
	}

	@Override
	public List<int[]> guests() {
		return guests;
	}

	private static final String[] WAYS = {"north", "east", "south", "west"};

	/** The side of the grid a way of the plan looks to, as the citizens count them: 0 north, 1 east, 2 south, 3 west. */
	private static int way(String facing) {
		return List.of(WAYS).indexOf(facing);
	}

	private void thing(double u, double v, String id, String facing, int part) {
		int[] c = f.column(u, v);
		things.put(key(c[0], c[1]), "trapani_mafia:" + id + "[facing=" + facing + (part < 0 ? "" : ",part=" + part) + "]");
	}

	/** The desk of the officer on duty before who comes in, the benches along the sides, the board, the flags, the files; behind, desks with somebody at each. */
	private void furnish() {
		String out = f.outward(), in = f.inward();
		int[] desk = f.column(DOOR, 6), right = step(Frame.facing(-dz(out), dx(out)));
		for (int k = 0; k < 2; k++) { // two blocks wide, its second part to the right of who sits behind it
			things.put(key(desk[0] + right[0] * k, desk[1] + right[1] * k), "trapani_mafia:banco_piantone[facing=" + out + ",part=" + k + "]");
		}
		posts.add(new int[] {desk[0] - dx(out), desk[1] - dz(out), way(out)});
		int[] clerk = {desk[0] - dx(out) * 3 + right[0] * 3, desk[1] - dz(out) * 3 + right[1] * 3, way(out)};
		posts.add(clerk);
		licenze.put("sportello", clerk[0] + dx(out), 1, clerk[1] + dz(out), out, 2, 2).put("cartello_licenze", clerk[0] + dx(out), 3, clerk[1] + dz(out), out, 2, 1)
				.put("eliminacode", clerk[0] + dx(out) * 3 + right[0] * 3, clerk[1] + dz(out) * 3 + right[1] * 3, Monument.opposite(f.right()));
		thing(DOOR - 5, 3, "bandiere_ufficio", out, 0);
		thing(DOOR + 5, 10.5, "schedario", out, -1);
		thing(DOOR + 6, 10.5, "schedario", out, -1);
		thing(DOOR - 4, 10.5, "pianta_salotto", out, -1);
		for (int k = 0; k < 4; k++) {
			int[] c = f.column(DOOR + (k % 2 == 0 ? -5.5 : 5.5), 5 + k / 2 * 2);
			String facing = k % 2 == 0 ? f.right() : f.left();
			things.put(key(c[0], c[1]), "trapani_mafia:sedia_ufficio[facing=" + facing + "]");
			guests.add(new int[] {c[0], c[1], way(facing), 1});
		}
		for (double u = 43; u < 64; u += 8) {
			int[] table = f.column(u + 4, 4.5);
			String facing = in;
			int[] next = step(Frame.facing(-dz(facing), dx(facing)));
			for (int k = 0; k < 2; k++) {
				things.put(key(table[0] + next[0] * k, table[1] + next[1] * k), "trapani_mafia:scrivania_ufficio[facing=" + facing + ",part=" + k + "]");
			}
			things.put(key(table[0] - dx(facing), table[1] - dz(facing)), "trapani_mafia:sedia_ufficio[facing=" + facing + "]");
			posts.add(new int[] {table[0] - dx(facing), table[1] - dz(facing), way(facing)});
			thing(u + 2, 10.5, "schedario", out, -1);
		}
	}

	private static int dx(String facing) {
		return facing.equals("east") ? 1 : facing.equals("west") ? -1 : 0;
	}

	private static int dz(String facing) {
		return facing.equals("south") ? 1 : facing.equals("north") ? -1 : 0;
	}

	private static int[] step(String facing) {
		return new int[] {dx(facing), dz(facing)};
	}
}
