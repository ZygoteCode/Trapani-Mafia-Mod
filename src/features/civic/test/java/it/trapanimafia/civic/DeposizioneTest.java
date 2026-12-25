package it.trapanimafia.civic;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.investigation.InvestigationCase;
import it.trapanimafia.investigation.InvestigationCase.Lead;
import it.trapanimafia.investigation.InvestigationCase.Suspect;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The testimony (phase 15): the questions are about the case, one answer is right, the court sits on working days. */
class DeposizioneTest {
	private static InvestigationCase caso(int n) {
		List<Suspect> who = List.of(new Suspect("a", "Pina Rossi", 44, true, "trapani_mafia.profession.barista", "Via Fardella", "P.R.", "Corso Vittorio Emanuele"),
				new Suspect("b", "Nino Verdi", 61, false, "trapani_mafia.profession.pescatore", "Via Garibaldi", "N.V.", "Via Marsala"),
				new Suspect("c", "Rosa Bianchi", 33, true, "trapani_mafia.profession.avvocato", "Via Virgilio", "R.B.", "Via Torrearsa"));
		String[] about = {Lead.SEX_AGE, Lead.JOB, Lead.HOME, Lead.INITIALS, Lead.BAR};
		Lead l = new Lead("l", n % 2 == 0 ? Lead.WITNESS : Lead.CLUE, "", "", 0, 0, about[n % 5], who.get(n % 3).attribute(about[n % 5]), true);
		return new InvestigationCase("caso-" + n, new String[] {"furto", "truffa", "busta", "online"}[n % 4], "", "Via Osorio", 0, 0, who.get(n % 3).id(), who, List.of(l), n, InvestigationCase.SOLVED);
	}

	@Test
	void theQuestionsAreAboutTheCase() {
		int[] where = new int[3];
		for (int n = 0; n < 300; n++) {
			List<Deposizione.Domanda> all = Deposizione.domande(caso(n), n * 977L);
			assertEquals(3, all.size());
			for (Deposizione.Domanda d : all) {
				assertEquals(3, d.risposte().size());
				assertEquals(3, new HashSet<>(d.risposte()).size(), "three different answers: " + d);
				where[d.giusta()]++;
			}
			assertEquals("Via Osorio", all.getFirst().risposte().get(all.getFirst().giusta()).getString());
		}
		for (int w : where) {
			assertTrue(w > 220, "the right one is anywhere: " + java.util.Arrays.toString(where));
		}
	}

	@Test
	void whatTheWordOfAWitnessWeighs() {
		Deposizione.Atto a = new Deposizione.Atto(5, "Via Osorio", Deposizione.domande(caso(2), 7), 0, 0, 0, 0, false, false).letta();
		Deposizione.Atto all = a, none = a, wrong = a;
		while (!all.finita()) {
			all = all.risponde(all.domande().get(all.passo() - 1).giusta());
		}
		while (!none.finita()) {
			none = none.risponde(9);
		}
		while (!wrong.finita()) {
			wrong = wrong.risponde((wrong.domande().get(wrong.passo() - 1).giusta() + 1) % 3);
		}
		assertEquals(6, all.peso());
		assertEquals(-2, none.peso());
		assertEquals(-3, wrong.peso());
		assertTrue(a.risponde(a.domande().getFirst().giusta()).risponde(9).risponde(9).peso() > 0, "who remembers one thing has still helped");
	}

	@Test
	void theCourtSitsOnWorkingDays() {
		for (long d = 0; d < 56; d++) {
			long on = Deposizione.siede(d);
			assertTrue(on >= d && on < d + 8 && CityCalendar.weekday(on) < 5 && !CityCalendar.holiday(on) && !CityCalendar.quiet(on));
		}
	}
}
