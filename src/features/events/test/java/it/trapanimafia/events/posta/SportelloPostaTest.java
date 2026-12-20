package it.trapanimafia.events.posta;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The post of phase 19 [UL-11]: hours, fares, the bills with their late fee, the queue of the pensions, the round of the postman. */
class SportelloPostaTest {
	@Test
	void theHours() {
		assertTrue(SportelloPosta.open(1, false, 9) && SportelloPosta.open(1, false, 19));
		assertFalse(SportelloPosta.open(1, false, 8), "not before twenty past eight");
		assertTrue(SportelloPosta.open(5, false, 12) && !SportelloPosta.open(5, false, 13), "Saturday morning");
		assertFalse(SportelloPosta.open(6, false, 10) || SportelloPosta.open(2, true, 10), "closed on Sundays and holidays");
		assertTrue(SportelloPosta.round(0, false, 9) && !SportelloPosta.round(0, false, 14), "the postman in the morning");
	}

	@Test
	void theFaresAndTheBills() {
		assertTrue(SportelloPosta.PACCO > SportelloPosta.RACCOMANDATA && SportelloPosta.RACCOMANDATA > SportelloPosta.COMMISSIONE);
		long luce = SportelloPosta.amount("luce");
		assertEquals(luce + SportelloPosta.COMMISSIONE, SportelloPosta.due(luce, 10, 15), "on time: the amount and the commission");
		assertEquals(luce + luce * SportelloPosta.LATE_PERCENT / 100 + SportelloPosta.COMMISSIONE, SportelloPosta.due(luce, 10, 10 + SportelloPosta.WITHIN + 1), "late: the fee");
		int bills = 0;
		for (long day = 0; day < 28; day++) {
			bills += SportelloPosta.billsDay(day, 3) ? 1 : 0;
		}
		assertEquals(28 / SportelloPosta.EVERY, bills, "every so many days");
		assertEquals(3, SportelloPosta.KINDS.size());
	}

	@Test
	void theQueueOfThePensions() {
		assertTrue(SportelloPosta.queue(0, false, 10) > SportelloPosta.queue(2, false, 10) * 2, "Monday of the pensions");
		assertEquals(0, SportelloPosta.queue(6, false, 10));
	}

	@Test
	void theRoundOfThePostman() {
		List<int[]> doors = new ArrayList<>();
		for (int k = 0; k < 80; k++) {
			doors.add(new int[] {k * 7 % 200, k * 13 % 160});
		}
		List<int[]> round = SportelloPosta.giro(doors, 0, 0);
		assertEquals(SportelloPosta.BOXES, round.size());
		Set<String> seen = new HashSet<>();
		for (int[] d : round) {
			assertTrue(seen.add(d[0] + "," + d[1]), "every letterbox once");
		}
		assertEquals(-1, SportelloPosta.at(30, 8.5, 8));
		assertEquals(0, SportelloPosta.at(30, 8.5, 8.5));
		assertEquals(4, SportelloPosta.at(30, 8.5, 8.5 + (4.5 * SportelloPosta.MINUTES_A_BOX) / 60.0), "a letterbox every minute and a half");
		assertEquals(30, SportelloPosta.at(30, 8.5, 13.5), "the round done");
	}
}
