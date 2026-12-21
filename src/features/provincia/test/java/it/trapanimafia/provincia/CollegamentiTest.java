package it.trapanimafia.provincia;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.CityWeather;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Tempo;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The railway by Milo, the runs over the sea and the islands, the agenda, the words of who comes from the towns (phase 20 [PV-6, 8, 9, 36, 39]). */
class CollegamentiTest {
	@Test
	void theRailwayOpensAgain() {
		for (int cycles : new int[] {4, 12, 20}) {
			StatoProvincia s = StatoProvincia.nuovo(100);
			s.milo = new Milo.Dati();
			long day = 0;
			while (s.milo.stato != Milo.Stato.APERTA && day < 40L * CityCalendar.CYCLE) {
				Milo.avanza(s, day++, cycles);
			}
			System.out.println("via Milo con " + cycles + " cicli: riapre dopo " + day / 28.0);
			assertTrue(day > cycles * 28 * 0.6 && day < cycles * 28 * 1.6 + 14, cycles + " cycles: " + day / 28.0);
			assertEquals(5, CityCalendar.weekday(s.milo.apertura), "the feast is on a Saturday");
		}
		StatoProvincia never = StatoProvincia.nuovo(100);
		never.milo = new Milo.Dati();
		for (long day = 0; day < 2_000; day++) {
			Milo.avanza(never, day, 0);
		}
		assertEquals(Milo.Stato.LAVORI, never.milo.stato, "with 0 it never opens");
	}

	@Test
	void theSea() {
		Map<String, Integer> sailed = new HashMap<>();
		int days = 28 * CityCalendar.CYCLE;
		for (long day = 0; day < days; day++) {
			for (Mari.Corsa c : Mari.CORSE) {
				Mari.Esito e = Mari.oggi(c, day);
				if (e == Mari.Esito.PARTE) {
					sailed.merge(c.id(), 1, Integer::sum);
				}
				if (c.id().equals("egadi")) {
					assertEquals(CityWeather.of(day) == CityWeather.Wind.MAESTRALE, e == Mari.Esito.MARE_GROSSO, "the hydrofoils stay in with the maestrale, as the ones one sees");
				}
				assertTrue(!c.estate() || e != Mari.Esito.PARTE || Tempo.stagione(day) == Tempo.Stagione.ESTATE);
			}
		}
		System.out.println("corse partite su " + days + " giorni: " + sailed);
		assertTrue(sailed.get("pantelleria") > sailed.get("egadi") && sailed.get("egadi") > sailed.get("zingaro"), "the ferry holds out more than the hydrofoils, and these more than the boats");
		for (Mari.Corsa c : Mari.CORSE) {
			assertTrue(Comuni.of(c.porto()).costa() && Comuni.of(c.meta()).costa(), c.id());
		}
	}

	@Test
	void theIslandsLiveOnWhatTheyHave() {
		StatoProvincia s = StatoProvincia.nuovo(0);
		int least = 9, empty = 0;
		for (long day = 1; day < 28 * CityCalendar.CYCLE; day++) {
			s.fino(day);
			int now = Mari.scorte(s, "favignana");
			assertTrue(now >= 0 && now <= Mari.PIENO);
			least = Math.min(least, now);
			empty += now == 0 ? 1 : 0;
			if (Mari.oggi(Mari.of("egadi"), day) == Mari.Esito.PARTE) {
				assertEquals(Mari.PIENO, now, "the boat fills the shops");
			}
		}
		System.out.println("Favignana: scorte minime " + least + ", giorni a scaffali vuoti " + empty);
		assertTrue(least < Mari.PIENO);
	}

	@Test
	void theAgenda() {
		StatoProvincia s = StatoProvincia.nuovo(200);
		Map<String, Integer> feasts = new HashMap<>();
		for (Agenda.Voce v : Agenda.prossimi(s, 200, CityCalendar.CYCLE)) {
			if (v.tipo().equals("patrono")) {
				feasts.merge(v.comune(), 1, Integer::sum);
			}
			assertFalse(Racconto.voce(ModLang.ITALIAN).di(v).contains("trapani_mafia."), v.toString());
		}
		assertEquals(25, feasts.size(), "every town has its feast in a cycle");
		assertTrue(feasts.values().stream().allMatch(n -> n == 1));
		List<Agenda.Voce> votes = Agenda.prossimi(s, 200, 5 * CityCalendar.CYCLE).stream().filter(v -> v.tipo().equals("voto")).toList();
		assertEquals(25, votes.size(), "every town votes once in five cycles");
	}

	/** Every fact, everything the commuters say, in the three languages: no key left bare, no hole left empty. */
	@Test
	void theWords() {
		StatoProvincia s = StatoProvincia.nuovo(0);
		Map<String, String> seen = new HashMap<>();
		for (long day = 1; day < 40 * CityCalendar.CYCLE; day++) {
			s.fino(day);
			for (StatoProvincia.Fatto f : s.fatti) {
				if (f.giorno() == day) {
					for (String l : new String[] {ModLang.SICILIAN, ModLang.ITALIAN, ModLang.ENGLISH}) {
						String text = Racconto.voce(l).di(f);
						assertFalse(text.contains("trapani_mafia.") || text.contains("%") && text.matches(".*%\\d?\\$?s.*"), l + ": " + text);
						seen.putIfAbsent(f.tipo() + (f.tipo().equals("milo_intoppo") ? f.dati().getFirst() : ""), text);
					}
				}
			}
			if (day % 9 == 0) {
				for (Comuni.Profilo c : Comuni.all()) {
					for (int age = 16; age < 20; age++) {
						for (String l : new String[] {ModLang.SICILIAN, ModLang.ITALIAN, ModLang.ENGLISH}) {
							for (String text : new String[] {Compaesani.novita(Racconto.voce(l), s, c.id(), age), Compaesani.viaggio(Racconto.voce(l), c.id(), age < 18 ? "C5" : age == 18 ? "treno" : "S1", (int) (day % 13), age)}) {
								assertFalse(text.contains("trapani_mafia.") || text.isBlank(), l + ": " + text);
							}
						}
					}
				}
			}
		}
		seen.forEach((k, v) -> System.out.println(k + ": " + v));
		assertTrue(seen.size() >= 18, "kinds of facts seen: " + seen.keySet());
	}
}
