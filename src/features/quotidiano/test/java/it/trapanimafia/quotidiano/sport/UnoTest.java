package it.trapanimafia.quotidiano.sport;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** One against one at the hoop, played to the end without the game (phase 32 [NC3-105, NC3-106]): two people of the town, and a player who lets go at the right moment, or too soon, or anyhow. */
class UnoTest {
	/** How a made-up player lets go: the tick they hold until. */
	private interface Mano {
		int tiene(java.util.SplittableRandom r);
	}

	private record Esito(int vince, int punti, int altri, int tiri, int dentro, long dura) {
	}

	private static Esito partita(long seed, Mano hand, double grade) {
		Uno g = new Uno(seed, 12.4, 7.2);
		g.due[1].grado = grade;
		g.due[0].grado = 0.5;
		java.util.SplittableRandom r = new java.util.SplittableRandom(seed * 7 + 1);
		int shots = 0, in = 0, hold = -1;
		double u = 6, v = 1, toU = 4, toV = 0;
		long next = 0, now = 0;
		for (; now < Uno.DURA * 2 && g.vince < 0; now++) {
			if (hand != null) {
				Uno.Atleta me = g.due[0], him = g.due[1];
				boolean mine = g.palla == 0;
				if (me.mira >= 0) {
					if (now - me.mira >= hold) {
						g.lascia(0, now);
					}
				} else if (mine && !g.fermi(now)) {
					double far = Math.hypot(u, v), near = Math.hypot(u - him.u, v - him.v);
					if (!g.pulita) {
						toU = g.arco() + 0.9;
						toV = v;
					} else if (now >= next) {
						next = now + 22 + r.nextInt(20);
						double a = (r.nextDouble() - 0.5) * 2, d = 2.5 + r.nextDouble() * 3;
						toU = Math.cos(a) * d;
						toV = Math.sin(a) * d;
					}
					if (g.pulita && far < 6 && (near > 1.5 || r.nextInt(40) == 0)) {
						hold = hand.tiene(r);
						g.preme(0, now);
					}
				} else if (g.volo != null) {
					double[] p = g.volo.a(Math.max(now, g.volo.scende(1.7)));
					toU = p[0];
					toV = p[2];
				} else if (g.palla == 1) {
					if (him.mira >= 0 && now - him.mira == 5 && Math.hypot(u - him.u, v - him.v) < 1.8) {
						g.preme(0, now); // up with them, as anybody would
					}
					double far = Math.hypot(him.u, him.v), k = Math.max(0, far - 1.2) / Math.max(0.1, far);
					toU = him.u * k;
					toV = him.v * k;
				}
				double du = toU - u, dv = toV - v, far = Math.hypot(du, dv), step = Math.min(far, g.due[0].mira >= 0 ? 0 : 0.2);
				if (far > 0.05) {
					u += du / far * step;
					v += dv / far * step;
				}
				g.sta(0, u, v);
			}
			g.tick(now);
			for (Uno.Fatto f : g.fatti()) {
				if (f.chi() == 0 && f.cosa() == Uno.Cosa.TIRO) {
					shots++;
				} else if (f.chi() == 0 && f.cosa() == Uno.Cosa.CANESTRO) {
					in++;
				}
			}
		}
		return new Esito(g.vince, g.due[0].punti, g.due[1].punti, shots, in, now);
	}

	@Test
	void aMatchBetweenTwoPeopleEndsAndIsAMatch() {
		int first = 0;
		long all = 0;
		for (int k = 0; k < 60; k++) {
			Esito e = partita(900 + k, null, 0.5);
			assertTrue(e.vince >= 0, "it ends");
			assertTrue(Math.max(e.punti, e.altri) >= Uno.A || e.dura >= Uno.DURA, e.toString());
			first += e.vince == 0 ? 1 : 0;
			all += e.dura;
		}
		assertTrue(first > 15 && first < 45, "neither side is the lucky one: " + first);
		double minutes = all / 60.0 / 1200;
		assertTrue(minutes > 1 && minutes < 5.5, "a match lasts " + minutes + " minutes");
	}

	@Test
	void theRightMomentWinsAndTheWrongOneLoses() {
		int right = 0, soon = 0, in = 0, shots = 0, wildIn = 0, wildShots = 0;
		long all = 0;
		for (int k = 0; k < 60; k++) {
			Esito a = partita(100 + k, r -> Uno.MEGLIO, 0.46), b = partita(100 + k, r -> 5, 0.46), c = partita(300 + k, r -> 4 + r.nextInt(12), 0.46);
			right += a.vince == 0 ? 1 : 0;
			soon += b.vince == 0 ? 1 : 0;
			in += a.dentro;
			shots += a.tiri;
			wildIn += b.dentro;
			wildShots += b.tiri;
			all += a.dura;
			assertTrue(c.vince >= 0);
		}
		System.out.printf("right %d of 60, too soon %d; in %.2f and %.2f; %.1f minutes%n", right, soon, in / (double) shots, wildIn / (double) wildShots, all / 60.0 / 1200);
		assertTrue(right > 32 && right > soon + 20, "who has the moment wins more often: " + right + " against " + soon);
		assertTrue(soon < 22, "who lets go too soon loses more often: " + soon);
		assertTrue(in / (double) shots > 0.55, "a precise shooter scores: " + in / (double) shots);
		assertTrue(wildIn / (double) wildShots < 0.34, "a hasty one does not: " + wildIn / (double) wildShots);
	}

	@Test
	void theOthersFollowTheLastFive() {
		Bravura b = Bravura.NUOVA;
		double start = b.grado();
		for (int k = 0; k < 3; k++) {
			b = b.con(false);
		}
		assertTrue(b.grado() < start - 0.15, "after three lost they are kinder");
		for (int k = 0; k < 9; k++) {
			b = b.con(true);
		}
		assertEquals(5, b.ultime().size());
		assertTrue(b.grado() > start + 0.3 && b.grado() <= 0.85);
	}

	@Test
	void aBallGoesWhereItIsAimed() {
		for (double[] to : List.of(new double[] {0, 3.05, 0}, new double[] {-3, 0.1, 4}, new double[] {11, 0.1, -2})) {
			Volo f = Volo.arco(5, 2.3, 1, to[0], to[1], to[2], 0.8, Volo.G, 40);
			double[] at = f.a(f.scende(to[1]));
			assertEquals(to[0], at[0], 1e-6);
			assertEquals(to[1], at[1], 1e-6);
			assertEquals(to[2], at[2], 1e-6);
			assertEquals(Volo.durata(2.3, to[1], 0.8, Volo.G), f.scende(to[1]) - 40, 1e-6);
		}
		Campo c = new Campo("x", 100, -40, 3, 4, 14, 7, 12);
		for (double u = -14; u <= 14; u += 3.5) {
			double[] w = c.mondo(u, u / 3), back = c.campo(w[0], w[1]);
			assertEquals(u, back[0], 1e-9);
			assertEquals(u / 3, back[1], 1e-9);
		}
		Volo f = Volo.arco(2, 1, 1, 8, 1, -3, 1, Volo.G, 0), m = c.mondo(f);
		double[] a = f.a(17), b = m.a(17), w = c.mondo(a[0], a[2]);
		assertEquals(w[0], b[0], 1e-9);
		assertEquals(a[1] + 12, b[1], 1e-9);
		assertEquals(w[1], b[2], 1e-9);
	}
}
