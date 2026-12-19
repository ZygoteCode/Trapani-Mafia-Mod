package it.trapanimafia.events;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** The menu of the deliveries: a few dishes of Trapani, honest prices. */
class ConsegneTest {
	@Test
	void aShortHonestMenu() {
		assertTrue(Consegne.MENU.containsKey("arancine") && Consegne.MENU.containsKey("busiate"));
		Consegne.MENU.values().forEach(d -> assertTrue(d.cents() > 0 && d.cents() <= 2_000 && d.count() > 0, "a fair price: " + d));
		assertTrue(Consegne.WAIT >= 1, "time enough to walk across the town");
	}
}
