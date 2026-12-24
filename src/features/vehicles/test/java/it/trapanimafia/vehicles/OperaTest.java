package it.trapanimafia.vehicles;

import org.junit.jupiter.api.Test;

import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The ladder and the crane of the fire brigade (phase 26 [VF-5]): the legs first, then up, round and out; back the same way; the basket ends up where it was sent. */
class OperaTest {
	@Test
	void firstTheLegsThenTheLadder() {
		Opera o = new Opera(80, 50, 0.7f, 1000, false);
		assertTrue(o.posa(1000).ferma());
		Opera.Posa early = o.posa(1030), late = o.posa(1000 + Opera.TUTTO);
		assertTrue(early.gambe() > 0.5 && early.alza() == 0 && early.allunga() == 0, "nothing goes up before it stands on its legs");
		assertEquals(1, late.gambe());
		assertEquals(80, late.giro(), 1e-4);
		assertEquals(50, late.alza(), 1e-4);
		assertEquals(0.7, late.allunga(), 1e-4);
		Opera.Posa before = o.posa(1000);
		for (int t = 0; t <= Opera.TUTTO; t++) {
			Opera.Posa p = o.posa(1000 + t);
			assertTrue(p.gambe() >= before.gambe() && p.giro() >= before.giro() && p.alza() >= before.alza() && p.allunga() >= before.allunga(), "at " + t);
			assertTrue(p.allunga() == 0 || p.alza() > 49, "it slides out only when it is up");
			assertTrue(p.giro() == 0 || p.alza() > 20, "it turns only over the cab");
			before = p;
		}
	}

	@Test
	void itFoldsAsItCameOut() {
		Opera o = new Opera(-60, 40, 0.3f, 500, false), back = o.chiudi(2000);
		assertSame(back, back.chiudi(2100));
		for (int t = 0; t <= Opera.TUTTO; t += 10) {
			assertEquals(o.posa(500 + Opera.TUTTO - t), back.posa(2000 + t));
		}
		assertTrue(back.posa(2000 + Opera.TUTTO).ferma() && back.ferma(2000 + Opera.TUTTO));
		// called back while it is still going out: it goes out first
		assertEquals(500 + Opera.TUTTO, o.chiudi(520).da());
		assertTrue(Opera.FERMA.posa(123_456).ferma());
	}

	@Test
	void theBasketGoesWhereItIsSent() {
		SplittableRandom rng = new SplittableRandom(26);
		for (VehicleType kind : new VehicleType[] {VehicleType.AUTOSCALA, VehicleType.AUTOGRU}) {
			Opera.Braccio b = Opera.braccio(kind);
			for (int k = 0; k < 400; k++) {
				double x = rng.nextDouble(-500, 500), z = rng.nextDouble(-500, 500), y = 60 + rng.nextInt(20), a = rng.nextDouble(Math.PI * 2), far = rng.nextDouble(b.corto(), 12), up = rng.nextDouble(0, 9);
				float yaw = (float) rng.nextDouble(-180, 180);
				double tx = x + Math.cos(a) * far, tz = z + Math.sin(a) * far, ty = y + b.alto() + up;
				Opera o = Opera.verso(kind, x, y, z, yaw, tx, ty, tz, 0);
				double[] at = o.punta(kind);
				double w = Math.toRadians(yaw), fx = -Math.sin(w), fz = Math.cos(w);
				double ex = x + fx * at[0] - fz * at[1], ez = z + fz * at[0] + fx * at[1], ey = y + at[2];
				assertTrue(o.allunga() >= 0 && o.allunga() <= 1 && Math.abs(o.giro()) <= 180 && o.alza() >= 0 && o.alza() <= 76);
				if (o.allunga() < 1 && o.alza() > 6.01 && Math.hypot(Math.hypot(tx - (x - fx * b.dietro()), tz - (z - fz * b.dietro())) + b.spalla(), up) > b.corto()) {
					assertEquals(0, Math.sqrt((ex - tx) * (ex - tx) + (ey - ty) * (ey - ty) + (ez - tz) * (ez - tz)), 0.15, kind + " " + o);
				}
			}
			// nearer than it is long: never past the wall, over the point instead
			Opera o = Opera.verso(kind, 0, 64, 0, 0, -4, 66, -b.dietro(), 0);
			double[] at = o.punta(kind);
			assertEquals(4, at[1], 0.3, "at the wall, not through it");
			assertTrue(at[2] > 2, "and over it");
			assertEquals(0, o.allunga());
		}
	}
}
