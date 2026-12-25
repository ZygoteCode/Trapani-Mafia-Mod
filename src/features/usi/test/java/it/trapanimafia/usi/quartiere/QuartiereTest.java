package it.trapanimafia.usi.quartiere;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.economy.shop.Articoli;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The shops of the quarter (phase 22 [CO-22...CO-42]). */
class QuartiereTest {
	private static boolean pezzo(String id) {
		return QuartiereTest.class.getResource("/assets/trapani_mafia/blockstates/" + id + ".json") != null;
	}

	private static void scritto(String key) {
		for (String language : new String[] {ModLang.ITALIAN, ModLang.ENGLISH, ModLang.SICILIAN}) {
			assertNotEquals(key, ModLang.text(language, key), language);
		}
	}

	@Test
	void everythingTheySellAndDoIsThere() {
		assertEquals(15, Negozio.tutti().size());
		String k = "trapani_mafia.quartiere.";
		for (Negozio n : Negozio.tutti()) {
			scritto(k + n.id() + ".chi");
			scritto(k + n.id() + ".prego");
			scritto(k + n.id() + ".voce");
			assertTrue(pezzo(n.pezzo()) && (n.altro().isEmpty() || pezzo(n.altro())), n.id());
			assertTrue(pezzo("insegna_bandiera_" + n.id()), n.id());
			assertFalse(n.vende().isEmpty() && n.servizi().isEmpty(), n.id());
			for (Negozio.Merce m : n.vende()) {
				if (m.cosa().startsWith("trapani_mafia:")) {
					String id = m.cosa().substring(14);
					assertTrue(pezzo(id) || QuartiereTest.class.getResource("/assets/trapani_mafia/items/" + id + ".json") != null, m.cosa());
				}
				assertTrue(m.cent() >= 10);
			}
			for (Negozio.Servizio s : n.servizi()) {
				scritto(k + "servizio." + s.id());
				scritto(k + "servizio." + s.id() + ".come");
				if (!List.of("visita", "rivendi").contains(s.id())) {
					scritto(k + "servizio." + s.id() + ".fatto");
				}
				if (!s.porta().isEmpty()) {
					scritto(k + "porta." + s.porta());
				}
			}
		}
	}

	@Test
	void theyAreReadyOnADayTheyAreOpen() {
		for (Negozio n : Negozio.tutti()) {
			for (Negozio.Servizio s : n.servizi()) {
				for (long day = 0; day < 40; day++) {
					long ready = n.pronta(s, day);
					assertTrue(s.giorni() == 0 ? ready == day : n.aperto(ready, 10) && ready >= day + s.giorni(), n.id() + " " + s.id());
				}
			}
			long sunday = 0;
			while (CityCalendar.weekday(sunday) != 6) {
				sunday++;
			}
			assertFalse(n.aperto(sunday, 10), "not on a Sunday");
		}
		Commessa c = new Commessa("atelier", "completo", 20, 2, 10, "", 0, false);
		assertFalse(c.daProvare(10) || c.pronta(30), "without the fittings it is never ready");
		c = c.provata(12);
		assertFalse(c.daProvare(12), "not twice on the same day");
		c = c.provata(25);
		assertTrue(!c.pronta(25) && c.pronta(26), "who comes late waits a day more");
		assertEquals(0, c.giacenza(40));
		assertTrue(c.giacenza(70) > 0);
	}

	@Test
	void theLettersAreThoseOfTheChart() {
		for (long seed = 0; seed < 200; seed++) {
			for (Vista.Domanda d : Vista.visita(seed * 7_919)) {
				assertEquals(String.valueOf(Vista.RIGHE[d.riga() - 1].charAt(d.posto() - 1)), d.lettere().get(d.giusta()));
				assertEquals(3, new HashSet<>(d.lettere()).size());
			}
		}
	}

	@Test
	void theDealerNeverRepeatsAndNeverOverpays() {
		for (long week = 0; week < 60; week++) {
			List<Rigattiere.Pezzo> all = Rigattiere.settimana(week);
			assertEquals(5, all.stream().map(Rigattiere.Pezzo::cosa).distinct().count());
			all.forEach(p -> assertTrue(p.cent() >= 400 && p.cent() < 10_000, p.cosa() + " " + p.cent()));
		}
		for (int k = 0; k < Rigattiere.ORIGINI; k++) {
			scritto("trapani_mafia.quartiere.origine." + k);
		}
		assertEquals(8_900 * 40 / 100, Rigattiere.vale("trapani_mafia:orologio_polso"));
		assertEquals(0, Rigattiere.vale("trapani_mafia:tisana") / 1_000, "nobody gets rich on herbal tea");
		assertEquals(0, Rigattiere.vale("minecraft:diamond"));
	}

	@Test
	void aWatchGoesItsOwnWay() {
		assertEquals(0, Articoli.scarto(0, 5));
		assertEquals(3, Math.abs(Articoli.scarto(3, 5)));
		assertEquals(20, Math.abs(Articoli.scarto(500, 5)));
		assertEquals(-Articoli.scarto(4, 1), Articoli.scarto(4, 2));
	}
}
