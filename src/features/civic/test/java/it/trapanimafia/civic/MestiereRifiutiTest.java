package it.trapanimafia.civic;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The player on the collection crew (phase 19 [UL-3]): grades, pay, gestures; the absent-minded neighbours and their wrong bins. */
class MestiereRifiutiTest {
	@Test
	void gradesAndPay() {
		assertEquals(0, OperatoreEcologico.grade(0));
		assertEquals(0, OperatoreEcologico.grade(4));
		assertEquals(1, OperatoreEcologico.grade(5), "five shifts: experienced operator, the vest");
		assertEquals(2, OperatoreEcologico.grade(15), "fifteen: crew chief");
		assertEquals(2, OperatoreEcologico.grade(200));
		assertEquals(4 * 450, OperatoreEcologico.pay(0, OperatoreEcologico.SHIFT), "four hours at the first pay");
		assertEquals(4 * 800, OperatoreEcologico.pay(2, OperatoreEcologico.SHIFT * 3), "never more than the four hours");
		assertEquals(450, OperatoreEcologico.pay(0, 1100), "by the quarter of an hour: one hour");
		assertEquals(Math.round(450 * 1.25), OperatoreEcologico.pay(0, 1250));
		assertEquals(0, OperatoreEcologico.pay(1, 200));
	}

	@Test
	void gestures() {
		assertEquals(1000 / 20, OperatoreEcologico.GESTURE, "a bin is three minutes of the shift: a twentieth of an hour");
		assertEquals(4000, OperatoreEcologico.SHIFT, "four hours");
		assertTrue(OperatoreEcologico.hours(5.5) && OperatoreEcologico.hours(8.9) && OperatoreEcologico.hours(21.5));
		assertFalse(OperatoreEcologico.hours(9.0) || OperatoreEcologico.hours(14) || OperatoreEcologico.hours(23.2) || OperatoreEcologico.hours(3));
	}

	@Test
	void oneNeighbourInTwenty() {
		int absent = 0, all = 0;
		for (int k = 0; k < 2000; k++) {
			UUID who = new UUID(k * 7919L, k * 104729L + 17);
			for (long day = 0; day < 28; day++) {
				all++;
				absent += Rifiuti.distratto(who, day) ? 1 : 0;
			}
		}
		double share = absent / (double) all;
		assertTrue(share > 0.035 && share < 0.065, "one in twenty: " + share);
		UUID one = new UUID(5, 7);
		assertEquals(Rifiuti.distratto(one, 12), Rifiuti.distratto(one, 12), "always the same on a day");
		for (String f : RifiutiCalendario.FRACTIONS) {
			assertNotEquals(RifiutiCalendario.colour(f), Rifiuti.wrong(f), "the wrong bin is another colour: " + f);
		}
	}
}
