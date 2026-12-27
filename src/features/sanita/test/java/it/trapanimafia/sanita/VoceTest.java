package it.trapanimafia.sanita;

import it.trapanimafia.arredi.GameBlocks;
import it.trapanimafia.arredi.Town;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import it.trapanimafia.sanita.GeneratoreCasi.Caso;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.live.SetUps;
import org.junit.jupiter.api.BeforeAll;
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

/** The hospitals as the town tells of them (phase 27 [OS-43…OS-49]): how many are on duty, the difficult days, the posts of the feasts, the words. */
class VoceTest {
	@BeforeAll
	static void blocks() throws Exception {
		GameBlocks.containers();
	}

	@Test
	void thereAreFewerInSummer() {
		double summer = 0, winter = 0;
		int s = 0, w = 0;
		Set<Integer> levels = new HashSet<>();
		for (Presidio p : Presidio.tutti()) {
			for (long day = 0; day < 560; day++) {
				Voce.Organico now = Voce.organico(p.id(), day, 0);
				assertTrue(now.percento() >= 55 && now.percento() <= 97 && now.doppi() >= 0 && now.doppi() <= 4);
				assertTrue(Voce.organico(p.id(), day, 6).percento() >= now.percento(), "what is obtained helps");
				levels.add(now.livello());
				int month = Tempo.mese(day);
				if (month == 7 || month == 8) {
					summer += now.percento();
					s++;
				} else if (month <= 3) {
					winter += now.percento();
					w++;
				}
			}
		}
		System.out.printf("organico: estate %.0f%%, inverno %.0f%%%n", summer / s, winter / w);
		assertTrue(summer / s + 5 < winter / w);
		assertEquals(3, levels.size());
	}

	@Test
	void difficultDaysAreRareAndNeverOnAFeast() {
		int many = 0;
		Set<Voce.Tipo> kinds = new HashSet<>();
		for (long day = 0; day < CityCalendar.CYCLE * 200L; day++) {
			Voce.Maxi m = Voce.maxi(day);
			if (m == null) {
				continue;
			}
			many++;
			kinds.add(m.tipo());
			assertFalse(CityCalendar.holiday(day) || CityCalendar.quiet(day) || CityCalendar.solemn(day), "on day " + CityCalendar.cycleDay(day));
			assertTrue(m.feriti() >= 8 && m.feriti() <= 22 && m.livello() >= 1 && m.livello() <= 3);
			assertTrue(m.attiva(m.ora() + 1) && !m.attiva(m.ora() - 0.1) && m.ora() >= 9 && m.ora() + 5 <= 23);
			assertEquals(m.tipo() == Voce.Tipo.CALDO, Tempo.mese(day) >= 6 && Tempo.mese(day) <= 9);
			assertNotNull(InPiazza.notizia(day + 1));
		}
		System.out.println("maxi-emergenze in duecento anni: " + many + " " + kinds);
		assertTrue(many > 90 && many < 150 && kinds.size() == 3);
	}

	@Test
	void theFeastsHaveTheirPost() {
		int posts = 0;
		Town town = new Town(Map.of());
		for (long day = 0; day < CityCalendar.CYCLE; day++) {
			List<Caso> faint = InPiazza.casi(day);
			assertEquals(InPiazza.feste().stream().filter(f -> f.oggi(7) != null).count() > 0, true);
			for (Caso c : faint) {
				assertTrue(c.cosa().livello() >= 4, "nothing grave at a feast");
				assertFalse(c.ambulanza());
			}
			posts += faint.isEmpty() ? 0 : 1;
			for (SetUps.SetUp s : InPiazza.pezzi(day)) {
				CityRepository.Loaded d = CityRepository.over(s.x() - 24, s.z() - 24, s.x() + 24, s.z() + 24);
				assertTrue(town.ciSta(d, s.blocks().get()), s.id() + " has no room where it is meant to be");
			}
			assertEquals(InPiazza.feste().stream().filter(f -> f.oggi(CityCalendar.cycleDay(CityCalendar.CYCLE + 7)) != null).count(), 2);
		}
		assertEquals(5, posts, "the two days of the Misteri, Sant'Alberto, the Madonna, the last evening of the year");
		assertTrue(CityCalendar.weekday(18) < 5, "the sit-in is on a working day");
		// a difficult day too, the worst there is: the tent and the beds stand just where they are meant to, one never on another
		for (long day = 0; day < 6_000; day++) {
			if (Voce.maxi(day) != null && Voce.maxi(day).livello() == 3) {
				Set<net.minecraft.core.BlockPos> taken = new HashSet<>();
				for (SetUps.SetUp s : InPiazza.pezzi(day)) {
					CityRepository.Loaded d = CityRepository.over(s.x() - 24, s.z() - 24, s.x() + 24, s.z() + 24);
					Map<net.minecraft.core.BlockPos, net.minecraft.world.level.block.state.BlockState> blocks = s.blocks().get();
					assertTrue(town.ciSta(d, blocks), s.id() + " has no room");
					for (var at : blocks.keySet()) {
						assertTrue(taken.add(at), s.id() + " stands on another");
					}
				}
				assertEquals(6, InPiazza.pezzi(day).size());
				break;
			}
		}
	}

	/** The ambulances that stand by the tent are on level ground, and out of the way of those that go on arriving. */
	@Test
	void theOthersCanStillArrive() {
		long day = 7;
		while (InPiazza.mezzi(day).isEmpty() || Voce.maxi(day) == null) {
			day++;
		}
		Presidio h = Presidio.di(Presidio.TRAPANI);
		CityRepository.Loaded data = CityRepository.at(h.ps()[0], h.ps()[1]);
		assertEquals(2, InPiazza.mezzi(day).size());
		for (it.trapanimafia.vehicles.Soste.Sosta s : InPiazza.mezzi(day)) {
			Set<Integer> levels = new HashSet<>();
			for (int dx = -1; dx <= 1; dx++) {
				for (int dz = -3; dz <= 3; dz++) {
					levels.add((int) it.trapanimafia.world.CityTerrain.standY((int) Math.floor(s.x()) + dx, (int) Math.floor(s.z()) + dz));
				}
			}
			assertEquals(1, levels.size(), "not level: " + levels);
			for (Postazione p : Postazione.tutte()) {
				Accesso way = p.isola() ? null : Accesso.cerca(data, h.ps()[0], h.ps()[1], new double[] {p.x(), p.z()}, null, 0);
				for (int k = 1; way != null && k < way.arrivo().size(); k++) {
					double[] a = way.arrivo().get(k - 1), b = way.arrivo().get(k);
					double n = Math.max(1e-6, Math.hypot(b[0] - a[0], b[1] - a[1])), hx = (b[0] - a[0]) / n, hz = (b[1] - a[1]) / n, c = way.corsia();
					double t = Math.clamp((s.x() - a[0] + hz * c) * hx + (s.z() - a[1] - hx * c) * hz, 0, n);
					assertTrue(Math.hypot(a[0] - hz * c + hx * t - s.x(), a[1] + hx * c + hz * t - s.z()) > 2.6, "in the way of who comes from " + p.id());
				}
			}
		}
	}

	@Test
	void readingTheBoardStopsNobody() {
		Cartelli.coda(Presidio.di(Presidio.TRAPANI), 9, 12);
		long before = System.nanoTime();
		for (int k = 0; k < 100; k++) {
			Cartelli.coda(Presidio.di(Presidio.TRAPANI), 10 + k, 18.5);
		}
		double each = (System.nanoTime() - before) / 1e8;
		System.out.printf("il tabellone delle attese: %.1f ms%n", each);
		assertTrue(each < 25, "the board is read on the thread of the server: " + each + " ms"); // it once took a second and a half
	}

	@Test
	void theSignaturesAddUp() {
		long sum = 0;
		int years = 0;
		for (long day = 18; sum < InPiazza.meta(); day += CityCalendar.CYCLE) {
			long more = InPiazza.alGiorno(day);
			assertTrue(more >= 120 && more <= 260);
			sum += more;
			years++;
		}
		assertTrue(years >= 6 && years <= 12, "" + years);
	}

	@Test
	void nothingIsLeftUnsaid() {
		String v = "trapani_mafia.voce.", n = "trapani_mafia.news.special.sanita.";
		Set<String> keys = new HashSet<>();
		for (int k = 0; k < 3; k++) {
			keys.addAll(List.of(v + "perche." + k, v + "festa." + k, v + "cerca." + k, v + "lutto." + k, v + "quanti." + k, "trapani_mafia.sindaco.sanita." + k));
		}
		for (String t : Voce.tipi()) {
			keys.addAll(List.of(v + "maxi.che." + t, v + "maxi.appello." + t, n + "maxi." + t));
		}
		keys.addAll(List.of(n + "presidio", n + "bando", n + "lettera", v + "lettera", n + "attese", n + "attese_risposta", n + "trapianto", n + "donatori", n + "autoemoteca", v + "firmato", v + "firmato.gia"));
		for (String a : new String[] {"concreto", "onesto", "altri", "battuta"}) {
			keys.add("trapani_mafia.comizio.risposta." + a + ".sanita");
		}
		keys.addAll(List.of("trapani_mafia.comizio.domanda.sanita.0", "trapani_mafia.comizio.domanda.sanita.1", "trapani_mafia.sindaco.domanda.sanita"));
		for (String w : new String[] {"stato", "regione", "asp", "comune"}) {
			keys.addAll(List.of("trapani_mafia.cura.app.decide." + w, "trapani_mafia.cura.app.decide." + w + ".che"));
		}
		for (String key : keys) {
			for (String language : new String[] {ModLang.ITALIAN, ModLang.ENGLISH, ModLang.SICILIAN}) {
				assertFalse(ModLang.text(language, key).equals(key), key + " in " + language);
			}
		}
		for (long day = 0; day < 400; day++) {
			String line = Cronaca.titolo(day);
			String key = line == null ? null : line.split("\\|")[0]; // what follows are its figures
			assertTrue(key == null || !ModLang.text(ModLang.ITALIAN, key).equals(key), "" + line);
		}
	}

	@Test
	void thePages() throws Exception {
		Map<String, Pagina> all = new LinkedHashMap<>();
		long hard = 0;
		while (Voce.maxi(hard) == null) {
			hard++;
		}
		all.put("indice", PaginaCura.indice(false));
		all.put("aiuto", PaginaCura.aiuto());
		all.put("decide", PaginaCura.decide(true));
		all.put("coda", Cartelli.coda(Presidio.di(Presidio.TRAPANI), hard, Voce.maxi(hard).ora() + 1));
		PagineScritte.scrive("voce", all);
	}
}
