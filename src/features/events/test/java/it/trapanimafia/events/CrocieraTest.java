package it.trapanimafia.events;

import it.trapanimafia.core.ModLang;
import it.trapanimafia.economy.shop.ShopCatalog;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.guide.Atlante;
import it.trapanimafia.world.live.Fair;
import it.trapanimafia.world.live.Fairs;
import it.trapanimafia.world.live.mare.Navigazione;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The quay on the days of the cruise ship, and the walks with its passengers. */
class CrocieraTest {
	private static CityRepository.Loaded city;

	@BeforeAll
	static void load() {
		city = CityRepository.get();
		assertNotNull(city);
	}

	@Test
	void theGangwayGoesFromTheQuayToTheShip() {
		int[] g = Crociera.gangway();
		assertTrue(city.data().landMask().isLand(g[0], g[1] - 4), "its foot is on the quay");
		assertFalse(city.data().landMask().isLand(g[0], g[1]), "its other end is over the water");
		double[] foot = Navigazione.gangway();
		assertTrue(Math.abs(g[0] + 1 - foot[0]) < 1.5 && Math.abs(g[1] - 4 - foot[1]) < 1.5);
	}

	@Test
	void thereAreStandsOnTheQuay() {
		List<Fair.Stall> stalls = Fairs.ASHORE.stalls();
		System.out.println("banchi dei crocieristi: " + stalls);
		assertTrue(stalls.size() >= 4, "stands: " + stalls.size());
		for (Fair.Stall s : stalls) {
			assertFalse(ShopCatalog.stall(s.goods()).isEmpty(), s.goods());
		}
	}

	@Test
	void theVisitorsAskWhatTheGuideKnows() {
		for (String sight : Cicerone.SIGHTS) {
			assertNotNull(Atlante.get(sight), sight);
			for (String language : List.of(ModLang.ITALIAN, ModLang.ENGLISH, ModLang.SICILIAN)) {
				HashSet<String> texts = new HashSet<>();
				for (String part : List.of("q", "0", "1", "2")) {
					String key = "trapani_mafia.cicerone." + sight + "." + part, text = ModLang.raw(language, key);
					assertNotNull(text, language + " " + key);
					assertTrue(texts.add(text), key);
				}
			}
		}
		// the years in the right answers are those of the texts of the Atlante
		for (String sight : Cicerone.SIGHTS) {
			String right = ModLang.raw(ModLang.ITALIAN, "trapani_mafia.cicerone." + sight + ".0");
			java.util.regex.Matcher year = java.util.regex.Pattern.compile("\\b1\\d{3}\\b").matcher(right);
			while (year.find()) {
				assertTrue(Atlante.get(sight).text(ModLang.ITALIAN).contains(year.group()), sight + ": " + year.group());
			}
		}
		double[] foot = Navigazione.gangway();
		List<String> near = Cicerone.near(foot[0], foot[1]);
		assertTrue(near.size() >= 10 && Math.hypot(Atlante.get(near.getFirst()).x() - foot[0], Atlante.get(near.getFirst()).z() - foot[1]) < 300, "from the gangway: " + near);
		for (int n = 0; n < 40; n++) {
			int[] order = Cicerone.order(new UUID(n * 77L, n), "cattedrale");
			assertEquals(3, Arrays.stream(order).distinct().count());
		}
		assertTrue(Cicerone.pay(3, true) > Cicerone.pay(3, false) && Cicerone.pay(4, false) > Cicerone.pay(1, false));
	}
}
