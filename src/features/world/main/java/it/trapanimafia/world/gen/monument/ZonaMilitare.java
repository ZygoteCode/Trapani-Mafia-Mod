package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.Polygon2;
import it.trapanimafia.world.city.ZoneMilitari;
import it.trapanimafia.world.city.ZoneMilitari.Zona;

import java.util.ArrayList;
import java.util.List;

/**
 * What stands behind the gate of a military zone (phase 28 [FA-2, FA-3, FA-5, FA-14]): an invention of the game, and the same for all of them, turned to its gate. A guardhouse, a lane with its bar, a parade ground with the pole of the
 * flag, a building of two floors with its hipped roof (where one is received, a classroom, the beds, the office of who commands), a shed for the vehicles on the left, the mess and the gymnasium on the right, a strip of sand to train on.
 * Nothing in it was seen in any real place, and nothing is for keeping what should not be told: there are beds, tables and tools. Pure.
 * <p>
 * It is planned from its gate: {@code u} blocks to the right of who goes in, {@code v} blocks beyond the gate.
 */
public final class ZonaMilitare extends Monument {
	private static final String OCRA_Z = OCRA, STUCCO = "trapani_mafia:intonaco_paglierino", ZOCCOLO = "trapani_mafia:bugnato_liscio", CEMENTO = "trapani_mafia:cemento_vista", ASFALTO = "trapani_mafia:asfalto", PIAZZA = "trapani_mafia:battuto",
			PASSO = "trapani_mafia:marciapiede", ERBA = "minecraft:grass_block", GRES = "trapani_mafia:pavimento_gres", GRANIGLIA = "trapani_mafia:pavimento_graniglia", BATTUTO = "trapani_mafia:pavimento_cemento", LUCE = "trapani_mafia:solaio_lampada",
			TETTO = "trapani_mafia:solaio", LAMIERA = "trapani_mafia:lamiera_verde", TRAVE = "trapani_mafia:acciaio_blu", SIEPE = "trapani_mafia:siepe", SABBIA = "minecraft:sand";
	/** How far the yard goes to each side of the gate, and how far in. */
	public static final int LARGO = 30, FONDO = 50, INIZIO = 5;
	/** The pole of the flag, the middle of the parade ground, the first and last row of the ground. */
	public static final int ASTA_V = 30, PIAZZA_V0 = 12, PIAZZA_V1 = 33, PIAZZA_U = 17;
	/** The building of two floors: half its width, its front and its back; its first floor and its eaves. */
	public static final int CASA_U = 18, CASA_V0 = 37, CASA_V1 = 48, PIANO = 5, ALTO = 10;
	/** The two low buildings: from the inner to the outer wall, their rows; the slab over the walls. */
	public static final int LATO_U0 = 20, LATO_U1 = 29, LATO_V0 = 12, LATO_V1 = 32, BASSO = 6;
	/** The first row of each bay of the shed, four deep. */
	public static final int[] BAIE = {13, 18, 23, 28};
	/** The guardhouse. */
	private static final int GUARDIA_U0 = 6, GUARDIA_U1 = 14, GUARDIA_V0 = 5, GUARDIA_V1 = 10;
	/** The first window of each pair along the long fronts. */
	private static final int[] FINESTRE = {7, 11, 15};
	/** The pines: {u, v, height}. */
	private static final int[][] PINI = {{-11, 7, 9}, {-7, 9, 8}, {18, 8, 9}, {23, 7, 10}, {27, 9, 8}, {-22, 45, 10}, {-26, 41, 9}, {22, 44, 9}, {26, 40, 10}, {-24, 36, 8}, {24, 48, 8}};

	private final Zona zona;
	private final Mobilia cose = new Mobilia();
	/** Where the fence crosses the ends of the two walls beside the gate, by their v. */
	private final int recintoSinistra, recintoDestra;

	private ZonaMilitare(Zona zona, Polygon2 outline) {
		super(terreno(zona));
		this.zona = zona;
		recintoSinistra = recinto(zona, outline, -9);
		recintoDestra = recinto(zona, outline, 9);
		arreda();
	}

	/** Those of a dataset that have their gate in it. */
	static void add(CityData data, List<Monument> list) {
		List<Zona> done = new ArrayList<>();
		for (ZoneMilitari.Contorno c : ZoneMilitari.contorni(data)) {
			Zona z = c.zona();
			if (z.aperta() && z.tipo() != ZoneMilitari.Tipo.ADDESTRAMENTO && !done.contains(z) && c.forma().contains(z.x(0, 8) * 10.0 + 5, z.z(0, 8) * 10.0 + 5)) {
				done.add(z);
				list.add(new ZonaMilitare(z, c.forma()));
			}
		}
	}

	/** The rectangle it takes. */
	private static Polygon2 terreno(Zona o) {
		int xa = o.x(-LARGO, -4), za = o.z(-LARGO, -4), xb = o.x(LARGO, FONDO), zb = o.z(LARGO, FONDO);
		int x0 = Math.min(xa, xb) * 10, x1 = (Math.max(xa, xb) + 1) * 10, z0 = Math.min(za, zb) * 10, z1 = (Math.max(za, zb) + 1) * 10;
		return new Polygon2(new int[][] {{x0, x1, x1, x0}}, new int[][] {{z0, z0, z1, z1}});
	}

	/** How far in the fence is, {@code u} blocks beside the gate: the outline runs across the grid. */
	static int recinto(Zona o, Polygon2 outline, int u) {
		for (int v = -7; v <= 7; v++) {
			if (outline.containsBlock(o.x(u, v), o.z(u, v))) {
				return v;
			}
		}
		return 0;
	}

	public Zona zona() {
		return zona;
	}

	/** The yard of a zone, or null: the training ground has another plan. */
	public static ZonaMilitare di(Zona zona) {
		CityRepository.Loaded l = zona == null || !zona.aperta() ? null : CityRepository.at(zona.varco()[0], zona.varco()[1]);
		if (l != null) {
			for (Monument m : all(l.data())) {
				if (m instanceof ZonaMilitare mine && mine.zona.id().equals(zona.id())) {
					return mine;
				}
			}
		}
		return null;
	}

	@Override
	public String name() {
		return "zona_militare_" + zona.id();
	}

	@Override
	public String title() {
		return zona.nome();
	}

	@Override
	public boolean minor() {
		return zona.tipo() != ZoneMilitari.Tipo.REGGIMENTO;
	}

	@Override
	public int[] entrance() {
		return new int[] {zona.varco()[0], zona.varco()[1]};
	}

	@Override
	public int margin() {
		return 0;
	}

	@Override
	public boolean covers(int x, int z) {
		int u = Math.abs(zona.u(x, z)), v = zona.v(x, z);
		return v <= FONDO && u <= LARGO && (v >= INIZIO || v >= 2 && u <= 9);
	}

	@Override
	public List<int[]> posts() {
		return cose.posts();
	}

	@Override
	public List<int[]> guests() {
		return cose.guests();
	}

	// ------------------------------------------------------------------ the plan

	@Override
	protected void column(int x, int z, Column c) {
		int u = zona.u(x, z), v = zona.v(x, z), side = Math.abs(u);
		if (side > LARGO || v > FONDO || v < -4) {
			return;
		}
		if (v < INIZIO) {
			cancello(u, v, recintoSinistra, recintoDestra, c);
			cose.column(x, z, c);
			return;
		}
		c.own().clear(1, 22);
		suolo(u, v, c);
		if (v >= CASA_V0 - 2 && v <= CASA_V1 + 1 && side <= CASA_U + 1) {
			casa(u, v, c);
		} else if (v >= LATO_V0 - 1 && v <= LATO_V1 + 1 && side >= LATO_U0 - 1 && side <= LATO_U1 + 1) {
			if (u < 0) {
				rimessa(-u, v, c);
			} else {
				mensa(u, v, c);
			}
		} else if (u >= GUARDIA_U0 && u <= GUARDIA_U1 && v >= GUARDIA_V0 && v <= GUARDIA_V1) {
			guardia(u, v, c);
		}
		for (int[] p : PINI) {
			pino(u - p[0], v - p[1], p[2], x, z, c);
		}
		cose.column(x, z, c);
	}

	/** The way the rows go on the grid: true along x. */
	private boolean versoX() {
		return zona.verso() % 2 == 1;
	}

	private static String riga(boolean alongX) {
		return "trapani_mafia:riga_campo[facing=" + (alongX ? "north" : "east") + "]";
	}

	/** What one walks on: the lane, the parade ground with its painted rectangle, the paths, grass and hedges for the rest. */
	private void suolo(int u, int v, Column c) {
		int side = Math.abs(u);
		if (v < PIAZZA_V0 && side <= 3) {
			c.set(0, ASFALTO);
		} else if (v < PIAZZA_V0 && side == 4) {
			c.set(0, PASSO);
		} else if (v >= PIAZZA_V0 && v <= PIAZZA_V1 && side <= PIAZZA_U) {
			c.set(0, PIAZZA);
			boolean across = (v == 14 || v == 27) && side <= 15, along = side == 15 && v > 14 && v < 27;
			if (across || along) {
				c.set(1, riga(across != versoX()));
			}
		} else if (side <= LATO_U0 && v >= PIAZZA_V0 && v <= CASA_V0 + 1 || v >= LATO_V1 && v < CASA_V0 && side <= LATO_U1 + 1) {
			c.set(0, ASFALTO); // round the ground, before the shed and before the mess
		} else if (v >= CASA_V0 - 2 && v < CASA_V0) {
			c.set(0, PASSO);
		} else if (u <= -13 && u >= -29 && v >= 6 && v <= 9) {
			c.set(0, SABBIA);
		} else {
			c.set(0, ERBA);
			if (v == FONDO || side == LARGO && v > INIZIO) {
				c.set(1, SIEPE);
			}
		}
		// the pole stands in a square of grass with a low hedge round it
		int far = Math.max(side, Math.abs(v - ASTA_V));
		if (far <= 2) {
			c.set(0, ERBA);
			if (far == 2) {
				c.set(1, SIEPE);
			} else if (far == 1) {
				c.set(1, (u + v & 1) == 0 ? "minecraft:poppy" : "minecraft:azure_bluet");
			}
		}
	}

	/** The gate, in the fence: two pillars with their lamps, a wall on each side with the plaques on it, the leaf that slides behind the left one. */
	static void cancello(int u, int v, int left, int right, Column c) {
		int side = Math.abs(u), fence = u < 0 ? left : right;
		boolean wall = side >= 6 && side <= 9 && v == 0 || side == 9 && v >= Math.min(0, fence) && v <= Math.max(0, fence);
		if (v >= 2 && side <= 9 || v == 1 && side >= 5 && side <= 9) { // behind the walls too, where the leaf runs
			c.own().clear(1, 8);
			c.set(0, side <= 3 ? ASFALTO : side <= 5 ? PASSO : ERBA);
		}
		if (side == 5 && v == 0) {
			c.own().fill(0, 3, PIETRA).set(4, "minecraft:lantern[hanging=false]").clear(5, 7);
		} else if (wall) {
			c.own().set(0, CEMENTO).set(1, ZOCCOLO).fill(2, 3, OCRA_Z).set(4, "trapani_mafia:copertina").clear(5, 7);
		} else if (side <= 4 && v >= -1 && v < 2) {
			c.own().set(0, side <= 3 ? ASFALTO : PASSO).clear(1, 6);
		}
	}

	/** The guardhouse: one room by the lane, with a window on the gate. */
	private void guardia(int u, int v, Column c) {
		boolean wall = u == GUARDIA_U0 || u == GUARDIA_U1 || v == GUARDIA_V0 || v == GUARDIA_V1, corner = (u == GUARDIA_U0 || u == GUARDIA_U1) && (v == GUARDIA_V0 || v == GUARDIA_V1);
		c.set(0, wall ? CEMENTO : GRES);
		if (wall) {
			c.set(1, ZOCCOLO).fill(2, 4, corner ? PIETRA : OCRA_Z);
			if (!corner) {
				parete(c, OCRA_Z, v == GUARDIA_V0 ? 0 : v == GUARDIA_V1 ? 2 : u == GUARDIA_U0 ? 1 : 3, 1, 4, y -> y == 1 ? "banda" : "calce");
			}
			if (u == GUARDIA_U0 && v == 8) {
				porta(c, 1, 3);
			}
		}
		c.set(5, wall ? PIETRA : (u + v) % 4 == 0 ? LUCE : TETTO).set(6, wall ? "trapani_mafia:copertina" : "trapani_mafia:terrazza_guaina_lastra[type=bottom]");
	}

	/** A wall between two heights, the lowest block of it rusticated outside, with its inner face dressed: the face that looks towards a side. */
	private void parete(Column c, String wall, int turn, int from, int to, java.util.function.IntFunction<String> finish) {
		for (int y = from; y <= to; y++) {
			c.set(y, vestito(y == 1 ? ZOCCOLO : wall, finish.apply(y), zona.way(turn)));
		}
	}

	/** What the rooms of the building wear, by their column and their height: the washable band of all the halls of the State, tiles where one washes, a skirting in the office upstairs. */
	private static String veste(int u, int y) {
		boolean foot = y == 1 || y == PIANO + 1;
		if (y > PIANO && u > 5) {
			return u > 12 ? y <= PIANO + 3 ? "piastrelle" : "calce" : foot ? "zoccolo" : "calce";
		}
		return foot ? "banda" : "calce";
	}

	/** The wall between the rooms at the two sides of a column. */
	private void divide(int u, int from, int to, Column c) {
		for (int y = from; y <= to; y++) {
			String[] f = {"calce", "calce", "calce", "calce"};
			f[zona.way(1)] = veste(u + 1, y);
			f[zona.way(3)] = veste(u - 1, y);
			c.set(y, tramezzo(f));
		}
	}

	/** A door of wood that looks towards a side: 0 ahead, 1 to the right, 2 towards the gate, 3 to the left. */
	private void porta(Column c, int y, int turn) {
		String leaf = "trapani_mafia:porta_verde[facing=" + zona.lato(turn) + ",hinge=left,open=false,half=";
		c.set(y, leaf + "lower]").set(y + 1, leaf + "upper]");
	}

	private void portaInterna(Column c, int y, int turn) {
		String leaf = "trapani_mafia:porta_interna_noce[facing=" + zona.lato(turn) + ",hinge=left,open=false,half=";
		c.set(y, leaf + "lower]").set(y + 1, leaf + "upper]");
	}

	/** The building of two floors, with its porch and its balcony. */
	private void casa(int u, int v, Column c) {
		int side = Math.abs(u);
		boolean in = side <= CASA_U && v >= CASA_V0 && v <= CASA_V1, wall = in && (side == CASA_U || v == CASA_V0 || v == CASA_V1);
		if (!in) {
			portico(u, v, c);
			if (v >= CASA_V0 - 1) {
				// the moulding under the eaves, a step upside down against the wall
				boolean cornerCell = side == CASA_U + 1 && (v == CASA_V0 - 1 || v == CASA_V1 + 1);
				String towards = side == CASA_U + 1 ? zona.lato(u > 0 ? 3 : 1) : zona.lato(v < CASA_V0 ? 0 : 2);
				c.set(ALTO, cornerCell ? "trapani_mafia:pietra_da_taglio" : "trapani_mafia:cornicione[facing=" + towards + ",half=top,shape=straight]");
				tetto(u, v, c);
			}
			return;
		}
		c.set(0, wall ? CEMENTO : side <= 4 ? GRANIGLIA : GRES);
		if (wall) {
			boolean corner = side == CASA_U && (v == CASA_V0 || v == CASA_V1);
			c.set(1, ZOCCOLO).fill(2, 4, corner ? PIETRA : OCRA_Z).set(PIANO, PIETRA).fill(PIANO + 1, ALTO - 1, corner ? PIETRA : OCRA_Z).set(ALTO, PIETRA);
			if (!corner) {
				int turn = v == CASA_V0 ? 0 : v == CASA_V1 ? 2 : u < 0 ? 1 : 3;
				parete(c, OCRA_Z, turn, 1, 4, y -> veste(u, y));
				parete(c, OCRA_Z, turn, PIANO + 1, ALTO - 1, y -> veste(u, y));
			}
			if (v == CASA_V0 && side <= 1) { // the way in, an arch without a door
				c.set(0, GRANIGLIA).clear(1, 3).set(4, side == 1 ? stairs("minecraft:smooth_sandstone", zona.lato(u > 0 ? 1 : 3), true) : AIR);
				if (side == 0) {
					porta(c, PIANO + 1, 2);
				} else {
					c.fill(PIANO + 1, PIANO + 2, lastra(true));
				}
			} else if (v == CASA_V0 && side == 2) {
				c.fill(1, 4, PIETRA);
			}
		} else {
			piani(u, v, c);
		}
		tetto(u, v, c);
	}

	/** A pane of glass along the front (or along the sides). */
	private String lastra(boolean front) {
		return front != versoX() ? "minecraft:glass_pane[east=true,west=true]" : "minecraft:glass_pane[north=true,south=true]";
	}

	/** What divides the two floors inside: the hall with the stairs at the back of it, a room on each side; over them the beds, the office of who commands, the washing. */
	private void piani(int u, int v, Column c) {
		int side = Math.abs(u);
		boolean lamp = Math.floorMod(u, 4) == 0 && Math.floorMod(v, 4) == 1;
		c.set(PIANO, side <= 4 ? GRANIGLIA : u < 0 ? GRES : u > 12 ? "trapani_mafia:pavimento_ceramica" : "trapani_mafia:pavimento_cementine_scacchi").set(ALTO, TETTO);
		if (lamp) {
			c.set(PIANO - 1, NEON).set(ALTO - 1, NEON);
		}
		if (side == 5) {
			divide(u, 1, 4, c);
			divide(u, PIANO + 1, ALTO - 1, c);
			c.set(PIANO, TETTO);
			if (v == 41) {
				portaInterna(c, 1, u > 0 ? 1 : 3);
			}
			if (v == 43) {
				portaInterna(c, PIANO + 1, u > 0 ? 1 : 3);
			}
		} else if (u == 12) {
			divide(u, PIANO + 1, ALTO - 1, c);
			if (v == 43) {
				portaInterna(c, PIANO + 1, 1);
			}
		} else if (v >= 46 && u >= -3 && u <= 1) {
			// five steps up, to the right
			int k = u + 3;
			c.fill(1, k, CEMENTO).set(k + 1, stairs("trapani_mafia:graniglia", zona.lato(1), false));
			if (u >= -1) {
				c.clear(k + 2, ALTO - 1);
			}
		} else if (v == 45 && u >= -2 && u <= 1) {
			c.set(PIANO + 1, "minecraft:iron_bars" + (versoX() ? "[north=true,south=true]" : "[east=true,west=true]"));
		}
	}

	/** Before the door: four pillars, the balcony on them with the flags over its door. */
	private void portico(int u, int v, Column c) {
		int side = Math.abs(u);
		if (v < CASA_V0 - 2 || v >= CASA_V0 || side > 5) {
			return;
		}
		c.set(0, "trapani_mafia:lastre_grigie").set(PIANO, "trapani_mafia:marmo");
		if (v == CASA_V0 - 2) {
			if (side == 5 || side == 2) {
				c.fill(1, 4, PIETRA);
			} else {
				c.set(4, slab("minecraft:smooth_sandstone", true));
			}
		}
		boolean front = v == CASA_V0 - 2, end = side == 5;
		if (front || end) {
			// which sides of the grid the balustrade goes on to: along the front, and back to the wall at its ends
			boolean[] on = new boolean[4];
			if (front && !(end && u > 0)) {
				on[zona.way(1)] = true;
			}
			if (front && !(end && u < 0)) {
				on[zona.way(3)] = true;
			}
			if (end) {
				on[zona.way(0)] = true;
				on[zona.way(2)] |= !front;
			}
			c.set(PIANO + 1, lowWall("minecraft:sandstone", on[0], on[2], on[3], on[1]));
		}
	}

	/** The hipped roof of round tiles, a block out of the walls. */
	private void tetto(int u, int v, Column c) {
		int du = CASA_U + 1 - Math.abs(u), dv = Math.min(v - (CASA_V0 - 1), CASA_V1 + 1 - v), d = Math.min(du, dv);
		if (d < 0) {
			return;
		}
		tiled(c, ALTO + 1, d + 1, dv <= du == versoX(), COPPI, TUFO);
	}

	/** The shed of the vehicles: four bays open on the ground, benches and shelves along the back. {@code u} is counted outwards. */
	private void rimessa(int u, int v, Column c) {
		if (u < LATO_U0 || u > LATO_U1 || v < LATO_V0 || v > LATO_V1) {
			falda(u, v, c, false);
			return;
		}
		boolean front = u == LATO_U0, back = u == LATO_U1, end = v == LATO_V0 || v == LATO_V1, wall = front || back || end;
		c.set(0, BATTUTO);
		if (wall) {
			parete(c, STUCCO, v == LATO_V0 ? 0 : v == LATO_V1 ? 2 : front ? 3 : 1, 1, BASSO - 1, y -> "calce");
			boolean post = end || front && v % 5 == 2;
			if (post && (front || back)) {
				c.fill(1, BASSO - 1, CEMENTO);
			} else if (front) {
				c.clear(1, 4).set(5, LAMIERA);
			} else if (back && v % 5 == 0) {
				c.set(4, "trapani_mafia:finestra_ferro[facing=" + zona.lato(3) + "]");
			}
		} else if (v % 5 == 2) {
			c.set(BASSO - 1, TRAVE);
		} else if (v % 5 == 0 && (u == 23 || u == 27)) {
			c.set(BASSO - 1, "minecraft:light[level=13]");
		}
		falda(u, v, c, wall);
	}

	/** The mess and the gymnasium, under one roof: {@code u} is counted outwards. */
	private void mensa(int u, int v, Column c) {
		if (u < LATO_U0 || u > LATO_U1 || v < LATO_V0 || v > LATO_V1) {
			falda(u, v, c, false);
			return;
		}
		boolean front = u == LATO_U0, back = u == LATO_U1, end = v == LATO_V0 || v == LATO_V1, wall = front || back || end;
		c.set(0, v < 22 ? GRES : v == 22 ? CEMENTO : "minecraft:birch_planks");
		if (wall) {
			boolean corner = (front || back) && end, stove = back && v < 22; // tiles behind the kitchen
			c.set(1, ZOCCOLO).fill(2, BASSO - 1, corner ? PIETRA : STUCCO);
			if (!corner) {
				parete(c, STUCCO, v == LATO_V0 ? 0 : v == LATO_V1 ? 2 : front ? 1 : 3, 1, BASSO - 1, y -> stove && y <= 3 ? "piastrelle" : y == 1 ? "banda" : "calce");
			}
			if (front && (v == 17 || v == 27)) {
				porta(c, 1, 3);
			}
			if (back && (v == 24 || v == 27 || v == 30)) { // high, over the wall bars
				c.set(4, "trapani_mafia:finestra_ferro[facing=" + zona.lato(1) + "]");
			}
		} else {
			c.set(BASSO, u % 4 == 2 && v % 4 == 3 ? LUCE : TETTO);
			if (v == 22) {
				for (int y = 1; y < BASSO; y++) {
					String[] f = {"calce", "calce", "calce", "calce"};
					f[zona.way(0)] = f[zona.way(2)] = y == 1 ? "banda" : "calce";
					c.set(y, tramezzo(f));
				}
			}
		}
		falda(u, v, c, wall);
	}

	/** The two slopes of sheet metal over a low building, half a block a block, their ridge along the building. */
	private void falda(int u, int v, Column c, boolean wall) {
		int d = Math.min(u - (LATO_U0 - 1), LATO_U1 + 1 - u);
		if (d < 0 || v < LATO_V0 - 1 || v > LATO_V1 + 1) {
			return;
		}
		int whole = (d + 1) / 2, y = BASSO;
		boolean gable = wall && (v == LATO_V0 || v == LATO_V1);
		if (gable) {
			c.fill(y, y + whole - 1, STUCCO);
		} else if (whole > 0) {
			c.set(y + whole - 1, c.get(y + whole - 1) == null || c.get(y + whole - 1).equals(AIR) ? LAMIERA : c.get(y + whole - 1));
		}
		if ((d + 1) % 2 != 0) {
			c.set(y + whole, LAMIERA + "_lastra[type=bottom]");
		} else if (gable) {
			c.set(y + whole - 1, LAMIERA);
		}
	}

	/** A stone pine: the bare trunk, the umbrella of needles. */
	private static void pino(int du, int dv, int high, int x, int z, Column c) {
		double far = Math.hypot(du, dv);
		if (far > 3.4) {
			return;
		}
		if (du == 0 && dv == 0) {
			c.fill(1, high - 1, "minecraft:spruce_log[axis=y]");
		}
		String needles = "trapani_mafia:foglie_pino[persistent=true]";
		int torn = hash(x, z, 28) % 5;
		if (far <= 3.3 && far >= (du == 0 && dv == 0 ? 9 : 0.5) && !(far > 2.6 && torn == 0)) {
			c.set(high - 1, needles);
		}
		if (far <= 2.7) {
			c.set(high, needles);
		}
		if (far <= 1.5) {
			c.set(high + 1, needles);
		}
	}

	// ------------------------------------------------------------------ what stands in it

	/** A piece so many blocks wide and high, looking towards a side of the gate: 0 in, 1 right, 2 out, 3 left. Its first part is on the left of who looks at it. */
	private ZonaMilitare metti(String id, int u, int y, int v, int turn, int wide, int high) {
		cose.put(id, zona.x(u, v), y, zona.z(u, v), zona.lato(turn), wide, high);
		return this;
	}

	private ZonaMilitare metti(String id, int u, int v, int turn) {
		return metti(id, u, 1, v, turn, 1, 1);
	}

	private void posto(int u, int v, int turn) {
		cose.post(zona.x(u, v), zona.z(u, v), zona.lato(turn));
	}

	private void aspetta(int u, int v, int turn) {
		cose.waits(zona.x(u, v), zona.z(u, v), zona.lato(turn));
	}

	/** A pair of windows, one over the other where there are two floors; {@code u}, {@code v} its cell on the left of who looks at it from outside. */
	private void finestra(int u, int v, int turn, boolean twoFloors) {
		metti("finestra_caserma", u, 2, v, turn, 2, 3);
		if (twoFloors) {
			metti("finestra_caserma", u, PIANO + 2, v, turn, 2, 3);
		}
	}

	private void letto(int u, int y, int v, int turn) {
		// two deep: its second cell is towards who gets into it
		int du = turn == 1 ? 1 : turn == 3 ? -1 : 0, dv = turn == 0 ? 1 : turn == 2 ? -1 : 0;
		for (int k = 0; k < 4; k++) {
			cose.block(zona.x(u + du * (k & 1), v + dv * (k & 1)), y + k / 2, zona.z(u + du * (k & 1), v + dv * (k & 1)), "trapani_mafia:letto_castello[facing=" + zona.lato(turn) + ",part=" + k + "]");
		}
	}

	private void arreda() {
		// -- the gate: the box, the bar, the plaques, the leaf that slides
		metti("garitta", 5, 1, 3, 2, 1, 3).metti("sbarra_caserma", 3, 1, 2, 2, 8, 1).metti("targa_guardia", 9, 2, -1, 2, 3, 1);
		if (zona.tipo() == ZoneMilitari.Tipo.REGGIMENTO) {
			metti("targa_reggimento", -6, 2, -1, 2, 3, 1);
		}
		// the leaf that slides comes and goes with the hours (forze/Cancelli)
		posto(5, 2, 2);
		// -- the guardhouse
		finestra(10, GUARDIA_V0, 2, false);
		metti("banco_piantone", 11, 1, 7, 3, 2, 1).metti("cassetta_chiavi", 13, 2, 9, 3, 1, 1).metti("panca_attesa", 8, 1, 9, 2, 2, 1).metti("carta_geografica", 10, 3, 9, 2, 1, 1).metti("estintore", 7, 6, 1).metti("sedia_ufficio", 12, 7, 3).metti("orologio_parete", 13, 3, 6, 3, 1, 1);
		posto(12, 6, 3);
		aspetta(8, 7, 1);
		// -- the ground: the pole, the lamps, the stone
		metti("asta_bandiera", 0, 1, ASTA_V, 2, 1, 9).metti("stele_caduti", -12, 1, 33, 2, 2, 3).metti("fioriera", -11, 33, 2).metti("fioriera", -14, 33, 2);
		for (int side : new int[] {-1, 1}) {
			metti("lampione_moderno", 18 * side, 1, 13, side < 0 ? 1 : 3, 1, 8).metti("lampione_moderno", 18 * side, 1, 31, side < 0 ? 1 : 3, 1, 8).metti("panchina_villa", 7 * side + (side < 0 ? 0 : 1), 1, 34, 2, 2, 1);
		}
		// -- the strip to train on
		metti("sbarra_trazioni", -26, 1, 7, 2, 3, 3).metti("muro_percorso", -21, 1, 8, 2, 2, 1).metti("trave_percorso", -18, 1, 7, 2, 2, 1).metti("sacchi_percorso", -15, 8, 2).metti("sacchi_percorso", -14, 7, 2).metti("cestino_rifiuti", -12, 10, 2);
		// -- the windows of the two floors
		for (int f : FINESTRE) {
			for (int side : new int[] {-1, 1}) {
				int right = side < 0 ? -f : f + 1; // the cell with the larger u
				finestra(right, CASA_V0, 2, true);
				finestra(right - 1, CASA_V1, 0, true);
			}
		}
		for (int v : new int[] {40, 44}) {
			finestra(CASA_U, v + 1, 1, true);
			finestra(-CASA_U, v, 3, true);
		}
		metti("finestra_caserma", 4, PIANO + 2, CASA_V0, 2, 2, 3).metti("finestra_caserma", -3, PIANO + 2, CASA_V0, 2, 2, 3);
		metti("bandiere_facciata", 0, PIANO + 4, CASA_V0 - 1, 2, 1, 1);
		// -- the hall
		metti("bacheca_bandi", -4, 2, 40, 1, 2, 2).metti("panca_attesa", 4, 1, 39, 3, 2, 1).metti("vetrina_storica", -4, 1, 44, 1, 2, 2).metti("bandiere_ufficio", 4, 1, 45, 3, 1, 2).metti("estintore", 4, 43, 3).metti("zerbino", 0, 38, 2);
		// -- the classroom
		metti("lavagna_scuola", -17, 2, 43, 1, 2, 1).metti("carta_geografica", -17, 2, 46, 1, 1, 1).metti("carta_geografica", -17, 2, 39, 1, 1, 1).metti("scrivania_ufficio", -15, 1, 43, 1, 2, 1).metti("sedia_ufficio", -16, 43, 1);
		for (int v : new int[] {39, 41, 44, 46}) {
			for (int u : new int[] {-12, -10, -8}) {
				metti("banco_scuola", u, v, 3); // towards the blackboard
			}
		}
		posto(-16, 42, 1);
		// -- the office where one brings a form
		metti("scrivania_ufficio", 10, 1, 43, 3, 2, 1).metti("sedia_ufficio", 11, 43, 3).metti("scrivania_ufficio", 10, 1, 46, 3, 2, 1).metti("sedia_ufficio", 11, 46, 3).metti("sedia_moderna", 8, 43, 1).metti("sedia_moderna", 8, 46, 1)
				.metti("schedario", 17, 46, 3).metti("schedario", 17, 47, 3).metti("schedario", 17, 45, 3).metti("libreria_noce", 17, 1, 39, 3, 1, 2).metti("fotocopiatrice", 14, 47, 2).metti("bacheca_bandi", 13, 2, 38, 0, 2, 2).metti("pianta_salotto", 6, 47, 2)
				.metti("pila_pratiche", 17, 43, 3);
		posto(11, 42, 3);
		aspetta(8, 42, 1);
		// -- upstairs: the beds with a locker each, the office of who commands, the washing
		int y = PIANO + 1;
		for (int v : new int[] {38, 40, 45, 47}) {
			letto(-17, y, v, 1);
			letto(-8, y, v, 3);
		}
		for (int v : new int[] {38, 40, 45}) {
			metti("armadietti_caserma", -6, y, v, 3, 2, 2);
		}
		metti("scrivania_ufficio", 9, y, 40, 0, 2, 1).metti("sedia_ufficio", 9, y, 39, 0, 1, 1).metti("sedia_moderna", 8, y, 42, 2, 1, 1).metti("sedia_moderna", 10, y, 42, 2, 1, 1).metti("bandiere_ufficio", 11, y, 38, 0, 1, 2).metti("libreria_noce", 11, y, 46, 3, 1, 2)
				.metti("libreria_noce", 11, y, 47, 3, 1, 2).metti("quadro_erice", 6, y + 1, 45, 1, 1, 1).metti("tappetino", 9, y, 44, 2, 1, 1);
		for (int k = 0; k < 3; k++) {
			metti("lavabo", 13, y, 39 + k, 1, 1, 1).metti("specchio_bagno", 13, y + 1, 39 + k, 1, 1, 1).metti("doccia", new int[] {13, 14, 17}[k], y, 47, 2, 1, 2);
		}
		metti("wc", 17, y, 38, 3, 1, 1).metti("wc", 17, y, 42, 3, 1, 1);
		// -- the shed: benches, shelves, tyres along the back wall
		for (int b = 0; b < BAIE.length; b++) {
			int v = BAIE[b];
			metti(b % 2 == 0 ? "banco_lavoro" : "rastrelliera_gomme", -28, 1, v + 1, 1, 2, b % 2 == 0 ? 1 : 2).metti(b % 2 == 0 ? "scaffale_attrezzi" : "casse_magazzino", -28, 1, v + 2, 1, 1, b % 2 == 0 ? 2 : 1).metti("casse_magazzino", -28, v + 3, 1);
			if (b > 0) {
				for (int k = 0; k < 4; k++) {
					metti("scorrevole_verde", -19, 1 + k, v - 1, 1, 1, 1);
				}
			}
		}
		metti("pannello_attrezzi", -28, 3, 14, 1, 1, 1).metti("fusto_olio", -21, 1, 13, 1, 1, 2).metti("estintore_muro", -28, 2, 17, 1, 1, 2);
		posto(-26, 14, 3);
		// -- the mess: three tables, the counter; the gymnasium
		for (int v : new int[] {14, 16, 19}) {
			metti("tavolo_lungo", 24, 1, v, 0, 2, 1).metti("tavolo_lungo", 22, 1, v, 0, 2, 1);
			for (int u = 22; u <= 25; u++) {
				metti("sedia_moderna", u, v == 16 ? 17 : v - 1, v == 16 ? 2 : 0);
			}
		}
		for (int k = 0; k < 6; k++) {
			String what = k == 1 ? "lavello" : k == 3 || k == 4 ? "fornelli" : "piano";
			metti("cucina_" + what + "_bianca", 28, 14 + k, 3).metti(k == 3 || k == 4 ? "cucina_cappa_bianca" : "cucina_pensile_bianca", 28, 3, 14 + k, 3, 1, 1);
		}
		metti("frigorifero", 28, 1, 21, 3, 1, 2).metti("distributore_acqua", 21, 21, 2).metti("televisore", 24, 3, 13, 0, 1, 1).metti("cestino_rifiuti", 21, 13, 1);
		finestra(LATO_U0, 14, 3, false);
		finestra(LATO_U0, 19, 3, false);
		finestra(LATO_U0, 24, 3, false);
		finestra(LATO_U0, 29, 3, false);
		posto(27, 17, 3);
		metti("spalliera_palestra", 28, 1, 28, 3, 2, 2).metti("spalliera_palestra", 28, 1, 26, 3, 2, 2).metti("tappeto_palestra", 25, 1, 28, 0, 2, 1).metti("tappeto_palestra", 25, 1, 25, 0, 2, 1).metti("tappeto_palestra", 22, 1, 25, 0, 2, 1).metti("sacco_boxe", 22, 30, 2)
				.metti("cyclette", 27, 31, 2).metti("cyclette", 25, 31, 2);
		posto(23, 28, 1);
	}
}
