package it.trapanimafia.world.gen;

import it.trapanimafia.world.city.CityEnums.PoiKind;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SignWordsTest {
	@Test
	void namesAreLaidOutWordByWordOnShortLines() {
		assertEquals(List.of("Al Bastioni", "Ristorante", "Pizzeria"), SignWords.wrap("Al Bastioni Ristorante Pizzeria"));
		assertEquals(List.of("Via", "Giovanbattista", "Fardella"), SignWords.wrap("Via Giovanbattista Fardella"));
		assertEquals(List.of("Corso Vittorio", "Emanuele"), SignWords.wrap("  Corso   Vittorio Emanuele "));
		assertEquals(List.of("Bar"), SignWords.wrap("Bar"));
	}

	@Test
	void longNamesAreCutToFourLines() {
		List<String> lines = SignWords.wrap("Chiesa delle Anime Sante del Purgatorio e della Confraternita di San Michele Arcangelo");
		assertEquals(4, lines.size());
		assertTrue(lines.get(3).endsWith("..."));
		for (String l : SignWords.wrap("Supercalifragilistichespiralidoso Trapani")) {
			assertTrue(l.length() <= SignWords.LINE + 1, l);
		}
	}

	@Test
	void businessesHaveSignsBenchesDoNot() {
		assertEquals(SignWords.Group.FOOD, SignWords.group(PoiKind.BAR));
		assertEquals(SignWords.Group.FOOD, SignWords.group(PoiKind.PASTRY));
		assertEquals(SignWords.Group.HEALTH, SignWords.group(PoiKind.PHARMACY));
		assertEquals(SignWords.Group.SHOP, SignWords.group(PoiKind.FISHMONGER));
		assertEquals(SignWords.Group.OFFICE, SignWords.group(PoiKind.POLICE));
		assertNull(SignWords.group(PoiKind.BUS_STOP));
		assertNull(SignWords.group(PoiKind.MONUMENT));
		assertNull(SignWords.group(PoiKind.ATM));
	}
}
