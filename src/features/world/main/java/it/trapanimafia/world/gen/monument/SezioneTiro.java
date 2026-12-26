package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.Telaio;
import it.trapanimafia.world.city.TerreniNostri;
import it.trapanimafia.world.city.TerreniNostri.Terreno;
import it.trapanimafia.world.city.TerreniNostri.Uso;

import java.util.List;

/**
 * The section where one learns to shoot at a sheet of paper (phase 29 [AR-8, AR-11, AR-13, AR-16]): an invented place in the fields beside via Citrolo, with no house near it. A yard with its olive trees; a low house of the nineteen sixties
 * with a hall and its desk, a classroom where the commission of the Region sits too, a room for the members, a store that stays shut; behind it six lanes under a roof, sunk between two banks of grass, with beams across them and a bank of
 * earth at their end, so that nothing and hardly any noise goes out. Pure.
 * <p>
 * It is planned from its gate ({@link Telaio}): {@code u} blocks to the right of who goes in, {@code v} blocks beyond the gate.
 */
public final class SezioneTiro extends Monument {
	private static final String ASFALTO = "trapani_mafia:asfalto", CEMENTO = "trapani_mafia:cemento_vista", ZOCCOLO = "trapani_mafia:bugnato_liscio", MURO = CREMA, PASSO = "trapani_mafia:marciapiede", FONDO_CEMENTO = "trapani_mafia:pavimento_cemento",
			GRES = "trapani_mafia:pavimento_gres", GRANIGLIA = "trapani_mafia:pavimento_graniglia", LUCE = "trapani_mafia:solaio_lampada", TETTO = "trapani_mafia:solaio", SIEPE = "trapani_mafia:siepe", ERBA = "minecraft:grass_block",
			TERRA = "trapani_mafia:terra_bruna", SMOSSA = "minecraft:coarse_dirt", SOTTO = "minecraft:dirt", CHIARORE = "minecraft:light[level=13]";
	/** The yard of asphalt before the house, the bays along the hedge. */
	private static final int PIAZZALE_U = 20, PIAZZALE_V0 = 3, PIAZZALE_V1 = 15;
	/** The house: half its width, its front, its back; the ceiling. */
	public static final int CASA_U = 21, CASA_V0 = 24, CASA_V1 = 41, SOFFITTO = 5;
	/** The inner walls: between the classroom and the hall, between the hall and the right wing, across that wing, between the store and the washing. */
	private static final int MURO_AULA = -7, MURO_SOCI = 7, MURO_DIETRO = 33, MURO_DEPOSITO = 14;
	/** The doors: that of the house and that towards the lanes (their left leaf), the one of the classroom, of the members, of the store, of the washing. */
	public static final int INGRESSO_U = 0, PORTA_LINEA_U = -3, PORTA_AULA_V = 38, PORTA_SOCI_V = 28, PORTA_DEPOSITO_V = 37, PORTA_SERVIZI_U = 17;
	/** The lanes: how many, the left cell of the first bench, how far one from the next; the row of the benches, the yellow line nobody crosses, the row of the targets, twenty-five blocks beyond it. */
	public static final int CORSIE = 6, CORSIA_U = -13, CORSIA_PASSO = 5, BANCO_V = 46, LINEA_V = 48, SAGOMA_V = 73;
	/** Half the breadth of the lanes, up to their walls; the last row under the roof; the bank at the end and the wall behind it. */
	public static final int LINEA_U = 16, TETTO_V = 49, ARGINE_V0 = 75, ARGINE_V1 = 82, MURO_V = 83;
	private static final int MURO_ALTO = 6;
	private static final int[] TRAVI = {55, 62, 69};
	/** The desk of the hall and who sits behind it; the three of the commission at their table, all looking at the candidates; where who teaches stands. */
	public static final int[] BANCO = {4, 33}, SEGRETERIA = {4, 34}, CATTEDRA = {-16, 29};
	public static final int[][] COMMISSIONE = {{-18, 33}, {-18, 31}, {-18, 35}};
	/** The desks of the classroom, towards the table: by column and row. */
	public static final int[] BANCHI_U = {-14, -12, -10}, BANCHI_V = {27, 30, 33, 36, 39};
	private static final int[][] OLIVI = {{-15, 19}, {-8, 20}, {9, 20}, {16, 19}}, CIPRESSI = {{-20, 88}, {-14, 89}, {-8, 88}, {-2, 89}, {4, 88}, {10, 89}, {16, 88}, {21, 89}};

	private final Terreno terreno;
	private final Telaio t;
	private final Mobilia cose = new Mobilia();

	private SezioneTiro(Terreno terreno) {
		super(terreno.forma());
		this.terreno = terreno;
		t = terreno.telaio();
		arreda();
	}

	static void add(CityData data, List<Monument> list) {
		for (Terreno one : TerreniNostri.tutti()) {
			if (one.uso() == Uso.TIRO && data.inRegion(one.telaio().gateX(), one.telaio().gateZ())) {
				list.add(new SezioneTiro(one));
			}
		}
	}

	/** The one there is, or null. */
	public static SezioneTiro di() {
		Terreno one = TerreniNostri.di(Uso.TIRO);
		CityRepository.Loaded l = one == null ? null : CityRepository.at(one.telaio().gateX(), one.telaio().gateZ());
		if (l != null) {
			for (Monument m : all(l.data())) {
				if (m instanceof SezioneTiro mine) {
					return mine;
				}
			}
		}
		return null;
	}

	public Terreno terreno() {
		return terreno;
	}

	@Override
	public String name() {
		return "sezione_tiro";
	}

	@Override
	public String title() {
		return terreno.nome();
	}

	/** The lane before its gate. */
	@Override
	public int[] entrance() {
		return new int[] {t.x(0, -1), t.z(0, -1)};
	}

	@Override
	public int margin() {
		return 0;
	}

	@Override
	public boolean covers(int x, int z) {
		return terreno.dentro(x, z);
	}

	@Override
	public Plaque plaque() {
		return new Plaque(t.x(3, CASA_V0 - 1), 2, t.z(3, CASA_V0 - 1), t.lato(2));
	}

	// ------------------------------------------------------------------ the ground

	/** Whether a column is on the benches, on the lanes or on the bank at their end. */
	public static boolean corsie(int u, int v) {
		return Math.abs(u) < LINEA_U && v > CASA_V1 && v < MURO_V;
	}

	/** Which lane a column is of, from 0, or -1. */
	public static int corsia(double u) {
		int k = (int) Math.floor((u - (CORSIA_U - 2)) / CORSIA_PASSO);
		return u < CORSIA_U - 2 || k >= CORSIE ? -1 : k;
	}

	/** How high the ground made by hand is over that of the gate: the bank behind the targets, the two along the walls. */
	public static int quota(int u, int v) {
		if (corsie(u, v)) {
			return v < ARGINE_V0 ? 0 : Math.clamp(v - ARGINE_V0 + 1, 0, MURO_ALTO - 1);
		}
		int side = Math.abs(u) - LINEA_U;
		if (side >= 1 && side <= 6 && v > CASA_V1 + 1 && v <= MURO_V + 5) {
			int most = new int[] {4, 4, 3, 2, 2, 1}[side - 1];
			return Math.clamp(Math.min(v - CASA_V1 - 1, MURO_V + 6 - v), 0, most);
		}
		return Math.abs(u) <= LINEA_U && v > MURO_V && v <= MURO_V + 4 ? new int[] {4, 3, 2, 1}[v - MURO_V - 1] : 0;
	}

	@Override
	protected void column(int x, int z, Column c) {
		int u = t.u(x, z), v = t.v(x, z);
		if (!terreno.dentro(x, z)) {
			return;
		}
		int h = quota(u, v);
		c.own();
		c.fill(0, h - 1, SOTTO).clear(h + 1, h + 14);
		if (v >= CASA_V0 && v <= CASA_V1 && Math.abs(u) <= CASA_U) {
			casa(u, v, c);
		} else if (Math.abs(u) <= LINEA_U && v > CASA_V1 && v <= MURO_V) {
			linea(u, v, h, x, z, c);
		} else {
			giardino(u, v, h, x, z, c);
		}
		for (int[] o : OLIVI) {
			olivo(u - o[0], v - o[1], x, z, c);
		}
		for (int[] o : CIPRESSI) {
			cipresso(u - o[0], v - o[1], h, c);
		}
		cose.column(x, z, c);
	}

	private boolean lungoX() {
		return t.verso() % 2 == 1;
	}

	/** A painted line on the ground, along the rows ({@code ahead}) or across them. */
	private String riga(boolean ahead) {
		return "trapani_mafia:riga_campo[facing=" + (ahead == lungoX() ? "north" : "east") + "]";
	}

	/** Everything that is neither the house nor the lanes: the fence and its gate, the yard, the grass. */
	private void giardino(int u, int v, int h, int x, int z, Column c) {
		int a = Math.abs(u), rough = hash(x, z, 291) % 9;
		c.set(h, ERBA);
		if (v == 0) { // the low wall towards the road, with its railing
			if (a <= 3) {
				c.set(0, ASFALTO);
			} else if (a == 4) {
				c.fill(0, 2, TUFO).set(3, "trapani_mafia:copertina");
			} else {
				boolean x1 = !lungoX();
				c.fill(0, 1, TUFO).set(2, "minecraft:iron_bars[" + (x1 ? "east=true,west=true" : "north=true,south=true") + "]");
			}
			return;
		}
		if (a == terreno.sinistra() || v == terreno.fondo()) {
			c.set(h + 1, SIEPE).set(h + 2, SIEPE);
			return;
		}
		if (a <= 3 && v < PIAZZALE_V0) {
			c.set(0, ASFALTO);
		} else if (a <= PIAZZALE_U && v >= PIAZZALE_V0 && v <= PIAZZALE_V1) {
			c.set(0, ASFALTO);
			if (v <= PIAZZALE_V0 + 5 && a >= 5 && (a - 5) % 3 == 0) {
				c.set(1, riga(true)); // the bays, along the hedge
			}
		} else if (v > PIAZZALE_V1 && v < CASA_V0 && u >= INGRESSO_U - 2 && u <= INGRESSO_U + 3 || v == CASA_V0 - 1 && a <= CASA_U) {
			c.set(0, PASSO); // the way to the door
			if (v == CASA_V0 - 1 || v == CASA_V0 - 2) {
				boolean post = v == CASA_V0 - 2 && (u == INGRESSO_U - 2 || u == INGRESSO_U + 3);
				if (u >= INGRESSO_U - 2 && u <= INGRESSO_U + 3) {
					c.set(4, slab(CEMENTO, true)); // the canopy
					if (post) {
						c.fill(1, 3, "trapani_mafia:acciaio_bianco");
					}
				}
			}
		} else if (v == PIAZZALE_V1 + 1 && a >= 4 && a <= PIAZZALE_U) {
			c.set(h + 1, SIEPE);
		} else if (rough >= 7 && hash(z, x, 29) % 3 != 0) {
			c.set(h + 1, rough == 8 && hash(x, z, 7) % 6 == 0 ? "minecraft:oxeye_daisy" : "minecraft:short_grass");
		}
	}

	/** A wall between two heights, rusticated at its foot, with the face that looks inside dressed. */
	private void parete(Column c, int turn, java.util.function.IntFunction<String> finish) {
		for (int y = 1; y <= 4; y++) {
			c.set(y, vestito(y == 1 ? ZOCCOLO : MURO, finish.apply(y), t.way(turn)));
		}
	}

	/** What the rooms wear: a washable band, tiles where there is water. */
	private static String veste(int u, int v, int y) {
		return u > MURO_DEPOSITO && v > MURO_DIETRO && y <= 3 ? "piastrelle" : y == 1 ? "banda" : "calce";
	}

	private void porta(Column c, String id, int turn, String hinge) {
		String leaf = "trapani_mafia:" + id + "[facing=" + t.lato(turn) + ",hinge=" + hinge + ",open=false,half=";
		c.set(1, leaf + "lower]").set(2, leaf + "upper]");
	}

	private void casa(int u, int v, Column c) {
		boolean side = Math.abs(u) == CASA_U, end = v == CASA_V0 || v == CASA_V1, wall = side || end, corner = side && end;
		boolean across = v == MURO_DIETRO && u > MURO_SOCI, along = u == MURO_AULA || u == MURO_SOCI || u == MURO_DEPOSITO && v > MURO_DIETRO;
		c.set(0, wall ? CEMENTO : u > MURO_SOCI ? GRES : GRANIGLIA);
		if (corner) {
			c.set(1, ZOCCOLO).fill(2, 4, PIETRA);
		} else if (wall) {
			parete(c, v == CASA_V0 ? 0 : v == CASA_V1 ? 2 : u < 0 ? 1 : 3, y -> veste(u, v, y));
			if (v == CASA_V0 && (u == INGRESSO_U || u == INGRESSO_U + 1)) {
				porta(c, "porta_verde", 2, u == INGRESSO_U ? "right" : "left");
			} else if (v == CASA_V1 && (u == PORTA_LINEA_U || u == PORTA_LINEA_U + 1)) {
				porta(c, "porta_verde", 0, u == PORTA_LINEA_U ? "left" : "right");
			} else if (v == CASA_V1 && u >= 0 && u <= 4) {
				c.set(2, VETRO).set(3, VETRO); // from the hall one sees the lanes
			}
		} else if (along || across) {
			for (int y = 1; y <= 4; y++) {
				String[] f = {"calce", "calce", "calce", "calce"};
				f[t.way(0)] = veste(u, v + 1, y);
				f[t.way(1)] = veste(u + 1, v, y);
				f[t.way(2)] = veste(u, v - 1, y);
				f[t.way(3)] = veste(u - 1, v, y);
				c.set(y, tramezzo(f));
			}
			if (u == MURO_AULA && v == PORTA_AULA_V || u == MURO_SOCI && v == PORTA_SOCI_V) {
				porta(c, "porta_interna_noce", 1, "left");
			} else if (across && u == PORTA_SERVIZI_U) {
				porta(c, "porta_interna_noce", 0, "left");
			} else if (u == MURO_SOCI && v == PORTA_DEPOSITO_V) { // shut, and it stays so
				String leaf = "minecraft:iron_door[facing=" + t.lato(1) + ",hinge=left,open=false,half=";
				c.set(1, leaf + "lower]").set(2, leaf + "upper]");
			}
		}
		c.set(SOFFITTO, wall ? PIETRA : Math.floorMod(u, 4) == 2 && v % 4 == 0 ? LUCE : TETTO).set(SOFFITTO + 1, wall ? "trapani_mafia:copertina" : "trapani_mafia:terrazza_guaina_lastra[type=bottom]");
	}

	/** The benches under their roof, the lanes between their walls, the beams across them, the bank. */
	private void linea(int u, int v, int h, int x, int z, Column c) {
		if (Math.abs(u) == LINEA_U || v == MURO_V) {
			c.fill(0, MURO_ALTO, CEMENTO).set(MURO_ALTO + 1, "trapani_mafia:copertina");
			if (v <= TETTO_V && Math.abs(u) == LINEA_U) {
				c.set(MURO_ALTO, AIR).set(MURO_ALTO + 1, AIR).set(SOFFITTO + 1, "trapani_mafia:copertina");
			}
			return;
		}
		int rough = hash(x, z, 292) % 9;
		if (v <= LINEA_V) {
			c.set(0, FONDO_CEMENTO);
			if (v == LINEA_V) {
				c.set(1, "trapani_mafia:linea_gialla[facing=" + t.lato(0) + "]");
			}
		} else {
			c.set(h, v >= ARGINE_V0 ? rough < 3 ? SMOSSA : TERRA : v > SAGOMA_V + 1 ? TERRA : rough == 0 ? SMOSSA : ERBA);
		}
		if (v <= TETTO_V) { // the roof, its lamps
			c.set(SOFFITTO, Math.floorMod(u - CORSIA_U, CORSIA_PASSO) == 0 && (v == 43 || v == 47) ? LUCE : TETTO).set(SOFFITTO + 1, v == TETTO_V ? "trapani_mafia:copertina" : "trapani_mafia:terrazza_guaina_lastra[type=bottom]");
		}
		for (int beam : TRAVI) {
			if (v == beam) {
				c.fill(MURO_ALTO - 2, MURO_ALTO, CEMENTO);
			} else if (v == beam + 1 && Math.floorMod(u - CORSIA_U, CORSIA_PASSO) == 2) {
				c.set(MURO_ALTO - 2, CHIARORE);
			}
		}
		if (v >= ARGINE_V1 - 4) {
			c.set(MURO_ALTO + 1, slab(CEMENTO, false)); // a lip over the bank
		}
	}

	/** An olive: a short trunk, a wide low crown with some holes in it. */
	private static void olivo(int du, int dv, int x, int z, Column c) {
		double far = Math.hypot(du, dv);
		if (far > 2.9) {
			return;
		}
		if (du == 0 && dv == 0) {
			c.set(0, SMOSSA).fill(1, 3, "minecraft:oak_log[axis=y]");
		}
		String leaves = "trapani_mafia:foglie_olivo[persistent=true]";
		int torn = hash(x, z, 91) % 6;
		if (far > 0.5 && torn != 0) {
			c.set(3, leaves);
		}
		if (far <= 2.3 && !(far > 1.5 && torn == 1)) {
			c.set(4, leaves);
		}
		if (far <= 1.1) {
			c.set(5, leaves);
		}
	}

	/** A cypress: narrow and tall, all green from a block over the ground. */
	private static void cipresso(int du, int dv, int h, Column c) {
		int a = Math.abs(du) + Math.abs(dv);
		if (a > 1) {
			return;
		}
		String leaves = "minecraft:spruce_leaves[persistent=true]";
		if (a == 0) {
			c.set(h + 1, "minecraft:spruce_log[axis=y]").fill(h + 2, h + 8, leaves);
		} else {
			c.fill(h + 2, h + 6, leaves);
		}
	}

	// ------------------------------------------------------------------ what stands in it

	private SezioneTiro metti(String id, int u, int y, int v, int turn, int wide, int high) {
		cose.put(id, t.x(u, v), y, t.z(u, v), t.lato(turn), wide, high);
		return this;
	}

	private SezioneTiro metti(String id, int u, int v, int turn) {
		return metti(id, u, 1, v, turn, 1, 1);
	}

	private void sedia(String id, int u, int v, int turn) {
		cose.seat(id, t.x(u, v), t.z(u, v), t.lato(turn));
	}

	private void arreda() {
		// -- the gate and the yard
		metti("cartello_sezione", 9, 1, 1, 2, 2, 2).metti("lampione_moderno", -6, 1, 16, 1, 1, 8).metti("lampione_moderno", 6, 1, 16, 3, 1, 8).metti("rastrelliera", -17, 1, 17, 2, 2, 1);
		metti("panchina_villa", -4, 1, 20, 1, 2, 1).metti("panchina_villa", 6, 1, 19, 3, 2, 1).metti("cestino_rifiuti", 5, 22, 2).metti("fioriera", -4, 23, 2).metti("fioriera", 5, 23, 2);
		metti("insegna_sezione", 3, SOFFITTO, CASA_V0 - 1, 2, 5, 1);
		// -- the windows: the classroom, the members
		for (int u : new int[] {-9, -13, -17, 11, 16}) {
			metti("finestra_caserma", u, 2, CASA_V0, 2, 2, 3);
		}
		metti("finestra_caserma", CASA_U, 2, 30, 1, 2, 3).metti("finestra_ferro", 18, 3, CASA_V1, 0, 1, 1);
		// -- the hall
		metti("banco_piantone", BANCO[0], 1, BANCO[1], 2, 2, 1);
		cose.post(t.x(SEGRETERIA[0], SEGRETERIA[1]), t.z(SEGRETERIA[0], SEGRETERIA[1]), t.lato(2));
		cose.waits(t.x(3, 31), t.z(3, 31), t.lato(0));
		metti("bacheca_coppe", 6, 1, 40, 2, 2, 2).metti("schedario", 6, 36, 3).metti("schedario", 6, 37, 3).metti("bandiere_ufficio", 6, 1, 32, 3, 1, 2).metti("orologio_parete", 6, 3, 29, 3, 1, 1);
		for (int v : new int[] {28, 31}) {
			cose.bench("panca_attesa", t.x(-6, v), t.z(-6, v), t.lato(1), 2);
		}
		metti("regole_poligono", -6, 1, 35, 1, 2, 2).metti("bacheca", -6, 1, 33, 1, 1, 2).metti("distributore_acqua", -6, 25, 1).metti("rastrelliera_cuffie", -5, 2, 40, 2, 1, 1).metti("rastrelliera_cuffie", -6, 2, 40, 2, 1, 1).metti("estintore_muro", 6, 1, 26, 3, 1, 2)
				.metti("pianta_salotto", -6, 39, 1).metti("pianta_salotto", 6, 25, 3).metti("quadro_egadi", -6, 3, 28, 1, 1, 1).metti("quadro_erice", -6, 3, 31, 1, 1, 1);
		// -- the classroom: the table of the commission, the board of the animals, the desks
		for (int v : new int[] {35, 33, 31}) {
			metti("scrivania_ufficio", COMMISSIONE[0][0] + 1, 1, v, 1, 2, 1);
		}
		for (int[] seat : COMMISSIONE) {
			metti("sedia_ufficio", seat[0], seat[1], 1);
			cose.post(t.x(seat[0], seat[1]), t.z(seat[0], seat[1]), t.lato(1));
		}
		metti("tabellone_sagome", -20, 2, 34, 1, 3, 2).metti("lavagna_scuola", -20, 2, 29, 1, 2, 1).metti("carta_geografica", -20, 2, 38, 1, 1, 1).metti("regole_poligono", -13, 1, 40, 2, 2, 2).metti("bandiere_ufficio", -20, 1, 36, 1, 1, 2).metti("armadio_didattico", -18, 1, 40, 2, 2, 2);
		for (int u : BANCHI_U) {
			for (int v : BANCHI_V) {
				if (v != 39 || u != -10) { // the way in
					sedia("banco_scuola", u, v, 3);
				}
			}
		}
		// -- the room of the members
		for (int[] at : new int[][] {{11, 28}, {17, 28}}) {
			metti("tavolo_noce", at[0], at[1], 2);
			sedia("sedia_moderna", at[0] - 1, at[1], 1);
			sedia("sedia_moderna", at[0] + 1, at[1], 3);
			sedia("sedia_moderna", at[0], at[1] + 1, 2);
		}
		metti("distributore_automatico", 9, 1, 32, 2, 1, 2).metti("calcio_balilla", 14, 1, 31, 2, 2, 1).metti("libreria_noce", 20, 1, 27, 3, 1, 2).metti("quadro_saline", 8, 2, 25, 1, 1, 1);
		// -- the store and the washing
		metti("armadio_didattico", 9, 1, 40, 2, 2, 2).metti("armadio_didattico", 11, 1, 40, 2, 2, 2).metti("armadietti_caserma", 13, 1, 36, 3, 2, 2).metti("banco_lavoro", 9, 1, 34, 0, 2, 1);
		metti("wc", 16, 40, 2).metti("wc", 19, 40, 2).metti("lavabo", 20, 36, 3).metti("specchio_bagno", 20, 2, 36, 3, 1, 1).metti("asciugamano", 20, 2, 35, 3, 1, 1);
		// -- the lanes
		for (int k = 0; k < CORSIE; k++) {
			int u = CORSIA_U + CORSIA_PASSO * k;
			metti("banco_tiro", u, 1, BANCO_V, 0, 2, 1).metti("numero_corsia_" + (k + 1), u, 3, TETTO_V - 1, 2, 1, 1).metti("bersaglio_carta", u, 1, SAGOMA_V, 2, 1, 2);
			if (k > 0) {
				metti("divisorio_linea", u - 2, 1, BANCO_V, 3, 1, 2);
			}
		}
		for (int u : new int[] {6, 11}) {
			cose.bench("panca_attesa", t.x(u, 42), t.z(u, 42), t.lato(0), 2);
		}
		metti("regole_poligono", -8, 1, 42, 0, 2, 2).metti("cassetta_soccorso", 14, 1, 42, 0, 1, 2).metti("estintore_muro", 15, 1, 44, 3, 1, 2).metti("asta_bandiera", -4, 1, 17, 2, 1, 9);
	}

	@Override
	public List<int[]> posts() {
		return cose.posts();
	}

	@Override
	public List<int[]> guests() {
		return cose.guests();
	}
}
