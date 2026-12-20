package it.trapanimafia.civic;

import it.trapanimafia.core.DailyEvents;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityEnums;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The ZTL of the old town (phase 19 [UL-26]): who enters, who does not, the hours, the exceptions, the gates; the tickets and their reduction. */
class ZTLTest {
	@Test
	void whoAndWhen() {
		assertTrue(ZTL.inside(CityEnums.FLAG_HISTORIC_CENTRE, "Corso Vittorio Emanuele"));
		assertFalse(ZTL.inside(CityEnums.FLAG_HISTORIC_CENTRE, "Via Trenta Gennaio"), "the border street is outside");
		assertFalse(ZTL.inside(0, "Via Giovanbattista Fardella"));
		long winter = 0;
		while (DailyEvents.bathing(winter)) {
			winter++;
		}
		long summer = 0;
		while (!DailyEvents.bathing(summer)) {
			summer++;
		}
		assertTrue(ZTL.active(winter, 10));
		assertFalse(ZTL.active(winter, 21), "winter evenings are free");
		assertTrue(ZTL.active(summer, 21.5), "summer evenings are not");
		assertFalse(ZTL.active(winter, 6));
		assertFalse(ZTL.allowed("UTILITARIA", false, 10));
		assertTrue(ZTL.allowed("UTILITARIA", true, 10), "the residents' pass");
		assertTrue(ZTL.allowed("AUTOBUS", false, 10), "the buses always");
		assertTrue(ZTL.allowed("MOTOCARRO", false, 8), "loading in the morning");
		assertFalse(ZTL.allowed("MOTOCARRO", false, 12));
	}

	@Test
	void theGatesAndTheTickets() {
		List<int[]> gates = ZTL.gates(CityRepository.get().data());
		assertTrue(gates.size() >= 3 && gates.size() < 60, "the gates of the old town: " + gates.size());
		for (int[] g : gates) {
			assertTrue(g[0] > -1500 && g[0] < 1500 && g[1] > -1500 && g[1] < 1500, "near the old town: " + g[0] + "," + g[1]);
		}
		assertEquals(5810, Verbali.due(8300, 10, 12), "thirty per cent less within five days");
		assertEquals(5810, Verbali.due(8300, 10, 15));
		assertEquals(8300, Verbali.due(8300, 10, 16), "the whole after");
	}
}
