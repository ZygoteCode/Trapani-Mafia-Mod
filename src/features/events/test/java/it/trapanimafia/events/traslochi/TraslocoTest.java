package it.trapanimafia.events.traslochi;

import com.google.gson.JsonParser;
import it.trapanimafia.core.CityCalendar;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Moving in (phase 21 [CI-11]). */
class TraslocoTest {
	@Test
	void theDaysAndTheBoxes() {
		for (long day = 0; day < 60; day++) {
			assertEquals(day + 1, Trasloco.giorno(0, day));
			assertEquals(5, CityCalendar.weekday(Trasloco.giorno(1, day)));
			assertEquals(6, CityCalendar.weekday(Trasloco.giorno(2, day)));
			assertTrue(Trasloco.giorno(1, day) > day && Trasloco.giorno(1, day) <= day + 7);
			assertTrue(Trasloco.disturba(Trasloco.giorno(2, day)));
		}
		assertTrue(Trasloco.scatole(30) == 5 && Trasloco.scatole(400) == 12);
		assertTrue(Trasloco.costo(true, 8) > Trasloco.costo(false, 8));
	}

	@Test
	void aFirmIsDoneBeforeNoon() {
		Trasloco t = new Trasloco(true, 3, 9, 0, false);
		assertEquals(0, t.daSoli(9));
		assertTrue(t.daSoli(10.3) > 2 && t.daSoli(10.3) < 7);
		assertTrue(t.porta(t.daSoli(11.7)).fatto());
		Trasloco mine = new Trasloco(false, 3, 6, 4, false);
		assertEquals(4, mine.porta(2).portate(), "what is in does not go out again");
		assertTrue(mine.porta(6).fatto() && !mine.porta(5).fatto());
		assertEquals(4, mine.domani().portate());
	}

	@Test
	void whatIsInTheBoxesIsOfTheMod() throws Exception {
		try (var in = new InputStreamReader(TraslocoTest.class.getResourceAsStream("/data/trapani_mafia/arredi/interni.json"), StandardCharsets.UTF_8)) {
			java.util.Set<String> pieces = new java.util.HashSet<>();
			JsonParser.parseReader(in).getAsJsonObject().getAsJsonArray("pieces").forEach(e -> pieces.add(e.getAsJsonObject().get("id").getAsString()));
			for (String id : java.util.List.of("letto_singolo_azzurro", "comodino_castagno", "tavolo_quadri", "sedia_moderna", "appendiabiti", "plafoniera", "foto_famiglia", "scatolone")) {
				assertTrue(pieces.contains(id), id);
			}
		}
	}
}
