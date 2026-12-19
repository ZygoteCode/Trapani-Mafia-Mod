package it.trapanimafia.events;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.residents.gen.Quartiere;
import it.trapanimafia.world.CityRepository;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The tournament of the quarters: four different quarters each cycle, a winner among them, a real pitch. */
class TorneoTest {
	@Test
	void fourQuartersAndAWinner() {
		Set<Quartiere> winners = new HashSet<>();
		for (int cycle = 0; cycle < 30; cycle++) {
			long day = (long) cycle * CityCalendar.CYCLE + Torneo.DAY;
			List<Quartiere> t = Torneo.teams(day);
			assertEquals(4, new HashSet<>(t).size(), "four different quarters");
			assertTrue(t.contains(Torneo.winner(day)), "the winner played");
			winners.add(Torneo.winner(day));
		}
		assertTrue(winners.size() >= 5, "not always the same quarter wins: " + winners);
		assertNotNull(CityRepository.get(), "city data");
		assertNotNull(Torneo.pitch(), "a pitch on the map");
	}
}
