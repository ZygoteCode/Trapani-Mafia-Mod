package it.trapanimafia.justice;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The early release is a sixth of what is left; the work takes off at most a minute. */
class RieducazioneTest {
	@Test
	void timeThatIsUsed() {
		assertEquals(100, Rieducazione.early(600));
		assertEquals(0, Rieducazione.early(5));
		assertTrue(Rieducazione.WORK_SESSIONS * Rieducazione.WORK_SECONDS <= 60, "the work never empties a sentence");
	}
}
