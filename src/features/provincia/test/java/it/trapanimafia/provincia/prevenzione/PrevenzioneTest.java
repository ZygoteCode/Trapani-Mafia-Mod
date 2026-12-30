package it.trapanimafia.provincia.prevenzione;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.provincia.fuoco.Bosco;
import it.trapanimafia.provincia.pompieri.Posto;
import it.trapanimafia.realestate.compra.PagineScritte;
import it.trapanimafia.world.CityRepository;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The prevention (phase 26 [VF-10, VF-34...VF-37, VF-46, VF-47]): who is in order is never fined, who is not has time to put it right; the ban, the fields, the boards, who stands by. */
class PrevenzioneTest {
	/** A shop that has everything, looked over in time, and one whose owner does nothing at all. */
	@Test
	void whoIsInOrderIsNeverFined() {
		Map<String, Integer> good = new TreeMap<>(), bad = new TreeMap<>();
		int fires = 0;
		long paidGood = 0, paidBad = 0, back = 0;
		for (int shop = 0; shop < 40; shop++) {
			String key = "shop/" + (1_000 + shop * 77);
			Antincendio a = Antincendio.NUOVO.compra(0).appende().presenta(0).assicura(true), b = Antincendio.NUOVO;
			for (long day = 1; day < 280; day++) {
				if (a.scaduti(day)) {
					a = a.compra(day);
				}
				if (a.brucia(key, day)) {
					fires++;
					long cost = Antincendio.costo(key, day, a.pronti(day));
					assertTrue(cost >= 2_500 && cost < 6_000, "with an extinguisher: " + cost);
					assertTrue(Antincendio.costo(key, day, false) > 10 * cost, "without one it is another story");
					a = a.bruciato(day, cost).chiede(day);
				}
				Antincendio.Giorno g = a.avanza(key, day), h = b.avanza(key, day);
				a = g.dopo();
				b = h.dopo();
				g.fatti().forEach(f -> good.merge(f, 1, Integer::sum));
				h.fatti().forEach(f -> bad.merge(f, 1, Integer::sum));
				paidGood += g.paga();
				paidBad += h.paga();
				back += g.riceve();
				assertEquals(day, a.ultimo());
			}
		}
		System.out.println("  antincendio, 40 botteghe per 280 giorni: in regola " + good + " spende " + paidGood / 40 / 100 + " euro, senza niente " + bad + " spende " + paidBad / 40 / 100 + "; incendi " + fires + ", rimborsati " + back / 100);
		assertTrue(!good.containsKey("multa") && !good.containsKey("visita_diffida"), good.toString());
		assertEquals(40, good.get("pratica_ok"));
		assertTrue(good.get("visita_bene") > 200, good.toString());
		assertTrue(bad.get("multa") > 40 && paidBad > paidGood, bad.toString());
		assertTrue(fires >= 30 && fires <= 140, "" + fires);
		assertTrue(back > 0 && good.get("risarcito") >= fires - 40, good + " " + fires);
	}

	@Test
	void thereIsTimeToPutItRight() {
		String key = "shop/5";
		Antincendio a = Antincendio.NUOVO.compra(100).appende().dal(100);
		Antincendio told = new Antincendio(-1, false, -1, false, false, 100, 100, 0, -99, -1, 100);
		for (long day = 101; day < 107; day++) {
			Antincendio.Giorno g = told.avanza(key, day);
			assertTrue(g.fatti().isEmpty() && g.paga() == 0, "day " + day + " " + g.fatti());
			told = g.dopo();
		}
		Antincendio late = told, early = told.compra(106).appende().presenta(106);
		assertEquals(List.of("multa"), late.avanza(key, 107).fatti());
		assertEquals(Divieto.numero("multa_bottega"), late.avanza(key, 107).paga());
		assertEquals(List.of("diffida_chiusa"), early.avanza(key, 107).fatti(), "what is at the office counts as done");
		assertEquals(List.of("pratica"), a.manca(101));
		assertEquals(List.of("revisione", "pratica"), a.manca(120));
		// papers without extinguishers are sent back
		Antincendio empty = Antincendio.NUOVO.presenta(10).dal(10);
		assertTrue(empty.avanza(key, 13).fatti().contains("pratica_no"));
		assertEquals(-1, empty.avanza(key, 13).dopo().pratica());
	}

	/** The ban goes from June to the middle of October, once a cycle; the fields are looked at on the day it begins. */
	@Test
	void theSummer() {
		int held = 0, begins = 0;
		for (long day = 0; day < 280; day++) {
			int m = Tempo.mese(day);
			if (Divieto.vale(day)) {
				held++;
				assertTrue(m >= 6 && m <= 10, "month " + m);
				begins += Divieto.vale(day - 1) ? 0 : 1;
				assertEquals(0, Divieto.mancano(day));
			} else {
				assertTrue(m <= 6 || m >= 10, "month " + m);
				assertTrue(Divieto.vale(day + Divieto.mancano(day)) && !Divieto.vale(day + Divieto.mancano(day) - 1));
			}
		}
		assertEquals(10, begins);
		assertEquals(10 * (Divieto.al() - Divieto.dal() + 1), held);
		for (double grass : new double[] {10, 35, 36, 90}) {
			boolean clean = false;
			TreeSet<Pulizia.Esito> met = new TreeSet<>();
			for (long day = 28; day < 56; day++) {
				Pulizia.Esito e = Pulizia.giorno(grass, clean, day);
				met.add(e);
				clean = e == Pulizia.Esito.PULITO || e == Pulizia.Esito.MULTA || clean && e != Pulizia.Esito.FINITA;
				assertTrue(!Divieto.vale(day) || clean || CityCalendar.cycleDay(day) < Divieto.dal() + Pulizia.DOPO, "by then somebody has mown it");
			}
			assertTrue(met.contains(Pulizia.Esito.AVVISO) && met.contains(Pulizia.Esito.FINITA));
			assertEquals(grass > Pulizia.ERBA, met.contains(Pulizia.Esito.MULTA), "grass " + grass);
			assertEquals(grass <= Pulizia.ERBA, met.contains(Pulizia.Esito.PULITO), "grass " + grass);
		}
		// who mows it after the warning pays nothing
		assertEquals(Pulizia.Esito.PULITO, Pulizia.giorno(20, false, 28 + Divieto.dal() + 2));
	}

	/** Every wood has its board by a road; every feast its pumper, two hours before. */
	@Test
	void boardsAndFeasts() throws IOException {
		for (Bosco b : Bosco.tutti()) {
			CityRepository.Loaded data = CityRepository.over(b.x() - 660, b.z() - 660, b.x() + 660, b.z() + 660);
			int[] at = Divieto.cartello(data, b);
			assertNotNull(at, b.id());
			assertTrue(Math.hypot(at[0] - b.x(), at[1] - b.z()) < 660, b.id());
			if (System.getenv("TRAPANI_CASA") != null) {
				System.out.println("DIVIETO " + b.id() + " " + at[0] + "," + at[1] + " " + at[2]);
			}
		}
		int services = 0, stands = 0, four = 0;
		TreeSet<String> towns = new TreeSet<>(), kinds = new TreeSet<>();
		StringBuilder none = new StringBuilder();
		for (long day = 28; day < 56; day++) {
			for (Vigilanza.Servizio s : Vigilanza.del(day)) {
				services++;
				towns.add(s.comune());
				kinds.add(s.che());
				assertTrue(s.dalle() >= 10 && s.alle() > s.dalle() + 4 && s.alle() <= 24, s.toString());
				CityRepository.Loaded data = CityRepository.over(s.x() - 130, s.z() - 130, s.x() + 130, s.z() + 130);
				Vigilanza.Sul p = data == null ? null : Vigilanza.posto(data, s);
				if (p == null) {
					none.append(' ').append(s.id());
					continue;
				}
				stands++;
				four += p.estintori().size() == Vigilanza.ESTINTORI ? 1 : 0;
				if (System.getenv("TRAPANI_CASA") != null) {
					System.out.println("VIGILANZA " + s.id() + " giorno " + day + " a " + s.x() + "," + s.z() + " mezzo " + java.util.Arrays.toString(p.mezzo()) + " estintori " + p.estintori().stream().map(e -> e[0] + "," + e[1]).toList());
				}
			}
		}
		System.out.println("  vigilanza: " + services + " servizi in un ciclo, " + kinds + ", in " + towns.size() + " comuni; con il mezzo " + stands + ", con quattro estintori " + four + "; senza posto:" + none);
		assertTrue(services >= 40 && towns.size() >= 23, services + " " + towns.size());
		assertTrue(stands >= services * 0.85, none.toString());
		assertTrue(four >= stands * 0.7, four + " of " + stands);
	}

	@Test
	void everythingHasItsWords() throws IOException {
		for (String lang : new String[] {"it_it", "en_us", "scn_it"}) {
			JsonObject words = JsonParser.parseString(Files.readString(Path.of("src/features/provincia/main/lang/" + lang + ".json"))).getAsJsonObject();
			for (String key : new String[] {"sms.pratica_ok", "sms.pratica_no", "sms.visita_bene", "sms.visita_diffida", "sms.diffida_chiusa", "sms.multa", "sms.risarcito", "sms.rapporto_solo", "sms.danno_perso", "sms.bruciato.spento", "sms.bruciato.tardi", "sms.bruciato.da_soli",
					"sbuffo.1", "sbuffo.2", "sbuffo.3", "terreno.bene", "terreno.male", "terreno.presto", "vigilanza.patrono", "vigilanza.sagra", "vigilanza.misteri", "vigilanza.madonna", "vigilanza.carnevale", "presidio.vai", "presidio.corso", "presidio.basta", "presidio.niente"}) {
				assertTrue(words.has(PaginaPrevenzione.K + key), lang + " " + key);
			}
		}
		Antincendio bad = new Antincendio(100, false, -1, false, true, 98, 98, 64_000, 99, -1, 101), good = Antincendio.NUOVO.compra(100).appende().presenta(100).assicura(true);
		good = good.avanza("shop/9", 103).dopo();
		PagineScritte.scrive("vvf_prevenzione", Map.of("male", PaginaPrevenzione.bottega(bad, "Bar del Faro", 101), "bene", PaginaPrevenzione.bottega(good, "Bar del Faro", 104),
				"ufficio", PaginaPrevenzione.ufficio(List.of(new PaginaPrevenzione.Mia("shop/9", "Bar del Faro", bad), new PaginaPrevenzione.Mia("shop/11", "Merceria Lina", good)), Map.of("Vigna, Marsala", "male"), 28 + 11, 9, Vigilanza.del(28 + 11))));
	}

	/** The insurance gives back once, only what was paid, and nothing for a fire older than the policy [NC3-350]. */
	@Test
	void theInsuranceDoesNotPayTwice() {
		Antincendio covered = Antincendio.NUOVO.assicura(true).bruciato(50, 60_000).chiede(50), late = Antincendio.NUOVO.bruciato(50, 60_000).assicura(true).chiede(50);
		Antincendio.Giorno first = covered.avanza("x", 51), again = first.dopo().chiede(51).avanza("x", 52);
		assertEquals(54_000, first.riceve());
		assertEquals(0, again.riceve());
		assertEquals(0, late.avanza("x", 51).riceve(), "a policy made after the fire");
		assertEquals(0, Antincendio.NUOVO.assicura(true).bruciato(50, 0).chiede(50).avanza("x", 51).riceve(), "who has paid nothing");
	}
}
