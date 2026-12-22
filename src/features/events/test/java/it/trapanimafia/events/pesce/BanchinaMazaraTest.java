package it.trapanimafia.events.pesce;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.gen.Porti;
import it.trapanimafia.world.live.Flotta;
import it.trapanimafia.world.live.OpenGround;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The harbour of Mazara (phase 20 [PV-22]): the auction has its room on the quay beside the boats; the fleet goes and comes back. */
class BanchinaMazaraTest {
	@Test
	void theAuctionHasItsRoom() {
		Banchine.Sito s = Banchine.MAZARA;
		CityRepository.Loaded c = CityRepository.at(s.caller()[0], s.caller()[1]);
		int y = CityTerrain.streetY(s.caller()[0], s.caller()[1]);
		for (int k = 0; k < s.crates()[4]; k++) {
			int x = s.crates()[0] + s.crates()[2] * k, z = s.crates()[1] + s.crates()[3] * k;
			assertTrue(OpenGround.free(c.data(), c.index(), x, z, OpenGround.Where.ANYWHERE) && CityTerrain.streetY(x, z) == y, "crate " + k);
		}
		for (int k = 0; k < 4; k++) {
			assertTrue(OpenGround.free(c.data(), c.index(), s.buyers()[0] + s.buyers()[2] * k, s.buyers()[1] + s.buyers()[3] * k, OpenGround.Where.ANYWHERE), "buyer " + k);
		}
		assertTrue(Porti.barche(c.data(), c.index()).pescherecci().stream().anyMatch(b -> Math.hypot(b.x() - s.caller()[0], b.z() - s.caller()[1]) < 16), "a trawler beside it");
	}

	@Test
	void theFleet() {
		int back = 0, out = 0, stopped = 0, auctions = 0;
		for (long day = 28; day < 28 * 11; day++) {
			int home = 0;
			for (int g = 0; g < Flotta.GRUPPI; g++) {
				home += Flotta.inMare(g, day) ? 0 : 1;
				assertFalse(Flotta.inMare(g, day) && Flotta.rientra(g, day));
			}
			out += Flotta.GRUPPI - home;
			back += Flotta.rientro(day) >= 0 ? 1 : 0;
			stopped += Flotta.fermo(day) ? 1 : 0;
			auctions += Flotta.asta(day) ? 1 : 0;
			assertTrue(!Flotta.asta(day) || CityCalendar.weekday(day) != 6);
		}
		System.out.println("  in dieci anni: " + back + " rientri, " + auctions + " aste, " + out / 280.0 + " gruppi in mare al giorno");
		assertEquals(30, stopped);
		assertTrue(back >= 60 && back <= 100 && auctions > 140, back + " " + auctions);
	}
}
