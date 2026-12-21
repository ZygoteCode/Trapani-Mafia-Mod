package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityFeatures.Fixture;

import java.util.ArrayList;
import java.util.List;

/**
 * What stands by itself in the fields of the province (phase 20 [PV-2]), where the technical map 1:10.000 of the Region has it: the wind turbines on the ridges, the pylons
 * and the poles of the electric lines, the wells, the troughs, the iron crosses at the crossroads. The measures are the usual ones of each kind, not of that one.
 */
final class Campestre extends Monument {
	private static final String WHITE = "trapani_mafia:acciaio_bianco", CONCRETE = "trapani_mafia:cemento_vista", BARS = "minecraft:iron_bars", POLE = "trapani_mafia:tronco_sottile[axis=y]",
			STONES = "trapani_mafia:muro_secco", WATER = "minecraft:water";
	/** The hub of a turbine over the ground and the length of a blade; the height of a pylon and of a pole; how far beyond its foot each of them goes. */
	private static final int HUB = 62, BLADE = 27, PYLON = 27, WIRE = 9;

	private final String what;
	private final int x, z, low, high, half;
	/** Whether its wide side is along x: the rotor of a turbine, the arms of a pylon. */
	private final boolean wideX;
	/** How much the blades are turned, in degrees. */
	private final double turn;

	private Campestre(String what, int x, int z, int half, boolean wideX) {
		super(square(x, z, half));
		this.what = what;
		this.x = x;
		this.z = z;
		this.half = half;
		this.wideX = wideX;
		int foot = foot(what), least = Integer.MAX_VALUE, most = Integer.MIN_VALUE;
		for (int dx = -foot; dx <= foot; dx++) {
			for (int dz = -foot; dz <= foot; dz++) {
				least = Math.min(least, terrain(x + dx, z + dz));
				most = Math.max(most, terrain(x + dx, z + dz));
			}
		}
		low = least;
		high = most;
		turn = Math.floorMod(x * 31 + z * 17, 120);
	}

	private static int foot(String what) {
		return switch (what) {
			case "pala_eolica" -> 3;
			case "traliccio" -> 2;
			case "pozzo" -> 1;
			default -> 0;
		};
	}

	/** Everything of a dataset, in the order of its fixtures. */
	static void add(CityData data, List<Monument> list) {
		List<int[]> pylons = new ArrayList<>();
		for (Fixture f : data.fixtures()) {
			if ("traliccio".equals(data.string(f.what()))) {
				pylons.add(new int[] {f.blockX(), f.blockZ()});
			}
		}
		for (Fixture f : data.fixtures()) {
			String what = data.string(f.what());
			if (what == null || !data.inRegion(f.blockX(), f.blockZ()) || !data.landMask().isLand(f.blockX(), f.blockZ())) {
				continue;
			}
			switch (what) {
				// they face the maestrale, or the scirocco when it blows: the rotor is across them
				case "pala_eolica" -> list.add(new Campestre(what, f.blockX(), f.blockZ(), BLADE + 1, true));
				case "traliccio" -> {
					int[] next = null;
					for (int[] p : pylons) {
						double far = Math.hypot(p[0] - f.blockX(), p[1] - f.blockZ());
						if (far > 5 && (next == null || far < Math.hypot(next[0] - f.blockX(), next[1] - f.blockZ()))) {
							next = p;
						}
					}
					list.add(new Campestre(what, f.blockX(), f.blockZ(), 6, next == null || Math.abs(next[0] - f.blockX()) < Math.abs(next[1] - f.blockZ())));
				}
				case "sostegno", "croce" -> list.add(new Campestre(what, f.blockX(), f.blockZ(), 1, true));
				case "pozzo", "abbeveratoio" -> list.add(new Campestre(what, f.blockX(), f.blockZ(), 2, true));
				default -> {
				}
			}
		}
	}

	@Override
	public String name() {
		return what + "_" + x + "_" + z;
	}

	@Override
	public String title() {
		return switch (what) {
			case "pala_eolica" -> "Pala eolica";
			case "traliccio" -> "Traliccio dell'alta tensione";
			case "sostegno" -> "Palo della linea elettrica";
			case "pozzo" -> "Pozzo";
			case "abbeveratoio" -> "Abbeveratoio";
			default -> "Croce di campagna";
		};
	}

	@Override
	public boolean minor() {
		return true;
	}

	@Override
	public boolean onCrag() {
		return true;
	}

	@Override
	protected int base() {
		return low;
	}

	@Override
	public int[] entrance() {
		return new int[] {x + foot(what) + 1, z};
	}

	@Override
	public boolean covers(int cx, int cz) {
		return Math.max(Math.abs(cx - x), Math.abs(cz - z)) <= foot(what);
	}

	@Override
	protected void column(int cx, int cz, Column c) {
		int dx = cx - x, dz = cz - z, up = high - low;
		if (Math.max(Math.abs(dx), Math.abs(dz)) > half) {
			return;
		}
		switch (what) {
			case "pala_eolica" -> turbine(dx, dz, up, c);
			case "traliccio" -> pylon(dx, dz, up, c);
			case "sostegno" -> {
				if (dx == 0 && dz == 0) {
					c.fill(-1, WIRE, POLE);
				} else if (dz == 0) {
					c.set(WIRE - 1, BARS + "[east=" + (dx < 0) + ",west=" + (dx > 0) + "]");
				}
			}
			case "croce" -> {
				if (dx == 0 && dz == 0) {
					c.fill(0, 1, PIETRA).fill(2, 4, BARS).set(3, BARS + "[east=true,west=true]");
				} else if (dz == 0) {
					c.set(3, BARS + "[east=" + (dx < 0) + ",west=" + (dx > 0) + "]");
				}
			}
			case "pozzo" -> {
				if (Math.max(Math.abs(dx), Math.abs(dz)) > 1) {
					return;
				}
				boolean ring = dx != 0 || dz != 0;
				if (ring) {
					c.fill(-3, up + 1, STONES);
					if (dz == 0) {
						c.fill(up + 2, up + 3, "minecraft:oak_fence");
					}
				} else {
					c.fill(-3, up - 1, WATER).set(up + 3, "minecraft:oak_log[axis=x]").set(up + 2, "minecraft:iron_chain[axis=y]");
				}
			}
			case "abbeveratoio" -> {
				if (dz == 0) {
					c.fill(0, up, STONES).set(up + 1, Math.abs(dx) == 2 ? STONES : "minecraft:water_cauldron[level=3]");
				}
			}
			default -> {
			}
		}
	}

	/** The tower that narrows as it rises, the nacelle, the three blades in the plane across the wind. */
	private void turbine(int dx, int dz, int up, Column c) {
		double r = Math.hypot(dx, dz);
		if (r <= 3.4) {
			c.fill(-3, up + 1, CONCRETE);
		}
		for (int y = up + 2; y <= HUB; y++) {
			if (r <= 1.65 - 0.75 * y / HUB) {
				c.set(y, WHITE);
			}
		}
		if (dx == 0 && dz >= -1 && dz <= 3) {
			c.fill(HUB, HUB + 1, WHITE);
		}
		if (dz != -2) {
			return;
		}
		// the blades: a line from the hub, two blocks at the root and one towards the tip
		for (int y = HUB - BLADE; y <= HUB + BLADE; y++) {
			for (int k = 0; k < 3; k++) {
				double a = Math.toRadians(turn + 120 * k), along = dx * Math.sin(a) + (y - HUB) * Math.cos(a), off = Math.abs(dx * Math.cos(a) - (y - HUB) * Math.sin(a));
				if (along >= -0.5 && along <= BLADE && off <= (along < 9 ? 0.95 : 0.62)) {
					c.set(y, WHITE);
				}
			}
		}
	}

	/** Four legs of steel that come together, a belt every five metres, three pairs of arms with their insulators. */
	private void pylon(int dx, int dz, int up, Column c) {
		int across = wideX ? dx : dz, along = wideX ? dz : dx;
		boolean corner = Math.abs(dx) == 2 && Math.abs(dz) == 2;
		if (corner) {
			c.fill(-2, up, CONCRETE);
		}
		for (int y = up + 1; y <= PYLON; y++) {
			int r = y < 9 ? 2 : y < 19 ? 1 : 0, far = Math.max(Math.abs(dx), Math.abs(dz));
			if (r == 0 ? dx == 0 && dz == 0 : Math.abs(dx) == r && Math.abs(dz) == r) {
				c.set(y, r == 0 ? "trapani_mafia:pilone_zincato[axis=y]" : BARS);
			} else if (r > 0 && far == r && (y - up) % 5 == 0) {
				c.set(y, Math.abs(dz) == r ? BARS + "[east=true,west=true]" : BARS + "[north=true,south=true]");
			}
			if (y >= 19 && (PYLON - y) % 4 == 2 && along == 0 && across != 0 && Math.abs(across) <= (y > 23 ? 4 : 5)) {
				c.set(y, "trapani_mafia:pilone_zincato[axis=" + (wideX ? "x" : "z") + "]");
				if (Math.abs(across) == (y > 23 ? 4 : 5)) {
					c.set(y - 1, "minecraft:iron_chain[axis=y]");
				}
			}
		}
	}
}
