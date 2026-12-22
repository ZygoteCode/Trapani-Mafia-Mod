package it.trapanimafia.provincia;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Comuni;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The parcels from one town to another (phase 20 [PV-34]). */
class PacchiTest {
	@Test
	void whereTheyGo() {
		Set<String> reached = new HashSet<>();
		long least = Long.MAX_VALUE, most = 0;
		for (Comuni.Profilo from : Comuni.all()) {
			for (long day = 0; day < 56; day++) {
				for (double hour = 8.5; hour < 17; hour += 2) {
					Comuni.Profilo to = PacchiPaesi.destinazione(from.id(), day, hour);
					if (from.isola() || CityCalendar.weekday(day) == 6) {
						assertNull(to);
					} else if (to != null) {
						assertNotEquals(from.id(), to.id());
						assertFalse(to.isola(), "nobody takes the boat for a parcel");
						reached.add(to.id());
						long pay = PacchiPaesi.compenso(null, from.id(), to.id());
						least = Math.min(least, pay);
						most = Math.max(most, pay);
					}
				}
			}
			assertNull(PacchiPaesi.destinazione(from.id(), 1, 22));
		}
		System.out.println("  " + reached.size() + " comuni raggiunti, da " + least / 100.0 + " a " + most / 100.0 + " euro");
		assertTrue(reached.size() >= 22 && least >= 1_400 && most <= 4_700, reached + " " + least + " " + most);
	}
}
