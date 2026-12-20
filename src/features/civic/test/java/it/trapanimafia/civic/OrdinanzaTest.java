package it.trapanimafia.civic;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DailyEvents;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The ordinances on the streets (phase 19 [UL-14]): the days, the summer, the hours, the kinds of vehicle, no overlap that contradicts. */
class OrdinanzaTest {
	@Test
	void daysHoursKinds() {
		assertEquals(3, Ordinanze.ALL.size());
		long thursday = 7 * 10 + 3;
		assertNotNull(Ordinanze.against("Via Ilio", "UTILITARIA", thursday, 9), "the market on Thursday morning");
		assertNull(Ordinanze.against("Via Ilio", "UTILITARIA", thursday, 15), "not in the afternoon");
		assertNull(Ordinanze.against("Via Ilio", "UTILITARIA", thursday + 1, 9), "not on Friday");
		long summer = 0;
		while (!DailyEvents.bathing(summer) || CityCalendar.weekday(summer) != 5) {
			summer++;
		}
		assertNotNull(Ordinanze.against("Lungomare Dante Alighieri", "MOTORINO", summer, 21), "the pedestrian evening of the seafront");
		assertNotNull(Ordinanze.against("Lungomare Dante Alighieri", "MOTOCARRO", summer, 10), "the work vehicles in summer");
		assertNull(Ordinanze.against("Lungomare Dante Alighieri", "UTILITARIA", summer, 10), "cars by day");
		long winter = summer + 14;
		while (DailyEvents.bathing(winter) || CityCalendar.weekday(winter) != 5) {
			winter++;
		}
		assertNull(Ordinanze.against("Lungomare Dante Alighieri", "MOTORINO", winter, 21), "only in summer");
		for (Ordinanze.Ordinanza o : Ordinanze.ALL) {
			assertTrue(o.from() < o.to() && o.to() <= 24, "hours in the day: " + o.id());
			assertTrue(o.fine() > 0);
		}
		assertFalse(Ordinanze.of(thursday).isEmpty());
	}
}
