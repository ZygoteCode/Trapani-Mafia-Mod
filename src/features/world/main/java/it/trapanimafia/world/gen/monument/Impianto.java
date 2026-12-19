package it.trapanimafia.world.gen.monument;

/**
 * The machines and the marks of the port (TF-21): the blue travel lifts that carry the yachts over the docks of the
 * boatyards, the great crane of the container quay, the crane of the shipyard, the red and green lights at the ends of the
 * moles, the cardinal buoy in the roads. Where OSM has them.
 */
final class Impianto extends Monument {
	enum Kind {
		/** A frame on wheels that lifts a boat in its slings. */
		TRAVEL_LIFT(4, false),
		/** The harbour crane: a tower on its gantry and a long jib. */
		CRANE(4, false),
		/** The light at the end of a mole. */
		RED_LIGHT(1, false), GREEN_LIGHT(1, false),
		/** A pillar buoy, yellow under black or black under yellow: the dangers are to its north. */
		SOUTH_BUOY(1, true);

		final int half;
		final boolean afloat;

		Kind(int half, boolean afloat) {
			this.half = half;
			this.afloat = afloat;
		}
	}

	private static final String BLUE = "minecraft:blue_concrete", YELLOW = "minecraft:yellow_concrete", BARS = "minecraft:iron_bars";
	private static final int JIB = 24, MAST = 18;

	private final Kind kind;
	private final int cx, cz, number;
	/** Where the jib or the open end of the lift looks. */
	private final String facing;

	Impianto(Kind kind, int x, int z, String facing, int number) {
		super(square(x, z, kind.half));
		this.kind = kind;
		this.cx = x;
		this.cz = z;
		this.facing = facing;
		this.number = number;
	}

	@Override
	public String name() {
		return kind.name().toLowerCase(java.util.Locale.ROOT).replace("_", "") + number;
	}

	@Override
	public boolean minor() {
		return kind != Kind.CRANE || number > 1;
	}

	@Override
	public boolean afloat() {
		return kind.afloat;
	}

	@Override
	protected int base() {
		return kind.afloat ? it.trapanimafia.world.geo.TrapaniGrid.SEA_SURFACE_Y : super.base();
	}

	@Override
	public int margin() {
		return kind == Kind.CRANE ? JIB : 1;
	}

	@Override
	public boolean covers(int x, int z) {
		return false;
	}

	@Override
	public int[] entrance() {
		int[] d = Frame.step(facing);
		if (kind == Kind.TRAVEL_LIFT) {
			return new int[] {cx + Math.abs(d[1]) * 4, cz + Math.abs(d[0]) * 4}; // beside it: it can stand over its dock
		}
		return new int[] {cx - d[0] * (kind.half + 1), cz - d[1] * (kind.half + 1)};
	}

	@Override
	protected void column(int x, int z, Column c) {
		int[] d = Frame.step(facing);
		int dx = x - cx, dz = z - cz, u = dx * d[0] + dz * d[1], v = dx * d[1] - dz * d[0], a = Math.abs(v), r = Math.max(Math.abs(dx), Math.abs(dz));
		switch (kind) {
			case TRAVEL_LIFT -> lift(u, v, a, c);
			case CRANE -> crane(u, v, a, r, c);
			case RED_LIGHT, GREEN_LIGHT -> light(r, dx, dz, c);
			case SOUTH_BUOY -> buoy(r, c);
		}
	}

	private void lift(int u, int v, int a, Column c) {
		if (Math.abs(u) > 4 || a > 3) {
			return;
		}
		boolean leg = a == 3 && Math.abs(u) == 3;
		if (leg) {
			c.set(1, "minecraft:black_concrete").fill(2, 7, BLUE);
		}
		if (a == 3 && Math.abs(u) <= 3) {
			c.set(8, BLUE); // the beams along it, open in front
		} else if (u == -3) {
			c.set(8, BLUE);
		}
		// a yacht in the slings
		if (a <= 1 && Math.abs(u) <= 4) {
			boolean end = u == 4;
			if (!(end && a == 1)) {
				c.set(3, a == 1 || end ? stairs("trapani_mafia:legno_bianco", end ? opposite(facing) : v > 0 ? side(-1) : side(1), true) : "trapani_mafia:legno_rosso")
						.set(4, a == 1 ? "trapani_mafia:legno_bianco" : PONTE_CHIARO);
			}
			if (a == 0 && (u == -1 || u == 0)) {
				c.set(5, "trapani_mafia:legno_bianco").set(6, slab("trapani_mafia:legno_bianco", false));
			}
		}
		if (a == 2 && Math.abs(u) == 2) {
			c.fill(3, 7, "minecraft:iron_chain[axis=y]");
		}
	}

	private static final String PONTE_CHIARO = "minecraft:birch_planks";

	/** The side of the grid where v grows ({@code 1}) or falls. */
	private String side(int sign) {
		int[] d = Frame.step(facing);
		return Frame.facing(d[1] * sign, -d[0] * sign);
	}

	private void crane(int u, int v, int a, int r, Column c) {
		boolean alongX = Frame.step(facing)[0] != 0;
		if (r <= 3) {
			// the gantry on its four legs, the cab, the lattice mast
			if (Math.abs(u) == 3 && a == 3) {
				c.set(1, "minecraft:black_concrete").fill(2, 6, YELLOW);
			}
			if (r == 3) {
				c.set(7, YELLOW);
			} else {
				c.set(7, "minecraft:gray_concrete");
			}
			if (r <= 1) {
				c.fill(8, MAST, r == 0 ? BARS + "[north=true,south=true,east=true,west=true]" : Math.abs(u) == 1 && a == 1 ? YELLOW : AIR);
			}
			if (u == 2 && a <= 1) {
				c.fill(8, 10, a == 1 ? YELLOW : "minecraft:glass").set(11, slab("minecraft:smooth_stone", false));
			}
		}
		// the jib forward, the counterweight behind
		if (a == 0 && u >= -7 && u <= JIB) {
			c.set(MAST + 1, YELLOW);
			if (u > 1 && u < JIB && u % 2 == 0) {
				c.set(MAST + 2, "minecraft:iron_bars[" + (alongX ? "east=true,west=true" : "north=true,south=true") + "]");
			}
		}
		if (a == 1 && Math.abs(u) <= JIB && u >= -7 && u % 3 == 0 && u > 1) {
			c.set(MAST + 1, "minecraft:iron_bars[" + (alongX ? "north=true,south=true" : "east=true,west=true") + "]");
		}
		if (a <= 1 && u >= -7 && u <= -5) {
			c.fill(MAST, MAST + 1, "minecraft:gray_concrete");
		}
		if (r == 0) {
			c.fill(MAST + 1, MAST + 4, YELLOW).set(MAST + 5, "minecraft:redstone_lamp[lit=true]");
		}
		if (a == 0 && u == JIB - 4) {
			c.fill(9, MAST, "minecraft:iron_chain[axis=y]").set(8, "minecraft:anvil[facing=" + facing + "]");
		}
	}

	private void light(int r, int dx, int dz, Column c) {
		String paint = kind == Kind.RED_LIGHT ? "minecraft:red_concrete" : "minecraft:lime_concrete";
		if (r == 1) {
			c.set(1, Math.abs(dx) == Math.abs(dz) ? slab(PIETRA_LISCIA, false) : PIETRA_LISCIA);
		} else if (r == 0) {
			c.fill(1, 6, paint).set(4, "minecraft:white_concrete").set(7, "minecraft:lantern[hanging=false]").set(8, "minecraft:lightning_rod[facing=up]");
		}
	}

	private static final String PIETRA_LISCIA = "minecraft:smooth_stone";

	private void buoy(int r, Column c) {
		if (r == 0) {
			c.set(0, YELLOW).fill(1, 2, YELLOW).fill(3, 4, "minecraft:black_concrete").set(5, "minecraft:lantern[hanging=false]");
		}
	}
}
