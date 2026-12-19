package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.gen.SaltPans;

/**
 * A windmill of the salt pans (TF-22, E-69), of those that raised the water from a basin to the next and ground the salt: on
 * a square terrace of tufa a metre high, a tower like a cut cone that narrows halfway up, a ring of stone, the pointed cap,
 * and the shaft that goes through it from the great wheel of sails (PaleMulinoBlock) to its tail on the other side. Some
 * keep their light plaster and the red cap, some show the bare stone; the one of Maria Stella, the first one meets coming
 * from the city, has a cap the colour of rust.
 */
final class Mulino extends Monument {
	private static final long MARIA_STELLA = 7878670879L;
	/** Half the terrace, and the floor of the tower on it. */
	private static final int HALF = 5, FLOOR = 1, WAIST = 6, TOP = 11;
	/** The longest causeway from a mill in the water to the nearest embankment. */
	private static final int FARTHEST = 60;

	/** What a mill is dressed in. */
	enum Look {
		PLASTER(BIANCO, TUFO, "trapani_mafia:lamiera_rossa"), STONE(TUFO, "trapani_mafia:calcarenite", "trapani_mafia:lamiera_rossa"),
		RUST(TUFO, "trapani_mafia:calcarenite", "minecraft:waxed_cut_copper"), WORN(CREMA, TUFO, "trapani_mafia:lamiera_rossa");

		final String wall, worn, cap;

		Look(String wall, String worn, String cap) {
			this.wall = wall;
			this.worn = worn;
			this.cap = cap;
		}

		String wall(int dx, int y, int dz) {
			int patch = hash(Math.floorDiv(dx + dz, 2), Math.floorDiv(y, 2), 23) % 7;
			return patch == 0 || patch == 1 && hash(dx, dz, y) % 2 == 0 ? worn : wall;
		}
	}

	private final int cx, cz, causeway;
	private final long ref;
	private final String door;
	private final Look look;

	private Mulino(Poi p, String door, int causeway) {
		super(ground(p.blockX(), p.blockZ(), Frame.step(door), HALF + 1 + causeway));
		this.cx = p.blockX();
		this.cz = p.blockZ();
		this.ref = p.osmRef();
		this.door = door;
		this.causeway = causeway;
		this.look = ref == MARIA_STELLA ? Look.RUST : Look.values()[(int) Math.floorMod(ref, 2)];
	}

	private static it.trapanimafia.world.city.Polygon2 ground(int cx, int cz, int[] d, int way) {
		int x0 = (Math.min(cx - HALF - 1, cx + d[0] * way)) * 10, x1 = (Math.max(cx + HALF + 1, cx + d[0] * way) + 1) * 10;
		int z0 = (Math.min(cz - HALF - 1, cz + d[1] * way)) * 10, z1 = (Math.max(cz + HALF + 1, cz + d[1] * way) + 1) * 10;
		return new it.trapanimafia.world.city.Polygon2(new int[][] {{x0, x1, x1, x0}}, new int[][] {{z0, z0, z1, z1}});
	}

	/** The plan of a windmill, its door on the side where the dry ground is nearest; null for another place. */
	static Mulino of(CityData data, Poi p) {
		if (p.kind() != PoiKind.WINDMILL) {
			return null;
		}
		SaltPans pans = SaltPans.of(data);
		String door = "south";
		int way = FARTHEST;
		for (String side : new String[] {"south", "east", "north"}) { // the wheel looks west, to the wind from the sea
			int[] d = Frame.step(side);
			int k = 0;
			while (k < FARTHEST && wet(pans, p.blockX() + d[0] * (HALF + 1 + k), p.blockZ() + d[1] * (HALF + 1 + k))) {
				k++;
			}
			if (k < way) {
				way = k;
				door = side;
			}
		}
		return new Mulino(p, door, way == FARTHEST ? 0 : way);
	}

	private static boolean wet(SaltPans pans, int x, int z) {
		SaltPans.Cell c = pans.at(x, z);
		return c != null && !c.bank();
	}

	@Override
	public String name() {
		return ref == MARIA_STELLA ? "mulinomariastella" : "mulino" + ref % 100000;
	}

	@Override
	public String title() {
		return ref == MARIA_STELLA ? "Mulino Maria Stella" : null;
	}

	@Override
	public boolean minor() {
		return ref != MARIA_STELLA;
	}

	@Override
	public int margin() {
		return 2;
	}

	@Override
	public int[] entrance() {
		int[] d = Frame.step(door);
		return new int[] {cx + d[0] * (HALF + 2 + causeway), cz + d[1] * (HALF + 2 + causeway)};
	}

	@Override
	public Plaque plaque() {
		int[] d = Frame.step(door);
		return new Plaque(cx + d[0] * 4 - d[1], FLOOR + 2, cz + d[1] * 4 + d[0], door);
	}

	/** Blocks from the middle towards the door, and beside that way. */
	private int out(int x, int z) {
		int[] d = Frame.step(door);
		return (x - cx) * d[0] + (z - cz) * d[1];
	}

	private int beside(int x, int z) {
		int[] d = Frame.step(door);
		return (x - cx) * d[1] - (z - cz) * d[0];
	}

	@Override
	public boolean covers(int x, int z) {
		int out = out(x, z);
		return Math.abs(x - cx) <= HALF && Math.abs(z - cz) <= HALF || Math.abs(beside(x, z)) <= 1 && out > HALF && out <= HALF + 1 + causeway;
	}

	@Override
	protected void column(int x, int z, Column c) {
		if (!covers(x, z)) {
			return;
		}
		int dx = x - cx, dz = z - cz, out = out(x, z), a = Math.max(Math.abs(dx), Math.abs(dz));
		c.own().fill(-3, 0, a >= HALF ? TUFO : "trapani_mafia:calcarenite");
		if (a > HALF) {
			// the steps of the terrace and, from a mill in the water, the causeway to the embankment
			if (out == HALF + 1) {
				c.set(1, stairs(TUFO, opposite(door), false));
			}
			return;
		}
		c.set(FLOOR, a == HALF ? TUFO : hash(x, z, 31) % 5 == 0 ? "minecraft:coarse_dirt" : "trapani_mafia:calcarenite");
		tower(dx, dz, FLOOR, WAIST, TOP, door, "west", look, c);
		if (out == -4 && Math.abs(beside(x, z)) == 4) {
			c.set(FLOOR + 1, beside(x, z) > 0 ? "minecraft:decorated_pot[facing=" + door + "]" : "minecraft:barrel[facing=up]");
		}
	}

	/**
	 * The tower of a mill: seven blocks across up to the waist, where a ledge slopes in, five over it up to the ring of stone
	 * under the cap; inside it a ladder along the post that the wheel turns, with the stone that grinds the salt at its foot.
	 *
	 * @param floor the paving it stands on
	 * @param waist where it narrows
	 * @param top   the last course of the wall; the shaft is over it
	 */
	static void tower(int dx, int dz, int floor, int waist, int top, String door, String wheel, Look look, Column c) {
		int r2 = dx * dx + dz * dz, a = Math.max(Math.abs(dx), Math.abs(dz));
		int[] d = Frame.step(door), w = Frame.step(wheel);
		int out = dx * d[0] + dz * d[1], beside = dx * d[1] - dz * d[0], fore = dx * w[0] + dz * w[1], off = Math.abs(dx * w[1]) + Math.abs(dz * w[0]);
		// towards the middle: across the longer side, the two of them at a corner
		String inX = dx > 0 ? "west" : "east", inZ = dz > 0 ? "north" : "south", in = Math.abs(dx) > Math.abs(dz) ? inX : inZ;
		if (out == 4 && beside == 1) {
			c.set(floor + 3, "trapani_mafia:lanterna_a_muro[facing=" + door + "]");
		}
		if (r2 > 11) {
			return;
		}
		boolean corner = a == 2 && r2 == 8;
		if (r2 > 5) {
			// the lower wall, the ledge and the ring of stone under the cap
			for (int y = floor; y < waist; y++) {
				c.set(y, look.wall(dx, y, dz));
			}
			c.set(waist, corner ? outer(TUFO, inZ, inX, false) : stairs(TUFO, in, false));
			c.set(top, corner ? outer(LISCIA, inZ, inX, true) : stairs(LISCIA, in, true));
			if (out == 3 && beside == 0) {
				c.set(floor + 1, door("spruce", door, true, false)).set(floor + 2, door("spruce", door, false, false)).set(floor + 3, PIETRA);
			} else if (Math.abs(beside) == 3 && out == 0) {
				c.set(floor + 3, pane(d[0] != 0));
			}
		} else {
			c.set(floor, LASTRE).clear(floor + 1, waist - 1);
			if (a == 2) {
				for (int y = waist; y <= top; y++) {
					c.set(y, look.wall(dx, y, dz));
				}
				if (Math.abs(beside) == 2 && out == 0 || out == 2 && beside == 0) {
					c.set(waist + 2, pane((Math.abs(beside) == 2) == (d[0] != 0)));
				}
				c.set(top + 1, stairs(look.cap, in, false));
			} else {
				boolean post = a == 0, ladder = out == -1 && beside == 0;
				c.set(waist, SOLAIO).clear(waist + 1, top + 1);
				if (post) {
					c.set(floor + 1, "minecraft:smooth_stone").fill(floor + 2, top, "minecraft:stripped_spruce_log[axis=y]").set(top + 2, look.cap).set(top + 3, look.cap)
							.set(top + 4, "minecraft:lightning_rod[facing=up]");
				} else {
					c.set(top + 2, Math.abs(dx) == Math.abs(dz) ? outer(look.cap, inZ, inX, false) : stairs(look.cap, in, false));
					if (ladder) {
						c.fill(floor + 1, waist, "minecraft:ladder[facing=" + opposite(door) + "]");
					}
				}
			}
		}
		if (off == 0) {
			// the shaft, from the wheel to its tail
			String log = "minecraft:" + (Math.abs(fore) > 1 ? "" : "stripped_") + "dark_oak_log[axis=" + (w[0] != 0 ? "x" : "z") + "]";
			c.set(top + 1, fore == 3 ? "trapani_mafia:pale_mulino[facing=" + wheel + "]" : log);
		}
	}

	/** A pane of glass in a wall that runs along the x axis, or along the z axis. */
	private static String pane(boolean alongX) {
		return alongX ? "minecraft:glass_pane[east=true,west=true]" : "minecraft:glass_pane[north=true,south=true]";
	}
}
