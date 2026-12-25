package it.trapanimafia.provincia.orto;

import com.google.gson.Gson;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.guide.Luoghi;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The kitchen garden (phase 25): the seasons, the water, what a bed gives to who looks after it and to who does not; where the plots are. */
class OrtoTest {
	@Test
	void theCalendar() {
		for (Ortaggio o : Ortaggio.tutti()) {
			assertFalse(o.semina().isEmpty(), o.id());
			assertTrue(o.cresce().containsAll(o.semina()) || o.semina().stream().anyMatch(o.cresce()::contains), o.id());
			// sown on the first day it can be, it is ripe before its months are over
			boolean ripe = false;
			for (long d = 28; d < 56 && !ripe; d++) {
				ripe = o.semina().contains(Tempo.mese(d)) && cresciuto(o, d, true) >= 0;
			}
			assertTrue(ripe, o.id() + " can be picked");
		}
		for (int m = 1; m <= 12; m++) {
			System.out.println("  " + m + ": si semina " + Ortaggio.semine(m).stream().map(Ortaggio::id).toList());
		}
	}

	/** The day a bed is ripe, or -1; with water or without. */
	private static long cresciuto(Ortaggio o, long day, boolean water) {
		Orto g = Orto.nuovo("x", "x", "alcamo", 2, day);
		g.celle.getFirst().erbacce = false;
		if (!g.semina(0, o, Tempo.mese(day))) {
			return -1;
		}
		for (long d = day + 1; d < day + 16; d++) {
			if (water) {
				while (g.innaffia(0)) {
				}
				while (g.cura(0) != null) {
				}
			}
			g.fino(d, 60);
			if (g.celle.getFirst().stadio() == 4) {
				return d;
			}
		}
		return -1;
	}

	@Test
	void whoLooksAfterItAndWhoDoesNot() {
		double tended = 0, left = 0, cans = 0;
		int n = 0;
		for (Ortaggio o : Ortaggio.tutti()) {
			for (long start = 28; start < 28 + 28; start++) {
				if (!o.semina().contains(Tempo.mese(start))) {
					continue;
				}
				for (int how = 0; how < 2; how++) {
					Orto g = Orto.nuovo("x", "x", "salemi", 3, start);
					for (int k = 0; k < Orto.CELLE; k++) {
						assertTrue(g.semina(k, o, Tempo.mese(start)));
					}
					assertFalse(g.semina(0, o, Tempo.mese(start)), "not twice");
					int picked = 0;
					for (long d = start + 1; d < start + 13; d++) {
						if (how == 1) {
							for (int k = 0; k < Orto.CELLE; k++) {
								while (g.cura(k) != null) {
								}
								while (g.celle.get(k).acqua < o.acqua() * 1.5 && g.cisterna >= 5 && g.innaffia(k)) {
									g.cisterna -= 5;
									cans++;
								}
							}
						}
						g.fino(d, 55);
						assertTrue(g.cisterna >= 0 && g.cisterna <= Orto.CISTERNA);
						for (int k = 0; k < Orto.CELLE; k++) {
							Orto.Cella c = g.raccoglie(k);
							if (c != null) {
								assertTrue(c.resa() >= 1 && c.resa() <= o.resa() + 1 && c.qualita() >= 1 && c.qualita() <= 3);
								picked += c.resa();
								assertNull(g.raccoglie(k), "only once");
							}
						}
					}
					if (how == 1) {
						tended += picked;
					} else {
						left += picked;
					}
				}
				n++;
			}
		}
		System.out.printf("  dodici aiuole: curate %.1f pezzi, lasciate %.1f; %.0f innaffiate%n", tended / n, left / n, cans / n);
		assertTrue(tended > left * 1.6 && tended / n > 28);
	}

	@Test
	void theDryYear() {
		Orto wet = Orto.nuovo("x", "x", "vita", 2, 40), dry = Orto.nuovo("x", "x", "vita", 2, 40);
		wet.cisterna = dry.cisterna = 0;
		wet.fino(44, 90);
		dry.fino(44, 12);
		assertTrue(wet.cisterna > dry.cisterna * 2, wet.cisterna + " " + dry.cisterna);
		assertTrue(wet.butta(12, 44) && !wet.butta(1, 44));
		wet.fino(44 + Orto.MATURA, 60);
		assertEquals(6, wet.terriccio);
		assertTrue(wet.concima(0) && !wet.concima(0));
		Orto read = new Gson().fromJson(new Gson().toJson(wet), Orto.class);
		assertEquals(wet.cisterna, read.cisterna);
		assertEquals(Orto.CELLE, read.celle.size());
	}

	@Test
	void thePlots() throws java.io.IOException {
		int all = 0;
		Map<String, List<int[]>> found = new java.util.TreeMap<>();
		boolean write = System.getenv("TRAPANI_ORTI") != null;
		for (Comuni.Profilo c : write ? Comuni.all() : List.<Comuni.Profilo>of()) {
			int[] mid = it.trapanimafia.provincia.Piazze.centro(c.id());
			CityRepository.at(mid[0], mid[1]);
			var hall = Luoghi.vicini(mid[0], mid[1], 2_500, k -> k == PoiKind.TOWNHALL).stream().findFirst().orElse(null);
			int[] at = hall == null ? mid : Luoghi.davanti(hall, mid[0], mid[1]);
			long t0 = System.nanoTime();
			List<int[]> plots = Lotti.trova(at[0], at[1]);
			System.out.printf("  %s: %d lotti, %s, %d ms%n", c.nome(), plots.size(), plots.isEmpty() ? "-" : plots.getFirst()[0] + "," + plots.getFirst()[1] + " a " + Math.round(Math.hypot(plots.getFirst()[0] - at[0], plots.getFirst()[1] - at[1])), (System.nanoTime() - t0) / 1_000_000);
			found.put(c.id(), plots);
		}
		if (write) {
			java.nio.file.Files.writeString(java.nio.file.Path.of("src/features/provincia/main/resources/data/trapani_mafia/orto/lotti.json"), new Gson().toJson(found).replace("]],", "]],\n") + "\n");
		}
		for (Comuni.Profilo c : Comuni.all()) {
			List<int[]> plots = write ? found.get(c.id()) : Lotti.di(c);
			all += plots.size() >= 3 ? 1 : 0;
			for (int k = 0; k < plots.size(); k++) {
				for (int j = 0; j < k; j++) {
					assertTrue(Math.abs(plots.get(k)[0] - plots.get(j)[0]) >= Lotti.LARGO || Math.abs(plots.get(k)[1] - plots.get(j)[1]) >= Lotti.LUNGO, "one beside the other, never one on the other");
				}
			}
		}
		assertTrue(all >= 20, all + " towns with their gardens");
		Set<Integer> beds = new HashSet<>();
		for (int k = 0; k < Orto.CELLE; k++) {
			int[] c = Lotti.cella(k);
			assertEquals(k, Lotti.quale(net.minecraft.core.BlockPos.ZERO, new net.minecraft.core.BlockPos(c[0], 0, c[1])));
			assertTrue(beds.add(c[0] * 100 + c[1]));
		}
	}

	/** What the tools do to a bed (phase 25 [IT-5]). */
	@Test
	void theTools() {
		Orto g = Orto.nuovo("x", "x", "alcamo", 2, 40);
		for (Orto.Cella c : g.celle) {
			c.erbacce = true;
		}
		assertEquals(List.of(5, 6), g.zappa(5, 2), "the bed and the one beside it");
		assertEquals(List.of(4, 7), g.zappa(5, Orto.FILA).stream().sorted().toList(), "the rest of the row, and no other");
		assertTrue(g.celle.get(8).erbacce && g.celle.get(3).erbacce);
		assertEquals(0, g.vanga(0, 1), "not among the weeds");
		assertEquals(1, g.vanga(4, 1));
		assertEquals(0, g.vanga(4, 1), "once is enough");
		assertTrue(g.rastrella(5, 8));
		assertFalse(g.rastrella(5, 8));
		assertFalse(g.rastrella(0, 8), "the weeds first");
		// the same vegetable in the earth that has been turned is ripe before
		Ortaggio o = Ortaggio.di("pomodori");
		long day = 28;
		while (!o.semina().contains(Tempo.mese(day))) {
			day++;
		}
		Orto a = Orto.nuovo("x", "x", "alcamo", 2, day);
		a.vanga(0, 1);
		assertTrue(a.semina(0, o, Tempo.mese(day)) && a.semina(1, o, Tempo.mese(day)));
		int first = 0, second = 0;
		for (long d = day + 1; d < day + 20; d++) {
			for (int k = 0; k < 2; k++) {
				while (a.innaffia(k)) {
				}
				while (a.cura(k) != null) {
				}
			}
			a.fino(d, 60);
			first = first == 0 && a.celle.get(0).stadio() == 4 ? (int) (d - day) : first;
			second = second == 0 && a.celle.get(1).stadio() == 4 ? (int) (d - day) : second;
		}
		assertTrue(first > 0 && first <= second, first + " days against " + second);
		// what is ripe beside it, of the same thing, comes off with one gesture
		for (int k = 0; k < 3; k++) {
			Orto.Cella c = new Orto.Cella();
			c.che = k == 2 ? "fave" : "pomodori";
			c.fatto = 99;
			a.celle.set(k, c);
		}
		assertEquals(List.of(0, 1), a.insieme(0, Orto.FILA));
		assertEquals(List.of(0), a.insieme(0, 1));
	}

	/** Fewer weeds where the rake has been. */
	@Test
	void theRakeKeepsTheWeedsDown() {
		int raked = 0, left = 0;
		for (int plot = 0; plot < 30; plot++) {
			Orto g = Orto.nuovo("x", "x", "alcamo", plot, 40);
			for (int k = 0; k < 6; k++) {
				g.rastrella(k, 8);
			}
			g.fino(47, 60);
			for (int k = 0; k < Orto.CELLE; k++) {
				raked += k < 6 && g.celle.get(k).erbacce ? 1 : 0;
				left += k >= 6 && g.celle.get(k).erbacce ? 1 : 0;
			}
		}
		System.out.println("erbacce: " + raked + " dove e' passato il rastrello, " + left + " altrove");
		assertTrue(raked * 2 < left, raked + " against " + left);
	}

	/** The garden at home (phase 25 [IT-1]): from none to sixteen planters, each where it has been put. */
	@Test
	void theCourtyard() throws java.io.IOException {
		OrtoCasa h = OrtoCasa.nuovo("x", "Peppe", "trapani", 40);
		assertTrue(h.dove.isEmpty() && h.orto.celle.isEmpty());
		for (int k = 0; k < 20; k++) {
			assertEquals(k < OrtoCasa.massimo(), h.mette(1_000L + k), "planter " + k);
		}
		assertFalse(h.mette(1_003L), "there is one there already");
		assertEquals(OrtoCasa.massimo(), h.orto.celle.size());
		h.fino(44, 100);
		assertEquals(0, h.orto.cisterna, "no tank, no water put by");
		h.cisterna = true;
		h.fino(46, 100);
		assertTrue(h.orto.cisterna > 0);
		h.orto.celle.get(5).che = "fave";
		h.toglie(4);
		assertEquals("fave", h.orto.celle.get(4).che, "the others stay as they are");
		assertEquals(4, h.quale(1_005L));
		assertEquals(-1, h.quale(1_004L));
		OrtoCasa back = new Gson().fromJson(new Gson().toJson(h), OrtoCasa.class);
		assertEquals(h.dove, back.dove);
		assertEquals(h.orto.celle.size(), back.orto.celle.size());
		assertTrue(OrtoCasa.cassone("cassone_terra") && OrtoCasa.cassone("cassone_pomodori_3") && OrtoCasa.cassone("cassone_erbacce"));
		assertFalse(OrtoCasa.cassone("cassone_macerie") || OrtoCasa.cassone("cassone_scarti") || OrtoCasa.cassone("cassone_uva_bianca"));
		for (Ortaggio o : Ortaggio.tutti()) {
			for (int k = 1; k <= 4; k++) {
				String piece = "cassone_" + o.id() + "_" + k;
				assertNotNull(OrtoTest.class.getResource("/assets/trapani_mafia/blockstates/" + piece + ".json"), piece);
			}
		}
		Map<String, Pagina> out = new LinkedHashMap<>();
		out.put("niente", PaginaOrto.casa(null, 40, true));
		out.put("casa", PaginaOrto.casa(h, 46, true));
		out.put("secco", PaginaOrto.casa(h, 46, false));
		PagineScritte.scrive("orto_casa", out);
		Set<String> given = new HashSet<>();
		for (long who = 0; who < 200; who++) {
			given.add(Primizie.di(who));
		}
		assertEquals(Primizie.LORO.size(), given.size(), "each neighbour has something of their own");
	}

	@Test
	void theSign() throws java.io.IOException {
		Map<String, Pagina> out = new LinkedHashMap<>();
		for (long day = 28; day < 56; day++) {
			Orto g = Orto.nuovo("x", "Peppe", "trapani", 2, day - 4);
			List<Ortaggio> now = Ortaggio.semine(Tempo.mese(day - 4));
			for (int k = 0; k < 9 && !now.isEmpty(); k++) {
				g.semina(k, now.get(k / 3 % now.size()), Tempo.mese(day - 4));
			}
			g.scelta = "pomodori";
			g.butta(5, day);
			g.terriccio = (int) day % 3;
			g.fino(day, 50);
			g.fino = day + (day % 2 == 0 ? 5 : 19);
			for (int who = 0; who < 4; who++) {
				Pagina p = PaginaOrto.di(who < 2 ? null : g, who == 3, who == 1, day);
				p.voci().forEach(v -> {
					PagineScritte.testo(v.testo());
					PagineScritte.testo(v.valore());
				});
				if (day == 28 + 10 && who == 3) {
					out.put("mio", p);
				}
				if (day == 28 + 10 && who == 0) {
					out.put("libero", p);
				}
			}
			for (Orto.Cella c : Orto.vicino("alcamo", 1, day)) {
				assertNotNull(Orto.pezzo(c));
			}
		}
		PagineScritte.scrive("orto", out);
	}

	@Test
	void theSauce() {
		java.util.Random rng = new java.util.Random(3);
		double[] bottles = new double[2];
		for (int who = 0; who < 2; who++) {
			for (int n = 0; n < 300; n++) {
				long now = 50 + n;
				Salsa s = Salsa.nuova(24, now);
				while (!s.finita()) {
					now += 6 + rng.nextInt(20);
					if (who == 0) {
						while (s.vale(now) < 3) {
							now++;
						}
						now += rng.nextInt(4) - 1;
					}
					assertEquals(2 * Salsa.LARGO + 3, s.riga(now).length());
					s = s.colpo(now);
				}
				assertTrue(s.punti() <= 12 && s.bottiglie() >= 3 && s.bottiglie() <= 6);
				bottles[who] += s.bottiglie() / 300.0;
			}
		}
		System.out.printf("  salsa da 24 pomodori: %.1f bottiglie chi guarda, %.1f chi tocca a caso%n", bottles[0], bottles[1]);
		assertTrue(bottles[0] > bottles[1] + 0.7);
	}

	@Test
	void theSunTheOrdersTheBoxes() throws java.io.IOException {
		Orto g = Orto.nuovo("x", "Peppe", "trapani", 2, 28 + 13);
		g.tavola = "strattu";
		g.tavolaQuanti = 8;
		int days = 0;
		while (!g.pronta() && days < 20) {
			g.fino(g.giorno + 1, 60);
			days++;
		}
		assertTrue(g.pronta() && days >= Orto.SOLE);
		assertEquals("scannaturu_scuro", g.pezzoTavola());
		g.abbonati = 5;
		g.cassetta = g.giorno;
		long from = g.giorno;
		g.fino(from + 15, 60);
		assertTrue(g.abbonati <= 3, "who gets no box does not come back: " + g.abbonati);
		Map<String, Pagina> out = new LinkedHashMap<>();
		int orders = 0;
		for (long d = 28; d < 56; d++) {
			Ordine o = Ordine.di("trapani", d, List.of("Trattoria A", "Trattoria B"), List.of(new int[] {1, 2}, new int[] {3, 4}), it.trapanimafia.economy.shop.ShopCatalog::valore);
			if (o != null) {
				orders++;
				assertTrue(o.prezzo > 0 && o.quanti >= 6 && Ortaggio.di(o.che).cresce().contains(Tempo.mese(d / 2 * 2)), o.che + " " + o.prezzo);
				assertEquals(o.che, Ordine.di("trapani", d / 2 * 2, List.of("Trattoria A", "Trattoria B"), List.of(new int[] {1, 2}, new int[] {3, 4}), it.trapanimafia.economy.shop.ShopCatalog::valore).che, "the same for two days");
			}
			for (int k = 0; k < 6; k++) {
				g.ordine = k % 2 == 0 ? null : o;
				g.abbonati = k % 3;
				g.cassetta = k == 5 ? d : 0;
				g.tavola = k < 2 ? "" : k < 4 ? "strattu" : "secchi";
				g.sole = k;
				Pagina p = Dispensa.pagina(g, k == 4 ? null : o, new int[] {k * 4, k}, d);
				p.voci().forEach(v -> {
					PagineScritte.testo(v.testo());
					PagineScritte.testo(v.valore());
				});
				if (d == 28 + 14 && k == 2) {
					out.put("dispensa", p);
				}
			}
		}
		for (String key : List.of("passo.taglia", "passo.cuoce", "passo.passa", "passo.imbottiglia", "salsa.bene", "salsa.cosi", "salsa.male", "salsa.via", "salsa.pochi")) {
			PagineScritte.testo(net.minecraft.network.chat.Component.translatable("trapani_mafia.dispensa." + key, 6));
		}
		PagineScritte.scrive("dispensa", out);
		assertTrue(orders > 20);
		assertNotNull(new Gson().fromJson(new Gson().toJson(g), Orto.class));
	}
}
