package it.trapanimafia.justice;

import it.trapanimafia.world.CityRepository;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The real seats of the institutions: all eight, on the map where the map has them, with their sources; every role with a seat; the hours. */
class SediTest {
	@Test
	void eightSeatsOnTheMap() {
		List<Sedi.Sede> all = Sedi.all();
		assertEquals(8, all.size(), "Procura, Tribunale, Questura, Carabinieri, Finanza, DIA, Prefettura, Casa circondariale");
		Set<String> ids = new HashSet<>();
		for (Sedi.Sede s : all) {
			assertTrue(ids.add(s.id()), "one seat for each id: " + s.id());
			assertFalse(s.sources().isEmpty(), "a source for " + s.id());
			s.sources().forEach(u -> assertTrue(u.startsWith("https://"), u));
			if (s.mapped()) {
				int[] at = Sedi.where(CityRepository.get(), s);
				assertNotNull(at, "the map has " + s.id());
				assertFalse(s.address().isEmpty(), "an address for " + s.id());
			}
		}
		Sedi.Sede dia = Sedi.of("dia");
		assertFalse(dia.mapped(), "the present seat of the DIA is not confirmed: none is made up");
		assertEquals("Centro operativo di Palermo", dia.reportsTo());
		int[] court = Sedi.where(CityRepository.get(), Sedi.of("tribunale"));
		assertTrue(Math.hypot(court[0] - 192, court[1] - 263) < 3, "the Palazzo di Giustizia of via XXX Gennaio");
		assertEquals(Sedi.of("procura").osm(), Sedi.of("tribunale").osm(), "Procura and Tribunale in the same palace");
		assertEquals("Palazzo di Giustizia, Via XXX Gennaio", Sedi.address("Palazzo di Giustizia", Sedi.of("tribunale")));
	}

	@Test
	void everyRoleHasItsSeat() {
		for (List<String> list : List.of(Ruoli.MAGISTRATI, Ruoli.POLIZIA, Ruoli.FINANZA, List.of("nucleo_investigativo", "ros", "cancelliere", "funzionario_prefettura"))) {
			for (String role : list) {
				assertNotNull(Sedi.ofRole(role), "a seat for " + role);
			}
		}
		assertEquals("questura", Sedi.ofRole("catturandi").id());
		assertEquals("carabinieri", Sedi.ofRole("nucleo_investigativo").id());
		assertEquals("carcere", Sedi.ofRole("penitenziaria").id());
		assertNull(Sedi.ofRole("cacciatori"), "the Cacciatori come from outside the province");
		assertEquals(682369677L, Sedi.of("prefettura").branch(), "the branch office of via Salvo");
	}

	@Test
	void theHours() {
		Sedi.Sede questura = Sedi.of("questura"), tribunale = Sedi.of("tribunale");
		long monday = 7 * 10, tuesday = monday + 1, saturday = monday + 5;
		assertTrue(Sedi.open(questura, saturday, 10), "a shift every day");
		assertFalse(Sedi.open(questura, monday, 20));
		assertTrue(Sedi.open(tribunale, monday, 9));
		assertFalse(Sedi.open(tribunale, monday, 16), "no afternoon on Monday");
		assertTrue(Sedi.open(tribunale, tuesday, 16), "the afternoon of Tuesday");
		assertFalse(Sedi.open(tribunale, saturday, 10), "closed on Saturday");
	}
}
