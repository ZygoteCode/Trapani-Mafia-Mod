package it.trapanimafia.provincia;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Comuni.Problema;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Who lives in the towns, over ten years of the calendar (phase 20 [PV-16, PV-17, PV-29, PV-30]). */
class DemografiaTest {
	private static final int YEARS = 10;

	@Test
	void tenYearsOfTheProvince() {
		StatoProvincia s = StatoProvincia.nuovo(0);
		Map<String, Integer> before = new TreeMap<>(), facts = new TreeMap<>();
		Map<String, int[]> each = new TreeMap<>();
		Comuni.all().forEach(c -> before.put(c.id(), Demografia.di(s, c.id()).abitanti));
		int days = YEARS * CityCalendar.CYCLE, most = 0;
		for (long day = 1; day <= days; day++) {
			int all = sum(s), told;
			int[] flows = flows(s);
			boolean newYear = CityCalendar.cycleDay(day) == 0;
			s.fino(day);
			int[] now = flows(s);
			int changed = newYear ? now[0] : now[0] - flows[0];
			assertEquals(all + changed, sum(s), "nobody comes from nowhere, day " + day);
			told = 0;
			for (StatoProvincia.Fatto f : s.fatti) {
				if (f.giorno() == day) {
					facts.merge(f.tipo(), 1, Integer::sum);
					told += f.tipo().matches("nascita|famiglia.*|negozio.*|medico.*|sportello.*|scuola.*|euro.*|bilancio") ? 1 : 0;
				}
			}
			most = Math.max(most, told);
			for (Comuni.Profilo c : Comuni.all()) {
				Demografia.Vita v = Demografia.di(s, c.id());
				int[] n = each.computeIfAbsent(c.id(), k -> new int[4]);
				n[0] += v.medici < v.medici_dovuti ? 1 : 0;
				n[1] += v.banca != null ? 1 : 0;
				n[2] += v.pluriclassi;
				n[3] += (int) v.case_;
				assertTrue(v.abitanti > 0 && v.medici >= 0 && v.case_ >= 0 && v.case_ <= 600 && v.botteghe >= 0 && v.botteghe <= 600, c.nome());
				assertTrue(v.classi + v.pluriclassi > 0, "a school in " + c.nome());
			}
		}
		for (Comuni.Profilo c : Comuni.all()) {
			Demografia.Vita v = Demografia.di(s, c.id());
			int[] n = each.get(c.id());
			System.out.printf("%-24s %6d -> %6d (%+.1f%%), case chiuse %d per mille, botteghe %d, scuola %d alunni in %d classi e %d pluriclassi, senza un medico %d%%, senza banca %d%%, case a un euro finite %d%n", c.nome(), before.get(c.id()), v.abitanti,
					100.0 * v.abitanti / before.get(c.id()) - 100, n[3] / days, Math.round(v.botteghe), Demografia.alunni(v), v.classi, v.pluriclassi, 100 * n[0] / days, 100 * n[1] / days, s.rinascita.finite(c.id()));
		}
		System.out.println(facts + ", al massimo " + most + " in un giorno");
		double hills = change(s, before, 2, 3), coast = change(s, before, 0, 0);
		System.out.printf("colline %.1f%%, senza spopolamento %.1f%%%n", hills, coast);
		assertTrue(hills < coast - 2 && hills > -22, "the hills lose more than the coast: " + hills + " " + coast);
		int ours = facts.entrySet().stream().filter(e -> e.getKey().matches("nascita|famiglia.*|negozio.*|medico.*|sportello.*|scuola.*|euro.*|bilancio")).mapToInt(Map.Entry::getValue).sum();
		assertTrue(ours > days / 4 && ours < days * 2, ours + " facts of the people in " + days + " days");
		for (String kind : new String[] {"nascita", "famiglia_parte", "famiglia_torna", "negozio_chiude", "medico_pensione", "medico_arriva", "scuola_pluriclasse", "euro_bando", "euro_presa", "euro_finita", "bilancio"}) {
			assertTrue(facts.containsKey(kind), "never a " + kind);
		}
	}

	@Test
	void theYearsBefore() {
		StatoProvincia s = StatoProvincia.nuovo(0);
		for (Comuni.Profilo c : Comuni.all()) {
			Demografia.Vita v = Demografia.di(s, c.id());
			assertEquals(Demografia.STORIA, v.storia.size());
			int w = c.problema(Problema.SPOPOLAMENTO);
			assertTrue(w == 0 ? v.storia.getFirst() < v.storia.getLast() : v.storia.getFirst() > v.storia.getLast(), c.nome() + ", weight " + w + ": " + v.storia + ", what empties was fuller");
		}
	}

	private static double change(StatoProvincia s, Map<String, Integer> before, int from, int to) {
		double was = 0, is = 0;
		for (Comuni.Profilo c : Comuni.all()) {
			if (c.problema(Problema.SPOPOLAMENTO) >= from && c.problema(Problema.SPOPOLAMENTO) <= to) {
				was += before.get(c.id());
				is += Demografia.di(s, c.id()).abitanti;
			}
		}
		return 100 * is / was - 100;
	}

	private static int sum(StatoProvincia s) {
		return s.demografia.paesi.values().stream().mapToInt(v -> v.abitanti).sum();
	}

	/** What has come in and gone out since the year began. */
	private static int[] flows(StatoProvincia s) {
		return new int[] {s.demografia.paesi.values().stream().mapToInt(v -> v.nati - v.morti - v.partiti + v.arrivati).sum()};
	}

	@Test
	void howTheChildrenArePutTogether() {
		assertEquals(new Demografia.Classi(5, 0, 0), Demografia.classi(new int[] {20, 18, 26, 15, 22}, 15));
		assertEquals(new Demografia.Classi(6, 0, 0), Demografia.classi(new int[] {20, 30, 26, 15, 22}, 15), "thirty are two classes");
		assertEquals(new Demografia.Classi(1, 2, 1), Demografia.classi(new int[] {8, 9, 9, 8, 7}, 15), "two by two, and the fifth alone by exception");
		assertEquals(new Demografia.Classi(5, 0, 0), Demografia.classi(new int[] {12, 11, 10, 13, 12}, 10), "on the islands ten are enough");
		assertEquals(new Demografia.Classi(1, 2, 0), Demografia.classi(new int[] {9, 8, 16, 9, 9}, 15));
	}

	@Test
	void whoKeepsTheHouseAndWhoLosesIt() {
		StatoProvincia s = StatoProvincia.nuovo(0);
		Comuni.Profilo salemi = Comuni.of("salemi");
		while (s.rinascita.paesi.getOrDefault("salemi", java.util.List.of()).stream().noneMatch(h -> h.fase == Rinascita.Fase.LIBERA)) {
			s.fino(s.giorno + 1);
		}
		Rinascita.Casa h = s.rinascita.paesi.get("salemi").stream().filter(k -> k.fase == Rinascita.Fase.LIBERA).findFirst().orElseThrow();
		long day = s.giorno;
		Rinascita.prende(h, "somebody", "Somebody", day);
		assertFalse(Rinascita.scaduta(h, day + Rinascita.PROGETTO_ENTRO));
		assertTrue(Rinascita.mancaAtto(h) == !h.nuovi(), "a player signs before the notary first");
		assertTrue(Rinascita.scaduta(h, day + Rinascita.PROGETTO_ENTRO + 1), "no project within the year");
		int people = Demografia.di(s, "salemi").abitanti;
		for (Rinascita.Fase f = Rinascita.Fase.PROGETTO; f != Rinascita.Fase.FINITA; f = h.fase) {
			if (f == Rinascita.Fase.SGOMBERO) {
				for (int k = 1; k < Rinascita.CARRIOLE; k++) {
					assertFalse(Rinascita.scarica(s, salemi, h, 1, false, day));
				}
				assertTrue(Rinascita.scarica(s, salemi, h, 1, true, day), "by hand");
				assertEquals(Rinascita.CARRIOLE, h.carriole);
				continue;
			}
			assertTrue(Rinascita.paga(h, day));
			assertFalse(Rinascita.paga(h, day), "once");
			assertTrue(h.fino > day);
			day = h.fino;
			Rinascita.passa(s, salemi, h, day);
		}
		assertTrue(day < h.scadenza, "there is time enough");
		assertEquals(people + 1, Demografia.di(s, "salemi").abitanti);
		// who does nothing loses it by themselves
		Rinascita.Casa other = s.rinascita.paesi.get("salemi").stream().filter(k -> k.fase == Rinascita.Fase.LIBERA).findFirst().orElse(null);
		if (other != null) {
			Rinascita.prende(other, "lazy", "Lazy", s.giorno);
			s.fino(s.giorno + Rinascita.PROGETTO_ENTRO + 2);
			assertFalse(other.di("lazy"), "back to the comune");
		}
		assertNotNull(StatoProvincia.leggi(s.scrivi()));
	}

	@Test
	void theCalendarOfWhoComesBack() {
		int away = 0;
		for (int day = 0; day < CityCalendar.CYCLE; day++) {
			away += Demografia.tornati(day) ? 0 : 1;
		}
		assertTrue(away >= 18 && away <= 24, away + " days away in a year");
		int winter = 0, summer = 0;
		for (int k = 0; k < 1000; k++) {
			winter += Demografia.seconda(k * 7919L, 22) ? 1 : 0;
			summer += Demografia.seconda(k * 7919L, 16) ? 1 : 0;
		}
		assertTrue(winter < 60 && summer > 900, "second homes: " + winter + " in winter, " + summer + " in summer");
		Comuni.Profilo small = Comuni.of("poggioreale"), large = Comuni.of("marsala");
		int[] open = new int[2];
		int monday = 0;
		for (int day = 0; day < 7; day++) {
			if (CityCalendar.holiday(monday + day)) { // a week without a feast
				monday += 7;
				day = -1;
			}
		}
		for (int day = monday; day < monday + 7; day++) {
			open[0] += Demografia.posta(small, day) ? 1 : 0;
			open[1] += Demografia.posta(large, day) ? 1 : 0;
		}
		assertArrayEquals(new int[] {3, 6}, open, "the post office");
	}
}
