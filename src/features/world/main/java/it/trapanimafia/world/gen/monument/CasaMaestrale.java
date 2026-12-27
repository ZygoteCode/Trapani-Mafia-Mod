package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.TerreniNostri;
import it.trapanimafia.world.city.TerreniNostri.Terreno;
import it.trapanimafia.world.city.TerreniNostri.Uso;

import java.util.List;

/**
 * The house in the country where one stays until one is well (phase 30 [DD-21]): invented, like the cooperative that runs it. A wall of dry stones with a gate that has no leaf; a yard; a low white house with a kitchen larger than all the
 * other rooms; behind it a long table under the canes and the bell that calls to it; a shed where old chairs are given a seat again; some rows of vegetables; a ring of chairs in the shade of a carob. The ground is level by itself. Pure.
 */
public final class CasaMaestrale extends LuogoNostro {
	private static final String MURO = BIANCO, LEGNO = "minecraft:stripped_spruce_log[axis=y]", ASSE = "minecraft:spruce_planks", TRONCO = "minecraft:oak_log[axis=y]", CHIOMA = "minecraft:dark_oak_leaves[persistent=true]";
	/** The house, its inner walls, the terrace behind it. */
	public static final int CASA_U0 = -12, CASA_U1 = 12, CASA_V0 = 20, CASA_V1 = 31, TERRAZZA_U0 = -12, TERRAZZA_U1 = 4, TERRAZZA_V = 38;
	private static final int CUCINA = -2, CAMERE = 4, BAGNO_V = 27, FRA_LE_CAMERE = 25;
	/** The doors: the left leaf of that of the house, of that towards the table; that of the kitchen, those of the rooms, of the washing. */
	public static final int INGRESSO_U = 1;
	private static final int USCITA_U = -7, PORTA_CUCINA_V = 25, PORTA_CAMERA_A = 23, PORTA_CAMERA_B = 26, PORTA_BAGNO_U = 2;
	/** The shed of the chairs. */
	public static final int BOTTEGA_U0 = -24, BOTTEGA_U1 = -15, BOTTEGA_V0 = 23, BOTTEGA_V1 = 30;
	/** The vegetables: the rows and how long they are. */
	public static final int ORTO_U0 = 9, ORTO_U1 = 23, ORTO_V0 = 38, ORTO_V1 = 54;
	private static final String[] ORTO = {"lattuga_3", "pomodori_4", "melanzane_4", "basilico_3", "zucchine_3", "aglio_3", "fave_3", "carciofi_4", "lattuga_4"};
	/** The ring: its middle, its eight chairs; the carob that shades it. */
	public static final int[] CERCHIO = {-14, 46}, CARRUBO = {-14, 52};
	public static final int[][] SEDIE = {{0, -3, 2}, {2, -2, 2}, {3, 0, 3}, {2, 2, 0}, {0, 3, 0}, {-2, 2, 0}, {-3, 0, 1}, {-2, -2, 2}};
	/** The long table under the canes, and who is at the head of it; the bell; the board of the turns. */
	public static final int[] TAVOLA = {-6, 35}, CAMPANA = {6, 34}, LAVAGNA = {-1, 22};
	private static final int[][] OLIVI = {{-19, 7}, {-11, 9}, {13, 7}, {21, 12}, {-22, 15}, {21, 26}, {19, 60}, {-3, 58}, {8, 61}, {-22, 61}, {-22, 38}, {-3, 45}};

	private CasaMaestrale(Terreno terreno) {
		super(terreno);
		arreda();
	}

	static void add(CityData data, List<Monument> list) {
		for (Terreno one : TerreniNostri.tutti()) {
			if (one.uso() == Uso.COMUNITA && data.inRegion(one.telaio().gateX(), one.telaio().gateZ())) {
				list.add(new CasaMaestrale(one));
			}
		}
	}

	/** It hurts nobody: it is there whatever is on and off. */
	@Override
	protected boolean acceso() {
		return true;
	}

	@Override
	protected void pianta(int u, int v, int x, int z, Column c) {
		c.own();
		c.set(0, ERBA).clear(1, 14);
		if (u >= CASA_U0 - 1 && u <= CASA_U1 + 1 && v >= CASA_V0 - 1 && v <= CASA_V1 + 1) {
			casa(u, v, c);
		} else if (u >= BOTTEGA_U0 && u <= BOTTEGA_U1 && v >= BOTTEGA_V0 && v <= BOTTEGA_V1) {
			bottega(u, v, c);
		} else {
			fuori(u, v, x, z, c);
		}
		for (int[] o : OLIVI) {
			olivo(u - o[0], v - o[1], 0, x, z, c);
		}
		carrubo(u - CARRUBO[0], v - CARRUBO[1], x, z, c);
	}

	/** A carob: a thick trunk, a crown as wide as a room, dark, high enough to sit under. */
	private static void carrubo(int du, int dv, int x, int z, Column c) {
		double far = Math.hypot(du, dv + 1.5);
		if (Math.abs(du) <= 0 && dv >= 0 && dv <= 1) {
			c.set(0, SMOSSA).fill(1, 4, TRONCO);
		}
		int torn = hash(x, z, 303) % 9;
		if (far <= 8.2 && torn != 0) {
			c.set(far > 7 ? 4 : 5, CHIOMA);
		}
		if (far <= 6.6 && torn != 1) {
			c.set(6, CHIOMA);
		}
		if (far <= 4.4) {
			c.set(7, CHIOMA);
		}
		if (far <= 2.2) {
			c.set(8, CHIOMA);
		}
	}

	// ------------------------------------------------------------------ outside

	private void fuori(int u, int v, int x, int z, Column c) {
		int a = Math.abs(u), rough = hash(x, z, 301) % 13;
		if (v == 0) {
			if (a <= TerreniNostri.MEZZO_VIALE) {
				c.set(0, BATTUTO); // nothing to shut
			} else if (a == 4) {
				c.fill(0, 2, TUFO).set(3, "trapani_mafia:copertina");
			} else {
				c.set(1, "trapani_mafia:muro_secco");
			}
			return;
		}
		if (a == terreno.sinistra() || v == terreno.fondo()) {
			c.set(1, "trapani_mafia:muro_secco");
			return;
		}
		boolean yard = a <= 13 && v >= 14 && v < CASA_V0 || u >= BOTTEGA_U0 && u < CASA_U0 && v >= 18 && v < BOTTEGA_V0, terrace = u >= TERRAZZA_U0 && u <= TERRAZZA_U1 && v > CASA_V1 && v <= TERRAZZA_V;
		if (terrace) {
			c.set(0, COTTO);
			boolean post = (v == TERRAZZA_V || v == CASA_V1 + 2) && (u - TERRAZZA_U0) % 4 == 0;
			if (post) { // a vine on two rows of poles
				c.set(1, "trapani_mafia:palo_pergola[facing=" + t.lato(0) + ",part=0]").set(2, "trapani_mafia:palo_pergola[facing=" + t.lato(0) + ",part=1]");
			}
			if (v > CASA_V1 + 1) {
				c.set(3, "trapani_mafia:" + (post ? "pergolato_palo" : "pergolato") + "[facing=" + t.lato(0) + "]");
			}
		} else if (yard || a <= 2 && v < 14) {
			c.set(0, rough < 2 ? "minecraft:gravel" : BATTUTO);
		} else if (u >= ORTO_U0 && u <= ORTO_U1 && v >= ORTO_V0 && v <= ORTO_V1) { // a row of plants, a row one walks in
			int row = (v - ORTO_V0) / 2;
			c.set(0, (v - ORTO_V0) % 2 == 0 ? TERRA : BATTUTO);
			if ((v - ORTO_V0) % 2 == 0 && u != 16) {
				c.set(1, "trapani_mafia:orto_" + ORTO[row] + "[facing=" + t.lato(0) + "]");
			}
		} else if (v > CASA_V1 && v <= 36 && u > TERRAZZA_U1 && u <= 16 && (v == 35 || v == 36) || u == 16 && v > 36 && v < ORTO_V0 || v == 42 && u > -10 && u < ORTO_U0 || u == 4 && v > TERRAZZA_V && v <= 42) {
			c.set(0, BATTUTO); // where one walks from the table to the rows, and to the chairs
		} else if (Math.hypot(u - CERCHIO[0], v - CERCHIO[1]) <= 4.6) {
			c.set(0, rough < 3 ? SMOSSA : BATTUTO);
		} else if (rough >= 10) {
			c.set(1, rough == 12 && hash(x, z, 7) % 3 == 0 ? "minecraft:poppy" : rough == 11 && hash(x, z, 9) % 4 == 0 ? "minecraft:oxeye_daisy" : "minecraft:short_grass");
		}
	}

	/** Three walls and a roof of tiles, open towards the yard: what is done there is seen by whoever comes in. */
	private void bottega(int u, int v, Column c) {
		boolean side = u == BOTTEGA_U0 || u == BOTTEGA_U1, back = v == BOTTEGA_V1;
		c.set(0, FONDO_CEMENTO);
		if (back || side) {
			if (v == BOTTEGA_V0) {
				c.fill(1, 3, LEGNO);
			} else {
				c.set(1, TUFO).fill(2, 3, MURO);
				if (back && (u == -21 || u == -18)) {
					c.set(2, VETRO);
				}
			}
			if (v > BOTTEGA_V0) {
				c.set(4, MURO);
			}
		}
		tiled(c, 4, 1 + (v - BOTTEGA_V0) / 2, lungoX(), COPPI, back || side ? MURO : ASSE);
	}

	// ------------------------------------------------------------------ the house

	private static String veste(int u, int v, int y) {
		boolean wet = u > CUCINA && u < CAMERE && v > BAGNO_V || u == CASA_U0 + 1 && v < 28;
		return wet && y <= 3 ? "piastrelle" : y == 1 ? "banda" : "calce";
	}

	/** A wall between two rooms, with its four faces. */
	private void fra(int u, int v, Column c) {
		for (int y = 1; y <= 4; y++) {
			String[] f = {"calce", "calce", "calce", "calce"};
			f[t.way(0)] = veste(u, v + 1, y);
			f[t.way(1)] = veste(u + 1, v, y);
			f[t.way(2)] = veste(u, v - 1, y);
			f[t.way(3)] = veste(u - 1, v, y);
			c.set(y, tramezzo(f));
		}
	}

	private void casa(int u, int v, Column c) {
		boolean in = u >= CASA_U0 && u <= CASA_U1 && v >= CASA_V0 && v <= CASA_V1, side = u == CASA_U0 || u == CASA_U1, end = v == CASA_V0 || v == CASA_V1;
		c.set(0, in ? side || end ? CEMENTO : u > CUCINA && u < CAMERE && v > BAGNO_V ? GRES : COTTO : v < CASA_V0 || v > CASA_V1 && u <= TERRAZZA_U1 ? COTTO : ERBA);
		if (in && (side || end)) {
			if (side && end) {
				c.set(1, ZOCCOLO).fill(2, 4, PIETRA);
			} else {
				parete(c, MURO, v == CASA_V0 ? 0 : v == CASA_V1 ? 2 : u == CASA_U0 ? 1 : 3, y -> veste(u + (u == CASA_U0 ? 1 : 0), v, y));
				if (v == CASA_V0 && (u == INGRESSO_U || u == INGRESSO_U + 1)) {
					porta(c, "porta_verde", 2, u == INGRESSO_U ? "right" : "left");
				} else if (v == CASA_V1 && (u == USCITA_U || u == USCITA_U + 1)) {
					porta(c, "porta_verde", 0, u == USCITA_U ? "left" : "right");
				} else if (v == CASA_V1 && (u == -10 || u == 8 || u == 9) || u == CASA_U0 && v == 28 || u == CASA_U1 && (v == 22 || v == 28)) {
					c.set(2, VETRO).set(3, VETRO);
				}
			}
		} else if (in && (u == CUCINA || u == CAMERE || v == BAGNO_V && u > CUCINA && u < CAMERE || v == FRA_LE_CAMERE && u > CAMERE)) {
			fra(u, v, c);
			if (u == CUCINA && v == PORTA_CUCINA_V) {
				porta(c, "porta_interna_noce", 3, "left");
			} else if (u == CAMERE && (v == PORTA_CAMERA_A || v == PORTA_CAMERA_B)) {
				porta(c, "porta_interna_noce", 1, "right");
			} else if (v == BAGNO_V && u == PORTA_BAGNO_U) {
				porta(c, "porta_interna_noce", 0, "left");
			}
		}
		if (in && !side && !end) {
			c.set(5, (u == -9 || u == -5) && (v == 23 || v == 27) || u == 1 && (v == 23 || v == 29) || u == 8 && (v == 22 || v == 28) ? LUCE : TETTO);
		} else if (in) {
			c.set(5, MURO);
		}
		int eave = Math.min(v - (CASA_V0 - 1), CASA_V1 + 1 - v) + 1; // two slopes of round tiles, the gables white
		tiled(c, 5 + (in ? 0 : -1), in ? eave + 1 : 1, lungoX(), COPPI, in && !side ? TETTO : MURO);
	}

	// ------------------------------------------------------------------ what stands in it

	private void letto(String colour, int u, int v) {
		for (int part = 0; part < 2; part++) { // its head against the wall behind
			cose.block(t.x(u, v + part), 1, t.z(u, v + part), "trapani_mafia:letto_singolo_" + colour + "[facing=" + t.lato(2) + ",part=" + part + "]");
		}
	}

	/** A lamp over the yard: its arm goes the way one looks. */
	private void lampione(int u, int v, int turn) {
		metti("lampione_pastorale", u, 1, v, turn + 2 & 3, 1, 6);
		int x = t.x(u, v), z = t.z(u, v), way = t.way(turn);
		cose.block(x + (way == 1 ? 1 : way == 3 ? -1 : 0), 6, z + (way == 2 ? 1 : way == 0 ? -1 : 0), "trapani_mafia:lampione_pastorale[facing=" + t.lato(turn + 2 & 3) + ",part=6]");
	}

	private void arreda() {
		metti("insegna_maestrale", -6, 1, 1, 2, 2, 2).metti("cassetta_postale", 5, 1, 2);
		lampione(-4, 13, 0);
		lampione(14, 34, 3);
		for (int u : new int[] {-9, -4, 8}) {
			metti("finestra_caserma", u + 1, 2, CASA_V0, 2, 2, 3);
		}
		for (int u : new int[] {-1, 4, -11, 11}) {
			metti("fioriera", u, CASA_V0 - 1, 2);
		}
		panca("panchina_villa", -6, CASA_V0 - 1, 2, 2);
		// -- the kitchen: everything along two walls, the table in the middle
		String[] counter = {"cucina_piano_muratura", "cucina_lavello_muratura", "cucina_piano_muratura", "cucina_fornelli_muratura", "cucina_piano_muratura"};
		for (int k = 0; k < counter.length; k++) {
			metti(counter[k], CASA_U0 + 1, 21 + k, 1);
			if (k % 2 == 0) {
				metti("cucina_pensile_muratura", CASA_U0 + 1, 2, 21 + k, 1, 1, 1);
			}
		}
		metti("frigorifero", CASA_U0 + 1, 1, 26, 1, 1, 2).metti("credenza_noce", CASA_U0 + 1, 1, 30, 1, 1, 2).metti("trecce_aglio", -10, 4, 21, 2, 1, 1).metti("cesta_pane", -8, 2, 24, 2, 1, 1);
		for (int u : new int[] {-5, -7}) {
			metti("tavolo_lungo", u, 1, 24, 2, 2, 1);
		}
		for (int u = -8; u <= -5; u++) {
			sedia("sedia_impagliata", u, 23, 0);
			sedia("sedia_impagliata", u, 25, 2);
		}
		metti("scaffale_tazze", CUCINA - 1, 2, 22, 3, 2, 1).metti("chitarra_sedia", CUCINA - 1, 1, 30, 2, 1, 2).metti("libreria_noce", CUCINA - 1, 1, 28, 3, 1, 2).metti("sedia_dondolo", -4, 1, 27, 3, 1, 2).metti("calendario", CUCINA - 1, 2, 24, 3, 1, 1)
				.metti("quadro_saline", -4, 2, 30, 2, 1, 1).metti("tavolo_carte", -5, 29, 2);
		// -- the hall: whose turn it is, a desk that is never shut
		metti("lavagna_turni", CUCINA + 1, 2, LAVAGNA[1], 1, 2, 2).metti("appendiabiti", 3, 2, 21, 3, 1, 1).metti("orologio_parete", 0, 3, BAGNO_V - 1, 2, 1, 1).metti("cassetta_soccorso", 3, 1, 25, 3, 1, 2).metti("scrivania_ufficio", 0, 1, 25, 2, 2, 1).metti("sedia_ufficio", -1, 26, 2);
		cose.post(t.x(-1, 26), t.z(-1, 26), t.lato(2));
		cose.waits(t.x(1, 23), t.z(1, 23), t.lato(0));
		metti("wc", -1, 30, 2).metti("lavabo", 3, 29, 3).metti("specchio_bagno", 3, 2, 29, 3, 1, 1).metti("doccia", 1, 1, 30, 2, 1, 2);
		// -- two rooms, three beds each
		String[] colours = {"verde", "azzurro", "rosa"};
		for (int k = 0; k < 3; k++) {
			letto(colours[k], 7 + 2 * k, 23);
			letto(colours[2 - k], 7 + 2 * k, 29);
			if (k > 0) {
				metti("comodino_noce", 6 + 2 * k, 24, 2).metti("comodino_noce", 6 + 2 * k, 30, 2);
			}
		}
		metti("armadio_noce", 5, 1, 21, 0, 1, 2).metti("armadio_noce", 5, 1, 30, 2, 1, 2).metti("foto_famiglia", 6, 2, 24, 2, 1, 1).metti("quadro_barca", 11, 2, 26, 0, 1, 1);
		// -- the long table, the bell
		for (int u : new int[] {-3, -5, -7}) {
			metti("tavolata_sagra", u, 1, TAVOLA[1], 2, 2, 1);
		}
		for (int k = 0; k < 3; k++) {
			panca("panca_sagra", -3 - 2 * k, TAVOLA[1] + 1, 2, 2);
			panca("panca_sagra", -8 + 2 * k, TAVOLA[1] - 1, 0, 2);
		}
		sedia("sedia_impagliata", -9, TAVOLA[1], 1);
		sedia("sedia_impagliata", -2, TAVOLA[1], 3);
		metti("campana_casa", CAMPANA[0], 1, CAMPANA[1], 2, 1, 2).metti("cassetta_ortaggi", 3, 33, 3);
		// -- the shed: chairs that have lost their seat, chairs that have it again
		metti("banco_impagliatore", -20, 1, 28, 2, 2, 1).metti("banco_impagliatore", -17, 1, 28, 2, 2, 1).metti("sedia_sfondata", -23, 25, 1).metti("sedia_sfondata", -23, 27, 0).metti("sedia_a_meta", -20, 26, 2).metti("sedia_a_meta", -17, 26, 2)
				.metti("balla_paglia", -23, 29, 2).metti("balla_paglia", -22, 29, 2).metti("sedia_sfondata", -16, 29, 3);
		sedia("sedia_impagliata", -16, 24, 3);
		sedia("sedia_impagliata", -16, 25, 3);
		cose.post(t.x(-19, 27), t.z(-19, 27), t.lato(0));
		// -- the rows
		metti("pozzo_podere", 7, 1, 40, 1, 1, 2).metti("compostiera", 24, 56, 2).metti("innaffiatoio", 8, 43, 1).metti("capanno_orto", 21, 1, 57, 2, 2, 2).metti("cassetta_ortaggi", 8, 47, 1);
		for (int part = 0; part < 2; part++) { // a barrow left where it was needed last
			cose.block(t.x(12, 57 - part), 1, t.z(12, 57 - part), "trapani_mafia:carriola_ferma[facing=" + t.lato(0) + ",part=" + part + "]");
		}
		// -- the ring
		for (int[] s : SEDIE) {
			sedia("sedia_impagliata", CERCHIO[0] + s[0], CERCHIO[1] + s[1], s[2]);
		}
		panca("panchina_villa", 10, 16, 3, 2);
	}

	@Override
	public Plaque plaque() {
		return new Plaque(t.x(INGRESSO_U + 2, CASA_V0 - 1), 2, t.z(INGRESSO_U + 2, CASA_V0 - 1), t.lato(2));
	}
}
