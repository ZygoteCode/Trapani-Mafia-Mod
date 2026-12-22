package it.trapanimafia.arredi;

import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.provincia.Partita;
import it.trapanimafia.provincia.Piazze;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.live.Campetti;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** The pitches of the towns, where the tournament is played (phase 20 [PV-28]): the goals and the lines on the real ground. */
class PartitaTest {
	@BeforeAll
	static void load() throws Exception {
		CaseEuroTest.load();
	}

	@Test
	void everyTeamHasWhereToPlay() {
		int pitches = 0, goals = 0;
		for (Comuni.Profilo c : Comuni.all()) {
			if (c.id().equals("trapani")) {
				continue;
			}
			int[] at = Piazze.centro(c.id());
			CityRepository.Loaded data = CityRepository.at(at[0], at[1]);
			Campetti.Campo pitch = Partita.campo(c.id(), data);
			if (pitch == null) {
				System.out.println("  " + c.nome() + ": nessun campo sulla mappa");
				continue;
			}
			pitches++;
			Town town = new CaseEuroTest.Quartiere(pitch.x(), pitch.z(), pitch.half() + 12).town;
			int up = 0, all = 0;
			boolean ends = false;
			for (var s : Partita.allestimenti(c.id(), pitch)) {
				boolean raised = town.raise(s);
				all++;
				up += raised ? 1 : 0;
				ends |= raised && s.id().endsWith("/porte");
			}
			goals += ends ? 1 : 0;
			System.out.println("  " + c.nome() + ": campo di " + 2 * pitch.half() + " per " + 2 * pitch.wide() + " a " + pitch.x() + "," + pitch.z() + " (" + Math.round(Math.hypot(pitch.x() - at[0], pitch.z() - at[1])) + " m dalla piazza), porte " + (ends ? "sì" : "no") + ", righe " + (up - (ends ? 1 : 0)) + " su " + (all - 1));
		}
		assertTrue(pitches >= 18 && goals >= pitches * 0.7, pitches + " pitches, goals on " + goals);
	}
}
