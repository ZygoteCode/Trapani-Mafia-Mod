package it.trapanimafia.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The names nobody may use: found however they are written, never in the ordinary words of the town. */
class NomiBloccatiTest {
	@Test
	void foundHoweverWritten() {
		NomiBloccati.add("Zu Calogero Pruvulazzu");
		assertTrue(NomiBloccati.contains("ciao, sono zù calògero   PRUVULAZZU!"));
		assertTrue(NomiBloccati.contains("viva ZU-CALOGERO-pruvulazzu"));
		assertFalse(NomiBloccati.contains("Calogero va al bar"));
		assertFalse(NomiBloccati.contains("Pruvulazzu"));
		assertFalse(NomiBloccati.contains("Ci vediamo sul Corso Vittorio Emanuele alle sei"));
		assertFalse(NomiBloccati.contains("Buongiorno signor Provenzano, il pane è pronto"), "a surname alone is no boss: many honest people have it");
	}
}
