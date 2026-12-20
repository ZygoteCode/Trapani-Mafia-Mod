package it.trapanimafia.civic;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DailyEvents;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Parking (phase 19 [UL-17, UL-18]): the cost at the meter, the daily cap, the hours, the second row, the rounds. */
class SostaPagamentoTest {
	@Test
	void costAndHours() {
		assertEquals(50, SostaPagamento.cost(0.2), "half an hour at least");
		assertEquals(150, SostaPagamento.cost(1.5));
		assertEquals(600, SostaPagamento.cost(11), "never more than the day");
		long monday = 0;
		while (CityCalendar.weekday(monday) != 0 || CityCalendar.holiday(monday) || DailyEvents.bathing(monday)) {
			monday++;
		}
		assertTrue(SostaPagamento.paid(monday, 10));
		assertFalse(SostaPagamento.paid(monday, 21), "free in the evening");
		long sunday = monday + 6;
		while (DailyEvents.bathing(sunday) || CityCalendar.weekday(sunday) != 6) {
			sunday += 7;
		}
		assertFalse(SostaPagamento.paid(sunday, 10), "free on Sunday out of the summer");
		assertTrue(SostaPagamento.secondRow(1.2));
		assertFalse(SostaPagamento.secondRow(4.0), "at the kerb");
	}

	@Test
	void theRounds() {
		int found = 0;
		for (long h = 0; h < 3000; h++) {
			found += SostaPagamento.found(new UUID(h * 31, h * 17 + 5), h, SostaPagamento.FOUND_UNPAID) ? 1 : 0;
		}
		assertTrue(found > 800 && found < 1200, "one time in three: " + found);
		UUID car = new UUID(1, 2);
		assertEquals(SostaPagamento.found(car, 50, 3), SostaPagamento.found(car, 50, 3), "the same for the same car and hour");
	}
}
