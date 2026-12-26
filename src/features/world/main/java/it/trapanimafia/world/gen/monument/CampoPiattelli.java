package it.trapanimafia.world.gen.monument;

import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.TerreniNostri;
import it.trapanimafia.world.city.TerreniNostri.Terreno;
import it.trapanimafia.world.city.TerreniNostri.Uso;

import java.util.List;

/**
 * The field where one shoots at clays (phase 29 [AR-15]): an invented club in the country, far from every house. Gravel to leave the car on, a low white house with a tiled roof and a veranda, long tables under the olives, five plates in a
 * row, a trench of concrete before them with its three machines, and then nothing but grass as far as the dry-stone wall. The ground is that of the fields; only what is walked on is made level. Pure.
 */
public final class CampoPiattelli extends LuogoNostro {
	private static final String MURO = BIANCO, LEGNO = "minecraft:stripped_spruce_log[axis=y]", CANNE = "minecraft:bamboo_mosaic_slab[type=bottom]", STECCATO = "minecraft:oak_fence";
	/** The gravel, the house with its veranda, the ceiling. */
	private static final int PIAZZALE_U = 26, PIAZZALE_V0 = 2, PIAZZALE_V1 = 16;
	public static final int CASA_U0 = 10, CASA_U1 = 30, CASA_V0 = 20, CASA_V1 = 29, VERANDA_V = 33;
	/** The doors: towards the gravel, towards the veranda (their left leaf). */
	private static final int INGRESSO_U = 14, USCITA_U = 18, BAGNO_U = 25, BAGNO_V = 25;
	/** The desk and who sits at it. */
	public static final int[] BANCO = {13, 25}, SEGRETERIA = {13, 26};
	/** The five plates and their row; the trench, its machines; the rail behind which one waits. */
	public static final int[] PEDANE_U = {-8, -4, 0, 4, 8}, MACCHINE_U = {-3, 0, 3};
	public static final int PEDANE_V = 41, FOSSA_V0 = 56, FOSSA_V1 = 59, MACCHINE_V = 57, STACCIONATA_V = 36;
	/** Where the ground is made level, and over how many blocks it goes back to what it is. */
	private static final int PIANO_U0 = -32, PIANO_U1 = 34, PIANO_V1 = 63, SFUMA = 9;
	private static final int[][] OLIVI = {{-10, 22}, {-20, 21}, {-28, 27}, {-13, 31}, {-24, 33}, {6, 24}, {35, 18}, {36, 28}, {-38, 14}, {42, 40}, {-44, 36}};

	/** The level it stands on, asked the first time a column is wanted. */
	private volatile int livello = Integer.MIN_VALUE;

	private CampoPiattelli(Terreno terreno) {
		super(terreno);
		arreda();
	}

	static void add(CityData data, List<Monument> list) {
		for (Terreno one : TerreniNostri.tutti()) {
			if (one.uso() == Uso.PIATTELLI && data.inRegion(one.telaio().gateX(), one.telaio().gateZ())) {
				list.add(new CampoPiattelli(one));
			}
		}
	}

	// ------------------------------------------------------------------ the ground

	/** How high the ground is over that of the entrance: nothing where it has been made level, and beyond it little by little what is there by nature. */
	private int alto(int u, int v, int x, int z) {
		int du = Math.max(Math.max(PIANO_U0 - u, u - PIANO_U1), 0), dv = Math.max(v - PIANO_V1, 0);
		double k = Math.min(1, Math.hypot(du, dv) / SFUMA);
		if (k <= 0) {
			return 0;
		}
		if (livello == Integer.MIN_VALUE) {
			int[] e = entrance();
			livello = CityTerrain.streetY(e[0], e[1]);
		}
		return (int) Math.round((terrain(x, z) - livello) * k);
	}

	private static boolean fossa(int u, int v) {
		return Math.abs(u) <= 6 && v >= FOSSA_V0 && v <= FOSSA_V1;
	}

	@Override
	protected void pianta(int u, int v, int x, int z, Column c) {
		int h = alto(u, v, x, z);
		c.own();
		c.fill(Math.min(0, h), h - 1, SOTTO).clear(h + 1, h + 12);
		if (h < 0) {
			c.clear(h + 1, 0);
		}
		if (u >= CASA_U0 - 1 && u <= CASA_U1 + 1 && v >= CASA_V0 - 1 && v <= VERANDA_V + 1) {
			casa(u, v, c);
		} else if (fossa(u, v)) {
			fossa(u, v, c);
		} else {
			campo(u, v, h, x, z, c);
		}
		for (int[] o : OLIVI) {
			olivo(u - o[0], v - o[1], h, x, z, c);
		}
	}

	private void campo(int u, int v, int h, int x, int z, Column c) {
		int a = Math.abs(u), rough = hash(x, z, 295) % 11;
		c.set(h, ERBA);
		if (v == 0) {
			if (a <= TerreniNostri.MEZZO_VIALE) {
				c.set(h, BATTUTO);
			} else if (a == 4) {
				c.fill(h, h + 2, TUFO).set(h + 3, "trapani_mafia:copertina");
			} else {
				c.set(h + 1, "trapani_mafia:muro_secco");
			}
			return;
		}
		if (a == terreno.sinistra() || v == terreno.fondo()) {
			c.set(h + 1, "trapani_mafia:muro_secco");
			return;
		}
		if (a == terreno.sinistra() - 1 && v >= 40 && (v - 40) % 28 == 0 || v == terreno.fondo() - 1 && (u + 42) % 28 == 0) { // the signs that whoever walks in the country knows, looking out over the wall
			String sign = "trapani_mafia:cartello_tiro_volo[facing=" + t.lato(v == terreno.fondo() - 1 ? 0 : u < 0 ? 3 : 1) + ",part=";
			c.set(h + 1, sign + "0]").set(h + 2, sign + "1]");
			return;
		}
		if (a <= PIAZZALE_U && v >= PIAZZALE_V0 && v <= PIAZZALE_V1 || a <= 3 && v < PIAZZALE_V0) {
			c.set(h, rough < 2 ? "minecraft:gravel" : BATTUTO);
			if (v == PIAZZALE_V0 && a > 4 && (a - 5) % 4 == 0) {
				c.set(h + 1, "minecraft:stripped_oak_log[axis=" + (lungoX() ? "z" : "x") + "]"); // where a car stops
			}
		} else if (a <= 1 && v > PIAZZALE_V1 && v < PEDANE_V - 1 || v >= VERANDA_V + 2 && v <= VERANDA_V + 3 && u > 0 && u <= CASA_U1) {
			c.set(h, BATTUTO);
		} else if (a <= 10 && v >= PEDANE_V - 1 && v <= PEDANE_V + 1) {
			c.set(h, FONDO_CEMENTO);
		} else if (v == STACCIONATA_V && a >= 2 && a <= 14) {
			boolean x1 = !lungoX();
			c.set(h + 1, STECCATO + "[" + (x1 ? "east=" + (u != -2 && u != 14) + ",west=" + (u != 2 && u != -14) : "north=" + side(u, t.verso() == 3) + ",south=" + side(u, t.verso() != 3)) + "]");
		} else if (rough >= 9 && (v < 38 || a > 14 && v > 60)) {
			c.set(h + 1, rough == 10 && hash(x, z, 7) % 5 == 0 ? "minecraft:poppy" : "minecraft:short_grass");
		} else if (rough == 0 && v > 60) {
			c.set(h, SMOSSA);
		}
	}

	/** Whether the rail goes on to the right, or to the left, of a post. */
	private static boolean side(int u, boolean right) {
		return right ? u != -2 && u != 14 : u != 2 && u != -14;
	}

	/** The trench: its floor a block down, its front wall and its roof just over the grass, open towards the field. */
	private void fossa(int u, int v, Column c) {
		boolean wall = Math.abs(u) == 6 || v == FOSSA_V0;
		c.set(-2, FONDO_CEMENTO);
		if (wall) {
			c.fill(-1, 1, CEMENTO);
		} else {
			c.clear(-1, 1);
			if (v == FOSSA_V1) {
				c.set(-1, FONDO_CEMENTO); // the step one gets in by
			}
		}
		if (v <= MACCHINE_V) {
			c.set(2, slab(CEMENTO, false));
			if (!wall) {
				c.set(1, AIR);
			}
		}
	}

	private static String veste(int u, int v, int y) {
		return u > BAGNO_U && v < BAGNO_V && y <= 3 ? "piastrelle" : y == 1 ? "banda" : "calce";
	}

	private void casa(int u, int v, Column c) {
		boolean in = u >= CASA_U0 && u <= CASA_U1 && v >= CASA_V0 && v <= CASA_V1, side = u == CASA_U0 || u == CASA_U1, end = v == CASA_V0 || v == CASA_V1, porch = v > CASA_V1 && v <= VERANDA_V && u >= CASA_U0 && u <= CASA_U1;
		int eave = Math.min(v - (CASA_V0 - 1), CASA_V1 + 1 - v) + 1;
		c.set(0, in ? side || end ? CEMENTO : COTTO : porch ? COTTO : ERBA);
		if (in && (side || end)) {
			if (side && end) {
				c.set(1, ZOCCOLO).fill(2, 4, PIETRA);
			} else {
				parete(c, MURO, v == CASA_V0 ? 0 : v == CASA_V1 ? 2 : u == CASA_U0 ? 1 : 3, y -> veste(u, v, y));
				if (v == CASA_V0 && (u == INGRESSO_U || u == INGRESSO_U + 1)) {
					porta(c, "porta_verde", 2, u == INGRESSO_U ? "right" : "left");
				} else if (v == CASA_V1 && (u == USCITA_U || u == USCITA_U + 1)) {
					porta(c, "porta_verde", 0, u == USCITA_U ? "left" : "right");
				} else if (v == CASA_V1 && u >= 22 && u <= 27) {
					c.set(2, VETRO).set(3, VETRO);
				}
			}
		} else if (in && (u == BAGNO_U && v < BAGNO_V || v == BAGNO_V && u >= BAGNO_U)) {
			for (int y = 1; y <= 4; y++) {
				String[] f = {"calce", "calce", "calce", "calce"};
				f[t.way(0)] = veste(u, v + 1, y);
				f[t.way(1)] = veste(u + 1, v, y);
				f[t.way(2)] = veste(u, v - 1, y);
				f[t.way(3)] = veste(u - 1, v, y);
				c.set(y, tramezzo(f));
			}
			if (u == 27) {
				porta(c, "porta_interna_noce", 0, "left");
			}
		}
		if (in && !side && !end) {
			c.set(5, Math.floorMod(u, 5) == 1 && (v == 23 || v == 27) ? LUCE : TETTO);
		} else if (in) {
			c.set(5, MURO);
		}
		if (v >= CASA_V0 - 1 && v <= CASA_V1 + 1) { // two slopes of round tiles, the gables white
			tiled(c, 5 + (in ? 0 : -1), in ? eave + 1 : 1, lungoX(), COPPI, in && !side ? TETTO : MURO);
		}
		if (v > CASA_V1 && u >= CASA_U0 && u <= CASA_U1 && v <= VERANDA_V + 1) { // the veranda: posts, a roof of canes
			if (v == VERANDA_V && (u - CASA_U0) % 5 == 0) {
				c.fill(1, 3, LEGNO);
			}
			if (v > CASA_V1 + 1) {
				c.set(4, CANNE);
			}
		}
	}

	// ------------------------------------------------------------------ what stands in it

	private void arreda() {
		metti("insegna_ventobasso", -8, 1, 1, 2, 3, 2);
		for (int u : new int[] {11, 19}) {
			metti("finestra_caserma", u + 1, 2, CASA_V0, 2, 2, 3);
		}
		metti("finestra_caserma", CASA_U1, 2, 27, 1, 2, 3).metti("finestra_ferro", 27, 3, CASA_V0, 2, 1, 1);
		// -- inside: the desk, the cups, the board, two tables
		metti("banco_piantone", BANCO[0], 1, BANCO[1], 2, 2, 1);
		cose.post(t.x(SEGRETERIA[0], SEGRETERIA[1]), t.z(SEGRETERIA[0], SEGRETERIA[1]), t.lato(2));
		cose.waits(t.x(13, 23), t.z(13, 23), t.lato(0));
		metti("bacheca_coppe", 11, 1, 24, 1, 2, 2).metti("tabellone_piattelli", 15, 1, 28, 2, 2, 2).metti("frigo_bibite", 23, 1, 24, 3, 1, 2).metti("distributore_automatico", 23, 1, 22, 3, 1, 2).metti("rastrelliera_cuffie", 21, 2, 28, 2, 1, 1).metti("orologio_parete", 17, 3, 21, 0, 1, 1)
				.metti("quadro_saline", 19, 2, 28, 2, 1, 1).metti("schedario", 11, 27, 1).metti("cassetta_soccorso", 24, 1, 26, 0, 1, 2).metti("estintore_muro", 29, 1, 26, 3, 1, 2);
		for (int[] at : new int[][] {{19, 23}, {26, 27}}) {
			metti("tavolo_noce", at[0], at[1], 2);
			sedia("sedia_impagliata", at[0] - 1, at[1], 1);
			sedia("sedia_impagliata", at[0] + 1, at[1], 3);
		}
		metti("wc", 29, 22, 3).metti("lavabo", 26, 22, 1).metti("specchio_bagno", 26, 2, 22, 1, 1, 1);
		// -- the veranda and the long tables under the olives
		for (int u : new int[] {13, 23, 28}) {
			metti("tavolo_noce", u, 31, 2);
			sedia("sedia_impagliata", u - 1, 31, 1);
			sedia("sedia_impagliata", u + 1, 31, 3);
		}
		for (int v : new int[] {25, 29}) {
			for (int u : new int[] {-22, -18}) {
				metti("tavolata_sagra", u, 1, v, 2, 2, 1);
				panca("panca_sagra", u, v + 1, 2, 2);
				panca("panca_sagra", u - 1, v - 1, 0, 2);
			}
		}
		metti("cestino_rifiuti", -14, 27, 2).metti("fioriera", 12, 19, 2).metti("fioriera", 17, 19, 2).metti("rastrelliera", 26, 1, 18, 2, 2, 1).metti("lampione_pastorale", -4, 1, 19, 2, 1, 6);
		// -- the line and the trench
		for (int k = 0; k < PEDANE_U.length; k++) {
			metti("pedana_tiro_" + (k + 1), PEDANE_U[k], PEDANE_V, 2);
		}
		for (int u : MACCHINE_U) {
			cose.put("macchina_piattelli", t.x(u, MACCHINE_V), -1, t.z(u, MACCHINE_V), t.lato(0), 1, 1);
		}
		metti("cassa_piattelli", 11, 39, 3).metti("cassa_piattelli", 11, 40, 3).metti("rastrelliera_fucili", 13, 1, 38, 3, 2, 1).metti("asta_bandiera", 15, 1, 35, 2, 1, 9).metti("regole_poligono", -12, 1, 37, 2, 2, 2).metti("cartello_tiro_volo", 5, 1, 1, 2, 1, 2);
		panca("panchina_villa", 6, 37, 0, 2);
		panca("panchina_villa", -9, 37, 0, 2);
		cose.post(t.x(2, 39), t.z(2, 39), t.lato(0));
	}

	@Override
	public Plaque plaque() {
		return !TrapaniConfig.armi() ? null : new Plaque(t.x(INGRESSO_U + 3, CASA_V0 - 1), 2, t.z(INGRESSO_U + 3, CASA_V0 - 1), t.lato(2));
	}
}
