package it.trapanimafia.civic;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The shift of the Polizia Municipale of phase 19 [UL-44]: the body that directs, the changes, the checks, the grades and the pay. */
class TurnoVigileTest {
	@Test
	void whoSeesTheSideGoes() {
		// a main street along x: looking east or west one faces it, looking north or south one shows it the side
		assertFalse(TurnoVigile.mainGoes(-90, 1, 0, true), "looking along the main street, it waits");
		assertFalse(TurnoVigile.mainGoes(90, 1, 0, true));
		assertTrue(TurnoVigile.mainGoes(0, 1, 0, false), "looking across it, it goes");
		assertTrue(TurnoVigile.mainGoes(180, 1, 0, false));
		assertTrue(TurnoVigile.mainGoes(45, 1, 0, true) && !TurnoVigile.mainGoes(45, 1, 0, false), "on the diagonal the hand stays as it was");
		// a street askew: turning a full circle each street goes twice (after a first turn, so as not to begin half way through a change)
		int changes = 0;
		boolean go = true;
		for (int yaw = 0; yaw < 720; yaw++) {
			boolean next = TurnoVigile.mainGoes(yaw, 0.8, 0.6, go);
			changes += yaw >= 360 && next != go ? 1 : 0;
			go = next;
		}
		assertEquals(4, changes);
	}

	@Test
	void theChangesInTheirTime() {
		assertEquals(TurnoVigile.Cambio.PRESTO, TurnoVigile.judge(3));
		assertEquals(TurnoVigile.Cambio.GIUSTO, TurnoVigile.judge(20));
		assertEquals(TurnoVigile.Cambio.TARDI, TurnoVigile.judge(50));
		assertTrue(TurnoVigile.MOST < TurnoVigile.HORNS, "the horns come after the good time is over");
		assertEquals(3, TurnoVigile.points(TurnoVigile.Cambio.GIUSTO, true), "the whistle before the change");
		assertEquals(0, TurnoVigile.points(TurnoVigile.Cambio.PRESTO, true));
	}

	@Test
	void theGradesAndThePay() {
		assertEquals(0, TurnoVigile.grade(0));
		assertEquals(1, TurnoVigile.grade(4));
		assertEquals(2, TurnoVigile.grade(30));
		assertEquals(0, TurnoVigile.pay(0, 300), "nothing for a glance at the crossing");
		assertEquals(1_275, TurnoVigile.pay(0, TurnoVigile.SHIFT), "an hour and a half of the auxiliary");
		assertEquals(TurnoVigile.pay(2, TurnoVigile.SHIFT), TurnoVigile.pay(2, 9_000), "never more than the shift");
		assertTrue(TurnoVigile.counts(TurnoVigile.SHIFT, 6, 0) && TurnoVigile.counts(TurnoVigile.SHIFT, 0, 3) && !TurnoVigile.counts(400, 20, 0));
		assertTrue(TurnoVigile.admitted("", 0) && !TurnoVigile.admitted("famiglia", 0) && !TurnoVigile.admitted("", 20));
	}

	@Test
	void mostCarsAreInOrder() {
		int zone = 0, outside = 0, parked = 0, n = 4_000;
		for (int k = 0; k < n; k++) {
			long car = k * 7_919L + 13;
			zone += TurnoVigile.papers(car, 5, true).regular() ? 0 : 1;
			TurnoVigile.Controllo c = TurnoVigile.papers(car, 5, false);
			assertTrue(c != TurnoVigile.Controllo.SENZA_PERMESSO && c != TurnoVigile.Controllo.PERMESSO_SCADUTO, "no permit is asked outside the zone");
			outside += c.regular() ? 0 : 1;
			parked += TurnoVigile.parked(car, 100, true).regular() ? 0 : 1;
			assertTrue(TurnoVigile.parked(car, 100, false).regular(), "free hours, no ticket");
			assertEquals(TurnoVigile.papers(car, 5, true), TurnoVigile.papers(car, 5, true), "the same car, the same answer");
		}
		assertTrue(zone > n * 0.24 && zone < n * 0.36, "in the zone about three in ten: " + zone);
		assertTrue(outside > n * 0.03 && outside < n * 0.09, "outside about one in twenty: " + outside);
		assertTrue(parked > n * 0.15 && parked < n * 0.25, "one ticket in five has run out: " + parked);
	}
}
