package it.trapanimafia.realestate.arredo;

import com.google.gson.JsonParser;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.ModLang;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The furniture from the phone (phase 21 [CI-12]). */
class ArredoTest {
	@Test
	void everythingInTheCatalogueIsAPieceOfTheMod() throws Exception {
		java.util.Set<String> pieces = new java.util.HashSet<>();
		try (var in = new InputStreamReader(ArredoTest.class.getResourceAsStream("/data/trapani_mafia/arredi/interni.json"), StandardCharsets.UTF_8)) {
			JsonParser.parseReader(in).getAsJsonObject().getAsJsonArray("pieces").forEach(e -> pieces.add(e.getAsJsonObject().get("id").getAsString()));
		}
		int n = 0;
		for (var room : Catalogo.stanze().entrySet()) {
			assertNotEquals("trapani_mafia.arredo.stanza." + room.getKey(), ModLang.text(ModLang.ITALIAN, "trapani_mafia.arredo.stanza." + room.getKey()));
			assertTrue(room.getValue().size() < 40, "a room fits in a page: " + room.getKey());
			for (Catalogo.Mobile m : room.getValue()) {
				assertTrue(pieces.contains(m.id()), m.id());
				assertTrue(m.cent() >= 500 && m.cent() <= 40_000 && m.posto() >= 0 && m.posto() < 600, m.id());
				n++;
			}
		}
		assertTrue(n > 60, "" + n);
	}

	@Test
	void aSmallHomeHoldsOneSofaNotTwo() {
		List<String> flat = List.of("letto_legno_crema", "armadio_noce", "tavolo_quadri", "sedia_moderna", "sedia_moderna", "divano_verde");
		assertTrue(Catalogo.libero(45, Catalogo.posto(flat)) >= 0);
		assertTrue(Catalogo.libero(30, Catalogo.posto(flat)) - Catalogo.posto(List.of("divano_verde")) < 0);
		assertEquals(26_000 + 22_000 + 7_000 + 5_000 + 28_000, Catalogo.costa(flat));
	}

	@Test
	void itComesOnAWorkingMorning() {
		for (long day = 0; day < 200; day++) {
			long when = Ordine.arriva("lot/5/0", day);
			assertTrue(when >= day + 2 && when <= day + 7, "" + (when - day));
			assertTrue(CityCalendar.weekday(when) < 6 && !CityCalendar.holiday(when));
			Ordine again = Ordine.NIENTE.ordina(List.of("wc"), "lot/5/0", day).ripassa();
			assertTrue(again.giorno() > when && again.giri() == 1);
		}
		Ordine o = Ordine.NIENTE.ordina(List.of("wc", "lavabo"), "lot/5/0", 0).consegnato();
		assertEquals(170, o.occupa());
		assertTrue(!o.inViaggio());
	}
}
