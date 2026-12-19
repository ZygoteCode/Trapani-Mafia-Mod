package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.Polygon2;
import it.trapanimafia.world.live.funivia.Linea;

import java.util.ArrayList;
import java.util.List;

/**
 * The upper station of the cableway, on Via delle Pinete under the town of Erice, at 703 metres: a hall of glass on a base of the stone of the mountain, under a
 * low vault, where the cabins go round the wheel; behind it the room one goes out from, towards the town; on its southern side a terrace over the plain, the salt pans and
 * the islands, with a table that says what one sees. OpenStreetMap has only a small building there, slanting on the line: the station takes its place, along the line.
 */
final class FuniviaMonte extends Monument {
	/** The small building of the map that stands where the station is. */
	static final long SMALL = 182259804L;
	/** The block the platform is made of: its top is where one gets in (Linea.MONTE_FLOOR). */
	private static final int PLATFORM = (int) Linea.MONTE_FLOOR - 1;
	private static final int EAVES = 8;
	private static final String STONE = CONCI, STEEL = "trapani_mafia:acciaio_bianco", TILES = "trapani_mafia:pavimento_gres", EDGE = "minecraft:yellow_concrete",
			TRENCH = "trapani_mafia:cemento_vista_lastra[type=bottom]", COVER = "trapani_mafia:acciaio_bianco_lastra[type=bottom]";
	/** The station along the line, from the wheel: behind it and before it; how wide; the terrace on its southern side. */
	private static final double BACK = 12, FRONT = -14, HALF_WIDE = 8, TERRACE = 14;

	private final int small;
	private final Mobilia things = new Mobilia();
	private final List<int[]> guests = new ArrayList<>();

	FuniviaMonte(CityData data) {
		super(outline());
		int found = -1;
		for (int b = 0; b < data.buildings().size() && found < 0; b++) {
			found = data.buildings().get(b).osmRef() == SMALL ? b : -1;
		}
		small = found;
		// the window of the way back, the benches of who waits, on the terrace the benches towards the plain and the table
		int[] window = cell(8, -6.5);
		things.window(window[0], window[1], "west");
		for (double s : new double[] {-8, -4, 0}) {
			int[] bench = cell(s, 9.5);
			things.bench("panchina_pietra", bench[0], bench[1], "south", 2);
		}
		int[] table = cell(-10, 12.5);
		things.put("tavola_panoramica", table[0], table[1], "south");
	}

	/** The column of a place of the station: so far from the wheel along the line, so far to its right. */
	private static int[] cell(double s, double side) {
		double[] c = Linea.column(Linea.LENGTH + s, side);
		return new int[] {(int) Math.floor(c[0]), (int) Math.floor(c[1])};
	}

	private static Polygon2 outline() {
		double[][] corners = {Linea.column(Linea.LENGTH + FRONT, -HALF_WIDE), Linea.column(Linea.LENGTH + BACK, -HALF_WIDE), Linea.column(Linea.LENGTH + BACK, TERRACE),
				Linea.column(Linea.LENGTH + FRONT, TERRACE)};
		int[] xs = new int[4], zs = new int[4];
		for (int k = 0; k < 4; k++) {
			xs[k] = (int) Math.round(corners[k][0] * 10);
			zs[k] = (int) Math.round(corners[k][1] * 10);
		}
		return new Polygon2(new int[][] {xs}, new int[][] {zs});
	}

	@Override
	public String name() {
		return "funivia_monte";
	}

	@Override
	public String title() {
		return "Funivia di Erice, stazione di monte";
	}

	@Override
	public int[] also() {
		return small < 0 ? new int[0] : new int[] {small};
	}

	@Override
	public boolean onCrag() {
		return true;
	}

	@Override
	protected int base() {
		return PLATFORM;
	}

	@Override
	public int margin() {
		return 4;
	}

	/** Before the door, towards the town: the step up to the street. */
	@Override
	public int[] entrance() {
		return cell(BACK + 1.5, 0);
	}

	@Override
	public List<int[]> posts() {
		return things.posts();
	}

	@Override
	public List<int[]> guests() {
		return things.guests();
	}

	private static double[] local(int x, int z) {
		double[] l = Linea.along(x + 0.5, z + 0.5);
		return new double[] {l[0] - Linea.LENGTH, l[1]};
	}

	private static boolean hall(double s, double side) {
		return s >= FRONT && s < BACK && Math.abs(side) <= HALF_WIDE;
	}

	private static boolean terrace(double s, double side) {
		return side > HALF_WIDE && side <= TERRACE && s >= FRONT + 2 && s < BACK - 2;
	}

	@Override
	public boolean covers(int x, int z) {
		double[] l = local(x, z);
		return hall(l[0], l[1]) || terrace(l[0], l[1]);
	}

	@Override
	protected void column(int x, int z, Column c) {
		double[] l = local(x, z);
		double s = l[0], side = l[1];
		if (!covers(x, z)) {
			if (s >= BACK && s < BACK + 1 && Math.abs(side) < 1.6) {
				for (int y = Math.min(0, ground(x, z)); y < 1; y++) {
					c.set(y, STONE);
				}
				c.set(1, stairs(STONE, "east", false)); // up to the street
			}
			return;
		}
		c.own();
		for (int y = ground(x, z); y < 0; y++) {
			c.set(y, y == -1 && terrace(s, side) ? "trapani_mafia:pietra_erice" : STONE); // the base, down to the rock
		}
		if (terrace(s, side)) {
			c.set(0, "trapani_mafia:lastre_grigie");
			boolean rim = side > TERRACE - 1 || s < FRONT + 3 || s >= BACK - 3;
			if (rim) {
				c.set(1, "trapani_mafia:pietra_erice_muretto[north=low,south=low,west=low,east=low,up=true]");
			}
			things.column(x, z, c);
			return;
		}
		floor(s, side, c);
		int top = EAVES + (int) Math.round(2.5 * (1 - side * side / (HALF_WIDE * HALF_WIDE + 1)));
		c.set(top, STEEL);
		boolean rim = Math.abs(side) > HALF_WIDE - 1 || s < FRONT + 1 || s >= BACK - 1;
		if (rim) {
			wall(s, side, top, c);
			return;
		}
		if (s >= 5 && s < 6) {
			c.fill(1, EAVES - 1, "minecraft:glass_pane[north=true,south=true]");
			if (Math.abs(side) < 2) {
				c.clear(1, 3); // from the platforms into the room one goes out from
			}
		}
		if (Math.floorMod(x, 5) == 1 && Math.floorMod(z, 5) == 1) {
			c.set(top - 1, "minecraft:sea_lantern");
		}
		things.column(x, z, c);
	}

	/** The platforms round the wheel, as at the lower station: the trench, the yellow strip, the island; no store up here. */
	private static void floor(double s, double side, Column c) {
		double toward = -s, along = Math.abs(Math.abs(side) - Linea.HALF), d = toward >= 0 ? along : Math.abs(Math.hypot(toward, side) - Linea.HALF);
		boolean island = toward >= 0 ? Math.abs(side) < Linea.HALF - 1.15 : Math.hypot(toward, side) < Linea.HALF - 1.15;
		if (d <= 1.15 && s < 4) {
			c.set(0, TRENCH);
		} else if (island && s < 4) {
			c.set(0, TILES).set(1, COVER);
		} else {
			c.set(0, d <= 1.65 && s < 4 ? EDGE : TILES);
		}
	}

	/** The stone of the mountain below, glass between white posts above; open towards the line where the cabins come in, the doors to the town and to the terrace. */
	private static void wall(double s, double side, int top, Column c) {
		if (s < FRONT + 1 && Math.abs(side) < 5.6) {
			c.set(0, STONE);
			floor(s, side, c);
			return;
		}
		boolean post = Math.floorMod((int) Math.floor(Math.abs(side) > HALF_WIDE - 1 ? s : side), 3) == 0;
		c.set(1, STONE).fill(2, top - 1, post ? STEEL : VETRO);
		if (s >= BACK - 1 && Math.abs(side) < 1.6 || side > HALF_WIDE - 1 && s >= 6 && s < 8) {
			c.clear(1, 3); // to the town; to the terrace
		}
	}
}
