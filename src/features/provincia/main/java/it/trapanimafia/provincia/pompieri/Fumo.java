package it.trapanimafia.provincia.pompieri;

import java.util.List;

/**
 * The smoke of a flat, room by room, second by second (phase 26 [VF-20]): it comes from the room that burns, goes through the doors into the others, gathers where it finds no way out, thins when the fire is out and goes away when the
 * air is made to run. Never less than nothing, never more than full; and it always goes. Pure.
 */
public final class Fumo {
	/** What a fire makes in a second; how much goes through a door; what is lost at the door of the flat, by itself, and with the fan on. */
	private static final double SORGENTE = 0.085, PORTA = 0.16, SOGLIA = 0.988, DA_SOLO = 0.997, VENTOLA = 0.90;

	private final double[] denso;
	private final int[] da;
	private final double[] grande;
	private final int inizio;

	public Fumo(Appartamento a) {
		List<Appartamento.Stanza> rooms = a.stanze();
		denso = new double[rooms.size()];
		da = new int[rooms.size()];
		grande = new double[rooms.size()];
		inizio = a.inizio();
		for (int k = 0; k < denso.length; k++) {
			da[k] = rooms.get(k).da();
			grande[k] = Math.max(4, rooms.get(k).colonne().size());
		}
	}

	/** A second: {@code fuoco} how strong the fire is, 0 to 1; {@code aria} whether the fan is on. */
	public void secondo(double fuoco, boolean aria) {
		denso[inizio] += SORGENTE * fuoco * Math.min(2, 24 / grande[inizio] + 0.4) * (1 - denso[inizio] * 0.6);
		for (int k = 0; k < denso.length; k++) {
			if (da[k] >= 0) {
				double flow = PORTA * (denso[k] - denso[da[k]]) * Math.min(grande[k], grande[da[k]]) / 2;
				denso[k] -= flow / grande[k];
				denso[da[k]] += flow / grande[da[k]];
			}
		}
		for (int k = 0; k < denso.length; k++) {
			denso[k] = Math.clamp(denso[k] * (da[k] < 0 ? SOGLIA : 1) * (fuoco < 0.05 ? DA_SOLO * 0.99 : DA_SOLO) * (aria ? VENTOLA : 1), 0, 1);
		}
	}

	/** How thick it is in a room, 0 to 1. */
	public double in(int room) {
		return denso[room];
	}

	public double massimo() {
		double most = 0;
		for (double d : denso) {
			most = Math.max(most, d);
		}
		return most;
	}

	/** How far one sees in so much smoke, in blocks: lower down, on one's knees, it is thinner. */
	public static double vista(double thick, boolean low) {
		return it.trapanimafia.world.Nebbia.nelFumo(basso(thick, low));
	}

	/** What is left of the smoke for who keeps down. */
	public static double basso(double thick, boolean low) {
		return thick * (low ? 0.68 : 1);
	}
}
