package it.trapanimafia.vehicles;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** How the two heavy ones of the training ground answer to who drives them (phase 28 [FA-42, FA-44]). */
class CorazzatiTest {
	/** How many ticks from standing to a pace, with the pedal down. */
	private static int ticks(VehicleType kind, double share) {
		float v = 0;
		int n = 0;
		while (v < kind.maxSpeed() * share && n < 5_000) {
			v = Guida.spinta(kind, v, 1, kind.maxSpeed());
			n++;
		}
		return n;
	}

	/** Fifty-five and thirty-five an hour; heavy to start, sure to stop. */
	@Test
	void theirPace() {
		assertEquals(55, Guida.chilometriOra(VehicleType.BLINDATO), 1.5);
		assertEquals(35, Guida.chilometriOra(VehicleType.CINGOLATO), 1.5);
		int wheels = ticks(VehicleType.BLINDATO, 0.9), car = ticks(VehicleType.UTILITARIA, 0.9);
		assertTrue(wheels > car * 1.8 && wheels < 100, "the wheeled one takes " + wheels + " ticks, a car " + car);
		for (VehicleType kind : new VehicleType[] {VehicleType.BLINDATO, VehicleType.CINGOLATO}) {
			float v = kind.maxSpeed();
			double gone = 0;
			int n = 0;
			while (v > 0) {
				v = Guida.spinta(kind, v, -1, kind.maxSpeed());
				gone += v * Guida.PASSO;
				n++;
			}
			assertTrue(gone < 12 && n < 40, kind + " stops in " + gone + " blocks");
			for (int k = 0; k < 200; k++) {
				v = Guida.spinta(kind, v, -1, kind.maxSpeed());
			}
			assertEquals(-kind.maxReverse(), v, 1e-6);
			assertEquals(0, Guida.spinta(kind, 0.001f, 0, kind.maxSpeed()), 1e-6);
		}
	}

	/** On wheels nothing turns while it stands, and in a bend it is slower than a car; on tracks it turns where it stands, less when it runs, the other way when it goes back. */
	@Test
	void theirBends() {
		assertEquals(0, Guida.sterza(VehicleType.BLINDATO, 0, 1));
		float wheels = Guida.sterza(VehicleType.BLINDATO, VehicleType.BLINDATO.maxSpeed(), 1);
		assertTrue(wheels < Guida.sterza(VehicleType.UTILITARIA, VehicleType.UTILITARIA.maxSpeed(), 1) * 0.6);
		double radius = VehicleType.BLINDATO.maxSpeed() * Guida.PASSO / Math.toRadians(wheels);
		assertTrue(radius > 16 && radius < 32, "at full pace it needs " + radius + " blocks: more than a corner of the ring has");
		float still = Guida.sterza(VehicleType.CINGOLATO, 0, 1), runs = Guida.sterza(VehicleType.CINGOLATO, VehicleType.CINGOLATO.maxSpeed(), 1);
		assertTrue(still > 2 && runs < still * 0.6 && runs > 0, still + " and " + runs);
		assertTrue(Guida.sterza(VehicleType.CINGOLATO, -0.05f, 1) < 0);
		assertTrue(360 / still < 160, "a whole turn in " + 360 / still + " ticks");
	}

	/** The turret goes after the eyes of who aims, not faster than it can, the short way round, and its tube only so far. */
	@Test
	void theTurret() {
		Torretta t = Torretta.AVANTI;
		int n = 0;
		while (Math.abs(t.giro() - 90) > 0.01 && n < 100) {
			Torretta then = t.segue(120, -40, 30);
			assertTrue(Math.abs(then.giro() - t.giro()) <= Torretta.GIRA + 1e-4 && Math.abs(then.alza() - t.alza()) <= Torretta.SALE + 1e-4);
			t = then;
			n++;
		}
		assertTrue(n >= 28 && n <= 30, n + " ticks for a quarter");
		assertEquals(Torretta.SU, t.alza(), 1e-4);
		Torretta back = new Torretta(170, 0).segue(-170, 30, 0);
		assertTrue(back.giro() > 170, "the short way: " + back.giro());
		for (int k = 0; k < 40; k++) {
			back = back.segue(-170, 80, 0);
		}
		assertEquals(Torretta.GIU, back.alza(), 1e-4);
		for (int k = 0; k < 80; k++) {
			back = back.torna();
		}
		assertTrue(back.avanti());
		// ahead of a vehicle that looks south the mouth is towards more z
		double[] m = Torretta.AVANTI.bocca(10, 64, 20, 0);
		assertTrue(m[2] > 21 && Math.abs(m[0] - 10) < 1e-9 && m[5] > 0.99);
	}
}
