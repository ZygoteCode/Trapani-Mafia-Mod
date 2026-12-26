package it.trapanimafia.provincia.fuoco;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The runs of the aircraft over a fire (phase 20 [PV-15]): from far off to the point and away, without a jump, never into the ground. */
class VoloTest {
	@Test
	void thereAndAway() {
		for (boolean plane : new boolean[] {false, true}) {
			for (double turn : new double[] {0.6, -1.9, 3.0, 0}) {
				Volo v = new Volo(1, plane, !plane && turn > 0, 1000, 500, 80, -300, 0.6, -0.8, Math.cos(turn), Math.sin(turn));
				assertNull(v.at(999));
				assertNull(v.at(1001 + v.lungo()));
				Volo.Punto before = null;
				double least = 1e9;
				for (int t = 0; t <= v.lungo(); t++) {
					Volo.Punto p = v.at(1000 + t);
					assertNotNull(p);
					assertTrue(p.y() >= 80 + 20, "over the ground");
					double far = Math.hypot(p.x() - 500, p.z() + 300);
					least = Math.min(least, far);
					if (before != null) {
						double step = Math.sqrt(Math.pow(p.x() - before.x(), 2) + Math.pow(p.y() - before.y(), 2) + Math.pow(p.z() - before.z(), 2));
						assertTrue(step < v.speed() * 1.5 + 0.2, (plane ? "plane" : "helicopter") + " at " + t + ": a step of " + step);
						assertTrue(Math.abs(Volo.wrap(p.yaw() - before.yaw())) < 9, "it does not spin round: " + (p.yaw() - before.yaw()));
					}
					assertEquals(t < v.alLancio(), p.carico(), "it has its water until the drop");
					before = p;
				}
				assertTrue(least < 2, "it passes over the fire: " + least);
				assertTrue(Math.hypot(v.at(1000).x() - 500, v.at(1000).z() + 300) > 1200, "it comes from far off");
			}
		}
	}

	@Test
	void theLevelsOfTheDanger() {
		assertEquals(Rischio.Livello.BASSO, Rischio.livello(10));
		assertEquals(Rischio.Livello.ESTREMO, Rischio.livello(95));
		assertFalse(Rischio.livello(60) == Rischio.Livello.ESTREMO);
	}
}
