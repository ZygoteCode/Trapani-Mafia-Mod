package it.trapanimafia.provincia;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.provincia.Comuni;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The papers, the councils in session, the public works and the clean streets of the towns (phase 20 [PV-13, 32, 33, 41]). */
class VitaDiPaeseTest {
	private static final String[] LANGUAGES = {ModLang.SICILIAN, ModLang.ITALIAN, ModLang.ENGLISH};

	private static void whole(String text) {
		assertFalse(text.contains("trapani_mafia.") || text.isBlank() || text.matches(".*%\\d?\\$?s.*"), text);
	}

	@Test
	void thePapers() {
		StatoProvincia s = StatoProvincia.nuovo(0);
		Map<Testate, Set<String>> titles = new HashMap<>();
		Set<Comuni.Profilo> told = new HashSet<>();
		for (Testate t : Testate.values()) {
			assertTrue(Files.exists(Path.of("src/features/provincia/client/resources/assets/trapani_mafia/textures/gui/testate/" + t.id() + ".png")), t.nome);
			told.addAll(Comuni.all().stream().filter(c -> Testate.di(c) == t).toList());
		}
		assertEquals(25, told.size(), "every comune has its paper");
		for (long day = 1; day < 12 * CityCalendar.CYCLE; day++) {
			s.fino(day);
			for (Testate t : Testate.values()) {
				for (String l : LANGUAGES) {
					Testate.Pagina<String> page = t.prima(Racconto.voce(l), s);
					whole(page.titolo());
					whole(page.commento());
					whole(page.domanda());
					page.altre().forEach(VitaDiPaeseTest::whole);
					page.risposte().forEach(VitaDiPaeseTest::whole);
					assertEquals(2, page.risposte().size());
					assertFalse(page.risposte().get(0).equals(page.risposte().get(1)));
					assertTrue(page.altre().size() <= 7);
				}
				titles.computeIfAbsent(t, k -> new HashSet<>()).add(t.prima(Racconto.voce(ModLang.ITALIAN), s).titolo());
			}
		}
		Testate.Pagina<String> page = Testate.MAZARESE.prima(Racconto.voce(ModLang.ITALIAN), s);
		System.out.println(Testate.MAZARESE.nome + " | " + page.titolo() + " | " + page.commento() + " | " + page.altre() + " | " + page.domanda() + " | " + page.risposte());
		titles.forEach((t, n) -> assertTrue(n.size() > 40, t.nome + ": " + n.size() + " different front pages in twelve cycles"));
	}

	@Test
	void theCouncils() {
		StatoProvincia s = StatoProvincia.nuovo(0);
		int held = 0, empty = 0, passed = 0, voted = 0;
		for (long day = 1; day < 12 * CityCalendar.CYCLE; day++) {
			s.fino(day);
			for (Comuni.Profilo c : Comuni.all()) {
				if (!Sedute.oggi(c, day)) {
					continue;
				}
				Sedute.Seduta q = s.paesi.get(c.id()).seduta;
				assertEquals(day, q.giorno());
				assertTrue(CityCalendar.weekday(day) < 6 && !CityCalendar.solemn(day));
				if (!q.valida()) {
					empty++;
					assertTrue(q.presenti() * 2 < c.consiglieri(), "too few came");
					continue;
				}
				held++;
				assertTrue(q.presenti() * 2 >= c.consiglieri(), "half of the councillors");
				for (Sedute.Punto t : q.punti()) {
					assertEquals(q.presenti(), t.si() + t.no() + t.astenuti(), "who is there votes, or says they do not");
					assertTrue(t.pro() < c.consiglieri() && t.contro() < c.consiglieri() && t.vocePro() < Sedute.VOCI && t.voceContro() < Sedute.VOCI);
					voted++;
					passed += t.passa() ? 1 : 0;
				}
				assertEquals(0, Sedute.votati(q, 18));
				assertEquals(q.punti().size(), Sedute.votati(q, 23));
			}
		}
		System.out.println("sedute: " + held + ", deserte " + empty + ", punti approvati " + passed + " su " + voted);
		assertEquals(300, held + empty, 26, "one session a cycle in each town");
		assertTrue(empty > 5 && empty < held / 4);
		assertTrue(passed > voted / 2 && passed < voted, "the majority mostly gets its way, not always");
		for (Comuni.Profilo c : Comuni.all()) {
			long next = Sedute.prossima(c, 1_000);
			assertTrue(next - 1_000 < 2L * CityCalendar.CYCLE, c.nome());
		}
	}

	@Test
	void theWorksThatGoSlowly() {
		StatoProvincia s = StatoProvincia.nuovo(0);
		Map<String, Integer> what = new HashMap<>();
		Map<Opere.Tipo, Integer> kinds = new HashMap<>();
		double dirty = 100;
		for (long day = 1; day < 40 * CityCalendar.CYCLE; day++) {
			s.fino(day);
			for (StatoProvincia.Fatto f : s.fatti) {
				if (f.giorno() == day && (f.tipo().startsWith("opera") || f.tipo().startsWith("rifiuti"))) {
					what.merge(f.tipo(), 1, Integer::sum);
				}
			}
			for (Comuni.Profilo c : Comuni.all()) {
				StatoProvincia.Paese p = s.paesi.get(c.id());
				assertTrue(p.opera.fatto >= 0 && p.opera.fatto <= 1000 && p.decoro >= 4 && p.decoro <= 96);
				if (p.opera.fase == Opere.Fase.LAVORI) {
					kinds.merge(p.opera.tipo, 1, Integer::sum);
					assertTrue(p.opera.tipo != Opere.Tipo.LUNGOMARE || c.costa(), "a seafront by the sea");
				}
				dirty = Math.min(dirty, p.decoro);
			}
		}
		System.out.println(what + " " + kinds.keySet() + " decoro minimo " + Math.round(dirty));
		int cycles = 40 * 25;
		assertTrue(what.get("opera_inaugurata") > cycles / 9 && what.get("opera_inaugurata") < cycles / 2, "a work every few cycles in each town");
		assertTrue(what.get("opera_ferma") > what.get("opera_inaugurata") / 2, "they stop on the way");
		assertEquals(Opere.Tipo.values().length, kinds.size());
		assertTrue(what.get("rifiuti_fermi") - what.get("rifiuti_ripresi") <= 25 && dirty < 55);
	}

	@Test
	void theRadio() {
		StatoProvincia s = StatoProvincia.nuovo(0);
		for (long day = 1; day < 200; day += 3) {
			s.fino(day);
			List<net.minecraft.network.chat.Component> said = Bollettino.di(s);
			assertTrue(said.size() >= 3 && said.size() <= 8, "a short bulletin");
			for (var line : said) {
				for (String l : LANGUAGES) {
					whole(ModLang.text(l, line));
				}
			}
		}
	}
}
