package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.Polygon2;
import it.trapanimafia.world.city.ZoneMilitari;
import it.trapanimafia.world.city.ZoneMilitari.Zona;

import java.util.List;

/**
 * The training ground of Terrequiete (phase 28 [FA-23, FA-41…FA-47]): a place that is on no map, in the fields between two country roads, where the vehicles of the regiment are driven and looked after and where one aims at a sheet of
 * paper. Nothing in it comes from a real one: a gate, a shed with six bays, a workshop with its pit, a low building with a classroom, a ring of asphalt round a piece of earth with its humps, a short range with a bank of earth behind
 * the targets, a longer one for what is aimed from a vehicle, an olive grove the farmers still look after. Pure.
 * <p>
 * As the yards ({@link ZonaMilitare}) it is planned from its gate: {@code u} blocks to the right of who goes in, {@code v} blocks beyond the gate.
 */
public final class CampoManovra extends Monument {
	private static final String ASFALTO = "trapani_mafia:asfalto", CEMENTO = "trapani_mafia:cemento_vista", ZOCCOLO = "trapani_mafia:bugnato_liscio", STUCCO = "trapani_mafia:intonaco_paglierino", PASSO = "trapani_mafia:marciapiede",
			BATTUTO = "trapani_mafia:battuto", FONDO_CEMENTO = "trapani_mafia:pavimento_cemento", GRES = "trapani_mafia:pavimento_gres", GRANIGLIA = "trapani_mafia:pavimento_graniglia", LUCE = "trapani_mafia:solaio_lampada", TETTO = "trapani_mafia:solaio",
			LAMIERA = "trapani_mafia:lamiera_verde", TRAVE = "trapani_mafia:acciaio_blu", SIEPE = "trapani_mafia:siepe", ERBA = "minecraft:grass_block", TERRA = "trapani_mafia:terra_bruna", SMOSSA = "minecraft:coarse_dirt", SOTTO = "minecraft:dirt",
			CHIARORE = "minecraft:light[level=13]";
	/** How far it goes to each side of the gate, from which row to which, inside its fence. */
	public static final int SINISTRA = 107, DESTRA = 47, INIZIO = 3, FONDO = 227;
	/** The strip along the fence where the ground goes back to what it is by nature; in front, where the buildings are, it is narrower. */
	private static final int LEMBO = 7, LEMBO_DAVANTI = 3;
	/** The open ground of asphalt before the shed. */
	public static final int PIAZZALE_U0 = -80, PIAZZALE_U1 = 18, PIAZZALE_V0 = 19, PIAZZALE_V1 = 47;
	/** The shed: from its left wall to its right one, its back and its open front; the middle of each bay, seven blocks one from the other; the row a vehicle stands in. */
	public static final int RIMESSA_U0 = -60, RIMESSA_U1 = -18, RIMESSA_V0 = 7, RIMESSA_V1 = 18, BAIA_V = 13;
	public static final double[] BAIE = {-56, -49, -42, -35, -28, -21};
	private static final int BASSO = 6;
	/** The workshop, its door, the pit under what is being mended. */
	public static final int OFFICINA_U0 = -80, OFFICINA_U1 = -63, OFFICINA_V0 = 7, OFFICINA_V1 = 25, FOSSA_U0 = -73, FOSSA_U1 = -72, FOSSA_V0 = 11, FOSSA_V1 = 19;
	/** The low building on the right: who keeps the gate, the classroom, where one is given what one learns with, the first aid. */
	public static final int CASA_U0 = 8, CASA_U1 = 34, CASA_V0 = 7, CASA_V1 = 17, SOFFITTO = 5;
	/** The ring: its middle, half its length and half its width along its middle line, how round its corners are, half its breadth. */
	public static final double ANELLO_U = -52, ANELLO_V = 93, ANELLO_HU = 43, ANELLO_HV = 38, ANELLO_R = 16, ANELLO_META = 3.6;
	/** The humps of the earth inside the ring: {u, v, how wide, how high}; and the dip, from a corner to the other. */
	static final int[][] DOSSI = {{-78, 74, 10, 3}, {-62, 104, 12, 4}, {-34, 76, 9, 2}, {-26, 106, 10, 3}, {-83, 114, 8, 2}, {-44, 119, 7, 2}};
	static final int[] AVVALLAMENTO = {-70, 88, -48, 91}, GRADONE = {-36, 90, -29, 95};
	/** The short range: the lanes, five blocks one from the other, from the left cell of the first bench; the row of the benches; those of the near and of the far targets; the foot of the bank behind them. */
	public static final int CORSIE = 6, CORSIA_U = 13, CORSIA_PASSO = 5, LINEA_V = 61, VICINI_V = 86, LONTANI_V = 111;
	/** The pole of the red flag. */
	public static final int BANDIERA_U = 28, BANDIERA_V = 51;
	private static final int TIRO_U0 = 11, TIRO_U1 = 40, ARGINE_V0 = 117, ARGINE_V1 = 129;
	/** The long range, for what is aimed from a vehicle: where one stops, the rows of the targets, the bank that closes it. */
	public static final int[] PIAZZOLE = {-84, -52, -20}, BERSAGLI_V = {172, 186, 200};
	public static final int PIAZZOLA_V0 = 137, PIAZZOLA_V1 = 146;
	public static final int BANCO_V0 = 206, BANCO_V1 = 220;
	/** The terrace of who has come to see, over the bank between the long range and the olives. */
	public static final int TERRAZZA_U0 = 7, TERRAZZA_U1 = 12, TERRAZZA_V0 = 146, TERRAZZA_V1 = 168, TERRAZZA_ALTA = 4;
	/** The pit one throws a piece of wood into (phase 29 [AR-38]): the middle of each of the three holes, farther and farther; where one throws from; how far the sand goes round a hole. */
	public static final int[][] BUCHE = {{30, 31}, {35, 37}, {31, 43}};
	public static final int LANCIO_U = 33, LANCIO_V = 21, SABBIA = 3;
	private static final int[][] OLIVI = {{19, 150}, {27, 146}, {35, 152}, {20, 162}, {29, 160}, {37, 165}, {18, 175}, {26, 173}, {34, 178}, {21, 187}, {30, 186}, {37, 191}, {17, 198}, {26, 200}, {34, 203}, {22, 211}, {31, 213}};

	private final Zona zona;
	private final Mobilia cose = new Mobilia();
	private final int recintoSinistra, recintoDestra;
	/** The level it stands on, asked the first time a column is wanted. */
	private volatile int livello = Integer.MIN_VALUE;

	private CampoManovra(Zona zona, Polygon2 outline) {
		super(terreno(zona));
		this.zona = zona;
		recintoSinistra = ZonaMilitare.recinto(zona, outline, -9);
		recintoDestra = ZonaMilitare.recinto(zona, outline, 9);
		arreda();
	}

	/** Those of a dataset that have their gate in it. */
	static void add(CityData data, List<Monument> list) {
		for (ZoneMilitari.Contorno c : ZoneMilitari.contorni(data)) {
			Zona z = c.zona();
			if (z.aperta() && z.tipo() == ZoneMilitari.Tipo.ADDESTRAMENTO && c.forma().contains(z.x(0, 8) * 10.0 + 5, z.z(0, 8) * 10.0 + 5)) {
				list.add(new CampoManovra(z, c.forma()));
			}
		}
	}

	private static Polygon2 terreno(Zona o) {
		int xa = o.x(-SINISTRA, -4), za = o.z(-SINISTRA, -4), xb = o.x(DESTRA, FONDO), zb = o.z(DESTRA, FONDO);
		int x0 = Math.min(xa, xb) * 10, x1 = (Math.max(xa, xb) + 1) * 10, z0 = Math.min(za, zb) * 10, z1 = (Math.max(za, zb) + 1) * 10;
		return new Polygon2(new int[][] {{x0, x1, x1, x0}}, new int[][] {{z0, z0, z1, z1}});
	}

	/** That of a zone, or null. */
	public static CampoManovra di(Zona zona) {
		CityRepository.Loaded l = zona == null || !zona.aperta() ? null : CityRepository.at(zona.varco()[0], zona.varco()[1]);
		if (l != null) {
			for (Monument m : all(l.data())) {
				if (m instanceof CampoManovra mine && mine.zona.id().equals(zona.id())) {
					return mine;
				}
			}
		}
		return null;
	}

	public Zona zona() {
		return zona;
	}

	@Override
	public String name() {
		return "campo_" + zona.id();
	}

	@Override
	public String title() {
		return zona.nome();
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
		int u = zona.u(x, z), v = zona.v(x, z);
		return u >= -SINISTRA && u <= DESTRA && v <= FONDO && (v >= INIZIO || v >= 2 && Math.abs(u) <= 9);
	}

	// ------------------------------------------------------------------ the ground

	/** How far a point is from the middle line of the ring: less than nothing inside it. */
	public static double anello(double u, double v) {
		double a = Math.abs(u - ANELLO_U) - (ANELLO_HU - ANELLO_R), b = Math.abs(v - ANELLO_V) - (ANELLO_HV - ANELLO_R);
		return Math.hypot(Math.max(a, 0), Math.max(b, 0)) + Math.min(Math.max(a, b), 0) - ANELLO_R;
	}

	/** Whether a column is on the asphalt of the ring. */
	public static boolean pista(int u, int v) {
		return Math.abs(anello(u, v)) <= ANELLO_META;
	}

	/** Whether a column is of the piece of earth the tracked one goes on. */
	public static boolean sterrato(int u, int v) {
		return anello(u, v) < -ANELLO_META - 1;
	}

	private static int argine(int from, int to, int high, int w) {
		return Math.clamp(Math.min(w - from + 1, to - w + 1), 0, high);
	}

	/** How high the ground made by hand is over the level of the gate, the strip along the fence left out. */
	public static int quota(int u, int v) {
		if (sterrato(u, v)) {
			double most = 0;
			for (int[] d : DOSSI) {
				double far = Math.hypot(u - d[0], v - d[1]) / d[2];
				most = Math.max(most, far >= 1 ? 0 : d[3] * (1 - far * far));
			}
			if (most > 0.5) {
				return (int) Math.round(most);
			}
			if (u >= AVVALLAMENTO[0] && u <= AVVALLAMENTO[2] && v >= AVVALLAMENTO[1] && v <= AVVALLAMENTO[3]) {
				return -1;
			}
			return u >= GRADONE[0] && u <= GRADONE[2] && v >= GRADONE[1] && v <= GRADONE[3] ? 1 : 0;
		}
		// the short range: the bank behind the targets, the two along its sides
		if (v >= 62 && v <= ARGINE_V1 && u >= 7 && u <= 44) {
			int back = argine(ARGINE_V0, ARGINE_V1, 6, v), left = argine(7, 10, 2, u), right = argine(41, 47, 3, u);
			return Math.max(back, v <= 116 ? Math.max(left, right) : Math.max(left, right));
		}
		// the long one: the bank at its end, that between it and the olives, the one along the fence
		if (v >= 140 && u <= 6) {
			return Math.max(argine(BANCO_V0, BANCO_V1, 7, v), v >= 144 ? Math.max(argine(2, 6, 3, u), argine(-SINISTRA, -100, 3, u)) : 0);
		}
		if (buca(u, v) <= 1) {
			return -1;
		}
		if (terrazza(u, v)) {
			return TERRAZZA_ALTA;
		}
		if (u > TERRAZZA_U1 && u <= TERRAZZA_U1 + 4 && v >= 155 && v <= 159) {
			return TERRAZZA_ALTA - (u - TERRAZZA_U1); // the steps up to it, one block each: half a block at a time, see scalini
		}
		return 0;
	}

	/** How far a column is from the middle of the nearest hole, by the longer of the two ways. */
	private static int buca(int u, int v) {
		int near = Integer.MAX_VALUE;
		for (int[] b : BUCHE) {
			near = Math.min(near, Math.max(Math.abs(u - b[0]), Math.abs(v - b[1])));
		}
		return near;
	}

	private static boolean terrazza(int u, int v) {
		return u >= TERRAZZA_U0 && u <= TERRAZZA_U1 && v >= TERRAZZA_V0 && v <= TERRAZZA_V1;
	}

	/** The level of the ground of a column, over that of the gate: what is made by hand, and near the fence little by little what is there by nature. */
	int alto(int x, int z) {
		int u = zona.u(x, z), v = zona.v(x, z), made = quota(u, v);
		int side = Math.min(u + SINISTRA, Math.min(DESTRA - u, FONDO - v)), front = v - INIZIO;
		double t = Math.min(side / (double) LEMBO, Math.abs(u) <= 9 ? 1 : front / (double) LEMBO_DAVANTI);
		if (t >= 1) {
			return made;
		}
		if (livello == Integer.MIN_VALUE) {
			livello = CityTerrain.streetY(zona.varco()[0], zona.varco()[1]);
		}
		return (int) Math.round(made * t + (terrain(x, z) - livello) * (1 - Math.max(0, t)));
	}

	// ------------------------------------------------------------------ the plan

	@Override
	protected void column(int x, int z, Column c) {
		int u = zona.u(x, z), v = zona.v(x, z);
		if (u < -SINISTRA || u > DESTRA || v > FONDO || v < -4) {
			return;
		}
		if (v < INIZIO) {
			if (Math.abs(u) <= 9) {
				ZonaMilitare.cancello(u, v, recintoSinistra, recintoDestra, c);
				cose.column(x, z, c);
			}
			return;
		}
		int h = alto(x, z);
		c.own();
		if (h > 0) {
			c.fill(0, h - 1, SOTTO);
		} else if (h < 0) {
			c.clear(h + 1, 0);
		}
		c.clear(h + 1, h + 16);
		suolo(u, v, h, x, z, c);
		if (u >= RIMESSA_U0 - 1 && u <= RIMESSA_U1 + 1 && v >= RIMESSA_V0 - 1 && v <= RIMESSA_V1 + 1) {
			rimessa(u, v, c);
		} else if (u >= OFFICINA_U0 - 1 && u <= OFFICINA_U1 + 1 && v >= OFFICINA_V0 - 1 && v <= OFFICINA_V1 + 1) {
			officina(u, v, c);
		} else if (u >= CASA_U0 && u <= CASA_U1 && v >= CASA_V0 && v <= CASA_V1) {
			casa(u, v, c);
		} else if (u >= TIRO_U0 && u <= TIRO_U1 + 1 && v >= 57 && v <= 63) {
			tettoia(u, v, c);
		} else if (u > TERRAZZA_U1 && u <= TERRAZZA_U1 + 4 && v >= 155 && v <= 159) {
			c.set(h, stairs(CEMENTO, zona.lato(3), false)); // up towards the terrace
		}
		for (int[] o : OLIVI) {
			olivo(u - o[0], v - o[1], h, x, z, c);
		}
		cose.column(x, z, c);
	}

	private boolean versoX() {
		return zona.verso() % 2 == 1;
	}

	/** A white line on the ground, along the rows ({@code ahead}) or across them. */
	private String riga(boolean ahead) {
		return "trapani_mafia:riga_campo[facing=" + (ahead == versoX() ? "north" : "east") + "]";
	}

	/** What one walks and drives on. */
	private void suolo(int u, int v, int h, int x, int z, Column c) {
		int rough = hash(x, z, 281) % 9;
		double ring = anello(u, v);
		if (v < PIAZZALE_V0 && Math.abs(u) <= 4 && v < 20) {
			c.set(h, Math.abs(u) <= 3 ? ASFALTO : PASSO);
		} else if (v >= PIAZZALE_V0 && v <= PIAZZALE_V1 && u >= (v <= OFFICINA_V1 ? OFFICINA_U1 + 1 : PIAZZALE_U0) && u <= PIAZZALE_U1) {
			c.set(h, ASFALTO);
			piazzale(u, v, h, c);
		} else if (Math.abs(ring) <= ANELLO_META) {
			c.set(h, ASFALTO);
			boolean straight = Math.abs(u - ANELLO_U) < ANELLO_HU - ANELLO_R || Math.abs(v - ANELLO_V) < ANELLO_HV - ANELLO_R, along = Math.abs(v - ANELLO_V) > ANELLO_HV - 5 && Math.abs(u - ANELLO_U) < ANELLO_HU - ANELLO_R;
			if (straight && Math.abs(ring) < 0.5 && Math.floorMod(along ? u : v, 6) < 3) {
				c.set(h + 1, riga(!along));
			}
		} else if (v > PIAZZALE_V1 && v < 53 && u >= -56 && u <= -48) {
			c.set(h, ASFALTO); // from the open ground to the ring
		} else if (v > 130 && v <= PIAZZOLA_V1 && piazzola(u) != 0) {
			c.set(h, v < PIAZZOLA_V0 ? ASFALTO : FONDO_CEMENTO);
			if (v == PIAZZOLA_V1) {
				c.set(h + 1, riga(false));
			}
		} else if (buca(u, v) <= SABBIA) {
			c.set(h, "minecraft:sand");
		} else if (u >= 24 && u <= LANCIO_U + 4 && (v == 20 || v == LANCIO_V)) {
			c.set(h, BATTUTO); // from the way to the place one throws from
		} else if (sterrato(u, v)) {
			boolean step = u >= GRADONE[0] && u <= GRADONE[2] && v >= GRADONE[1] && v <= GRADONE[3];
			c.set(h, step ? CEMENTO : rough < 2 ? SMOSSA : rough == 2 && ring > -12 ? ERBA : TERRA);
		} else if (Math.abs(ring) <= ANELLO_META + 1) {
			c.set(h, SMOSSA);
		} else if (u >= TIRO_U0 - 1 && u <= TIRO_U1 + 1 && v >= 54 && v <= 61) {
			c.set(h, FONDO_CEMENTO);
		} else if (u >= -1 && u <= 1 && v > PIAZZALE_V1 && v <= 157 || u >= 0 && u <= TERRAZZA_U1 + 6 && v >= 134 && v <= 136 || u >= TERRAZZA_U1 + 5 && u <= TERRAZZA_U1 + 7 && v >= 134 && v <= 159) {
			c.set(h, v > 136 && u < 8 ? h == 0 && u >= -1 && v < 140 ? BATTUTO : ERBA : BATTUTO); // the way on foot, to the terrace
		} else if (v > PIAZZALE_V1 && v < 54 && u >= 1 && u <= 24 && v >= 50 && v <= 52 || u >= 22 && u <= 24 && v > CASA_V1 && v < 54) {
			c.set(h, BATTUTO); // that to the short range
		} else if (terrazza(u, v)) {
			c.fill(0, h, CEMENTO);
			boolean edge = u == TERRAZZA_U0 || v == TERRAZZA_V0 || v == TERRAZZA_V1 || u == TERRAZZA_U1 && (v < 155 || v > 159);
			if (edge) {
				boolean front = u == TERRAZZA_U0 || u == TERRAZZA_U1, end = v == TERRAZZA_V0 || v == TERRAZZA_V1;
				boolean[] on = new boolean[4];
				if (front) {
					on[zona.way(0)] = v != TERRAZZA_V1 && !(u == TERRAZZA_U1 && v == 154);
					on[zona.way(2)] = v != TERRAZZA_V0 && !(u == TERRAZZA_U1 && v == 160);
				}
				if (end) {
					on[zona.way(1)] = u != TERRAZZA_U1;
					on[zona.way(3)] = u != TERRAZZA_U0;
				}
				c.set(h + 1, "trapani_mafia:recinto_militare[north=" + on[0] + ",east=" + on[1] + ",south=" + on[2] + ",west=" + on[3] + ",pilastro=" + (Math.floorMod(u + v, 3) == 0 || front && end) + "]");
			}
		} else if (h > 1 && (v >= ARGINE_V0 && v <= ARGINE_V1 && u >= 7 || v >= BANCO_V0 && v <= BANCO_V1 && u <= 6)) {
			boolean face = v <= (u >= 7 ? ARGINE_V0 + 5 : BANCO_V0 + 6);
			c.set(h, face ? rough < 3 ? SMOSSA : TERRA : ERBA); // the side one aims at is bare
		} else {
			c.set(h, rough == 0 && v > 60 ? SMOSSA : ERBA);
			if (rough >= 7 && h >= 0 && hash(z, x, 28) % 4 != 0 && !vicinoCase(u, v)) {
				c.set(h + 1, v > 140 && rough == 8 && hash(x, z, 7) % 7 == 0 ? "minecraft:poppy" : "minecraft:short_grass");
			}
		}
		// the hedge behind the buildings
		if (v == 5 && (u >= OFFICINA_U0 && u <= -12 || u >= 12 && u <= CASA_U1 + 2)) {
			c.set(h, ERBA).set(h + 1, SIEPE);
		}
	}

	/** Where the grass is kept short: near what is built, and all along the lanes of the short range, that one may see the sheets. */
	private static boolean vicinoCase(int u, int v) {
		return u >= TIRO_U0 - 1 && u <= TIRO_U1 + 1 && v < ARGINE_V0 || v <= 19 || u <= OFFICINA_U1 + 1 && v <= OFFICINA_V1 + 1 || u >= TIRO_U0 - 2 && v < 66;
	}

	/** The place to aim from a column is of, from 1, or nothing. */
	private static int piazzola(int u) {
		for (int k = 0; k < PIAZZOLE.length; k++) {
			if (Math.abs(u - PIAZZOLE[k]) <= 4) {
				return k + 1;
			}
		}
		return 0;
	}

	/** The painted places before the shed and along the far side; the pole of the flag in its square of grass. */
	private void piazzale(int u, int v, int h, Column c) {
		int far = Math.max(Math.abs(u), Math.abs(v - ZonaMilitare.ASTA_V));
		if (far <= 2) {
			c.set(h, ERBA);
			if (far == 2) {
				c.set(h + 1, SIEPE);
			} else if (far == 1) {
				c.set(h + 1, (u + v & 1) == 0 ? "minecraft:poppy" : "minecraft:azure_bluet");
			}
		} else if (v >= 40 && v <= 46 && Math.floorMod(u + 80, 6) == 0 && (u <= -62 || u >= -42 && u <= -6)) {
			c.set(h + 1, riga(true));
		}
	}

	/** Two slopes of sheet metal, half a block a block: {@code d} how far from the edge of the roof. */
	private static void falda(int d, Column c, boolean gable) {
		if (d < 0) {
			return;
		}
		int whole = (d + 1) / 2, y = BASSO;
		if (gable) {
			c.fill(y, y + whole - 1, STUCCO);
		} else if (whole > 0) {
			c.set(y + whole - 1, LAMIERA);
		}
		if ((d + 1) % 2 != 0) {
			c.set(y + whole, LAMIERA + "_lastra[type=bottom]");
		} else if (gable) {
			c.set(y + whole - 1, LAMIERA);
		}
	}

	/** The shed: six bays open towards the ground, their posts and their beams. */
	private void rimessa(int u, int v, Column c) {
		boolean in = u >= RIMESSA_U0 && u <= RIMESSA_U1 && v >= RIMESSA_V0 && v <= RIMESSA_V1, post = Math.floorMod(u - RIMESSA_U0, 7) == 0;
		int d = Math.min(v - (RIMESSA_V0 - 1), RIMESSA_V1 + 1 - v);
		boolean end = in && (u == RIMESSA_U0 || u == RIMESSA_U1);
		if (in) {
			c.set(0, FONDO_CEMENTO);
			if (v == RIMESSA_V0 || end) {
				parete(c, STUCCO, v == RIMESSA_V0 ? 0 : u == RIMESSA_U0 ? 1 : 3, 1, BASSO - 1, y -> "calce");
				if (v == RIMESSA_V0 && !end && Math.floorMod(u - RIMESSA_U0, 7) == 3) {
					c.set(4, "trapani_mafia:finestra_ferro[facing=" + zona.lato(2) + "]");
				}
			}
			if (post && (v == RIMESSA_V1 || v == RIMESSA_V0)) {
				c.fill(1, BASSO - 1, CEMENTO);
			} else if (v == RIMESSA_V1) {
				c.clear(1, BASSO - 2).set(BASSO - 1, LAMIERA);
			} else if (post && !end) {
				c.set(BASSO - 1, TRAVE);
			} else if (Math.floorMod(u - RIMESSA_U0, 7) == 3 && (v == 10 || v == 15)) {
				c.set(BASSO - 1, CHIARORE);
			}
			if (Math.floorMod(u - RIMESSA_U0, 7) == 0 && !end && v > RIMESSA_V0 && v < RIMESSA_V1) {
				c.set(1, riga(true)); // between a place and the next
			}
		}
		falda(d, c, end);
	}

	/** The workshop: closed on three sides, with a pit to work under a vehicle, and the way down to it. */
	private void officina(int u, int v, Column c) {
		boolean in = u >= OFFICINA_U0 && u <= OFFICINA_U1 && v >= OFFICINA_V0 && v <= OFFICINA_V1;
		int d = Math.min(u - (OFFICINA_U0 - 1), OFFICINA_U1 + 1 - u);
		boolean side = u == OFFICINA_U0 || u == OFFICINA_U1, end = v == OFFICINA_V0 || v == OFFICINA_V1;
		if (in) {
			c.set(0, FONDO_CEMENTO);
			if (side || end) {
				parete(c, STUCCO, v == OFFICINA_V0 ? 0 : v == OFFICINA_V1 ? 2 : u == OFFICINA_U0 ? 1 : 3, 1, BASSO - 1, y -> "calce");
				if (side && end) {
					c.fill(1, BASSO - 1, CEMENTO);
				}
				if (v == OFFICINA_V1 && u >= FOSSA_U0 - 3 && u <= FOSSA_U1 + 3) {
					c.set(0, FONDO_CEMENTO).clear(1, BASSO - 2).set(BASSO - 1, LAMIERA);
				} else if (side && (v == 11 || v == 16 || v == 21)) {
					c.set(4, "trapani_mafia:finestra_ferro[facing=" + zona.lato(u < -70 ? 3 : 1) + "]");
				}
				if (u == OFFICINA_U1 && v == 23) {
					porta(c, 1);
				}
			} else if (u >= FOSSA_U0 && u <= FOSSA_U1 && v >= FOSSA_V0 && v <= FOSSA_V1 + 2) {
				// two blocks deep, the steps at the end towards the door
				int k = v - FOSSA_V1;
				c.clear(k == 2 ? 1 : k == 1 ? 0 : -1, 0);
				if (k <= 0) {
					c.set(-2, FONDO_CEMENTO);
				} else {
					c.set(k == 1 ? -1 : 0, stairs(CEMENTO, zona.lato(0), false));
				}
			} else if (u >= FOSSA_U0 - 1 && u <= FOSSA_U1 + 1 && v >= FOSSA_V0 - 1 && v <= FOSSA_V1 + 2) {
				c.fill(-2, -1, CEMENTO).set(0, "minecraft:yellow_concrete"); // its edge, that one sees it
			}
			if (!side && !end && (v == 12 || v == 19) && (u == -77 || u == -68)) {
				c.set(BASSO - 1, CHIARORE);
			}
		}
		if (v >= OFFICINA_V0 - 1 && v <= OFFICINA_V1 + 1) {
			falda(d, c, in && end);
		}
	}

	/** A wall between two heights, rusticated at its foot, with the face that looks inside dressed. */
	private void parete(Column c, String wall, int turn, int from, int to, java.util.function.IntFunction<String> finish) {
		for (int y = from; y <= to; y++) {
			c.set(y, vestito(y == 1 ? ZOCCOLO : wall, finish.apply(y), zona.way(turn)));
		}
	}

	/** What the rooms of the low building wear: the washable band, tiles in the first aid. */
	private static String veste(int u, int y) {
		return u > 30 && y <= 2 ? "piastrelle" : y == 1 ? "banda" : "calce";
	}

	private void porta(Column c, int turn) {
		String leaf = "trapani_mafia:porta_verde[facing=" + zona.lato(turn) + ",hinge=left,open=false,half=";
		c.set(1, leaf + "lower]").set(2, leaf + "upper]");
	}

	/** The low building with its flat roof: the guard at the gate, the classroom, the store of what one learns with, the first aid. */
	private void casa(int u, int v, Column c) {
		boolean wall = u == CASA_U0 || u == CASA_U1 || v == CASA_V0 || v == CASA_V1, corner = (u == CASA_U0 || u == CASA_U1) && (v == CASA_V0 || v == CASA_V1);
		boolean inner = !wall && (u == 14 || u == 24 || u == 30);
		c.set(0, wall ? CEMENTO : u < 14 || u > 30 ? GRES : GRANIGLIA);
		if (wall) {
			c.set(1, ZOCCOLO).fill(2, 4, corner ? PIETRA : OCRA);
			if (!corner) {
				parete(c, OCRA, v == CASA_V0 ? 0 : v == CASA_V1 ? 2 : u == CASA_U0 ? 1 : 3, 1, 4, y -> veste(u, y));
			}
			if (v == CASA_V1 && (u == 19 || u == 32)) {
				porta(c, 0);
			}
			if (u == CASA_U0 && v == 14) {
				porta(c, 3);
			}
		} else if (inner) {
			for (int y = 1; y <= 4; y++) {
				String[] f = {"calce", "calce", "calce", "calce"};
				f[zona.way(1)] = veste(u + 1, y);
				f[zona.way(3)] = veste(u - 1, y);
				c.set(y, tramezzo(f));
			}
			if (v == 15 && u != 30) {
				String leaf = "trapani_mafia:porta_interna_noce[facing=" + zona.lato(1) + ",hinge=left,open=false,half=";
				c.set(1, leaf + "lower]").set(2, leaf + "upper]");
			}
		}
		c.set(SOFFITTO, wall ? PIETRA : u % 4 == 3 && v % 4 == 0 ? LUCE : TETTO).set(SOFFITTO + 1, wall ? "trapani_mafia:copertina" : "trapani_mafia:terrazza_guaina_lastra[type=bottom]");
	}

	/** The roof over the benches of the short range, on its posts, with the number of each lane under its edge. */
	private void tettoia(int u, int v, Column c) {
		boolean post = Math.floorMod(u - TIRO_U0, CORSIA_PASSO) == 0 && u <= TIRO_U1 + 1;
		if (post && (v == 57 || v == 62)) {
			c.fill(1, 3, "minecraft:dark_oak_fence");
		}
		c.set(4, v == 57 || v == 63 ? LAMIERA + "_lastra[type=bottom]" : v == 60 ? LAMIERA : LAMIERA + "_lastra[type=" + (v == 58 || v == 62 ? "bottom" : "top") + "]");
	}

	/** An olive: a short trunk, a wide low crown with some holes in it. */
	private static void olivo(int du, int dv, int h, int x, int z, Column c) {
		double far = Math.hypot(du, dv);
		if (far > 2.9) {
			return;
		}
		if (du == 0 && dv == 0) {
			c.set(h, SMOSSA).fill(h + 1, h + 3, "minecraft:oak_log[axis=y]");
		}
		String leaves = "trapani_mafia:foglie_olivo[persistent=true]";
		int torn = hash(x, z, 91) % 6;
		if (far > 0.5 && far <= 2.9 && torn != 0) {
			c.set(h + 3, leaves);
		}
		if (far <= 2.3 && !(far > 1.5 && torn == 1)) {
			c.set(h + 4, leaves);
		}
		if (far <= 1.1) {
			c.set(h + 5, leaves);
		}
		if (far > 1.5 && far <= 2.3 && torn == 3) {
			c.set(h + 2, leaves);
		}
	}

	// ------------------------------------------------------------------ what stands in it

	private CampoManovra metti(String id, int u, int y, int v, int turn, int wide, int high) {
		cose.put(id, zona.x(u, v), y, zona.z(u, v), zona.lato(turn), wide, high);
		return this;
	}

	private CampoManovra metti(String id, int u, int v, int turn) {
		return metti(id, u, 1, v, turn, 1, 1);
	}

	private void arreda() {
		// -- the gate, as those of the yards
		metti("garitta", 5, 1, 3, 2, 1, 3).metti("sbarra_caserma", 3, 1, 2, 2, 8, 1).metti("targa_terrequiete", 9, 2, -1, 2, 3, 1);
		// the leaf that slides comes and goes with the hours (forze/Cancelli)
		// -- the open ground
		metti("asta_bandiera", 0, 1, ZonaMilitare.ASTA_V, 2, 1, 9);
		for (int[] at : new int[][] {{-61, 20, 1}, {-14, 20, 1}, {17, 46, 3}, {-79, 46, 1}}) {
			metti("lampione_moderno", at[0], 1, at[1], at[2], 1, 8);
		}
		metti("panchina_villa", 12, 1, 20, 0, 2, 1).metti("cestino_rifiuti", 15, 20, 0).metti("fioriera", 10, 20, 0).metti("cartello_poligono", 20, 1, 48, 2, 1, 2).metti("cartello_poligono", -2, 1, 133, 2, 1, 2).metti("cartello_poligono", -92, 1, 137, 2, 1, 2);
		// -- the shed
		for (int b = 0; b < BAIE.length; b++) {
			int u = (int) BAIE[b];
			metti(b % 3 == 0 ? "scaffale_attrezzi" : b % 3 == 1 ? "rastrelliera_gomme" : "casse_magazzino", u + 2, 1, RIMESSA_V0 + 1, 0, b % 3 == 1 ? 2 : 1, b % 3 == 2 ? 1 : 2);
		}
		metti("estintore_muro", RIMESSA_U0 + 1, 2, 12, 1, 1, 2);
		// -- the workshop
		metti("banco_lavoro", OFFICINA_U0 + 1, 1, 12, 1, 2, 1).metti("pannello_attrezzi", OFFICINA_U0 + 1, 2, 12, 1, 1, 1).metti("banco_lavoro", OFFICINA_U0 + 1, 1, 15, 1, 2, 1).metti("scaffale_attrezzi", OFFICINA_U0 + 1, 1, 17, 1, 1, 2).metti("scaffale_attrezzi", OFFICINA_U0 + 1, 1, 18, 1, 1, 2)
				.metti("rastrelliera_gomme", OFFICINA_U0 + 2, 1, OFFICINA_V0 + 1, 0, 2, 2).metti("rastrelliera_gomme", OFFICINA_U0 + 4, 1, OFFICINA_V0 + 1, 0, 2, 2).metti("fusto_olio", -70, 1, OFFICINA_V0 + 1, 0, 1, 2).metti("fusto_olio", -69, 1, OFFICINA_V0 + 1, 0, 1, 2)
				.metti("carrello_attrezzi", -69, 14, 3).metti("cric_carrello", -69, 20, 3).metti("pila_gomme", OFFICINA_U1 - 1, 9, 3).metti("pila_gomme", OFFICINA_U1 - 1, 10, 3).metti("estintore_muro", OFFICINA_U1 - 1, 2, 13, 3, 1, 2).metti("orologio_parete", -74, 4, OFFICINA_V0 + 1, 0, 1, 1)
				.metti("cassetta_soccorso", OFFICINA_U1 - 1, 2, 19, 3, 1, 2);
		// -- the low building: the guard
		metti("finestra_caserma", CASA_U0, 2, 10, 3, 2, 3).metti("banco_piantone", 9, 1, 10, 3, 2, 1).metti("sedia_ufficio", 10, 10, 3).metti("cassetta_chiavi", 11, 2, 8, 0, 1, 1).metti("panca_attesa", 11, 1, 16, 2, 2, 1).metti("carta_geografica", 13, 3, 11, 3, 1, 1).metti("estintore", 13, 13, 3);
		// the classroom
		metti("finestra_caserma", 17, 2, CASA_V0, 2, 2, 3).metti("finestra_caserma", 22, 2, CASA_V0, 2, 2, 3).metti("finestra_caserma", 16, 2, CASA_V1, 0, 2, 3).metti("finestra_caserma", 21, 2, CASA_V1, 0, 2, 3);
		metti("lavagna_scuola", 23, 2, 12, 3, 2, 1).metti("carta_geografica", 23, 2, 10, 3, 1, 1).metti("scrivania_ufficio", 21, 1, 12, 3, 2, 1).metti("sedia_ufficio", 22, 12, 3).metti("regole_poligono", 15, 2, 11, 1, 2, 2);
		for (int v : new int[] {9, 11, 13}) {
			for (int u : new int[] {17, 19}) {
				metti("banco_scuola", u, v, 1); // towards the blackboard
			}
		}
		// the store, with its counter towards the range
		metti("sportello", 26, 1, CASA_V1, 0, 2, 2).metti("armadio_didattico", 27, 1, 8, 0, 2, 2).metti("armadietti_caserma", 25, 1, 8, 0, 2, 2).metti("banco_lavoro", 29, 1, 11, 3, 2, 1).metti("scaffale_attrezzi", 29, 1, 14, 3, 1, 2);
		// the first aid and the washing
		metti("lavabo", 33, 1, 9, 3, 1, 1).metti("specchio_bagno", 33, 2, 9, 3, 1, 1).metti("wc", 33, 1, 11, 3, 1, 1).metti("cassetta_soccorso", 31, 2, 13, 1, 1, 2).metti("panca_attesa", 33, 1, 14, 3, 2, 1).metti("finestra_ferro", 32, 3, CASA_V0, 2, 1, 1);
		// -- the short range
		for (int k = 0; k < CORSIE; k++) {
			int u = CORSIA_U + CORSIA_PASSO * k;
			metti("banco_tiro", u, 1, LINEA_V, 0, 2, 1).metti("numero_corsia_" + (k + 1), u, 3, 62, 2, 1, 1).metti("sedia_moderna", u + 1, 60, 0);
			metti("bersaglio_carta", u, 1, VICINI_V, 2, 1, 2).metti("bersaglio_carta", u + 1, 1, LONTANI_V, 2, 1, 2);
		}
		metti("asta_bandiera", BANDIERA_U, 1, BANDIERA_V, 2, 1, 9); // for the red one
		metti("regole_poligono", 22, 1, 55, 2, 2, 2).metti("cassetta_soccorso", TIRO_U1, 1, 55, 2, 1, 2).metti("estintore", TIRO_U1 - 1, 55, 2);
		for (int k = 0; k <= CORSIE; k++) {
			metti("sacchi_sabbia", TIRO_U0 + CORSIA_PASSO * k, 63, 2);
		}
		// -- the pit: a row of sacks before who throws, a post at each corner of the sand, how much a throw is worth, the rack of the helmets; the rules of the paint by the range
		metti("riparo_sacchi", LANCIO_U + 1, 1, LANCIO_V + 1, 2, 2, 1).metti("cartello_lancio", LANCIO_U + 6, 1, LANCIO_V + 1, 2, 2, 2).metti("rastrelliera_elmetti", 29, 1, 19, 0, 2, 2).metti("regole_vernice", 19, 1, 54, 2, 2, 2);
		for (int[] b : BUCHE) {
			for (int k = 0; k < 4; k++) {
				metti("paletto_buca", b[0] + (k % 2 == 0 ? -SABBIA : SABBIA), b[1] + (k < 2 ? -SABBIA : SABBIA), 2);
			}
		}
		// -- along the ring: tyres where one could go off it, cones in the far stretch
		for (int k = 0; k < 8; k++) {
			double a = Math.PI / 4 + Math.PI / 2 * (k / 2), far = ANELLO_R + (k % 2 == 0 ? 5.2 : -5.2);
			int u = (int) Math.round(ANELLO_U + Math.signum(Math.cos(a)) * (ANELLO_HU - ANELLO_R) + far * Math.cos(a)), v = (int) Math.round(ANELLO_V + Math.signum(Math.sin(a)) * (ANELLO_HV - ANELLO_R) + far * Math.sin(a));
			metti("gomme_dipinte", u, v, Math.cos(a) > 0 ? 1 : 3).metti("gomme_dipinte", u + (Math.cos(a) > 0 ? -2 : 2), v + (Math.sin(a) > 0 ? 2 : -2), Math.cos(a) > 0 ? 1 : 3);
		}
		for (int k = 0; k < 6; k++) {
			metti("cono_stradale", -77 + 10 * k, (int) (ANELLO_V + ANELLO_HV) + (k % 2 == 0 ? -1 : 1), 2);
		}
		metti("torre_faro_campo", -52, 1, 135, 2, 1, 4).metti("transenna", -70, 1, 138, 2, 1, 1).metti("transenna", -36, 1, 138, 2, 1, 1);
		// -- the terrace
		for (int v : new int[] {149, 152, 161, 164}) {
			metti("panchina_villa", TERRAZZA_U1 - 1, TERRAZZA_ALTA + 1, v, 3, 2, 1);
		}
	}
}
