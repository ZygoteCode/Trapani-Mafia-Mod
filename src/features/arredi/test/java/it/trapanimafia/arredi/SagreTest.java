package it.trapanimafia.arredi;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.provincia.Associazioni;
import it.trapanimafia.provincia.Sagre;
import it.trapanimafia.provincia.Soci;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The food feasts and the associations of the towns (phase 20 [PV-26, PV-27]). */
class SagreTest {
	@BeforeAll
	static void load() throws Exception {
		CaseEuroTest.load();
	}

	@Test
	void everyFeastHasItsTables() {
		int up = 0, all = 0;
		for (Sagre.Sagra s : Sagre.TUTTE) {
			assertTrue(CityCalendar.weekday(s.ciclo()) >= 4, s + " is at the weekend");
			assertNotEquals(Comuni.of(s.comune()).patrono().ciclo(), s.ciclo(), s + ": not on the day of the patron");
			var places = Sagre.allestimenti(s);
			Town town = new CaseEuroTest.Quartiere(places.getFirst().x(), places.getFirst().z(), 84).town;
			int here = 0;
			boolean pot = false;
			for (var q : places) {
				boolean raised = town.raise(q);
				here += raised ? 1 : 0;
				pot |= raised && q.id().endsWith("/pentola");
			}
			up += here;
			all += places.size();
			System.out.println("  " + Comuni.of(s.comune()).nome() + ", " + s.cibo() + ": " + here + " su " + places.size());
			assertTrue(pot, s + " has its pot");
		}
		assertTrue(up >= all * 0.85, up + " of " + all);
	}

	@Test
	void theAssociations() {
		Set<String> names = new HashSet<>();
		for (Comuni.Profilo c : Comuni.all()) {
			if (c.id().equals("trapani")) {
				continue;
			}
			for (Associazioni.Tipo t : Associazioni.Tipo.values()) {
				String name = Soci.nome(c.id(), t);
				assertTrue(names.add(name + "@" + (t == Associazioni.Tipo.PORTATORI ? c.id() : "")), "twice: " + name);
				assertEquals(Soci.presidente(c.id(), t), Soci.presidente(c.id(), t));
				assertTrue(t == Associazioni.Tipo.PROLOCO && Sagre.di(c.id()) == null || t == Associazioni.Tipo.SQUADRA || Soci.prossimo(c.id(), t, 30) >= 30, name);
			}
		}
	}
}
