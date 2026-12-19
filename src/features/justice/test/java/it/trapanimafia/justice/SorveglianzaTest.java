package it.trapanimafia.justice;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The special surveillance: the obligation to sign every fourth day, until the last day. */
class SorveglianzaTest {
	@Test
	void signEveryFourthDay() {
		long until = 100;
		int days = 0;
		for (long day = 44; day <= 110; day++) {
			days += Sorveglianza.signDay(until, day) ? 1 : 0;
		}
		assertEquals(15, days, "from day 44 to day 100, one day in four, the last included");
	}
}
