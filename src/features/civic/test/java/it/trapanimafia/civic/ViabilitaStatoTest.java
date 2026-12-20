package it.trapanimafia.civic;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The «Viabilità» app (phase 19 [UL-13]): it gathers what the town knows, what stops one now first. */
class ViabilitaStatoTest {
	@Test
	void gatheredAndInOrder() {
		Ordinanze.Ordinanza market = Ordinanze.ALL.getFirst();
		ViabilitaStato.Situazione s = new ViabilitaStato.Situazione(0.9, List.of(market), 9, "Via Ilio", true, false, new double[] {6, 8}, "TURNI", false, true,
				"Piazza Vittorio Veneto", "carta", null, null, 2);
		List<ViabilitaStato.Riga> r = ViabilitaStato.righe(s);
		assertEquals("trapani_mafia.viabilita.pulizia_ora", r.getFirst().key(), "what stops one now first");
		for (int k = 1; k < r.size(); k++) {
			assertTrue(r.get(k - 1).rank() <= r.get(k).rank(), "in order of importance");
		}
		assertTrue(r.stream().anyMatch(x -> x.key().equals("trapani_mafia.viabilita.traffico.intenso")));
		assertTrue(r.stream().anyMatch(x -> x.key().equals("trapani_mafia.viabilita.acqua_oggi_no")));
		assertTrue(r.stream().anyMatch(x -> x.key().equals("trapani_mafia.viabilita.autobotte")));
		assertTrue(r.stream().anyMatch(x -> x.key().equals("trapani_mafia.viabilita.lampioni") && x.args().equals(List.of("2"))));
		ViabilitaStato.Situazione quiet = new ViabilitaStato.Situazione(0.2, List.of(), 11, null, false, false, new double[] {6, 8}, "NESSUNA", true, true, null,
				null, null, null, 0);
		assertEquals(List.of("trapani_mafia.viabilita.traffico.scorrevole"), ViabilitaStato.righe(quiet).stream().map(ViabilitaStato.Riga::key).toList(),
				"a quiet day: only the traffic");
	}
}
