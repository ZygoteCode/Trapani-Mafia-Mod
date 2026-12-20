package it.trapanimafia.events.storia;

import it.trapanimafia.world.CityRepository;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The walk of the Liberty and of the Novecento of phase 19 [UL-36]: every stop a palace of the data, a detail and a source. */
class PercorsoArchitetturaTest {
	@Test
	void everyStopHasItsPalaceItsDetailAndItsSource() {
		CityRepository.Loaded city = CityRepository.get();
		assertNotNull(city, "bundled city data missing");
		assertTrue(PercorsoArchitettura.TAPPE.size() >= 5);
		for (PercorsoArchitettura.Tappa t : PercorsoArchitettura.TAPPE) {
			boolean found = city.data().buildings().stream().anyMatch(b -> t.building().equals(city.data().string(b.name())));
			assertTrue(found, "a building of the data: " + t.building());
			assertFalse(t.detailIt().isBlank() || t.detailEn().isBlank(), "a detail to look for: " + t.building());
			assertTrue(t.source().startsWith("https://"), "a source: " + t.building());
			assertTrue(t.years().contains("da verificare"), "dates to be checked: " + t.building());
		}
	}

	@Test
	void lookingAndFinding() {
		assertTrue(PercorsoArchitettura.looking(10, -40));
		assertFalse(PercorsoArchitettura.looking(10, 0), "looking ahead is not looking up");
		assertFalse(PercorsoArchitettura.looking(60, -40), "too far");
		int all = (1 << PercorsoArchitettura.TAPPE.size()) - 1;
		assertEquals(PercorsoArchitettura.TAPPE.size(), PercorsoArchitettura.left(0).size());
		assertTrue(PercorsoArchitettura.done(all) && !PercorsoArchitettura.done(all & ~1));
	}
}
