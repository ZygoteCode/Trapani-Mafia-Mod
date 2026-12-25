package it.trapanimafia.provincia.podere;

import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.world.CityRepository;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PodereTest {
	/** Looks for the farms in all the squares and writes them; only when asked, it takes a minute. */
	@Test
	void theLandRegister() throws java.io.IOException {
		if (System.getenv("TRAPANI_PODERI") == null) {
			return;
		}
		Map<String, List<Particella>> found = new TreeMap<>();
		List<int[]> squares = new ArrayList<>();
		for (int c = -10; c < 10; c++) {
			for (int r = -6; r < 24; r++) {
				if (PodereTest.class.getResource("/data/trapani_mafia/provincia/r_%d_%d.tpcd".formatted(c, r)) != null) {
					squares.add(new int[] {c, r});
				}
			}
		}
		for (int[] q : squares) {
			CityRepository.Loaded data = CityRepository.square(q[0], q[1]);
			for (Particella p : Particella.trova(data)) {
				if (Math.floorDiv(p.x(), CityRepository.SIDE) == q[0] && Math.floorDiv(p.z(), CityRepository.SIDE) == q[1] && !CityRepository.get().data().inRegion(p.x(), p.z())) {
					found.computeIfAbsent(p.comune(), k -> new ArrayList<>()).add(p);
				}
			}
		}
		StringBuilder out = new StringBuilder("{");
		for (Comuni.Profilo c : Comuni.all()) {
			List<Particella> all = found.getOrDefault(c.id(), List.of()), taken = new ArrayList<>();
			int[] mid = it.trapanimafia.provincia.Piazze.centro(c.id());
			Comparator<Particella> near = Comparator.comparingDouble(p -> Math.hypot(p.x() - mid[0], p.z() - mid[1]) + Math.abs(p.mq() - 4_000) / 4.0 + p.strada() * 12);
			for (int n = 0; n < 4; n++) { // a different crop each time as long as there is one
				int round = n;
				all.stream().filter(p -> p.coltura() != Coltura.AGRUMI).filter(p -> taken.stream().allMatch(q -> Math.hypot(q.x() - p.x(), q.z() - p.z()) > 220))
						.min(Comparator.comparingInt((Particella p) -> (int) taken.stream().filter(q -> q.coltura() == p.coltura()).count()).thenComparing(near)).ifPresent(taken::add);
				if (taken.size() <= round) {
					break;
				}
			}
			all.stream().filter(p -> p.coltura() == Coltura.AGRUMI).min(near).ifPresent(p -> { // the citrus groves are few: always the fifth, to let
				if (taken.size() == 4) {
					taken.add(p);
				}
			});
			System.out.printf("  %s: %d campi, presi %s%n", c.nome(), all.size(), taken.stream().map(p -> p.coltura().id() + " " + p.mq() + " mq a " + Math.round(Math.hypot(p.x() - mid[0], p.z() - mid[1]))).toList());
			if (!taken.isEmpty()) {
				out.append(out.length() > 1 ? ",\n" : "\n").append("  \"").append(c.id()).append("\": [");
				for (int k = 0; k < taken.size(); k++) {
					Particella p = taken.get(k);
					out.append(k == 0 ? "" : ", ").append("[\"%s\", %d, %d, %d, %d, %d, %d, \"%s\"]".formatted(p.coltura().id(), p.x(), p.z(), p.cx(), p.cz(), p.mq(), p.strada(), p.varieta().id()));
				}
				out.append("]");
			}
		}
		Files.writeString(Path.of("src/features/provincia/main/resources/data/trapani_mafia/podere/particelle.json"), out.append("\n}\n").toString());
	}

	@Test
	void everyPieceOfLand() {
		assertTrue(Particella.tutte().size() > 80, Particella.tutte().size() + " pieces of land");
		for (Particella p : Particella.tutte()) {
			assertNotNull(Comuni.of(p.comune()));
			assertEquals(p, Particella.di(p.id()));
			assertTrue(p.mq() >= 1_800 && p.mq() <= 11_000 && p.valore() > 100_000 && p.canone(28) < p.valore(28) / 10, p.id());
			assertTrue(Math.hypot(p.x() - p.cx(), p.z() - p.cz()) < (p.coltura() == Coltura.AGRUMI ? 700 : 180), p.id());
			for (Particella q : Particella.tutte()) {
				assertTrue(p == q || Math.hypot(p.x() - q.x(), p.z() - q.z()) > 100, "two on the same field: " + p.id() + " " + q.id());
			}
		}
	}

	/** Years of somebody who does nothing, of who does half, of who does it all, with what each has earned. */
	@Test
	void whoWorksAndWhoDoesNot() {
		double[] left = new double[3], health = new double[3];
		int farms = 0;
		for (Particella p : Particella.tutte()) {
			if (farms >= 40) {
				break;
			}
			farms++;
			for (int who = 0; who < 3; who++) {
				Podere o = Podere.nuovo("x", "Pina", p, Podere.PROPRIETA, 28);
				long cash = 0;
				it.trapanimafia.provincia.Filiera f = it.trapanimafia.provincia.Filiera.di(p.coltura().filiera);
				for (long day = 29; day < 28 * 5; day++) {
					o.fino(day);
					int month = it.trapanimafia.core.provincia.Tempo.mese(day);
					if (who == 2 || who == 1 && day % 9 == 0) {
						if (!o.malanno.isEmpty()) {
							o.malanno = "";
							cash -= PaginaTerre.cents("trattamento_euro");
						}
						if (o.erba > 60) {
							o.erba = 0;
							cash -= PaginaTerre.cents("fresatura_euro");
						}
						if (o.acqua < 25) {
							o.acqua = 100;
							cash -= PaginaTerre.cents("corrente_pozzo_euro");
						}
						if (o.siPota(month)) {
							o.potate = Podere.POTATE;
							cash -= PaginaTerre.cents("potatore_euro");
						}
					}
					if (o.attesi > 60 && f.alLavoro(day)) {
						o.coglie(Podere.SQUADRA * p.coltura().aPersona, day);
						cash -= PaginaTerre.giornata();
					}
					if (o.cassette > 0) {
						cash += it.trapanimafia.provincia.Conferimento.Bolletta.mia(f, day, o.cassette, o.qualita(day), 1, 0).valore();
						o.cassette = 0;
					}
					assertTrue(o.salute >= 12 && o.salute <= 100 && o.attesi >= 0);
				}
				left[who] += cash / 4.0 / 100;
				health[who] += o.salute;
			}
		}
		System.out.printf("  poderi: niente %.0f euro l'anno (salute %.0f), ogni tanto %.0f (%.0f), bene %.0f (%.0f)%n", left[0] / farms, health[0] / farms, left[1] / farms, health[1] / farms, left[2] / farms, health[2] / farms);
		assertTrue(health[2] > health[0] + 20);
		assertTrue(left[2] > left[0]);
	}

	@Test
	void theNeighbourAndTheCall() {
		int takes = 0, first = 0, all = 0;
		for (Particella p : Particella.tutte()) {
			for (long day = 28; day < 28 * 6; day += 5) {
				Affare a = Affare.compra(p, "x", day);
				takes += a.prelazione() ? 1 : 0;
				assertEquals(a.prelazione(), Affare.compra(p, "y", day).prelazione(), "the same for everybody");
				assertTrue(!a.scade(day + 2) && a.scade(day + 3));
				assertEquals(a.prezzo, a.caparra + a.conto(false).resto());
				assertTrue(a.conto(true).totale() < a.conto(false).totale());
				first += Affare.bando(p, "x", "recupero", day).posto(Affare.punti("recupero", true, false)) == 1 ? 1 : 0;
				all++;
			}
		}
		System.out.printf("  il vicino esercita %d volte su cento; con un piano medio e senza altra terra primi %d su cento%n", takes * 100 / all, first * 100 / all);
		assertTrue(takes * 100 / all > 10 && takes * 100 / all < 32);
		assertTrue(first * 100 / all > 35 && first * 100 / all < 90);
	}

	@Test
	void theWaterAndTheTeam() {
		for (Particella p : Particella.tutte()) {
			Podere o = Podere.nuovo("x", "Pina", p, Podere.PROPRIETA, 28);
			assertEquals("si", o.apre(30, o.turno(), o.turnoDalle() + 1));
			assertEquals(100, o.acqua);
			assertEquals("gia", o.apre(30, o.turno(), o.turnoDalle() + 1));
			assertEquals("richiamo", o.apre(31, (o.turno() + 1) % 7, 10));
			assertEquals("multa", o.apre(32, (o.turno() + 1) % 7, 10));
			o.squadra = 28 + 6; // hired when there is nothing to pick: the money comes back, or the first good day comes
			int got = o.sera(28 + 6, 16);
			assertTrue(got >= -1 && (o.squadra == -1 || o.squadra > 34));
			o.pozzoScavo = 28;
			o.fino(28 + Podere.SCAVO);
			assertTrue(o.pozzo);
			assertNotNull(new com.google.gson.Gson().fromJson(new com.google.gson.Gson().toJson(o), Podere.class).dove());
		}
	}

	@Test
	void thePages() throws java.io.IOException {
		java.util.Map<String, it.trapanimafia.realestate.compra.Pagina> out = new java.util.LinkedHashMap<>();
		Map<String, Podere> taken = new java.util.HashMap<>();
		for (Comuni.Profilo c : Comuni.all()) {
			legge(PaginaTerre.lista(c.id(), taken, "x", null, 40));
		}
		out.put("terre_lista", PaginaTerre.lista("alcamo", taken, "x", null, 40));
		for (Particella p : Particella.tutte()) {
			int[] at = {10, 20};
			var free = PaginaTerre.scheda(p, null, null, false, false, false, at, 30, 10);
			legge(free);
			legge(PaginaTerre.scheda(p, null, null, false, true, false, at, 30, 10));
			Affare a = p.come() == Particella.Come.BANDO ? Affare.bando(p, "x", "biologico", 30) : Affare.compra(p, "x", 30);
			legge(PaginaTerre.scheda(p, null, a, false, false, false, at, 31, 10));
			a.libero = true;
			var sign = PaginaTerre.scheda(p, null, a, false, false, p.numero() == 1, at, 31, 10);
			legge(sign);
			for (long day = 28; day < 56; day++) {
				Podere o = Podere.nuovo("x", "Pina", p, p.numero() == 2 ? Podere.AFFITTO : p.numero() == 3 ? Podere.BANDO : Podere.PROPRIETA, 28);
				o.fino = p.numero() < 2 ? o.fino : 58;
				o.fino(day);
				o.cassette = day % 3 == 0 ? 900 : 0;
				o.colte = day - day % 4;
				o.squadra = day % 5 == 0 ? day + 1 : -1;
				o.potate = (int) (day % 17);
				o.pozzoChiesto = day % 4 == 0 ? -1 : day % 4 == 1 ? day : 28 - 9;
				o.pozzo = day % 7 == 0;
				o.consorzio = day % 2 == 0;
				var page = PaginaTerre.scheda(p, o, null, true, false, true, at, day, 10);
				legge(page);
				if (p.id().equals("alcamo/1") && day == 28 + 23) {
					out.put("terre_podere", page);
				}
			}
			if (p.id().equals("alcamo/0")) {
				out.put("terre_firma", sign);
			}
			if (p.id().equals("alcamo/3")) {
				out.put("terre_bando", free);
			}
		}
		it.trapanimafia.realestate.compra.PagineScritte.scrive("terre", out);
	}

	private static void legge(it.trapanimafia.realestate.compra.Pagina page) {
		assertTrue(page.voci().size() <= it.trapanimafia.realestate.compra.Pagina.MASSIMO);
		page.voci().forEach(v -> {
			it.trapanimafia.realestate.compra.PagineScritte.testo(v.testo());
			it.trapanimafia.realestate.compra.PagineScritte.testo(v.valore());
			assertTrue(v.azione().length() <= 64);
		});
	}

	/** A hand kept on the wheel is one gesture [NC3-307]; a farm given up and taken again has not grown its harvest back [NC3-313]. */
	@Test
	void onceAndNotTenTimes() {
		Particella p = Particella.tutte().getFirst();
		Podere o = Podere.nuovo("x", "Pina", p, Podere.PROPRIETA, 28);
		int fines = 0, wrong = (o.turno() + 1) % 7;
		for (int click = 0; click < 50; click++) {
			fines += o.apre(30, wrong, 10).equals("multa") ? 1 : 0;
		}
		assertEquals(0, fines);
		for (int click = 0; click < 50; click++) {
			fines += o.apre(31, wrong, 10).equals("multa") ? 1 : 0;
		}
		assertEquals(1, fines);
		for (Coltura c : Coltura.values()) {
			var f = it.trapanimafia.provincia.Filiera.di(c.filiera);
			long first = java.util.stream.LongStream.range(28, 90).filter(d -> f.raccoglie(d) && !f.raccoglie(d - 1)).findFirst().orElseThrow();
			assertTrue(Podere.spoglio(c, first, first) && Podere.spoglio(c, first, first + 1), c.id());
			assertTrue(!Podere.spoglio(c, first - 2, first) && !Podere.spoglio(c, first, first + 28) && !Podere.spoglio(c, Long.MIN_VALUE / 2, first), c.id());
		}
	}
}
