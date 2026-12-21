package it.trapanimafia.civic.lavori;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The flagman's shift (phase 19 [UL-19]). */
class TurnoMoviereTest {
	@Test
	void theChanges() {
		assertEquals(TurnoMoviere.Cambio.PRESTO, TurnoMoviere.judge(TurnoMoviere.LEAST - 1));
		assertEquals(TurnoMoviere.Cambio.GIUSTO, TurnoMoviere.judge(TurnoMoviere.LEAST));
		assertEquals(TurnoMoviere.Cambio.GIUSTO, TurnoMoviere.judge(TurnoMoviere.MOST));
		assertEquals(TurnoMoviere.Cambio.TARDI, TurnoMoviere.judge(TurnoMoviere.MOST + 1));
		assertTrue(TurnoMoviere.HORNS > TurnoMoviere.MOST, "one is late before the horns");
	}

	@Test
	void thePay() {
		assertEquals(0, TurnoMoviere.pay(TurnoMoviere.PAID_FROM - 1, 5), "nothing for who left at once");
		assertEquals(3 * TurnoMoviere.HOURLY, TurnoMoviere.pay(TurnoMoviere.SHIFT, 0), "three hours");
		assertEquals(3 * TurnoMoviere.HOURLY + 4 * TurnoMoviere.GOOD, TurnoMoviere.pay(TurnoMoviere.SHIFT, 4));
		assertEquals(TurnoMoviere.pay(TurnoMoviere.SHIFT, 25), TurnoMoviere.pay(TurnoMoviere.SHIFT * 3, 400), "never more than three hours and twenty-five changes");
		// with the time to clear the street there is room for a handful of changes, good ones at an easy pace
		int most = TurnoMoviere.SHIFT / 20 / (TurnoMoviere.LEAST + 10), easy = TurnoMoviere.SHIFT / 20 / (TurnoMoviere.MOST + 10);
		assertTrue(most <= 9 && easy >= 3, most + " changes at the most, " + easy + " without hurry");
	}
}
