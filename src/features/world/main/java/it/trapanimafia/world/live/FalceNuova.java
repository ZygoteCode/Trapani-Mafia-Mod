package it.trapanimafia.world.live;

/**
 * Where the confiscated concrete works «Falce Nuova» stand (phase 10 [5]): an invention of the game, in an industrial lot of the map with no name and no shop on the
 * Strada Mazara-Erice. The yard goes from (X0, Z0) for W blocks east and D south; the gate opens west, on the road. The blocks are a monument
 * (gen/monument/Calcestruzzi); what happens there, civic/Impresa.
 */
public final class FalceNuova {
	public static final int X0 = 4774, Z0 = 1510, W = 40, D = 28;
	/** Before the gate, on the road: where one arrives. */
	public static final int GATE_X = X0 - 2, GATE_Z = Z0 + 13;
	/** The posts of the gate, at these v of the west fence. */
	public static final int GATE_V0 = 10, GATE_V1 = 17;
	/** The office, from (u0, v0) to (u1, v1), with the door at DOOR_U of its south wall. */
	public static final int OFFICE_U0 = 2, OFFICE_U1 = 8, OFFICE_V0 = 2, OFFICE_V1 = 5, DOOR_U = 4;
	/** The plaque of the works, on the south wall of the office beside the door, two blocks over the yard, looking south. */
	public static final int PLAQUE_X = X0 + 5, PLAQUE_Y = 2, PLAQUE_Z = Z0 + OFFICE_V1 + 1;
	/** The u of the belt. */
	public static final int BELT_U = 15;
	/** Where those who work there stand: before the office, under the tower, by the bins, at the gate. */
	public static final int[][] POSTS = {{X0 + 5, Z0 + 8}, {X0 + 15, Z0 + 11}, {X0 + 21, Z0 + 18}, {X0 + 3, Z0 + 13}, {X0 + 28, Z0 + 12}};

	private FalceNuova() {
	}

	/** Whether a column is inside the yard. */
	public static boolean inside(double x, double z) {
		return x >= X0 && x < X0 + W && z >= Z0 && z < Z0 + D;
	}
}
