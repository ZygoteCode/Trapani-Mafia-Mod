package it.trapanimafia.events.pesce;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The fish auction at dawn of phase 19 [UL-28]: the lots, the season, the rules of the bidding, the same morning the same lots, the resale. */
class AstaPesceTest {
	@Test
	void theLotsOfAMorning() {
		List<AstaPesce.Lotto> calm = AstaPesce.lots(100, 14, false, 0.5);
		assertTrue(calm.size() >= 6 && calm.size() <= 10, "six to ten lots: " + calm.size());
		assertEquals(calm, AstaPesce.lots(100, 14, false, 0.5), "the same morning, the same lots");
		for (AstaPesce.Lotto l : calm) {
			assertTrue(l.specie().inSeason(14), "in season: " + l.specie().key());
			assertTrue(l.kilos() >= 4 && l.kilos() <= 18);
			assertTrue(l.limit() > l.start(), "the buyers go over the start");
			assertTrue(l.limit() <= Math.round(l.start() * AstaPesce.LIMIT_HIGH) + 1, "but not beyond their reach");
		}
		List<AstaPesce.Lotto> rough = AstaPesce.lots(100, 14, true, 0.5);
		assertTrue(rough.size() < calm.size() || rough.size() <= 6, "a rough night, fewer boats");
		// the swordfish only in summer
		for (int day = 0; day < 40; day++) {
			for (AstaPesce.Lotto l : AstaPesce.lots(day, 2, false, 0.5)) {
				assertFalse(l.specie().key().equals("pesce_spada"), "no swordfish in winter");
			}
		}
	}

	@Test
	void theBidding() {
		AstaPesce.Lotto lot = new AstaPesce.Lotto(1, AstaPesce.SPECIES.get(2), 8, 9_600, 11_500);
		assertEquals(10_100, AstaPesce.raise(9_600), "five in a hundred, up to the euro");
		assertFalse(AstaPesce.wins(lot, 11_000));
		assertTrue(AstaPesce.wins(lot, 11_500), "at least what the last buyer would give");
		assertEquals(11_500, AstaPesce.hammer(lot));
		assertEquals(-1, AstaPesce.current(8, 4.0));
		assertEquals(0, AstaPesce.current(8, 4.5));
		assertEquals(7, AstaPesce.current(8, 5.99));
		assertEquals(-1, AstaPesce.current(8, 6.0));
	}

	@Test
	void theResale() {
		assertTrue(AstaPesce.resale(10_000, 5, 5) > AstaPesce.LIMIT_HIGH * 10_000 - 1 || AstaPesce.resale(10_000, 5, 5) > 10_000, "fresh, more than the auction");
		assertTrue(AstaPesce.resale(10_000, 5, 6) < 10_000, "the day after, less");
		assertTrue(AstaPesce.resale(10_000, 5, 9) < AstaPesce.resale(10_000, 5, 6), "after, little");
	}
}
