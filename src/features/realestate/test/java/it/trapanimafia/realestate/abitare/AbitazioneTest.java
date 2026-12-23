package it.trapanimafia.realestate.abitare;

import com.mojang.serialization.JsonOps;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.realestate.abitare.Abitazione.Fatto;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Living in a home (phase 21): the bills, what breaks, the works, the building. */
class AbitazioneTest {
	private static final String KEY = "lot/123456/1";

	@Test
	void theBillsFollowTheSeasonAndTheClass() {
		long winter = 0, summer = 15;
		assertTrue(Utenze.inverno(winter) && Utenze.estate(summer));
		assertTrue(Utenze.GAS.giorno(80, 'G', 2, winter) > 4 * Utenze.GAS.giorno(80, 'G', 2, summer));
		assertTrue(Utenze.GAS.giorno(80, 'A', 2, winter) < Utenze.GAS.giorno(80, 'G', 2, winter) / 2);
		assertTrue(Utenze.LUCE.giorno(80, 'E', 2, summer) > Utenze.LUCE.giorno(80, 'E', 2, winter));
		double day = 0;
		for (Utenze u : Utenze.values()) {
			day += u.giorno(80, 'E', 1, winter);
		}
		assertTrue(day > 250 && day < 700, "a tenth of a day's wage, more or less: " + day);
		assertTrue(Utenze.tari(80, 2, true) < Utenze.tari(80, 2, false));
	}

	@Test
	void aYearAtHome() {
		Map<String, Integer> seen = new HashMap<>();
		long bills = 0, faults = 0;
		for (int n = 0; n < 60; n++) {
			Abitazione a = Abitazione.nuova(80, 'F', 1, false, 1, 1000, 27);
			for (long d = 28; d < 28 + 4 * CityCalendar.CYCLE; d++) {
				Abitazione.Passo p = a.fino("lot/" + n * 31L + "/0", d, true, false);
				a = p.casa();
				for (Fatto f : p.fatti()) {
					seen.merge(f.che(), 1, Integer::sum);
				}
				while (!a.bollette().isEmpty()) {
					bills += a.dovuto(0);
					a = a.pagata(0);
				}
				for (var r : a.rotti()) {
					faults++;
					a = a.aggiustato(r.che());
				}
			}
			assertEquals(0, a.staccate(), "who pays keeps everything");
		}
		System.out.println("  in casa, a ciclo: bollette " + bills / 240 / 100 + " euro, guasti " + faults / 240.0 + " " + seen);
		assertTrue(bills / 240 > 6_000 && bills / 240 < 22_000);
		assertTrue(faults / 240.0 > 0.6 && faults / 240.0 < 3);
	}

	@Test
	void whoDoesNotPayIsCutOff() {
		Abitazione a = Abitazione.nuova(80, 'E', 1, true, 1, 1000, 100);
		List<Fatto> all = new ArrayList<>();
		for (long d = 101; d < 130; d++) {
			Abitazione.Passo p = a.fino(KEY, d, true, false);
			a = p.casa();
			all.addAll(p.fatti());
		}
		assertFalse(a.attiva(Utenze.LUCE));
		assertTrue(all.stream().anyMatch(f -> f.che().equals("sollecito")) && all.stream().anyMatch(f -> f.che().equals("staccata.luce")));
		while (!a.bollette().isEmpty()) {
			a = a.pagata(0);
		}
		assertEquals(0, a.staccate(), "and put back when all is paid");
	}

	@Test
	void theWorks() {
		Abitazione a = Abitazione.nuova(80, 'F', 1, false, 1, 1000, 200);
		assertFalse(Abitazione.nuova(80, 'F', 1, true, 1, 1000, 200).puo(Lavoro.BAGNO), "not in somebody else's home");
		Abitazione b = a.comincia(Lavoro.CAPPOTTO, true, 200);
		assertFalse(b.puo(Lavoro.BAGNO), "one at a time");
		long money = 0;
		boolean fined = false;
		for (long d = 201; d < 300; d++) {
			Abitazione.Passo p = b.fino(KEY, d, true, false);
			b = p.casa();
			money += p.fatti().stream().mapToLong(Fatto::entrano).sum();
			fined |= p.fatti().stream().anyMatch(f -> f.che().equals("multa_lavori"));
		}
		assertTrue(b.ha(Lavoro.CAPPOTTO) && !fined);
		assertEquals('D', b.classeOra());
		assertTrue(b.valore() > 0);
		long cost = Lavoro.CAPPOTTO.costo(80);
		assertTrue(Math.abs(money - cost / 2) <= 10, "half of it comes back: " + money + " of " + cost);
		// without the papers: some are found out, none gets anything back
		int found = 0;
		for (int n = 0; n < 200; n++) {
			Abitazione c = a.comincia(Lavoro.APERTURA_MURO, false, 200);
			Abitazione.Passo p = c.fino("lot/" + n + "/0", 230, true, false);
			assertTrue(p.fatti().stream().noneMatch(f -> f.entrano() > 0));
			boolean stopped = p.fatti().stream().anyMatch(f -> f.che().equals("multa_lavori"));
			found += stopped ? 1 : 0;
			assertEquals(!stopped, p.casa().ha(Lavoro.APERTURA_MURO));
			assertEquals(0, p.casa().valore(), "and it is worth no more");
		}
		assertTrue(found > 80 && found < 180, "found out " + found);
	}

	@Test
	void whoMends() {
		for (double now = 28 * 24; now < 35 * 24; now += 0.5) {
			double when = Guasto.viene(now);
			assertTrue(when >= now + 2 && when < now + 24, "within a day");
		}
		assertTrue(Guasto.PERDITA.prezzo(5 * 24 + 10, 5) > Guasto.PERDITA.prezzo(1 * 24 + 10, 1), "more on a Saturday");
		assertTrue(Guasto.PERDITA.prezzo(8 * 24 + 10, 1) > Guasto.PERDITA.prezzo(1 * 24 + 10, 1), "and more for what one has let be");
	}

	@Test
	void theBuilding() {
		int passed = 0, all = 0, mattered = 0;
		for (int n = 0; n < 400; n++) {
			String key = "lot/" + n * 1_009L + "/2";
			int units = 2 + n % 14, mine = Condominio.millesimi(80, units, key);
			for (long day = 28; day < 56; day++) {
				if (!Condominio.assemblea(key, day)) {
					continue;
				}
				assertTrue(CityCalendar.weekday(day) < 4);
				var others = Condominio.altri(key, mine, units, day);
				assertEquals(1000, mine + others.stream().mapToInt(Condominio.Condomino::millesimi).sum(), "a thousand thousandths");
				assertTrue(others.stream().allMatch(c -> c.millesimi() > 0));
				var what = Condominio.ordine(key, day, 0);
				var yes = Condominio.vota(others, mine, 1, 50, what);
				var no = Condominio.vota(others, mine, 2, 50, what);
				assertTrue(yes.millesimiSi() >= no.millesimiSi() && yes.presenti() <= 1000);
				assertTrue(!yes.passa() || yes.si() > yes.no() && yes.millesimiSi() >= what.soglia);
				passed += yes.passa() ? 1 : 0;
				mattered += yes.passa() != no.passa() ? 1 : 0;
				all++;
			}
		}
		System.out.println("  assemblee " + all + ", approvate col proprio si " + passed + ", decise dal proprio voto " + mattered);
		assertEquals(400, all, "each building once a cycle");
		assertTrue(passed > all / 4 && passed < all * 4 / 5 && mattered > all / 20);
		Abitazione a = Abitazione.nuova(80, 'E', 1, false, 12, 83, 28);
		assertTrue(a.fino(KEY, 56, true, false).fatti().stream().anyMatch(f -> f.che().startsWith("verbale_")));
		assertTrue(a.fino(KEY, 56, true, false).casa().bollette().stream().anyMatch(b -> b.voce().equals("condominio")));
	}

	@Test
	void itIsSavedAsItIs() {
		Abitazione a = Abitazione.nuova(80, 'E', 2, false, 12, 83, 28).comincia(Lavoro.BAGNO, true, 28).fino(KEY, 60, true, false).casa();
		assertEquals(a, Abitazione.CODEC.parse(JsonOps.INSTANCE, Abitazione.CODEC.encodeStart(JsonOps.INSTANCE, a).getOrThrow()).getOrThrow());
		Abitazione b = Abitazione.nuova(50, 'A', 1, true, 1, 1000, 1).comincia(Lavoro.CAPPOTTO, false, 1);
		assertEquals(b, Abitazione.CODEC.parse(JsonOps.INSTANCE, Abitazione.CODEC.encodeStart(JsonOps.INSTANCE, b).getOrThrow()).getOrThrow());
	}

	/** The pages, for the preview; and every one there can be has its texts. */
	@Test
	void thePages() throws java.io.IOException {
		Map<String, it.trapanimafia.realestate.compra.Pagina> out = new java.util.LinkedHashMap<>();
		String key = null;
		for (int n = 0; key == null; n++) { // a building that meets in the evening of the day of the picture
			key = Condominio.assemblea("lot/" + n + "/1", 43) ? "lot/" + n + "/1" : null;
		}
		Abitazione a = Abitazione.nuova(92, 'F', 2, false, 12, Condominio.millesimi(92, 12, key), 41 - 9);
		a = a.fino(key, 42, true, false).casa();
		Abitazione b = a.conRotti(List.of(new Abitazione.Rotto(Guasto.PERDITA, 41, 0, 0), new Abitazione.Rotto(Guasto.INFILTRAZIONE, 40, 43 * 24 + 9.5, 24_000)));
		out.put("bollette", it.trapanimafia.realestate.compra.Pagina.VUOTA);
		out.put("casa", PaginaCasa.di(b, key, "Via dei Prova 12", 43 * 24 + 19, true, true));
		Abitazione c = a.pagata(0).comincia(Lavoro.BAGNO, true, 40).conCondominio(a.condominio().vota(1));
		out.put("cantiere", PaginaCasa.di(c, key, "Via dei Prova 12", 43 * 24 + 19, true, true));
		Abitazione rented = Abitazione.nuova(48, 'G', 1, true, 6, 160, 20).fino("lot/9/0", 60, true, true).casa().conRotti(List.of(new Abitazione.Rotto(Guasto.CALDAIA, 58, 0, 0)));
		out.put("affitto", PaginaCasa.di(rented, "lot/9/0", "Via dei Prova 3", 60 * 24 + 11, true, false));
		out.put("lavori", PaginaCasa.lavori(a, "Via dei Prova 12", true));
		out.remove("bollette");
		it.trapanimafia.realestate.compra.PagineScritte.scrive("casa", out);
		for (int n = 0; n < 40; n++) {
			Abitazione d = Abitazione.nuova(80, 'G', 1, n % 2 == 0, 1 + n % 13, Condominio.millesimi(80, 1 + n % 13, "lot/" + n + "/0"), 28);
			for (long day = 29; day < 29 + 56; day++) {
				d = d.fino("lot/" + n + "/0", day, true, false).casa();
				if (n % 3 == 0 && d.puo(Lavoro.values()[(int) day % Lavoro.values().length])) {
					d = d.comincia(Lavoro.values()[(int) day % Lavoro.values().length], n % 2 == 1, day);
				}
				var page = PaginaCasa.di(d, "lot/" + n + "/0", "Via", day * 24 + 19, n % 5 == 0, n % 7 == 0);
				assertTrue(page.voci().size() < it.trapanimafia.realestate.compra.Pagina.MASSIMO, "it all fits");
				var works = PaginaCasa.lavori(d, "Via", true);
				assertTrue(works.voci().size() < it.trapanimafia.realestate.compra.Pagina.MASSIMO);
				java.util.stream.Stream.concat(page.voci().stream(), works.voci().stream()).forEach(v -> {
					it.trapanimafia.realestate.compra.PagineScritte.testo(v.testo());
					it.trapanimafia.realestate.compra.PagineScritte.testo(v.valore());
				});
			}
		}
	}
}
