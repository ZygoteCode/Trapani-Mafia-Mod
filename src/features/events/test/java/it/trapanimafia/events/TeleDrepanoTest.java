package it.trapanimafia.events;

import it.trapanimafia.core.Granata;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The television (phase 16 [NC3-130]): one programme after the other, each with its picture, and the goals of the match are those of its result. */
class TeleDrepanoTest {
	@Test
	void theScheduleOfEveryDay() {
		for (long day = 0; day < 84; day++) {
			List<TeleDrepano.Programma> all = TeleDrepano.schedule(day);
			for (int k = 1; k < all.size(); k++) {
				assertTrue(all.get(k).from() > all.get(k - 1).from());
			}
			for (double hour = 0; hour < 24; hour += 0.25) {
				String channel = TeleDrepano.canale(TeleDrepano.adesso(day, hour));
				assertTrue(Files.exists(Path.of("src/features/arredi/main/resources/assets/trapani_mafia/textures/block/arredi/canale_" + channel + ".png")), channel);
			}
			assertEquals(Granata.matchDay(day), TeleDrepano.adesso(day, 16).equals("partita"), "the match is on when it is played");
		}
	}

	@Test
	void theGoalsAreThoseOfTheResult() {
		int matches = 0, goals = 0;
		for (long day = 0; day < 700; day++) {
			List<Granata.Gol> all = Granata.gol(day);
			if (!Granata.matchDay(day)) {
				assertTrue(all.isEmpty());
				continue;
			}
			matches++;
			goals += all.size();
			Granata.Partita p = Granata.of(day);
			int[] end = Granata.punteggio(day, Granata.FINE), begin = Granata.punteggio(day, Granata.INIZIO);
			assertTrue(end[0] == p.us() && end[1] == p.them() && begin[0] + begin[1] == 0, "day " + day);
			for (Granata.Gol g : all) {
				assertTrue(g.ora() > Granata.INIZIO && g.ora() < Granata.FINE && !(g.ora() > 15.85 && g.ora() < 16), "not in the break: " + g.ora());
			}
		}
		assertTrue(matches > 40 && goals > matches, goals + " in " + matches);
	}
}
