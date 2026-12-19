package it.trapanimafia.events;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tables are booked before eight in the evening, for nine. */
class PrenotazioniTest {
	@Test
	void bookBeforeEight() {
		assertTrue(Prenotazioni.bookable(12));
		assertTrue(Prenotazioni.bookable(19.5));
		assertFalse(Prenotazioni.bookable(20.5), "too late to book for nine");
		assertTrue(Prenotazioni.LATE > Prenotazioni.AT, "half an hour of patience");
	}
}
