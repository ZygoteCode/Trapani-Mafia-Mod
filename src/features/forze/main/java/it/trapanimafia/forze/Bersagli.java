package it.trapanimafia.forze;

import it.trapanimafia.vehicles.Torretta;
import it.trapanimafia.world.gen.monument.CampoManovra;

import java.util.ArrayList;
import java.util.List;

/**
 * The long range (phase 28 [FA-47]): five things to aim at for each of the three places, plywood shapes and empty drums, and how what leaves the tube of the tracked one goes: in an arc, slowly enough to be seen, and where it comes down
 * there is a puff of dust and nothing else. The figures are of the game. Pure.
 */
final class Bersagli {
	/** How fast it goes and how much it falls, in blocks and ticks; for how long at the most. */
	static final double PASSO = 3.1, CADE = 0.034;
	static final int DURATA = 90, COLPI = 6;
	/** The marks on the sight: for how far away each is. */
	static final int[] TACCHE = {25, 40, 55, 70};

	/** One of them: in front of which place, what it is, its first block from the left of who looks at it. */
	record Bersaglio(String id, int piazzola, boolean sagoma, int u, int v) {
		String pezzo() {
			return sagoma ? "sagoma_veicolo" : "fusti_prova";
		}

		int largo() {
			return sagoma ? 4 : 2;
		}

		/** Its middle, across. */
		double mezzo() {
			return u - (largo() - 1) / 2.0;
		}
	}

	private static final int[][] DOVE = {{-7, 0, 1}, {8, 0, 0}, {-1, 1, 1}, {10, 1, 1}, {3, 2, 0}};
	static final List<Bersaglio> TUTTI = tutti();

	private Bersagli() {
	}

	private static List<Bersaglio> tutti() {
		List<Bersaglio> out = new ArrayList<>();
		for (int p = 0; p < CampoManovra.PIAZZOLE.length; p++) {
			for (int k = 0; k < DOVE.length; k++) {
				out.add(new Bersaglio(p + "/" + k, p, DOVE[k][2] == 1, CampoManovra.PIAZZOLE[p] + DOVE[k][0], CampoManovra.BERSAGLI_V[DOVE[k][1]]));
			}
		}
		return List.copyOf(out);
	}

	static List<Bersaglio> di(int place) {
		return TUTTI.stream().filter(b -> b.piazzola == place).toList();
	}

	/** Which of the three places a vehicle stands on, or -1. */
	static int piazzola(double u, double v) {
		for (int k = 0; k < CampoManovra.PIAZZOLE.length; k++) {
			if (Math.abs(u - CampoManovra.PIAZZOLE[k]) < 3.4 && v > CampoManovra.PIAZZOLA_V0 - 1 && v < CampoManovra.PIAZZOLA_V1) {
				return k;
			}
		}
		return -1;
	}

	/** Where it is after so many ticks, from its mouth and its way: {u, v, over the ground}. */
	static double[] dopo(double[] from, double[] way, double ticks) {
		return new double[] {from[0] + way[0] * PASSO * ticks, from[1] + way[1] * PASSO * ticks, from[2] + way[2] * PASSO * ticks - CADE * ticks * ticks / 2};
	}

	/** What happens to it. */
	record Fine(int ticks, double u, double v, double h, Bersaglio colpito) {
		/** Whether it ends on this side of the bank at the back, and between the two along the sides: any other way nobody shoots. */
		boolean dentro() {
			return u > -103 && u < 3 && v <= CampoManovra.BANCO_V0 + 7;
		}
	}

	/** How it ends: on one of those that are standing, or on the ground. */
	static Fine fine(double[] from, double[] way, List<Bersaglio> standing) {
		double[] a = from;
		for (int t = 1; t <= DURATA * 4; t++) {
			double[] b = dopo(from, way, t / 4.0);
			for (Bersaglio g : standing) {
				double plane = g.v;
				if (a[1] < plane && b[1] >= plane) {
					double f = (plane - a[1]) / Math.max(1e-9, b[1] - a[1]), u = a[0] + (b[0] - a[0]) * f, h = a[2] + (b[2] - a[2]) * f;
					if (Math.abs(u - g.mezzo()) <= g.largo() / 2.0 + 0.2 && h >= 0 && h <= (g.sagoma ? 2.7 : 2.0)) {
						return new Fine(Math.max(1, t / 4), u, plane, h, g);
					}
				}
			}
			if (b[2] <= CampoManovra.quota((int) Math.round(b[0]), (int) Math.round(b[1])) || b[1] > CampoManovra.FONDO) {
				return new Fine(Math.max(1, t / 4), b[0], b[1], Math.max(0, b[2]), null);
			}
			a = b;
		}
		return new Fine(DURATA, a[0], a[1], Math.max(0, a[2]), null);
	}

	/** How many degrees the tube has to rise to reach the level of the ground so far away, from as high as it is. */
	static double alzo(double far) {
		double best = 0, least = Double.MAX_VALUE;
		for (double a = Torretta.GIU; a <= Torretta.SU; a += 0.05) {
			double p = Math.toRadians(a), t = far / (PASSO * Math.cos(p)), h = Torretta.ALTA + PASSO * Math.sin(p) * t - CADE * t * t / 2;
			if (Math.abs(h - 1) < least) {
				least = Math.abs(h - 1);
				best = a;
			}
		}
		return best;
	}

	/** How a turn went: how many went down out of the shots there were. */
	static int voto(int hit) {
		return hit >= 4 ? 2 : hit >= 2 ? 1 : 0;
	}
}
