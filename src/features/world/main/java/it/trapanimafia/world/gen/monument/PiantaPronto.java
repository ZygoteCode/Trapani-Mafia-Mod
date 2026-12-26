package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.gen.interior.Ospedale.Stanza;

/**
 * The plan of the emergency room of the Sant'Antonio Abate (phase 27 [OS-7, OS-8, OS-14]): the numbers shared by who builds it and by who works in it. In 2026 the emergency area was put in order in what
 * was the church of the hospital, some 265 square metres, eight beds to be kept under observation; the outline is that of the map. How the rooms are shared out, and the low building with the machines
 * behind it, are invented. Pure.
 */
public final class PiantaPronto {
	public static final long OSM = 137_082_796L;
	/** The ground block all of it stands on. */
	public static final int QUOTA = 90;
	/** The new building behind the church: its walls. */
	static final int X0 = 3184, X1 = 3198, Z0 = -1055, Z1 = -1032;
	/** The way in for everybody: the column of the wall, its first and last row; the one of the gravest, to the east, straight into their room; the way out towards the hospital, to the south. */
	public static final int PORTA_X = 3168, PORTA_Z0 = -1045, PORTA_Z1 = -1043, ROSSA_X = 3198, ROSSA_Z0 = -1052, ROSSA_Z1 = -1050, USCITA_X0 = 3190, USCITA_X1 = 3191;
	/** The canopy where the ambulances stop, on via Cosenza: {x0, z0, x1, z1}. */
	static final int[] PENSILINA = {3163, -1049, 3167, -1039};

	/** The rooms: {x0, z0, x1, z1}, the first that has a column says what it is. */
	private static final Object[][] STANZE = {
			{Stanza.TRIAGE, 3176, -1047, 3180, -1045}, {Stanza.OSSERVAZIONE, 3172, -1057, 3175, -1051}, {Stanza.OSSERVAZIONE, 3173, -1038, 3177, -1032}, {Stanza.ATTESA_PS, 3169, -1049, 3180, -1040},
			{Stanza.VISITA, 3185, -1054, 3188, -1050}, {Stanza.PRELIEVI, 3185, -1048, 3188, -1046}, {Stanza.VISITA, 3185, -1041, 3188, -1038}, {Stanza.ECOGRAFIA, 3185, -1036, 3188, -1033},
			{Stanza.CODICE_ROSSO, 3193, -1054, 3197, -1049}, {Stanza.RADIOLOGIA, 3193, -1047, 3197, -1042}, {Stanza.TAC, 3193, -1040, 3197, -1033}};

	private PiantaPronto() {
	}

	/** What the room at a column is for, or null in the corridors and out of it. */
	public static Stanza stanza(int x, int z) {
		int n = numero(x, z);
		return n < 0 ? null : (Stanza) STANZE[n][0];
	}

	/** The number of the room at a column, or -1: two rooms of a kind are two numbers. */
	public static int numero(int x, int z) {
		for (int n = 0; n < STANZE.length; n++) {
			Object[] r = STANZE[n];
			if (x >= (int) r[1] && x <= (int) r[3] && z >= (int) r[2] && z <= (int) r[4]) {
				return n;
			}
		}
		return -1;
	}

	/** Whether a column is inside the walls of the new building. */
	static boolean nuovo(int x, int z) {
		return x > X0 && x < X1 && z > Z0 && z < Z1;
	}
}
