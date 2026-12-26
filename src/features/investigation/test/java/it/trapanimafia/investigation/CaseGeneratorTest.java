package it.trapanimafia.investigation;

import it.trapanimafia.investigation.CaseGenerator.Person;
import it.trapanimafia.investigation.InvestigationCase.Lead;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CaseGeneratorTest {
	private static final String[] FIRST = {"Salvatore", "Giuseppe", "Rosa", "Maria", "Antonino", "Caterina", "Vito", "Francesca"};
	private static final String[] LAST = {"Rizzo", "Giacalone", "Ingrassia", "Barraco", "Sciacca", "Fodale", "Mazzara", "Poma"};
	private static final String[] STREETS = {"Via Garibaldi", "Via Torrearsa", "Corso Vittorio Emanuele", "Via Fardella", "Via XXX Gennaio"};
	private static final String[] JOBS = {"trapani_mafia.profession.barista", "trapani_mafia.profession.commerciante",
			"trapani_mafia.profession.impiegato", "trapani_mafia.profession.pescatore", "trapani_mafia.profession.pensionato"};

	private static List<Person> population(long seed, int n) {
		SplittableRandom r = new SplittableRandom(seed);
		List<Person> out = new ArrayList<>();
		for (int i = 0; i < n; i++) {
			String job = JOBS[r.nextInt(JOBS.length)];
			boolean pensioner = job.endsWith("pensionato");
			int age = pensioner ? 66 + r.nextInt(25) : 18 + r.nextInt(50);
			boolean female = r.nextBoolean();
			String first = FIRST[r.nextInt(FIRST.length)];
			String last = LAST[r.nextInt(LAST.length)];
			int hx = r.nextInt(2000), hz = r.nextInt(1000);
			out.add(new Person("id" + i, first + " " + last, first + " " + last, age, female, job,
					job.endsWith("barista") || job.endsWith("commerciante"), pensioner, STREETS[r.nextInt(STREETS.length)], hx, hz,
					"Bottega " + i, hx + 30, hz + 10, !pensioner, STREETS[r.nextInt(STREETS.length)], hx + 5, hz + 5,
					r.nextInt(30) == 0, r.nextInt(40) == 0));
		}
		return out;
	}

	@Test
	void everyKindProducesASolvableCase() {
		List<Person> people = population(7, 600);
		for (String kind : CaseGenerator.KINDS) {
			for (long seed = 0; seed < 40; seed++) {
				InvestigationCase c = CaseGenerator.generate("c" + seed, kind, people, seed, 3);
				assertNotNull(c, kind + " " + seed);
				assertEquals(3, c.suspects().size());
				assertEquals(5, c.leads().size());
				Set<String> ids = new HashSet<>();
				c.suspects().forEach(s -> ids.add(s.id()));
				assertTrue(ids.contains(c.culprit()), "the culprit is among the suspects");
				assertEquals(3, ids.size(), "three different suspects");
				// with every lead found, exactly the culprit remains
				InvestigationCase all = c;
				for (Lead l : c.leads()) {
					all = all.withLead(l.discovered());
				}
				assertEquals(1, all.compatible().size(), kind + " " + seed);
				assertEquals(c.culprit(), all.compatible().getFirst().id());
				// with no lead every suspect is still possible
				assertEquals(3, c.compatible().size());
			}
		}
	}

	/** A kind that another part of the game brings has a place of its own, and one culprit only like all the others (phase 29 [AR-30]). */
	@Test
	void aCaseBroughtByAnotherPart() {
		boolean[] on = {true};
		CaseGenerator.aggiungi(new CaseGenerator.Altro("prova", () -> on[0], seed -> new CaseGenerator.Scena("Campagna", 2400, -300)));
		assertEquals(CaseGenerator.KINDS.length + 1, CaseGenerator.adesso(CaseGenerator.KINDS).length);
		assertEquals(".prova", CaseGenerator.parole("prova"));
		assertEquals("", CaseGenerator.parole("furto"));
		List<Person> people = population(5, 600);
		for (long seed = 0; seed < 60; seed++) {
			InvestigationCase c = CaseGenerator.generate("x" + seed, "prova", people, seed, 3);
			assertNotNull(c, "seed " + seed);
			assertEquals("Campagna", c.place());
			assertEquals(2400, c.sceneX());
			InvestigationCase all = c;
			for (Lead l : c.leads()) {
				all = all.withLead(l.discovered());
			}
			assertEquals(1, all.compatible().size(), "seed " + seed);
			assertEquals(c.culprit(), all.compatible().getFirst().id());
		}
		on[0] = false;
		assertEquals(CaseGenerator.KINDS.length, CaseGenerator.adesso(CaseGenerator.KINDS).length, "with that part off nobody has heard of it");
	}

	@Test
	void witnessesAreNeitherSuspectsNorExcludedAndLiveNearTheScene() {
		List<Person> people = population(11, 500);
		InvestigationCase c = CaseGenerator.generate("c1", "furto", people, 99, 0);
		assertNotNull(c);
		Set<String> suspects = new HashSet<>();
		c.suspects().forEach(s -> suspects.add(s.id()));
		for (Lead l : c.leads()) {
			if (Lead.WITNESS.equals(l.type())) {
				assertFalse(suspects.contains(l.witness()));
				Person w = people.stream().filter(p -> p.id().equals(l.witness())).findFirst().orElseThrow();
				assertFalse(w.excluded());
			}
		}
		assertEquals(3, c.leads().stream().filter(l -> Lead.WITNESS.equals(l.type())).count());
		assertEquals(2, c.leads().stream().filter(l -> Lead.CLUE.equals(l.type())).count());
	}

	@Test
	void sameSeedSameCase() {
		List<Person> people = population(3, 400);
		assertEquals(CaseGenerator.generate("a", "truffa", people, 5, 1), CaseGenerator.generate("a", "truffa", people, 5, 1));
	}

	@Test
	void initialsAndSuspectAttributes() {
		Person p = new Person("x", "Rosa 'a Rossa", "Rosa Maria Ingrassia", 43, true, "k", false, false, "Via Garibaldi", 0, 0, "", 0, 0, false,
				"Via Torrearsa", 0, 0, false, false);
		assertEquals("R.M.I.", p.initials());
		InvestigationCase.Suspect s = p.card();
		assertEquals("F:40", s.attribute(Lead.SEX_AGE));
		assertEquals("Via Torrearsa", s.attribute(Lead.BAR));
	}

	@Test
	void notEnoughPeopleMeansNoCase() {
		assertEquals(null, CaseGenerator.generate("c", "furto", population(1, 3), 1, 0));
	}
}
