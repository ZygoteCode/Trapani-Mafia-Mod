package it.trapanimafia.investigation;

import it.trapanimafia.investigation.InvestigationCase.Lead;
import it.trapanimafia.investigation.InvestigationCase.Suspect;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Each team with its procedure and its limits: who acts, when, and with what in hand; and every answer written in the three languages. */
class SquadreTest {
	private static final Suspect A = new Suspect("a", "Anna Asta", 34, true, "p.barista", "Via Torrearsa", "A.A.", "Via Garibaldi");
	private static final Suspect B = new Suspect("b", "Bruno Bua", 47, false, "p.barista", "Via Fardella", "B.B.", "Via Garibaldi");

	private static InvestigationCase withLeads(String kind, int found) {
		List<Lead> leads = new java.util.ArrayList<>();
		for (int k = 0; k < 6; k++) {
			leads.add(new Lead("l" + k, Lead.CLUE, "", "", 0, 0, Lead.BAR, "Via Garibaldi", k < found));
		}
		return new InvestigationCase("c", kind, "", "", 0, 0, "a", List.of(A, B), leads, 0, InvestigationCase.OPEN);
	}

	private static Squadre.Situazione x(InvestigationCase c, boolean decree, boolean affiliated, boolean fugitive, int helpers, double hour) {
		return new Squadre.Situazione(c, decree, affiliated, fugitive, helpers, hour, false);
	}

	@Test
	void proceduresAndLimits() {
		InvestigationCase early = withLeads("furto", 1), ripe = withLeads("furto", 3), network = withLeads(NetworkCaseGenerator.KIND, 3);
		// the Nucleo investigativo: elements first, then the decree
		assertEquals("nucleo.presto", Squadre.judge(Squadre.Squadra.NUCLEO_INVESTIGATIVO, x(early, true, false, false, 0, 10)).key());
		assertEquals("nucleo.decreto", Squadre.judge(Squadre.Squadra.NUCLEO_INVESTIGATIVO, x(ripe, false, false, false, 0, 10)).key());
		assertTrue(Squadre.judge(Squadre.Squadra.NUCLEO_INVESTIGATIVO, x(ripe, true, false, false, 0, 10)).acts());
		// the ROS: only the mafia method, and with the decree
		assertEquals("ros.limite", Squadre.judge(Squadre.Squadra.ROS, x(ripe, true, false, false, 0, 10)).key());
		assertEquals("ros.decreto", Squadre.judge(Squadre.Squadra.ROS, x(ripe, false, true, false, 0, 10)).key());
		assertTrue(Squadre.judge(Squadre.Squadra.ROS, x(ripe, true, true, false, 0, 10)).acts());
		// the GICO: only the money of the organisations
		assertFalse(Squadre.judge(Squadre.Squadra.GICO, x(ripe, false, false, false, 0, 10)).acts());
		assertTrue(Squadre.judge(Squadre.Squadra.GICO, x(early, false, true, false, 0, 10)).acts());
		// the SCO: only across the province
		assertEquals("sco.limite", Squadre.judge(Squadre.Squadra.SCO, x(ripe, true, true, false, 0, 10)).key());
		assertTrue(Squadre.judge(Squadre.Squadra.SCO, x(network, false, false, false, 0, 10)).acts());
		// no case, no team on a case
		for (Squadre.Squadra s : List.of(Squadre.Squadra.SCO, Squadre.Squadra.NUCLEO_INVESTIGATIVO, Squadre.Squadra.ROS, Squadre.Squadra.GICO)) {
			assertEquals("nessun_caso", Squadre.judge(s, x(null, true, true, true, 3, 10)).key(), s.name());
		}
		// the fugitive: the catturandi need a name, the Cacciatori two and the daylight
		assertEquals("catturandi.nessuno", Squadre.judge(Squadre.Squadra.CATTURANDI, x(null, false, false, false, 0, 10)).key());
		assertEquals("catturandi.nomi", Squadre.judge(Squadre.Squadra.CATTURANDI, x(null, false, false, true, 0, 10)).key());
		assertTrue(Squadre.judge(Squadre.Squadra.CATTURANDI, x(null, false, false, true, 1, 23)).acts());
		assertEquals("cacciatori.notte", Squadre.judge(Squadre.Squadra.CACCIATORI, x(null, false, false, true, 3, 22)).key());
		assertEquals("cacciatori.presto", Squadre.judge(Squadre.Squadra.CACCIATORI, x(null, false, false, true, 1, 9)).key());
		assertTrue(Squadre.judge(Squadre.Squadra.CACCIATORI, x(null, false, false, true, 2, 9)).acts());
		// one request at a time
		for (Squadre.Squadra s : Squadre.Squadra.values()) {
			assertEquals("attesa", Squadre.judge(s, new Squadre.Situazione(ripe, true, true, true, 3, 10, true)).key());
		}
	}

	@Test
	void theCompass() {
		assertEquals("nord", Squadre.compass(0, -10));
		assertEquals("est", Squadre.compass(10, 0));
		assertEquals("sud", Squadre.compass(0, 10));
		assertEquals("ovest", Squadre.compass(-10, 0));
		assertEquals("nordest", Squadre.compass(7, -7));
		assertEquals("sudovest", Squadre.compass(-7, 7));
	}

	@Test
	void everyAnswerWritten() throws Exception {
		List<String> keys = List.of("attesa", "nessun_caso", "catturandi.nessuno", "catturandi.nomi", "catturandi.pista", "cacciatori.nessuno", "cacciatori.notte", "cacciatori.presto",
				"cacciatori.campagne", "sco.limite", "sco.coordina", "nucleo.presto", "nucleo.decreto", "nucleo.ascolto", "ros.limite", "ros.decreto", "ros.dda", "gico.limite", "gico.denaro",
				"verso.campagna", "verso.nord", "verso.nordovest");
		for (String lang : new String[] {"it_it", "en_us", "scn_it"}) {
			String text = Files.readString(Path.of("src", "features", "investigation", "main", "lang", lang + ".json"), StandardCharsets.UTF_8);
			for (String k : keys) {
				assertTrue(text.contains("\"trapani_mafia.squadre." + k + "\""), lang + ": " + k);
			}
		}
	}
}
