package it.trapanimafia.events;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The basketball news: only on Mondays after a match, wins a little more than half the times. */
class BasketTest {
	@Test
	void mondaysAfterAMatch() {
		int news = 0, wins = 0, matches = 0;
		for (long day = 0; day < 28 * 20; day++) {
			if (Basket.played(day)) {
				matches++;
				wins += Basket.won(day) ? 1 : 0;
			}
			String n = Basket.news(day);
			if (n != null) {
				news++;
				assertTrue(n.startsWith("trapani_mafia.news.special.basket."));
			}
			if (day % 7 != 0) {
				assertNull(n, "only on Mondays");
			}
		}
		assertTrue(matches > 0 && news == matches, "a Monday news for every Sunday match");
		assertTrue(wins > matches * 0.4 && wins < matches * 0.7, "wins: " + wins + " of " + matches);
	}
}
