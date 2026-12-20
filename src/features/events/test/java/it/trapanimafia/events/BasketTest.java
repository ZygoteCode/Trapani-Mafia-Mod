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

	/** With TRAPANI_BASKET set, writes the people of the match at the moment of a shot as figures for tools/preview_strada.py, and prints where the court is. */
	@org.junit.jupiter.api.Test
	void figuresForAPreview() throws Exception {
		double[] c = Basket.court();
		org.junit.jupiter.api.Assertions.assertNotNull(c, "the Palasport on the map");
		System.out.printf("campo del palasport: %.1f, %.1f, in piedi a %.0f%n", c[0], c[1], c[2]);
		if (System.getenv("TRAPANI_BASKET") == null) {
			return;
		}
		long day = 0;
		while (!it.trapanimafia.events.basket.Partita.played(day)) {
			day++;
		}
		int p = 6;
		double t = (p + it.trapanimafia.events.basket.Partita.SHOT + 0.05) * it.trapanimafia.events.basket.Partita.POSSESSION;
		var m = it.trapanimafia.events.basket.Partita.at(day, t);
		StringBuilder out = new StringBuilder("[");
		for (int k = 0; k < it.trapanimafia.events.basket.Partita.PLAYERS; k++) {
			var who = m.people()[k];
			String model = k >= it.trapanimafia.events.basket.Partita.REFEREES ? "basket/arbitro" : "basket/cestista";
			String texture = k >= it.trapanimafia.events.basket.Partita.REFEREES ? "arbitro" : k < 5 ? "cestista_casa_" + it.trapanimafia.events.basket.Partita.HOME_NUMBERS[k]
					: "cestista_ospiti_" + it.trapanimafia.events.basket.Partita.AWAY_NUMBERS[k - 5];
			double clip = who.act() == it.trapanimafia.events.basket.Partita.Atto.TIRO ? 0.5 : 0.2;
			out.append(String.format(java.util.Locale.ROOT, "%s{\"model\": \"%s\", \"texture\": \"%s\", \"poses\": [[\"%s\", %.2f]], \"at\": [%.2f, %.2f, %.2f], \"yaw\": %.1f}",
					k == 0 ? "" : ",\n", model, texture, who.act().name().toLowerCase(java.util.Locale.ROOT), clip, c[0] + who.x(), c[2], c[1] + who.z(), who.yaw()));
		}
		var b = m.ball();
		if (b.free()) {
			out.append(String.format(java.util.Locale.ROOT, ",\n{\"model\": \"basket/pallone\", \"texture\": \"pallone\", \"poses\": [], \"at\": [%.2f, %.2f, %.2f], \"yaw\": 0}",
					c[0] + b.x(), c[2] + b.y(), c[1] + b.z()));
		}
		java.nio.file.Files.createDirectories(java.nio.file.Path.of("build/anteprime-citta"));
		java.nio.file.Files.writeString(java.nio.file.Path.of("build/anteprime-citta/basket.json"), out.append("]").toString());
		System.out.println("figure della partita: " + day + ", punteggio " + m.home() + "-" + m.away());
	}
}
