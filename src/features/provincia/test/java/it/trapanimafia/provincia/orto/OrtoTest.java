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
}
