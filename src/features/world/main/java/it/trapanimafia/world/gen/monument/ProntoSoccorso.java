package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.city.CityFeatures.Building;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The emergency room of the Sant'Antonio Abate in Casa Santa (phase 27 [OS-7, OS-8, OS-14]): the hall where one waits under the vault and between the tall windows of what was the church of the
 * hospital, with nothing of a church left in it but those; the beds of who is kept under observation in its two arms; behind a glass passage the low building where one is examined; the canopy
 * for the ambulances on via Cosenza. {@link PiantaPronto} has the numbers.
 */
final class ProntoSoccorso extends Monument {
	private static final String GRES = "trapani_mafia:pavimento_gres", GRANIGLIA = "trapani_mafia:pavimento_graniglia", LUCE = "trapani_mafia:solaio_lampada", TETTO = "trapani_mafia:solaio",
			BLU = "trapani_mafia:acciaio_blu", ROSSO = "trapani_mafia:lamiera_rossa", ACCIAIO = "trapani_mafia:acciaio_bianco", GUAINA = "trapani_mafia:terrazza_guaina_lastra[type=bottom]",
			MARCIAPIEDE = "trapani_mafia:marciapiede", COPERTINA = "trapani_mafia:copertina";
	/** The top of the walls of the church; the roof of the new building. */
	private static final int GRONDA = 6, PIANO = 5;
	/** The inner walls of the church: a row across each arm, with the way through it. */
	private static final int NORD = -1050, SUD = -1039, VARCO0 = 3174, VARCO1 = 3175;
	/** The passage of glass between the two. */
	private static final int PASSO_Z0 = -1044, PASSO_Z1 = -1043;
	/** The corridor of the new building, its two walls. */
	private static final int CORSIA0 = 3190, CORSIA1 = 3191, MURO_O = 3189, MURO_E = 3192;
	/** The walls across it: {x0, x1, z}. */
	private static final int[][] TRAMEZZI = {{3185, 3188, -1049}, {3185, 3188, -1045}, {3185, 3188, -1042}, {3185, 3188, -1037}, {3193, 3197, -1048}, {3193, 3197, -1041}};
	/** The doors on the corridor: {x, z, the way one goes in, 1 for two leaves with no door}. */
	private static final int[][] PORTE = {{MURO_O, -1052, 3, 0}, {MURO_O, -1047, 3, 0}, {MURO_O, -1040, 3, 0}, {MURO_O, -1035, 3, 0}, {MURO_E, -1052, 1, 1}, {MURO_E, -1051, 1, 1}, {MURO_E, -1045, 1, 0}, {MURO_E, -1039, 1, 0},
			{MURO_E, -1034, 1, 0}, {MURO_O, PASSO_Z0, 1, 1}, {MURO_O, PASSO_Z1, 1, 1}};

	private final Mobilia terra = new Mobilia();
	private final Map<Long, int[]> porte = new HashMap<>();

	ProntoSoccorso(List<Building> buildings, int index) {
		super(buildings, index);
		for (int[] d : PORTE) {
			porte.put(key(d[0], d[1]), d);
		}
		arreda();
	}

	private static long key(int x, int z) {
		return (long) x << 32 | z & 0xFFFFFFFFL;
	}

	@Override
	public String name() {
		return "pronto_soccorso";
	}

	@Override
	public String title() {
		return "Ospedale Sant'Antonio Abate, pronto soccorso";
	}

	@Override
	public int[] entrance() {
		return new int[] {PiantaPronto.PORTA_X, -1044};
	}

	@Override
	public int margin() {
		return 20;
	}

	private static boolean corpo(int x, int z) {
		return x >= PiantaPronto.X0 && x <= PiantaPronto.X1 && z >= PiantaPronto.Z0 && z <= PiantaPronto.Z1;
	}

	private static boolean passo(int x, int z) {
		return x >= 3182 && x <= 3183 && z >= PASSO_Z0 - 1 && z <= PASSO_Z1 + 1;
	}

	@Override
	public boolean keepsDoor(int x, int z) {
		return false;
	}

	@Override
	public boolean covers(int x, int z) {
		return inside(x, z) || corpo(x, z) || passo(x, z);
	}

	@Override
	protected void column(int x, int z, Column c) {
		if (inside(x, z)) {
			chiesa(x, z, c);
		} else if (corpo(x, z)) {
			nuovo(x, z, c);
		} else if (passo(x, z)) {
			boolean side = z < PASSO_Z0 || z > PASSO_Z1;
			c.own().set(0, GRES).clear(1, 3).set(4, side ? BLU : "minecraft:light_gray_stained_glass");
			if (side) {
				c.fill(1, 3, "minecraft:glass");
			}
		} else {
			fuori(x, z, c);
		}
		terra.column(x, z, c);
	}

	// ------------------------------------------------------------------ what was the church

	private void chiesa(int x, int z, Column c) {
		c.own().set(0, GRANIGLIA);
		double d = distance(x, z);
		int halves = 1 + (int) Math.floor(d * 1.15), whole = halves / 2, top = GRONDA + 1 + Math.max(0, whole - 1);
		boolean alongX = Math.abs(distance(x + 1, z) - distance(x - 1, z)) >= Math.abs(distance(x, z + 1) - distance(x, z - 1));
		boolean wall = edge(x, z);
		if (wall) {
			c.set(1, PIETRA).set(2, PIETRA).fill(3, GRONDA, CREMA);
			finestra(x, z, c);
			if (x == PiantaPronto.PORTA_X && z >= PiantaPronto.PORTA_Z0 - 1 && z <= PiantaPronto.PORTA_Z1 + 1) {
				boolean way = z >= PiantaPronto.PORTA_Z0 && z <= PiantaPronto.PORTA_Z1;
				c.fill(1, 3, way ? AIR : "minecraft:glass").set(4, BLU);
			}
			if (x == 3181 && z >= PASSO_Z0 && z <= PASSO_Z1) {
				c.clear(1, 3).set(4, CREMA);
			}
		} else {
			int ceiling = Math.max(GRONDA, top - 1);
			boolean across = (z == NORD || z == SUD) && x != VARCO0 && x != VARCO1;
			c.clear(1, ceiling - 1);
			if (across || z == NORD || z == SUD) {
				c.fill(across ? 1 : 3, ceiling - 1, BIANCO);
			}
			c.set(ceiling, BIANCO);
		}
		tiled(c, GRONDA + 1, halves, alongX, COPPI, CREMA);
		if (!wall) { // under the tiles the vault stays hollow
			int ceiling = Math.max(GRONDA, top - 1);
			boolean lamp = Math.floorMod(x, 4) == 2 && Math.floorMod(z, 4) == 2;
			for (int y = GRONDA; y < ceiling; y++) {
				if (z != NORD && z != SUD) {
					c.set(y, AIR);
				}
			}
			c.set(ceiling, BIANCO);
			if (lamp && z != NORD && z != SUD) {
				c.set(ceiling - 1, "trapani_mafia:plafoniera_neon[facing=north]");
			}
		}
	}

	/** The tall narrow windows, one for every bay. */
	private void finestra(int x, int z, Column c) {
		boolean flank = inside(x, z - 1) && inside(x, z + 1) && (!inside(x - 1, z) || !inside(x + 1, z));
		if (flank && (z == -1056 || z == -1053 || z == -1047 || z == -1041 || z == -1036 || z == -1033)) {
			c.fill(3, 5, "minecraft:glass");
		}
	}

	// ------------------------------------------------------------------ the new building

	private void nuovo(int x, int z, Column c) {
		c.own().set(0, GRES);
		boolean wall = x == PiantaPronto.X0 || x == PiantaPronto.X1 || z == PiantaPronto.Z0 || z == PiantaPronto.Z1;
		if (wall) {
			facciata(x, z, c);
		} else {
			boolean inner = x == MURO_O || x == MURO_E;
			for (int[] t : TRAMEZZI) {
				inner |= z == t[2] && x >= t[0] && x <= t[1];
			}
			if (z >= PASSO_Z0 && z <= PASSO_Z1 && x < CORSIA0) {
				inner = false;
			}
			c.clear(1, PIANO - 1);
			if (inner) {
				c.fill(1, PIANO - 1, BIANCO);
			} else if (z == -1035 && x >= 3193) { // who works the ring looks at it through a glass
				c.fill(1, PIANO - 1, x == 3193 ? BIANCO : "minecraft:glass").set(1, BIANCO);
			}
			int[] door = porte.get(key(x, z));
			if (door != null) {
				c.clear(1, 2);
				if (door[3] == 0) {
					String leaf = "trapani_mafia:porta_alluminio[facing=" + new String[] {"north", "east", "south", "west"}[door[2]] + ",hinge=left,open=" + (x == MURO_O) + ",half=";
					c.set(1, leaf + "lower]").set(2, leaf + "upper]");
				}
			}
		}
		boolean room = !wall && !(x == MURO_O || x == MURO_E);
		c.set(PIANO, wall ? BLU : room && Math.floorMod(x, 3) == 0 && Math.floorMod(z, 3) == 1 ? LUCE : TETTO).set(PIANO + 1, wall ? COPERTINA : GUAINA);
		if (!wall && x == 3195 && Math.floorMod(z, 6) == 3) {
			c.set(PIANO + 1, "trapani_mafia:condizionatore[facing=east]");
		}
	}

	private void facciata(int x, int z, Column c) {
		c.set(1, "trapani_mafia:cemento_vista").fill(2, PIANO - 1, BIANCO);
		if (x == PiantaPronto.X0 && z >= PASSO_Z0 && z <= PASSO_Z1) {
			c.clear(1, 3);
			return;
		}
		if (z == PiantaPronto.Z1 && x >= PiantaPronto.USCITA_X0 && x <= PiantaPronto.USCITA_X1 || x == PiantaPronto.ROSSA_X && z >= PiantaPronto.ROSSA_Z0 && z <= PiantaPronto.ROSSA_Z1) {
			c.clear(1, 3).set(4, x == PiantaPronto.ROSSA_X ? ROSSO : BLU);
			return;
		}
		if (z == PiantaPronto.Z0 && x >= PiantaPronto.USCITA_X0 && x <= PiantaPronto.USCITA_X1) {
			c.fill(2, 3, "minecraft:glass"); // the corridor ends in a window
			return;
		}
		// windows two by two, high enough that nobody looks in
		String side = x == PiantaPronto.X1 ? "east" : z == PiantaPronto.Z0 ? "north" : z == PiantaPronto.Z1 ? "south" : "west";
		boolean along = side.equals("east") || side.equals("west");
		int k = Math.floorMod(along ? z : x, 4), corner = along ? Math.min(z - PiantaPronto.Z0, PiantaPronto.Z1 - z) : Math.min(x - PiantaPronto.X0, PiantaPronto.X1 - x);
		if (corner >= 2 && (k == 1 || k == 2) && !(along ? z == -1048 || z == -1041 || z == -1035 || z <= PiantaPronto.ROSSA_Z1 + 1 : x == MURO_O || x == MURO_E)) {
			int part = side.equals("east") || side.equals("north") ? k - 1 : 2 - k;
			c.set(3, "trapani_mafia:finestra_moderna_bianca[facing=" + side + ",open=" + (Math.floorMod(x * 7 + z * 3, 5) > 1) + ",part=" + part + "]");
		}
	}

	// ------------------------------------------------------------------ outside

	/** The canopies, the ramp from the pavement to the door. */
	private void fuori(int x, int z, Column c) {
		int[] p = PiantaPronto.PENSILINA;
		if (x >= p[0] && x <= p[2] && z >= p[1] && z <= p[3]) {
			if (x >= 3166) {
				c.set(0, x == 3167 ? MARCIAPIEDE : MARCIAPIEDE + "_lastra[type=bottom]").set(-1, MARCIAPIEDE);
			}
			if (x == p[0] && (z == p[1] || z == p[3] || z == -1044)) {
				c.fill(0, 3, ACCIAIO);
			}
			c.set(4, x == p[0] ? BLU : ACCIAIO).set(5, x == p[0] ? AIR : ROSSO + "_lastra[type=bottom]");
			if (Math.floorMod(z, 4) == 0 && x == 3165) {
				c.set(4, "minecraft:sea_lantern");
			}
			return;
		}
		// before the door of the gravest cases: an ambulance fits under it
		if (x > PiantaPronto.X1 && x <= 3203 && z >= -1055 && z <= -1047) {
			if (x == 3203 && (z == -1055 || z == -1047)) {
				c.fill(1, 4, ACCIAIO);
			}
			boolean rim = x == 3203 || z == -1055 || z == -1047;
			c.set(5, rim ? ROSSO : Math.floorMod(z, 3) == 0 && x == 3200 ? "minecraft:sea_lantern" : ACCIAIO);
		}
	}

	// ------------------------------------------------------------------ what is inside

	/** A bed with its head to a wall: the second part is towards who comes. */
	private void letto(String id, int x, int z, String facing) {
		int dx = facing.equals("east") ? 1 : facing.equals("west") ? -1 : 0, dz = facing.equals("south") ? 1 : facing.equals("north") ? -1 : 0;
		terra.block(x, 1, z, "trapani_mafia:" + id + "[facing=" + facing + ",part=0]").block(x + dx, 1, z + dz, "trapani_mafia:" + id + "[facing=" + facing + ",part=1]");
	}

	private void arreda() {
		// -- the hall: who receives, the board with the numbers, where one waits
		terra.put("banco_triage", 3176, 1, -1045, "west", 2, 2).put("sedia_ufficio", 3177, -1045, "west").post(3177, -1045, "west").waits(3174, -1045, "east").put("cartelle_cliniche", 3180, 2, -1045, "west", 1, 1)
				.put("armadio_farmaci", 3180, 1, -1046, "west", 1, 2).put("monitor_parametri", 3179, 1, -1047, "south", 1, 2).put("tabellone_attesa", 3173, 2, -1049, "south", 2, 1).put("orologio_parete", 3171, 3, -1049, "south", 1, 1)
				.put("eliminacode", 3171, -1042, "east").put("distributore_automatico", 3179, 1, -1048, "west", 1, 2).put("dispenser_gel", 3169, 1, -1047, "east", 1, 2).put("sedia_rotelle", 3169, -1042, "east")
				.put("televisore", 3180, 3, -1042, "west", 1, 1).put("pianta_salotto", 3180, -1042, "west").put("defibrillatore", 3177, 2, -1049, "south", 1, 1);
		terra.bench("panca_attesa", 3172, -1040, "north", 2).bench("panca_attesa", 3176, -1040, "north", 2).bench("panca_attesa", 3178, -1040, "north", 2).bench("panca_attesa", 3172, -1048, "south", 2)
				.bench("panca_attesa", 3177, -1041, "north", 2).bench("panca_attesa", 3172, -1041, "north", 2);
		terra.put("targa_triage", 3180, 4, -1045, "west", 2, 1).put("targa_osservazione", VARCO1, 3, -1049, "south", 2, 1).put("targa_osservazione", VARCO0, 3, -1040, "north", 2, 1);
		// -- eight beds, four to an arm, a curtain between one and the next
		for (int k = 0; k < 4; k++) {
			letto("letto_ospedale", 3172, -1057 + 2 * k, "east");
			letto("letto_ospedale", 3177, -1038 + 2 * k, "west");
			if (k < 3) {
				terra.put("comodino_ospedale", 3172, -1056 + 2 * k, "east").put("tenda_corsia", 3173, 1, -1056 + 2 * k, "east", 1, 2);
				terra.put("comodino_ospedale", 3177, -1037 + 2 * k, "west").put("tenda_corsia", 3176, 1, -1037 + 2 * k, "west", 1, 2);
			}
		}
		terra.put("carrello_corsia", 3174, -1037, "east").post(3175, -1036, "south").post(3174, -1053, "north").put("orologio_parete", 3174, 3, -1057, "south", 1, 1);
		// -- where somebody listens: twice
		terra.desk(3187, -1053, "south").put("lettino_medico", 3185, 1, -1050, "north", 2, 1).put("armadio_farmaci", 3188, 1, -1050, "north", 1, 2).put("negatoscopio", 3185, 2, -1053, "east", 2, 1).put("lavamani", 3185, 1, -1051, "east", 1, 2);
		terra.desk(3187, -1040, "south").put("lettino_medico", 3185, 1, -1038, "north", 2, 1).put("armadio_farmaci", 3188, 1, -1038, "north", 1, 2).put("lavamani", 3185, 1, -1040, "east", 1, 2);
		// -- the blood, the ultrasound
		terra.put("poltrona_prelievi", 3185, 1, -1048, "east", 1, 2).put("poltrona_prelievi", 3185, 1, -1046, "east", 1, 2).put("carrello_corsia", 3185, -1047, "east").put("armadio_farmaci", 3188, 1, -1048, "south", 1, 2).post(3187, -1046, "west");
		terra.put("lettino_medico", 3186, 1, -1036, "south", 2, 1).put("ecografo", 3187, 1, -1036, "south", 1, 2).put("sedia_ufficio", 3187, -1034, "north").post(3187, -1034, "north").put("lavamani", 3185, 1, -1033, "north", 1, 2)
				.put("appendiabiti", 3188, -1033, "west");
		// -- the gravest
		letto("letto_ospedale", 3194, -1054, "south");
		letto("letto_ospedale", 3196, -1054, "south");
		terra.put("monitor_parametri", 3195, 1, -1054, "south", 1, 2).put("monitor_parametri", 3197, 1, -1054, "south", 1, 2).put("carrello_sala", 3193, -1054, "south").put("ecografo", 3196, 1, -1049, "north", 1, 2)
				.put("armadio_farmaci", 3193, 1, -1049, "north", 1, 2).put("lavamani", 3194, 1, -1049, "north", 1, 2).put("defibrillatore", 3195, 2, -1049, "north", 1, 1).post(3195, -1052, "north");
		// -- the X-rays, the ring
		terra.put("tavolo_radiologico", 3197, 1, -1044, "west", 2, 2).put("scrivania_ufficio", 3195, 1, -1046, "south", 2, 1).put("sedia_ufficio", 3195, -1047, "south").post(3195, -1047, "south").put("negatoscopio", 3193, 2, -1043, "east", 2, 1)
				.put("appendiabiti", 3197, -1042, "north");
		terra.put("tac_anello", 3197, 1, -1037, "west", 3, 3).put("scrivania_ufficio", 3195, 1, -1034, "north", 2, 1).put("sedia_ufficio", 3195, -1033, "north").post(3195, -1033, "north").put("sedia_rotelle", 3193, -1040, "south");
		letto("tac_lettino", 3196, -1038, "west");
		// -- the corridor: the plates over the doors, what is parked along it
		terra.put("targa_visita", CORSIA0, 3, -1052, "east", 2, 1).put("targa_prelievi", CORSIA0, 3, -1047, "east", 2, 1).put("targa_visita", CORSIA0, 3, -1040, "east", 2, 1).put("targa_radiologia", CORSIA0, 3, -1036, "east", 2, 1)
				.put("targa_radiologia", CORSIA1, 3, -1045, "west", 2, 1).put("targa_radiologia", CORSIA1, 3, -1038, "west", 2, 1).put("barella_chiusa", CORSIA1, 1, -1049, "west", 1, 2).put("sedia_rotelle", CORSIA1, -1042, "west")
				.put("uscita_sicurezza", CORSIA1, 4, -1033, "north", 1, 1).put("insegna_pronto", PiantaPronto.PENSILINA[0] - 1, 4, -1042, "west", 5, 1).put("defibrillatore", CORSIA0, 2, -1050, "east", 1, 1);
	}

	@Override
	public List<int[]> posts() {
		return terra.posts();
	}

	@Override
	public List<int[]> guests() {
		return terra.guests();
	}
}
