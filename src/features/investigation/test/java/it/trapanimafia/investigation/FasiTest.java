package it.trapanimafia.investigation;

import it.trapanimafia.investigation.InvestigationCase.Lead;
import it.trapanimafia.investigation.InvestigationCase.Suspect;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The phases on the board and the decree's fifteen days. */
class FasiTest {
	private static final Suspect A = new Suspect("a", "Anna Asta", 34, true, "p.barista", "Via Torrearsa", "A.A.", "Via Garibaldi");
	private static final Suspect B = new Suspect("b", "Bruno Bua", 47, false, "p.barista", "Via Fardella", "B.B.", "Via Garibaldi");
	private static final Suspect C = new Suspect("c", "Carla Cusumano", 38, true, "p.impiegato", "Via Torrearsa", "C.C.", "Via Staiti");

	private static Lead lead(String id, String attribute, String value, boolean found) {
		return new Lead(id, Lead.CLUE, "", "", 0, 0, attribute, value, found);
	}

	private static InvestigationCase of(String status, boolean... found) {
		List<Lead> leads = List.of(lead("1", Lead.BAR, "Via Garibaldi", found[0]), lead("2", Lead.JOB, "p.barista", found[1]),
				lead("3", Lead.SEX_AGE, "F:30", found[2]), lead("4", Lead.HOME, "Via Torrearsa", found[3]), lead("5", Lead.INITIALS, "A.A.", found[4]));
		return new InvestigationCase("c1", "furto", "", "", 0, 0, "a", List.of(A, B, C), leads, 0, status);
	}

	@Test
	void thePhasesFollowTheLeads() {
		assertEquals(0, of(InvestigationCase.OPEN, false, false, false, false, false).phase(), "the report of the offence");
		assertEquals(1, of(InvestigationCase.OPEN, true, false, false, false, false).phase(), "first elements");
		assertEquals(1, of(InvestigationCase.OPEN, true, true, false, false, false).phase());
		InvestigationCase three = of(InvestigationCase.OPEN, false, true, false, true, true);
		assertEquals(4, three.phase(), "one suspect alone fits: the police report");
		InvestigationCase request = of(InvestigationCase.OPEN, true, true, false, false, false).withLead(lead("4", Lead.HOME, "Via Torrearsa", true));
		assertEquals(4, request.phase(), "Anna alone: bar, job and street");
		InvestigationCase wide = new InvestigationCase("c2", "furto", "", "", 0, 0, "a", List.of(A, B, C),
				List.of(lead("1", Lead.BAR, "Via Garibaldi", true), lead("2", Lead.JOB, "p.barista", true), lead("3", Lead.BAR, "Via Garibaldi", true),
						lead("4", Lead.SEX_AGE, "F:30", false), lead("5", Lead.INITIALS, "A.A.", false)), 0, InvestigationCase.OPEN);
		assertEquals(2, wide.phase(), "three leads, two suspects still: the request to the GIP");
		assertEquals(5, of(InvestigationCase.CHARGED, true, true, true, false, false).phase(), "the warrant: the precautionary measure");
	}

	@Test
	void theDecreeLastsFifteenDays() {
		assertTrue(Decreto.valid(40, 40));
		assertTrue(Decreto.valid(40, 54));
		assertFalse(Decreto.valid(40, 55));
		assertFalse(Decreto.valid(40, 39));
		assertTrue(Decreto.number(of(InvestigationCase.OPEN, false, false, false, false, false), 60).endsWith("/2 R.G.N.R."));
	}
}
