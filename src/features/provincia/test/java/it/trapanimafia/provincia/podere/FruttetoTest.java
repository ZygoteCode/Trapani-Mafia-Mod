package it.trapanimafia.provincia.podere;

import com.google.gson.Gson;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.provincia.Piazze;
import it.trapanimafia.provincia.orto.Lotti;
import it.trapanimafia.world.CityRepository;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The trees one plants (phase 25 [IT-16, IT-21]): how they grow, when they give, what the shears and the water do; where there is room for them, on the islands as well. */
class FruttetoTest {
	/** Writes podere/appezzamenti.json, with TRAPANI_FRUTTETI=1. */
	@Test
	void theBareLand() throws java.io.IOException {
		if (System.getenv("TRAPANI_FRUTTETI") != null) {
			StringBuilder out = new StringBuilder("{");
			for (Comuni.Profilo c : Comuni.all()) {
				int[] mid = Piazze.centro(c.id());
				CityRepository.at(mid[0], mid[1]);
				List<int[]> taken = new ArrayList<>();
				Lotti.di(c).forEach(p -> taken.add(new int[] {p[0], p[1], 70}));
				Particella.del(c.id()).forEach(p -> taken.add(new int[] {p.cx(), p.cz(), 60}));
				List<Appezzamento> found = Appezzamento.trova(c, mid[0], mid[1], taken);
				System.out.println("  " + c.id() + ": " + found.stream().map(a -> a.x() + "," + a.z() + " a " + Math.round(Math.hypot(a.x() - mid[0], a.z() - mid[1]))).toList());
				out.append(out.length() > 1 ? ",\n" : "\n").append("  \"").append(c.id()).append("\": [");
				for (int k = 0; k < found.size(); k++) {
					Appezzamento a = found.get(k);
					out.append(k == 0 ? "" : ", ").append("[%d, %d, %d, %d]".formatted(a.x(), a.z(), a.cx(), a.cz()));
				}
				out.append("]");
			}
			Files.writeString(Path.of("src/features/provincia/main/resources/data/trapani_mafia/podere/appezzamenti.json"), out.append("\n}\n").toString());
			return;
		}
		for (Comuni.Profilo c : Comuni.all()) {
			assertFalse(Appezzamento.del(c.id()).isEmpty(), c.id() + " has no bare land");
			for (Appezzamento a : Appezzamento.del(c.id())) {
				assertEquals(a, Appezzamento.di(a.id()));
				assertFalse(a.dentro(a.cx(), a.cz()), "the board is outside");
				assertTrue(a.prezzo(40) > 70_000 && a.prezzo(40) < 150_000);
				for (int[] plot : Lotti.di(c)) {
					assertTrue(Math.hypot(plot[0] - a.x() - 12, plot[1] - a.z() - 9) >= 60, a.id());
				}
			}
		}
	}

	@Test
	void theyGrow() {
		for (Specie s : Specie.values()) {
			Albero a = Albero.nuovo(s, 28, false), b = Albero.nuovo(s, 28, true);
			assertEquals(1, a.stadio(28), s.id());
			assertTrue(b.stadio(28) >= 2, s.id());
			int first = -1, last = 1, all = 0;
			for (long d = 29; d < 28 + 28 * 9; d++) {
				a.avanza(d, 60);
				assertTrue(a.stadio(d) >= last, "it does not get smaller");
				last = a.stadio(d);
				if (a.attesi > 0) {
					first = first < 0 ? (int) ((d - 28) / 28) : first;
					assertTrue(s.matura(Tempo.mese(d)), s.id());
					all += a.attesi;
					a.attesi = 0;
				}
			}
			assertEquals(4, last, s.id());
			assertTrue(first >= s.primo - 1 && first <= s.primo + 1, s.id() + ": the first fruit after " + first + " years instead of " + s.primo);
			System.out.println("  " + s.id() + ": primi frutti al " + (first + 1) + "o anno, " + all + " pezzi in nove anni, in " + s.volte() + " volte l'anno");
			assertTrue(all > s.resa * 2, s.id());
		}
	}

	/** Who prunes and waters has more; the fruit of a year comes once, or a part at a time. */
	@Test
	void whoLooksAfterThem() {
		for (Specie s : Specie.values()) {
			int[] year = new int[2];
			for (int care = 0; care < 2; care++) {
				Albero a = Albero.nuovo(s, 28 - 28L * s.pieno, false);
				a.nato -= 28;
				int times = 0;
				Set<Long> days = new HashSet<>();
				for (long d = 28; d < 28 * 4; d++) {
					a.avanza(d, care == 1 ? 60 : 0);
					if (care == 1) {
						a.pota(d);
						assertFalse(a.pota(d), "once a year");
					}
					if (a.attesi > 0) {
						times++;
						days.add(d);
						while (a.attesi > 0) {
							year[care] += a.coglie(6, 6);
						}
					}
				}
				assertTrue(times <= (s.volte() + 1) * 4 && times >= 3, s.id() + ": " + times + " pickings in three years");
				if (s.ogni > 0) {
					List<Long> in = days.stream().sorted().toList();
					for (int k = 1; k < in.size(); k++) {
						assertTrue(in.get(k) - in.get(k - 1) >= s.ogni, s.id() + " is not picked every day");
					}
				}
			}
			assertTrue(year[1] > year[0] * 1.2, s.id() + ": " + year[1] + " against " + year[0]);
		}
	}

	/** Every sheet, in every month, with every tree at every age: no text is missing. */
	@Test
	void theSheets() throws java.io.IOException {
		java.util.Map<String, it.trapanimafia.realestate.compra.Pagina> out = new java.util.LinkedHashMap<>();
		Appezzamento a = Appezzamento.di("trapani/0");
		for (long day = 28 * 12; day < 28 * 13; day++) {
			Frutteto f = Frutteto.nuovo("x", "Pina", a, day);
			for (int k = 0; k < Specie.values().length; k++) {
				f.piante.set(k, Albero.nuovo(Specie.values()[k], day - 28L * (k % 7), false));
				f.piante.get(k).avanza(day, 50);
				f.piante.get(k).salute = k == 2 ? 20 : 80;
				PaginaFrutteto.stato(f.piante.get(k), day).forEach(it.trapanimafia.realestate.compra.PagineScritte::testo);
			}
			f.scelta = day % 2 == 0 ? "limone+" : "fico";
			f.acqua = 40;
			out.put("mio", PaginaFrutteto.di(a, f, true, false, day));
			out.put("altrui", PaginaFrutteto.di(a, f, false, false, day));
			out.put("nudo", PaginaFrutteto.di(a, null, false, day % 3 == 0, day));
			out.put("sicuro", PaginaFrutteto.sicuro(a, f, day));
			out.put("lista", PaginaFrutteto.lista("trapani", java.util.Map.of(a.id(), f), "x", day));
			out.values().forEach(p -> {
				assertTrue(p.voci().size() < it.trapanimafia.realestate.compra.Pagina.MASSIMO);
				p.voci().forEach(v -> {
					it.trapanimafia.realestate.compra.PagineScritte.testo(v.testo());
					it.trapanimafia.realestate.compra.PagineScritte.testo(v.valore());
				});
			});
			if (day == 28 * 12 + 17) {
				it.trapanimafia.realestate.compra.PagineScritte.scrive("frutteto", out);
			}
		}
		for (Specie s : Specie.values()) {
			assertTrue(it.trapanimafia.economy.shop.ShopCatalog.valore(s.oggetto) > 0, s.oggetto + " can be sold");
			assertNotNull(FruttetoTest.class.getResource("/assets/trapani_mafia/items/" + s.oggetto.substring(14) + ".json"), s.oggetto);
		}
	}

	@Test
	void theCapersAtDawn() {
		Albero a = Albero.nuovo(Specie.CAPPERO, 0, false), b = Albero.nuovo(Specie.CAPPERO, 0, false);
		a.attesi = b.attesi = 12;
		assertEquals(6, a.coglie(6, 6));
		assertEquals(3, b.coglie(6, 11), "when the sun is high half of them have opened");
		Albero lemon = Albero.nuovo(Specie.LIMONE, 0, false);
		lemon.attesi = 12;
		assertEquals(6, lemon.coglie(6, 15), "the lemons do not mind");
	}

	@Test
	void anOrchard() {
		Frutteto f = Frutteto.nuovo("x", "Pina", Appezzamento.tutti().getFirst(), 28);
		assertEquals(0, f.alberi());
		assertTrue(f.pianta(3, Specie.LIMONE, 28, true));
		assertFalse(f.pianta(3, Specie.FICO, 28, false), "there is one there");
		assertFalse(f.pianta(12, Specie.FICO, 28, false));
		assertTrue(f.pianta(0, Specie.MANDORLO, 28, false));
		f.fino(28 + 200);
		assertEquals(2, f.alberi());
		assertEquals(228, f.giorno);
		Frutteto back = new Gson().fromJson(new Gson().toJson(f), Frutteto.class);
		assertEquals(f.piante.get(3).nato, back.piante.get(3).nato);
		assertEquals(Frutteto.POSTI, back.piante.size());
		Set<String> looks = new HashSet<>();
		for (Specie s : Specie.values()) {
			for (int age = 0; age < 8; age++) {
				for (long d = 280; d < 308; d++) {
					Albero a = Albero.nuovo(s, d - 28L * age, false);
					a.avanza(d, 50);
					looks.add(a.aspetto(d));
				}
			}
		}
		System.out.println("  aspetti: " + looks.size() + " " + looks.stream().sorted().limit(12).toList());
		assertTrue(looks.contains("mandorlo/4/fiori") && looks.contains("arancio/4/frutti") && looks.contains("fico/4/spoglio"));
		assertNotNull(Frutteto.posto(0));
	}
}
