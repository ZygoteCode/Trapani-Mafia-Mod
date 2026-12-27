package it.trapanimafia.usi;

import it.trapanimafia.factions.Profile;
import it.trapanimafia.residents.model.Profession;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The catalogue of the trades: read from the data, a master each, grades that come with the shifts. */
class MestieriTest {
	@Test
	void theCatalogueFromTheData() {
		assertTrue(Mestieri.CATALOGUE.size() >= 5, "the trades of the catalogue: " + Mestieri.CATALOGUE);
		Set<Profession> masters = new HashSet<>();
		for (Mestieri.Mestiere m : Mestieri.CATALOGUE) {
			assertTrue(m.master() == null || masters.add(m.master()), "one trade per master: " + m.id());
			assertEquals(m.grades().size() - 1, m.shifts().length, m.id() + ": a threshold for every grade after the first");
			assertEquals(m.grades().size(), m.pay().length, m.id() + ": a pay for every grade");
			assertTrue(!m.gestures().isEmpty(), m.id() + ": the furniture of the gestures");
		}
		Mestieri.Mestiere baker = Mestieri.of(Profession.PANETTIERE);
		assertNotNull(baker);
		assertEquals(0, baker.grade(0));
		assertEquals(0, baker.grade(3));
		assertEquals(1, baker.grade(4), "after four shifts, the second grade");
		assertEquals(2, baker.grade(40), "never beyond the last");
	}

	/** A trade that is taught at a place and not by somebody of a profession (phase 29 [AR-40]): no profession finds it, whoever keeps the place does; its gestures are the furniture one dusts and the book, never what is behind steel. */
	@Test
	void theTradeOfAPlace() {
		Mestieri.Mestiere m = Mestieri.byId("armiere");
		assertNotNull(m);
		assertNull(m.master());
		assertEquals(3, m.grades().size());
		for (Profession p : Profession.values()) {
			Mestieri.Mestiere of = Mestieri.of(p);
			assertTrue(of == null || !of.id().equals("armiere"), p + " does not teach it");
		}
		assertTrue(m.gestures().contains("registro_armeria") && m.gestures().stream().noneMatch(g -> g.startsWith("armadio") || g.startsWith("banco")), "the counter has its own way: " + m.gestures());
		assertEquals(1, Mestieri.CATALOGUE.stream().filter(o -> o.master() == null).count());
	}

	@Test
	void theTradeInTheProfile() {
		assertNull(Mestieri.learning(Profile.NONE));
		Profile p = Profile.NONE.withFlag("mestiere:panettiere:7");
		assertArrayEquals(new String[] {"panettiere", "7", "mestiere:panettiere:7"}, Mestieri.learning(p));
	}
}
