package it.trapanimafia.phone;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PhoneTextTest {
	@Test
	void messagesBetweenPlayersAreCleanedAndCut() {
		assertEquals("Ciao, ci vediamo al Corso?", PhoneService.clean("  Ciao,   ci vediamo\tal Corso?  "));
		assertEquals("rosso", PhoneService.clean("§crosso"), "no formatting codes");
		assertEquals("a b", PhoneService.clean("a\u0000\u0007b"), "no control characters");
		assertEquals("", PhoneService.clean(null));
		assertEquals(PhoneService.MAX_TEXT, PhoneService.clean("x".repeat(1000)).length());
		assertEquals("player:00000000-0000-0000-0000-000000000001",
				PhoneService.playerKey(java.util.UUID.fromString("00000000-0000-0000-0000-000000000001")));
	}
}
