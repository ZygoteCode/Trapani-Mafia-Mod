package it.trapanimafia.quotidiano.motori;

import it.trapanimafia.vehicles.Carburante;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The two prices on the sign before the pumps (phase 32 [AD-17]). */
class TotemTest {
	@Test
	void theSignSaysWhatOnePays() {
		for (long day = 0; day < 200; day++) {
			List<String> two = Totem.prezzi(day);
			assertEquals(2, two.size());
			double alone = Double.parseDouble(two.get(0).substring(5).replace(',', '.')), served = Double.parseDouble(two.get(1).substring(5).replace(',', '.'));
			assertEquals(Carburante.price(day) / 100.0, alone, 0.0051);
			assertEquals(Carburante.SERVITO / 100.0, served - alone, 0.0051);
			assertTrue(two.stream().allMatch(s -> s.length() <= 9), "too long for the sign: " + two);
		}
	}
}
