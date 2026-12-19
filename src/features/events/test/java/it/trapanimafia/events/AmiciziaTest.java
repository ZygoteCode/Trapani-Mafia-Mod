package it.trapanimafia.events;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** Loans to friends come back four times in five. */
class AmiciziaTest {
	@Test
	void mostlyPaidBack() {
		int back = 0, n = 2000;
		for (int i = 0; i < n; i++) {
			back += Amicizia.repaid(new UUID(i * 31L, i), i % 28) ? 1 : 0;
		}
		assertTrue(back > n * 0.74 && back < n * 0.86, "about four in five: " + back);
	}
}
