package it.trapanimafia.events;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ChurchBellsTest {
	@Test
	void noonAndEvening() {
		assertEquals(12, ChurchBells.strokesAt(12));
		assertEquals(7, ChurchBells.strokesAt(19));
		assertEquals(0, ChurchBells.strokesAt(3));
		assertEquals(0, ChurchBells.strokesAt(13));
		assertEquals(7, ChurchBells.CHURCHES.length);
	}
}
