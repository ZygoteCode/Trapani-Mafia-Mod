package it.trapanimafia.forze;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.forze.Inseguimento.Punta;
import it.trapanimafia.forze.Ventomuto.Ore;
import it.trapanimafia.world.gen.monument.CampoManovra;
import it.trapanimafia.world.gen.monument.Column;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The station that follows a model aeroplane, and the model aeroplane (phase 28 [FA-46]). */
class InseguimentoTest {
	/** Over the long range and nowhere else: never over who looks on, never over the fence; closed, without a jump, at a pace a toy may have. */
	@Test
	void theWay() {
		int n = Aeromodello.giro();
		assertTrue(n > 900 && n < 1_600, n + " ticks a round");
		double[] last = Aeromodello.pianta(0);
		double quick = 0, slow = 9;
		for (double t = 0.5; t <= n + 1; t += 0.5) {
			double[] p = Aeromodello.pianta(t);
			double step = Math.sqrt(Math.pow(p[0] - last[0], 2) + Math.pow(p[1] - last[1], 2) + Math.pow(p[2] - last[2], 2)) * 2;
			assertTrue(step < 1.3, "it jumps by " + step + " at " + t);
			quick = Math.max(quick, step);
			slow = Math.min(slow, step);
			assertTrue(p[0] > -CampoManovra.SINISTRA + 6 && p[0] < CampoManovra.TERRAZZA_U0 - 6, "it is over " + p[0] + "," + p[1]);
			assertTrue(p[1] > CampoManovra.PIAZZOLA_V1 + 4 && p[1] < CampoManovra.BANCO_V0 + 4, "it is over " + p[0] + "," + p[1]);
			assertTrue(p[2] > 9 && p[2] < 45, "so high: " + p[2]);
			last = p;
		}
		assertTrue(quick > 1.6 * slow, "now slowly, now quickly: " + slow + " " + quick);
		// the station can always point at it
		double[] at = Inseguimento.posto();
		for (int t = 0; t < n; t += 4) {
			double[] w = Aeromodello.dove(t, 1);
			double flat = Math.hypot(w[0] - at[0], w[2] - at[2]), rise = Math.toDegrees(Math.atan2(w[1] - at[1] - Inseguimento.ASSE, flat));
			assertTrue(flat > 9 && rise > Inseguimento.GIU && rise < Inseguimento.SU, "at " + t + ": " + flat + " away, " + rise + " up");
			assertTrue(Math.abs(w[5]) <= 52 && Math.abs(w[4]) < 50);
		}
	}

	/** Its place is free of everything, and beside the three of the vehicles. */
	@Test
	void thePlace() {
		CampoManovra field = CampoManovra.di(Terrequiete.zona());
		assertNotNull(field);
		for (int du = -2; du <= 2; du++) {
			for (int dv = -3; dv <= 2; dv++) {
				int u = (int) Math.round(Inseguimento.POSTO_U) + du, v = (int) Math.round(Inseguimento.POSTO_V) + dv;
				Column c = field.plan(Terrequiete.zona().x(u, v), Terrequiete.zona().z(u, v), new Column());
				assertTrue(c.get(1) == null || c.get(1).equals(Column.AIR) || c.get(1).contains("grass") || c.get(1).contains("poppy"), u + "," + v + ": " + c.get(1));
				assertEquals(0, CampoManovra.quota(u, v));
			}
		}
		assertEquals(-1, Bersagli.piazzola(Inseguimento.POSTO_U, Inseguimento.POSTO_V));
	}

	/** On the mornings somebody works there; never on a silent day. */
	@Test
	void when() {
		int days = 0;
		for (long d = 0; d < 28 * 6; d++) {
			Ore o = Ventomuto.cielo(d);
			if (o == null) {
				assertEquals(0, Ventomuto.vola(d, 10));
				continue;
			}
			days++;
			assertTrue(Terrequiete.lavora(d, o.da()) && Terrequiete.lavora(d, o.a()) && !VoliMilitari.silenzio(d), "day " + d);
			assertEquals(1, Ventomuto.vola(d, (o.da() + o.a()) / 2));
			assertEquals(0, Ventomuto.vola(d, o.da() - 0.01));
			assertEquals(0, Ventomuto.vola(d, o.a() + 0.01));
			assertTrue(Ventomuto.giorno(d) == Ventomuto.Giorno.GRANDE || CityCalendar.weekday(d) == 3);
		}
		assertTrue(days > 14, days + " mornings in six years");
	}

	/** Somebody who looks {@code late} ticks behind it, and shakes a little: the part of a round it is in the ring. */
	private static int mano(int late, double shake, double[] stares) {
		double[] p = Inseguimento.posto();
		Punta now = Punta.RIPOSO;
		int in = 0, n = Aeromodello.giro();
		for (int t = -40; t < n; t++) {
			double[] seen = Aeromodello.dove(t - late, 1);
			double dx = seen[0] - p[0], dy = seen[1] - p[1] - Inseguimento.ASSE, dz = seen[2] - p[2];
			float yaw = stares != null ? (float) stares[0] : (float) (Math.toDegrees(Math.atan2(-dx, dz)) + shake * Math.sin(t * 0.21)), pitch = stares != null ? (float) stares[1] : (float) (-Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz))) + shake * Math.sin(t * 0.17 + 1));
			now = now.segue(yaw, pitch, (float) p[3]);
			if (t >= 0 && Inseguimento.fuori(now, p[0], p[1], p[2], (float) p[3], Aeromodello.dove(t, 1)) < Inseguimento.ANELLO) {
				in++;
			}
		}
		return in * 100 / n;
	}

	/** A good hand keeps it, a slow one keeps some of it, who looks at a cloud nothing. */
	@Test
	void theHand() {
		int sharp = mano(0, 0.4, null), good = mano(3, 0.8, null), slow = mano(12, 1.5, null), none = mano(0, 0, new double[] {-90, -20});
		System.out.println("stazione: " + sharp + " " + good + " " + slow + " " + none);
		assertTrue(sharp >= good && good > slow && slow > none, sharp + " " + good + " " + slow + " " + none);
		assertEquals(2, Inseguimento.voto(good), "a good hand: " + good);
		assertTrue(Inseguimento.voto(slow) < 2, "a slow one: " + slow);
		assertEquals(0, Inseguimento.voto(none));
	}

	/** It turns no faster than its gear, stops at its ends, and comes to rest. */
	@Test
	void theGear() {
		Punta p = Punta.RIPOSO;
		for (int t = 0; t < 200; t++) {
			Punta then = p.segue(170, -90, 0);
			assertTrue(Math.abs(Inseguimento.gradi(then.giro() - p.giro())) <= Inseguimento.GIRA + 1e-3 && Math.abs(then.alza() - p.alza()) <= Inseguimento.SALE + 1e-3);
			p = then;
		}
		assertEquals(170, p.giro(), 0.5);
		assertEquals(Inseguimento.SU, p.alza(), 0.5);
		for (int t = 0; t < 400; t++) {
			p = p.torna();
		}
		assertEquals(Punta.RIPOSO.giro(), p.giro(), 0.1);
		assertEquals(Punta.RIPOSO.alza(), p.alza(), 0.1);
		double[] w = new Punta(0, 0).verso(0);
		assertTrue(Math.abs(w[0]) < 1e-9 && w[2] > 0.999, "ahead is ahead");
		assertFalse(new Punta(90, 0).verso(0)[0] > 0, "right is right: with yaw 0 one looks south, and west is on the right");
	}
}
