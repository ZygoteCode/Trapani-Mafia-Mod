package it.trapanimafia.realestate.uso;

import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Letting, selling, the prices that move (phase 21). */
class UsoTest {
	private static final List<String> NOMI = List.of("Uno", "Due", "Tre");
	private static final long AREA = 1_500;

	@Test
	void theContracts() {
		for (Contratto c : Contratto.values()) {
			long rent = c.chiede(AREA);
			assertTrue(c.netto(rent) < rent && c.netto(rent) > rent * 7 / 10);
			for (int n = 0; n < 200; n++) {
				var who = Inquilino.candidati("lot/" + n + "/0", c, 28 + n, NOMI);
				assertEquals(3, who.size());
				assertTrue(who.stream().allMatch(q -> q.guadagna() > 1_500 && q.persone() >= 1 && (c == Contratto.STUDENTI) == (q.lavoro().equals("studente") || q.lavoro().equals("dottorando"))));
			}
		}
		assertTrue(Contratto.CONCORDATO.netto(Contratto.CONCORDATO.chiede(AREA)) < Contratto.LIBERO.netto(Contratto.LIBERO.chiede(AREA)));
	}

	/** A year of letting: most pay, some do not; whoever goes on to the end gets the home back, and never in a few days. */
	@Test
	void aYearOfRents() {
		Map<String, Integer> seen = new HashMap<>();
		double money = 0;
		int homes = 300, evicted = 0;
		for (int n = 0; n < homes; n++) {
			String key = "lot/" + n * 977L + "/0";
			long rent = Contratto.LIBERO.chiede(AREA);
			Locazione l = Locazione.nuova(Contratto.LIBERO, Inquilino.candidati(key, Contratto.LIBERO, 28, NOMI).get(n % 3), rent, 28).registra();
			for (long d = 29; d < 28 + 112 && l != null; d++) {
				Locazione before = l;
				var p = l.fino(key, d);
				l = p.locazione();
				for (var f : p.fatti()) {
					seen.merge(f.che(), 1, Integer::sum);
					money += f.soldi();
				}
				if (l == null) {
					assertEquals(Locazione.Stadio.SFRATTO, before.stadio(), "nobody goes for no reason");
					evicted++;
					break;
				}
				l = l.puoDiffidare() ? l.diffida(d) : l.puoConvalidare(d) ? l.convalida(d) : l;
			}
		}
		System.out.println("  affitti: " + Math.round(money / homes / 112) + " cent al giorno su " + Contratto.LIBERO.netto(Contratto.LIBERO.chiede(AREA)) + ", sfratti " + evicted + " su " + homes + " " + seen);
		assertTrue(money / homes / 112 > Contratto.LIBERO.chiede(AREA) * 0.5);
		assertTrue(evicted > 5 && evicted < homes / 3);
		assertTrue(seen.containsKey("difficolta") && seen.containsKey("sanata") && seen.containsKey("non_paga"));
	}

	@Test
	void thereIsAlwaysAnotherWay() {
		Locazione l = new Locazione(Contratto.LIBERO, new Inquilino("Uno", "barista", 2, 3_900, 70, 2), AREA, AREA * 21, 28, 140, true, 8, 10, Locazione.Stadio.DIFFIDA, 40, 0, 44);
		assertTrue(l.fondo());
		assertEquals(0, l.dalFondo().arretrati());
		assertTrue(l.fondoPaga() > l.credito() / 2);
		assertEquals(4, l.accordo().arretrati());
		assertEquals(Locazione.Stadio.REGOLARE, l.accordo().stadio());
		assertFalse(l.puoConvalidare(44));
		assertTrue(l.puoConvalidare(45));
		Locazione off = Locazione.nuova(Contratto.LIBERO, l.chi(), AREA, 28);
		assertFalse(new Locazione(off.contratto(), off.chi(), AREA, 0, 28, 140, false, 9, 0, Locazione.Stadio.REGOLARE, 28, 0, 40).puoDiffidare(), "no court for a contract nobody has registered");
		assertEquals(l, Locazione.CODEC.parse(JsonOps.INSTANCE, Locazione.CODEC.encodeStart(JsonOps.INSTANCE, l).getOrThrow()).getOrThrow());
	}

	@Test
	void theNights() {
		double summer = 0, winter = 0;
		int fined = 0;
		for (int n = 0; n < 200; n++) {
			String key = "lot/" + n * 31L + "/1";
			var a = CasaVacanze.nuova(true, 28 + 12).fino(key, 28 + 19, AREA, 70, 0); // July and August
			var b = CasaVacanze.nuova(true, 28 + 22).fino(key, 28 + 29, AREA, 70, 0); // November and December
			summer += a.fatti().stream().mapToLong(Locazione.Fatto::soldi).sum() / 7.0;
			winter += b.fatti().stream().mapToLong(Locazione.Fatto::soldi).sum() / 7.0;
			assertNotNull(a.casa(), "with the code nobody is fined");
			var c = CasaVacanze.nuova(false, 28).fino(key, 84, AREA, 70, 0);
			fined += c.casa() == null ? 1 : 0;
		}
		System.out.println("  notti: estate " + Math.round(summer / 200) + " cent al giorno, inverno " + Math.round(winter / 200) + ", senza codice multati " + fined + " su 200");
		assertTrue(summer > 2.5 * winter && summer / 200 > AREA, "in summer it makes more than the rent");
		assertTrue(fined > 150);
		var bad = CasaVacanze.nuova(true, 28).fino("lot/5/5", 84, AREA, 70, 2).casa();
		var good = CasaVacanze.nuova(true, 28).fino("lot/5/5", 84, AREA, 70, 0).casa();
		assertTrue(bad.voto() < good.voto() - 1, "who leaves things broken reads it: " + bad.voto() + " and " + good.voto());
		assertEquals(good, CasaVacanze.CODEC.parse(JsonOps.INSTANCE, CasaVacanze.CODEC.encodeStart(JsonOps.INSTANCE, good).getOrThrow()).getOrThrow());
	}

	@Test
	void selling() {
		long worth = 600_000;
		double[] days = new double[3];
		for (int k = 0; k < 3; k++) {
			for (int n = 0; n < 200; n++) {
				InVendita v = InVendita.nuova(true, InVendita.PREZZI[k], 28);
				long d = 28;
				while (v.offerta() == 0 && d < 28 + 200) {
					v = v.fino("lot/" + n * 17L + "/0", ++d, worth).vendita();
				}
				days[k] += (d - 28) / 200.0;
				assertTrue(v.offerta() <= v.chiede(worth) && v.offerta() >= v.chiede(worth) * 89 / 100);
				assertTrue(v.netto(v.offerta()) < v.offerta());
				assertEquals(v.offerta(), v.fino("lot/" + n * 17L + "/0", d + 1, worth).vendita().offerta(), "it stands for some days");
			}
		}
		System.out.println("  vendere: giorni prima dell'offerta " + java.util.Arrays.toString(days));
		assertTrue(days[0] < days[1] && days[1] < days[2] && days[2] < 40);
	}

	@Test
	void thePricesMoveSlowly() {
		double least = 9, most = 0;
		for (int x = -4_000; x < 4_000; x += 650) {
			for (long d = 0; d < 1_000; d++) {
				double a = Mercato.indice(x, x / 2, d), b = Mercato.indice(x, x / 2, d + 1);
				assertTrue(Math.abs(a - b) < 0.02, "no jumps");
				least = Math.min(least, a);
				most = Math.max(most, a);
			}
		}
		assertTrue(least >= 1 - Mercato.PIU && most <= 1 + Mercato.PIU && most - least > 0.12, least + " to " + most);
		assertNull(Locazione.nuova(Contratto.TRANSITORIO, new Inquilino("Uno", "cuoco", 1, 9_000, 100, 3), AREA, 28).registra().fino("lot/1/1", 56).locazione(), "a short contract ends");
	}

	@Test
	void nobodyGainsByBuyingAndSelling() {
		for (long paid : new long[] {200_000, 400_000, 700_000}) {
			long now = Mercato.valore(600_000, paid, 1, 0);
			assertTrue(InVendita.nuova(true, 112, 0).netto(InVendita.nuova(true, 112, 0).chiede(now)) < paid * 1.06, "at the dearest, the taxes are not even covered");
			assertTrue(Mercato.valore(600_000, paid, 1, 0) < paid);
		}
		// the insulation, the bathroom and the wiring of an old home of 80 square metres
		long spent = it.trapanimafia.realestate.abitare.Lavoro.CAPPOTTO.costo(80) + it.trapanimafia.realestate.abitare.Lavoro.BAGNO.costo(80) + it.trapanimafia.realestate.abitare.Lavoro.IMPIANTO.costo(80);
		assertTrue(Mercato.valore(900_000, 400_000, 1, spent * 7 / 10) > 400_000 + spent, "who mends one gains a little: " + Mercato.valore(900_000, 400_000, 1, spent * 7 / 10) + " for " + (400_000 + spent));
		assertTrue(Mercato.valore(600_000, 580_000, 1, spent * 7 / 10) <= 600_000, "but not above what is good there");
	}

	/** The pages for the preview; and all the texts there are. */
	@Test
	void thePages() throws java.io.IOException {
		Map<String, it.trapanimafia.realestate.compra.Pagina> out = new java.util.LinkedHashMap<>();
		List<String> names = List.of("Ninetta Provolone", "Turi Scalamera", "Concetta Finocchio");
		var who = Inquilino.candidati("lot/8/0", Contratto.LIBERO, 40, names);
		out.put("scelte", PaginaUso.di(new PaginaUso.Dati("Via dei Prova 12", 40, AREA, 640_000, 3, Uso.NIENTE, null, List.of())));
		out.put("candidati", PaginaUso.di(new PaginaUso.Dati("Via dei Prova 12", 40, AREA, 640_000, 3, Uso.NIENTE, Contratto.LIBERO, who)));
		Locazione late = new Locazione(Contratto.LIBERO, who.get(0), 1_720, 1_720 * 21, 28, 140, true, 7, 9, Locazione.Stadio.DIFFIDA, 44, 0, 50);
		out.put("arretrati", PaginaUso.di(new PaginaUso.Dati("Via dei Prova 12", 50, AREA, 640_000, -2, new Uso(late, null, null), null, List.of())));
		CasaVacanze c = new CasaVacanze(30, true, 100, 4.4, 9, 46, 3, 44);
		out.put("vacanze", PaginaUso.di(new PaginaUso.Dati("Via dei Prova 12", 44, AREA, 640_000, 1, new Uso(null, c, new InVendita(true, 100, 30, 610_000, 46, 2, 44)), null, List.of())));
		it.trapanimafia.realestate.compra.PagineScritte.scrive("uso", out);
		for (int n = 0; n < 300; n++) {
			String key = "lot/" + n + "/0";
			Contratto how = Contratto.values()[n % 4];
			Locazione l = Locazione.nuova(how, Inquilino.candidati(key, how, 28, names).get(n % 3), AREA, 28);
			l = n % 2 == 0 ? l.registra() : l;
			CasaVacanze v = CasaVacanze.nuova(n % 3 > 0, 28);
			InVendita s = InVendita.nuova(n % 2 == 0, 90, 28);
			for (long d = 29; d < 100; d++) {
				List<Locazione.Fatto> facts = new java.util.ArrayList<>();
				if (l != null) {
					var p = l.fino(key, d);
					facts.addAll(p.fatti());
					l = p.locazione();
				}
				if (l != null) {
					l = l.puoDiffidare() ? l.diffida(d) : l.puoConvalidare(d) ? l.convalida(d) : l;
				}
				if (v != null) {
					var p = v.fino(key, d, AREA, 70, n % 3);
					facts.addAll(p.fatti());
					v = p.casa();
				}
				s = s.fino(key, d, 600_000).vendita();
				for (var f : facts) {
					List<Object> pieces = new java.util.ArrayList<>(f.pezzi());
					pieces.add("x");
					String k = f.che().startsWith("recensione.") ? f.che() + "." + f.pezzi().getFirst() : f.che();
					it.trapanimafia.realestate.compra.PagineScritte.testo(net.minecraft.network.chat.Component.translatable(PaginaUso.K + "sms." + k, pieces.toArray()));
				}
				for (Uso u : List.of(new Uso(l, null, s), new Uso(null, v, null))) {
					PaginaUso.di(new PaginaUso.Dati("Via", d, AREA, 600_000, n % 5 - 2, u, null, List.of())).voci().forEach(q -> {
						it.trapanimafia.realestate.compra.PagineScritte.testo(q.testo());
						it.trapanimafia.realestate.compra.PagineScritte.testo(q.valore());
						assertTrue(q.azione().length() <= 64);
					});
				}
			}
		}
	}
}
