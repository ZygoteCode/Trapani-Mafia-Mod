package it.trapanimafia.events.porto;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The lorries of the ro-ro ferry of phase 19 [UL-27]: how many, where they wait, when they board and land. */
class TrafficoPortoTest {
	@Test
	void howMany() {
		assertEquals(6, TrafficoPorto.lorries(2, false));
		assertEquals(3, TrafficoPorto.lorries(6, false), "fewer on Sunday");
		assertEquals(8, TrafficoPorto.lorries(2, true), "more in summer");
		for (int w = 0; w < 7; w++) {
			assertTrue(TrafficoPorto.lorries(w, true) <= TrafficoPorto.HOLD, "never more than the hold");
		}
	}

	@Test
	void whereTheyWait() {
		// the stern at the origin, the quay going north (-z)
		double[] first = TrafficoPorto.slot(0, 0, 0, 0, -1), second = TrafficoPorto.slot(1, 0, 0, 0, -1), third = TrafficoPorto.slot(2, 0, 0, 0, -1);
		assertTrue(first[1] < 0 && second[1] < 0, "on the quay before the stern");
		assertEquals(first[1], second[1], 1e-9, "the two heads side by side");
		assertTrue(Math.abs(first[0] - second[0]) > 5, "in two lanes");
		assertEquals(TrafficoPorto.LENGTH, Math.abs(third[1] - first[1]), 1e-9, "one lorry behind the other");
	}

	@Test
	void whenTheyBoardAndLand() {
		int n = 6;
		for (int k = 0; k < n; k++) {
			assertTrue(TrafficoPorto.queues(k, n) >= TrafficoPorto.QUEUE_FROM && TrafficoPorto.queues(k, n) < TrafficoPorto.BOARD_FROM);
			assertTrue(TrafficoPorto.boards(k, n) >= TrafficoPorto.BOARD_FROM && TrafficoPorto.boards(k, n) < TrafficoPorto.DEPARTS, "aboard before the departure");
			assertTrue(TrafficoPorto.lands(k, n) >= TrafficoPorto.ARRIVES && TrafficoPorto.lands(k, n) < TrafficoPorto.ARRIVES + TrafficoPorto.LANDING_FOR);
			if (k > 0) {
				assertTrue(TrafficoPorto.boards(k, n) > TrafficoPorto.boards(k - 1, n), "one after the other");
			}
		}
		assertEquals(TrafficoPorto.Fase.SBARCO, TrafficoPorto.fase(5.5));
		assertEquals(TrafficoPorto.Fase.CODA, TrafficoPorto.fase(18));
		assertEquals(TrafficoPorto.Fase.IMBARCO, TrafficoPorto.fase(18.8));
		assertEquals(TrafficoPorto.Fase.NIENTE, TrafficoPorto.fase(12));
	}
}
