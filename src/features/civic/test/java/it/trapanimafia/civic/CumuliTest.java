package it.trapanimafia.civic;

import it.trapanimafia.residents.gen.CensusGenerator;
import it.trapanimafia.residents.gen.Quartiere;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.sim.PlaceBook;
import it.trapanimafia.world.CityRepository;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The piles of the outskirts: where they begin, how they grow, when they are gone. */
class CumuliTest {
	@Test
	void whereTheyBegin() {
		Census census = CensusGenerator.generate(CityRepository.get().data(), PlaceBook.get(), 42L, 2500);
		int found = 0;
		for (long day = 5; day < 5 + 28 * 8; day += 14) {
			int[] at = Cumuli.spot(CityRepository.get(), census, PlaceBook.get().churches, day);
			if (at == null) {
				continue;
			}
			found++;
			assertTrue(Cumuli.OUTSKIRTS.contains(Quartiere.at(at[0], at[1])) || Quartiere.at(at[0], at[1]) != Quartiere.CENTRO, "in the outskirts");
			PlaceBook.Place church = PlaceBook.nearest(PlaceBook.get().churches, at[0], at[1]);
			assertTrue(church == null || Math.hypot(church.x() - at[0], church.z() - at[1]) >= 40, "never by a church");
			assertArrayEquals(at, Cumuli.spot(CityRepository.get(), census, PlaceBook.get().churches, day), "the same on the same day");
		}
		assertTrue(found >= 12, "piles found: " + found);
	}

	@Test
	void growAndGo() {
		Cumuli.Cumulo bags = new Cumuli.Cumulo("sacchi", 0, 0, 10, Long.MIN_VALUE, List.of());
		assertEquals(1, Cumuli.bags(bags, 10));
		assertEquals(3, Cumuli.bags(bags, 12));
		assertEquals(Cumuli.BAGS, Cumuli.bags(bags, 30), "five at most");
		assertFalse(Cumuli.gone(bags, 15));
		assertTrue(Cumuli.gone(bags, 10 + Cumuli.GONE_AFTER), "the Comune takes all after a week");
		Cumuli.Cumulo told = bags.told(12);
		assertFalse(Cumuli.gone(told, 12));
		assertTrue(Cumuli.gone(told, 13), "the team the day after");
		Cumuli.Cumulo bulky = new Cumuli.Cumulo("ingombranti", 0, 0, 10, 11, List.of());
		assertEquals(2, Cumuli.bags(bulky, 20));
		assertFalse(Cumuli.gone(bulky, 13));
		assertTrue(Cumuli.gone(bulky, 14), "the bulky truck in three days");
	}
}
