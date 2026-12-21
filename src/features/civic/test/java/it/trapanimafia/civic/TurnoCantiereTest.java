package it.trapanimafia.civic;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The shifts of the road crew of phase 19 [UL-43]: the numbered gestures in their order, the pay by the hour. */
class TurnoCantiereTest {
	@Test
	void theGesturesInTheirOrder() {
		TurnoCantiere.Lavoro buca = TurnoCantiere.Lavoro.BUCA;
		assertEquals(TurnoCantiere.Gesto.TRANSENNE, TurnoCantiere.next(buca, 0), "first the barriers");
		assertTrue(TurnoCantiere.accepts(buca, 1, TurnoCantiere.Gesto.PALA));
		assertFalse(TurnoCantiere.accepts(buca, 1, TurnoCantiere.Gesto.RULLO), "never one ahead");
		assertFalse(TurnoCantiere.accepts(buca, 2, TurnoCantiere.Gesto.PALA), "never one again");
		assertEquals(TurnoCantiere.Gesto.RULLO, TurnoCantiere.next(buca, 3), "the roller last");
		assertNull(TurnoCantiere.next(buca, 4));
		assertTrue(TurnoCantiere.finished(buca, 4) && !TurnoCantiere.finished(buca, 3));
		for (TurnoCantiere.Lavoro job : TurnoCantiere.Lavoro.values()) {
			assertEquals(TurnoCantiere.Gesto.TRANSENNE, job.gesti.getFirst(), "every job starts by closing the place: " + job);
		}
	}

	@Test
	void thePayByTheHour() {
		assertEquals(TurnoCantiere.MINIMO, TurnoCantiere.pay(100), "a quick job pays its least");
		assertEquals(TurnoCantiere.ORA, TurnoCantiere.pay(1000), "an hour of the game");
		assertTrue(TurnoCantiere.pay(2500) > TurnoCantiere.pay(1000));
	}
}
