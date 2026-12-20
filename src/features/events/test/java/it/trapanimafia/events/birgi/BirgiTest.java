package it.trapanimafia.events.birgi;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Birgi as a node of the town, phase 19 [UL-31]: the demand of a flight, the shuttle hours, the taxi queue, the car hire. */
class BirgiTest {
	@Test
	void theDemandOfAFlight() {
		Birgi.Domanda winter = Birgi.domanda(Birgi.passengers(false)), summer = Birgi.domanda(Birgi.passengers(true));
		assertTrue(summer.shuttle() > winter.shuttle() && summer.taxis() > winter.taxis() && summer.rentals() >= winter.rentals(), "more in summer");
		assertTrue(winter.shuttle() > winter.taxis() * 2, "most take the shuttle");
		assertTrue(winter.taxis() > 0 && winter.rentals() > 0);
		assertEquals(0, Birgi.domanda(0).shuttle());
	}

	@Test
	void theShuttleAndTheRank() {
		assertEquals(9.3, Birgi.atTerminal(8.2), 1e-9, "an hour and a little after the landing");
		assertEquals(4.9, Birgi.leavesTerminal(7.1), 1e-9, "two hours and a little before the departure");
		assertEquals(0, Birgi.queue(8, 3, -1), "nobody before the shuttle");
		assertEquals(5, Birgi.queue(8, 3, 0), "three taxis take the first three groups");
		assertEquals(2, Birgi.queue(8, 3, 26), "then they come back");
		assertEquals(0, Birgi.queue(8, 3, 60), "the rank empties");
		assertTrue(Birgi.rental(true) > Birgi.rental(false));
	}
}
