package it.trapanimafia.provincia.fiera;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.provincia.Tabella;
import it.trapanimafia.provincia.podere.Frantoio;
import it.trapanimafia.provincia.vendita.Registro;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.gen.OurPlaces;
import it.trapanimafia.world.live.Mercati;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The fair of the oil and of the wine: a Saturday a year, every year elsewhere; diplomas, never money (phase 25 [IT-54]). */
class FieraTest {
	private static void mercati() throws Exception {
		var register = Mercati.class.getDeclaredMethod("register");
		register.setAccessible(true);
		register.invoke(null);
	}

	@Test
	void everyYearElsewhere() throws Exception {
		mercati();
		List<String> all = Fiera.comuni();
		assertTrue(all.size() >= 8, "" + all);
		Set<String> seen = new HashSet<>();
		String before = "";
		for (int year = 0; year < all.size(); year++) {
			long day = Fiera.prossima((long) year * CityCalendar.CYCLE);
			assertEquals(5, CityCalendar.weekday(day), "a Saturday");
			assertFalse(CityCalendar.holiday(day) || CityCalendar.quiet(day));
			String town = Fiera.comune(day);
			assertFalse(Mercati.di(town).oggi(day), "the market place is free");
			assertTrue(Fiera.posti(town).size() >= 8);
			assertFalse(town.equals(before));
			before = town;
			seen.add(town);
		}
		assertEquals(all.size(), seen.size(), "each once, before one comes again");
		System.out.println("fiera: " + all.size() + " paesi, i primi sei " + java.util.stream.IntStream.range(0, 6).mapToObj(y -> Fiera.comune((long) y * CityCalendar.CYCLE)).toList());
	}

	@Test
	void theJury() {
		int first = 0, asked = 0;
		for (int year = 0; year < 60; year++) {
			List<Fiera.Espositore> all = Fiera.espositori((long) year * CityCalendar.CYCLE, 1, 14);
			for (Fiera.Espositore e : all) {
				assertTrue(e.punti() >= 50 && e.punti() <= 99);
			}
			for (String kind : Fiera.GENERI) {
				List<Fiera.Riga> list = Fiera.classifica(all, kind, 88);
				assertEquals(1, list.getFirst().posto());
				for (int k = 1; k < list.size(); k++) {
					assertTrue(list.get(k).punti() <= list.get(k - 1).punti());
				}
				first += list.getFirst().chi() < 0 ? 1 : 0;
				asked++;
			}
		}
		System.out.println("con 88 punti si vince " + first + " volte su " + asked);
		assertTrue(first > asked / 4 && first < asked * 9 / 10, "good, and not enough by itself");
		assertEquals(0, Fiera.punti("vino", 3, 90, 1), "nobody tastes an empty table");
		assertTrue(Fiera.punti("terra", 10, 0, 6) > Fiera.punti("terra", 10, 0, 2));
		assertTrue(Fiera.fama(1) > Fiera.fama(2) && Fiera.fama(3) > Fiera.fama(4));
		// good olives, cold, clean stones; and the contrary
		assertTrue(Frantoio.voto(17, 100, true) > 85 && Frantoio.voto(9, 40, false) < 70);
		Registro r = new Registro();
		r.buono(true, 81, 30);
		r.buono(true, 70, 40);
		assertEquals(81, r.voto(true, 60), "the best of the year and of the one before");
		assertEquals(0, r.voto(true, 100));
		assertEquals(0, r.voto(false, 40));
	}

	@Test
	void theCounterIsInTheTown() {
		CityRepository.Loaded city = CityRepository.get();
		OurPlaces.Place place = OurPlaces.all(city.data(), city.index()).stream().filter(p -> p.name().equals(Camera.NAME)).findFirst().orElse(null);
		assertNotNull(place);
		System.out.println("camera di commercio: " + place.doorX() + "," + place.doorZ());
		assertTrue(Math.hypot(place.doorX() - 0, place.doorZ() - 296) < 170, "in Corso Italia, or beside it");
		int open = 0;
		for (long d = 0; d < 28; d++) {
			open += Camera.aperta(d, 10) ? 1 : 0;
			assertFalse(CityCalendar.weekday(d) >= 5 && Camera.aperta(d, 10));
		}
		assertTrue(open >= 14 && Camera.aperta(1, 16) != Camera.aperta(0, 16));
	}

	@Test
	void theSheets() throws Exception {
		mercati();
		long fair = Fiera.prossima(56);
		String town = Fiera.comune(fair);
		List<Fiera.Espositore> all = Fiera.espositori(fair, 1, 14);
		List<String> names = List.of("Vito Angileri", "Rosa Pace", "Nino Genna", "Pina Sugamiele", "Totò Barraco", "Franca Lentini", "Baldo Monteleone", "Enza Cusumano", "Peppe Virgilio", "Lia Bonventre", "Gino Mannina", "Tina Asaro", "Ciccio Poma", "Mela Scuderi");
		Map<String, Pagina> out = new LinkedHashMap<>();
		Iscrizione i = new Iscrizione();
		out.put("prima", PaginaFiera.di(i, town, fair, fair - 8, 10, 0, all, names::get));
		i.prenota(fair, "vino", 0);
		out.put("prenotato", PaginaFiera.di(i, town, fair, fair - 2, 10, 0, all, names::get));
		i.mostra("trapani_mafia:vino_bianco", 18);
		i.mostra("trapani_mafia:vino_rosso", 6);
		for (int k = 0; k < 9; k++) {
			i.vende("trapani_mafia:vino_bianco", 820);
		}
		out.put("mattina", PaginaFiera.di(i, town, fair, fair, 12, 6, all, names::get));
		int marks = Fiera.punti("vino", i.mostrati, 91, 2), place = Fiera.classifica(all, "vino", marks).stream().filter(r -> r.chi() < 0).findFirst().orElseThrow().posto();
		i.premio(Math.floorDiv(fair, (long) CityCalendar.CYCLE), town, place, marks);
		out.put("giuria", PaginaFiera.di(i, town, fair, fair, 19, 0, all, names::get));
		var firm = it.trapanimafia.provincia.impresa.Impresa.nuova("prova", "Ditta Pina", it.trapanimafia.provincia.impresa.Forma.INDIVIDUALE, "marsala", 28);
		while (!firm.attiva()) {
			firm.presenta(firm.giorno);
			firm.fino(firm.giorno + 1);
		}
		out.put("camera", Camera.pagina(firm, i, 2, fair + 5));
		out.put("camera_vuota", Camera.pagina(null, new Iscrizione(), 0, fair + 5));
		out.values().forEach(p -> p.voci().forEach(v -> {
			PagineScritte.testo(v.testo());
			PagineScritte.testo(v.valore());
		}));
		for (int k = 1; k <= 4; k++) {
			assertFalse(PagineScritte.testo(PaginaFiera.t("sms." + k, "x", 3)).contains("fiera_olio"));
		}
		PagineScritte.scrive("fiera", out);
		assertTrue(Tabella.intero("fiera.mostra") < Tabella.intero("fiera.tiene"));
	}
}
