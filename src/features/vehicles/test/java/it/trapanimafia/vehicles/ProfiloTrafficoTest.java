package it.trapanimafia.vehicles;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DailyEvents;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The traffic of the town hour by hour (phase 19 [UL-16]): the peaks, never more than the cap, the day as a whole, the seafront, the schools. */
class ProfiloTrafficoTest {
	@Test
	void peaksAndCap() {
		long tuesday = 7 * 30 + 1;
		while (DailyEvents.bathing(tuesday) || CityCalendar.holiday(tuesday) || CityCalendar.weekday(tuesday) != 1) {
			tuesday += 7;
		}
		double sum = 0;
		for (int h = 0; h < 24; h++) {
			double f = ProfiloTraffico.factor(tuesday, h + 0.5, "BORGO", false);
			assertTrue(f > 0 && f <= 1, "a share, never more than the cap: " + f);
			sum += f;
		}
		assertTrue(sum > 9 && sum < 15, "the day as a whole: " + sum);
		assertEquals(1.0, ProfiloTraffico.factor(tuesday, 8.5, "BORGO", false), 1e-9, "the peak at eight");
		assertEquals(1.0, ProfiloTraffico.factor(tuesday, 18.5, "BORGO", false), 1e-9, "and in the evening");
		assertTrue(ProfiloTraffico.factor(tuesday, 3.5, "BORGO", false) < 0.1, "the night is empty");
		assertEquals(8, ProfiloTraffico.limit(8, 1.0));
		assertEquals(1, ProfiloTraffico.limit(8, 0.01), "at least one");
		assertEquals(4, ProfiloTraffico.limit(8, 0.5));
	}

	@Test
	void theSummerTheSeafrontTheSchools() {
		long summer = 0;
		while (!DailyEvents.bathing(summer) || CityCalendar.weekday(summer) == 5 || CityCalendar.weekday(summer) == 6 || CityCalendar.holiday(summer)) {
			summer++;
		}
		long winter = summer + 14;
		while (DailyEvents.bathing(winter) || CityCalendar.weekday(winter) != CityCalendar.weekday(summer) || CityCalendar.holiday(winter)) {
			winter++;
		}
		assertTrue(ProfiloTraffico.factor(summer, 15, "BORGO", false) < ProfiloTraffico.factor(winter, 15, "BORGO", false), "the afternoon rest of the summer");
		long saturday = 7 * 20 + 5;
		assertTrue(ProfiloTraffico.factor(saturday, 21.5, "LUNGOMARE", false) > ProfiloTraffico.factor(saturday, 21.5, "BORGO", false), "Saturday evening on the seafront");
		long school = 7 * 40 + 1;
		while (!DailyEvents.school(school) || CityCalendar.holiday(school) || CityCalendar.weekday(school) > 4) {
			school++;
		}
		assertEquals(1.0, ProfiloTraffico.factor(school, 8.0, "BORGO", true), 1e-9, "at the bell by the school");
		assertEquals(1.0, ProfiloTraffico.factor(school, 13.0, "BORGO", true), 1e-9);
	}
}
