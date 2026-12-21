package it.trapanimafia.events.porto;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The trip of a player lorry driver of phase 19 [UL-42]: when a load is given, what it is and where, the pay by the hour in the queue. */
class TurnoCamionTest {
	@Test
	void theLoadsOfTheAfternoon() {
		assertTrue(TurnoCamion.offered(14) && TurnoCamion.offered(17.5));
		assertFalse(TurnoCamion.offered(10) || TurnoCamion.offered(18.5));
		for (long seed = 0; seed < 20; seed++) {
			assertTrue(java.util.List.of(TurnoCamion.CARICHI).contains(TurnoCamion.carico(seed)));
			assertTrue(java.util.List.of(TurnoCamion.ISOLE).contains(TurnoCamion.isola(seed)));
		}
	}

	@Test
	void thePayByTheHourInTheQueue() {
		assertEquals(TurnoCamion.TARIFFA + TurnoCamion.PUNTUALE, TurnoCamion.pay(17.8), "in the queue before the boarding");
		assertEquals(TurnoCamion.TARIFFA, TurnoCamion.pay(18.6), "during the boarding");
		assertEquals(0, TurnoCamion.pay(19.2), "the ferry has gone");
		assertTrue(TurnoCamion.gone(19.0) && !TurnoCamion.gone(18.9));
		assertTrue(TurnoCamion.pay(18.0) >= TurnoCamion.pay(18.5), "the sooner, never the worse");
	}
}
