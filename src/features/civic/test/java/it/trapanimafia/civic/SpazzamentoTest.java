package it.trapanimafia.civic;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityFeatures.Road;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The cleaning of the streets (phase 19 [UL-34]): every street one morning a week, never on Sunday; the no-parking hours and signs. */
class SpazzamentoTest {
	@Test
	void everyStreetOneMorningAWeek() {
		int[] per = new int[7];
		Set<String> names = new HashSet<>();
		var data = CityRepository.get().data();
		for (Road r : data.roads()) {
			String n = r.name() < 0 ? null : data.string(r.name());
			if (n != null && !n.isBlank() && names.add(n)) {
				int w = Spazzamento.weekday(n);
				assertTrue(w >= 0 && w <= 5, "never on Sunday: " + n);
				per[w]++;
				int days = 0;
				for (long d = 0; d < 7; d++) {
					days += Spazzamento.day(n, 7 * 20 + d) ? 1 : 0;
				}
				assertTrue(days <= 1, "one morning a week: " + n);
			}
		}
		assertTrue(names.size() > 100, "the streets of the town: " + names.size());
		for (int w = 0; w < 6; w++) {
			assertTrue(per[w] > names.size() / 12, "every weekday has its streets: " + w + " " + per[w]);
		}
		assertEquals(0, per[6]);
	}

	@Test
	void theHoursAndTheSigns() {
		assertArrayEquals(new double[] {5, 7}, Spazzamento.hours("CENTRO"), 0);
		assertArrayEquals(new double[] {6, 8}, Spazzamento.hours("VILLA_ROSINA"), 0);
		String street = null;
		long day = -1;
		for (long d = 140; d < 147 && street == null; d++) {
			for (String s : new String[] {"Via Fardella", "Via Garibaldi", "Corso Vittorio Emanuele", "Via Virgilio", "Via Marsala", "Viale Duca d'Aosta"}) {
				if (Spazzamento.day(s, d)) {
					street = s;
					day = d;
					break;
				}
			}
		}
		assertTrue(street != null, "one of them swept this week");
		assertTrue(Spazzamento.sweeping(street, "BORGO", day, 6.5));
		assertFalse(Spazzamento.sweeping(street, "BORGO", day, 9), "over by eight");
		assertTrue(Spazzamento.signs(street, "BORGO", day - 1, 19), "the signs from the evening before");
		assertTrue(Spazzamento.signs(street, "BORGO", day, 6));
		assertFalse(Spazzamento.signs(street, "BORGO", day, 10), "taken away after");
		assertFalse(Spazzamento.signs(street, "BORGO", day - 1, 12));
		assertFalse(CityCalendar.holiday(day) && Spazzamento.day(street, day));
	}
}
