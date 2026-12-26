package it.trapanimafia.forze;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.forze.Ferma.Compito;
import it.trapanimafia.forze.Ferma.Passo;
import it.trapanimafia.forze.Ferma.Prova;
import it.trapanimafia.realestate.compra.PagineScritte;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.ZoneMilitari;
import it.trapanimafia.world.city.ZoneMilitari.Zona;
import it.trapanimafia.world.gen.monument.Column;
import it.trapanimafia.world.gen.monument.ZonaMilitare;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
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

/** The volunteer's way from the call to the ranks, and who leaves with the coach (phase 28 [FA-15, FA-18…FA-22, FA-24…FA-26]). */
class FermaTest {
	private static final long LUNEDI = 28;

	/** Three windows a year, in the months of the real ones; as many places as the real ones in three hundred. */
	@Test
	void theCall() {
		Ferma.Regole r = Ferma.regole();
		assertFalse(r.verificato(), "nothing here comes from a real call");
		assertEquals(3, r.finestre().size());
		assertEquals(List.of(2300 / 300, 2300 / 300, 2400 / 300), r.finestre().stream().map(Ferma.Finestra::posti).toList());
		assertEquals(Set.of(11, 1, 6), new HashSet<>(r.finestre().stream().map(f -> Tempo.mese(f.dal())).toList()), "November, January, June");
		int open = 0;
		for (long d = 28; d < 56; d++) {
			open += Ferma.finestra(d) != null ? 1 : 0;
			assertTrue(Ferma.prossima(d) <= 14);
		}
		assertEquals(6, open);
		long day = 28 + 13;
		assertTrue(Ferma.NIENTE.puoFareDomanda(day) && !Ferma.NIENTE.puoFareDomanda(day + 3));
		Ferma f = Ferma.NIENTE.domanda(day);
		assertEquals(Passo.PROVE, f.passo());
		assertFalse(f.puoFareDomanda(day), "once is enough");
		assertFalse(f.provabile(Prova.FORZA, day, 10), "from the day after");
		assertTrue(f.provabile(Prova.FORZA, day + 1, 10), "a Monday");
		assertFalse(f.provabile(Prova.FORZA, day + 1, 18));
	}

	@Test
	void theTrialsAndTheList() {
		assertEquals(10, Ferma.puntiCorsa(700));
		assertEquals(0, Ferma.puntiCorsa(9_999));
		for (int t = 600; t < 2_000; t += 7) {
			assertTrue(Ferma.puntiCorsa(t) >= Ferma.puntiCorsa(t + 7));
		}
		assertEquals(10, Ferma.puntiForza(20));
		assertEquals(10, Ferma.puntiColloquio(6));
		assertEquals(0, Ferma.puntiColloquio(0));
		long day = 28 + 14;
		Ferma good = Ferma.NIENTE.domanda(day).provata(Prova.CORSA, 10, day + 1).provata(Prova.FORZA, 9, day + 1);
		assertEquals(Passo.PROVE, good.passo());
		assertEquals(good, good.provata(Prova.CORSA, 2, day + 1), "a trial is done once");
		good = good.provata(Prova.COLLOQUIO, 10, day + 2);
		assertEquals(Passo.GRADUATORIA, good.passo());
		assertEquals(29, good.prove().punti());
		Ferma in = good.graduatoria();
		assertEquals(Passo.CORSO, in.passo());
		assertEquals(1, in.prove().posto(), "nobody has as many");
		assertTrue(Orario.feriale(in.dal()));
		Ferma bad = Ferma.NIENTE.domanda(day).provata(Prova.CORSA, 2, day + 1).provata(Prova.FORZA, 1, day + 1).provata(Prova.COLLOQUIO, 2, day + 2).graduatoria();
		assertEquals(Passo.FUORI, bad.passo());
		assertTrue(bad.prove().posto() > Ferma.posti(bad.prove().lista()));
		assertFalse(bad.puoFareDomanda(day + 5), "one waits a week");
		int least = 0;
		for (long list = 30; list < 130; list++) {
			List<Ferma.Candidato> all = Ferma.altri(list);
			assertEquals(30, all.size());
			for (int k = 1; k < all.size(); k++) {
				assertTrue(all.get(k - 1).punti() >= all.get(k).punti());
			}
			least += all.get(Ferma.posti(list) - 1).punti();
		}
		assertEquals(18.5, least / 100.0, 2.5, "to get in it takes some two thirds of the points");
	}

	/** Five days that go well, and then the oath; whoever does not come three times goes home. */
	@Test
	void theCourse() {
		long day = 28 + 14;
		Ferma f = Ferma.NIENTE.domanda(day).provata(Prova.CORSA, 10, day + 1).provata(Prova.FORZA, 10, day + 1).provata(Prova.COLLOQUIO, 10, day + 1).graduatoria();
		Set<Compito> seen = EnumSet.noneOf(Compito.class);
		long d = f.dal();
		int days = 0;
		while (!f.giuramento()) {
			assertTrue(d < day + 40);
			List<Compito> today = f.compiti(d);
			if (today.isEmpty()) {
				d++;
				continue;
			}
			days++;
			assertEquals(3, today.size());
			assertFalse(CasermeAperte.giorno(d), "not on the day of the open yard");
			for (Compito c : today) {
				assertFalse(f.fatto(c, d));
				seen.add(c);
				f = f.fa(c, d);
			}
			assertTrue(f.compiti(d).isEmpty(), "the rest of the day is free");
		}
		assertEquals(5, days);
		assertEquals(EnumSet.allOf(Compito.class), seen);
		assertEquals(f, f.mattina(f.dal()), "nobody is missing on the day of the oath");
		Ferma soldier = f.giura(f.dal());
		assertTrue(soldier.inServizio());
		assertEquals("soldato", soldier.grado().id());
		// and one who stays in bed
		Ferma lazy = Ferma.NIENTE.domanda(day).provata(Prova.CORSA, 10, day + 1).provata(Prova.FORZA, 10, day + 1).provata(Prova.COLLOQUIO, 10, day + 1).graduatoria();
		int missed = 0;
		for (long m = lazy.dal(); lazy.passo() == Passo.CORSO; m++) {
			Ferma then = lazy.mattina(m);
			missed += then.equals(lazy) ? 0 : 1;
			lazy = then;
			assertTrue(m < day + 60);
		}
		assertEquals(3, missed);
		assertEquals(Passo.FUORI, lazy.passo());
	}

	@Test
	void theRanks() {
		List<Ferma.Grado> all = Ferma.regole().gradi();
		assertEquals(10, all.size());
		for (int k = 1; k < all.size(); k++) {
			assertTrue(all.get(k).punti() > all.get(k - 1).punti() && all.get(k).paga() > all.get(k - 1).paga());
		}
		assertTrue(all.getFirst().paga() * 21 >= 110_000 && all.getFirst().paga() * 21 <= 140_000, "a month of shifts is the pay the study says");
		Ferma f = servizio();
		long day = LUNEDI;
		int shifts = 0;
		while (f.dopo() != null) {
			assertTrue(f.restano(day) == 2);
			f = f.smonta(2, day).smonta(1, day);
			assertEquals(f, f.smonta(2, day), "two a day are enough");
			shifts += 2;
			while (f.promuovibile()) {
				f = f.promosso();
			}
			day++;
		}
		assertEquals("colonnello", f.grado().id());
		assertEquals(shifts, f.servizio().turni());
		assertTrue(shifts > 60 && shifts < 100, "a career, not an afternoon: " + shifts);
		assertNull(f.dopo());
	}

	private static Ferma servizio() {
		Ferma f = new Ferma(Passo.CORSO, LUNEDI, Ferma.Prove.NESSUNA, new Ferma.Corso(5, -1, 0, 0, 0), Ferma.Servizio.NIENTE);
		return f.giura(LUNEDI);
	}

	/** Three steps, and no prison in any of them. */
	@Test
	void whoeverDoesNotTurnUp() {
		assertEquals(4, Disciplina.values().length, "nothing, a word, a sheet of paper, a week-end in");
		Ferma f = servizio().prenota(LUNEDI + 1, 8.5);
		assertFalse(f.inRitardo(LUNEDI + 1, 8.9));
		assertTrue(f.inRitardo(LUNEDI + 1, 9.1) && f.inRitardo(LUNEDI + 2, 3));
		assertFalse(servizio().inRitardo(LUNEDI + 1, 12), "who has not put their name down is late for nothing");
		f = f.richiamato(LUNEDI + 1);
		assertEquals(Disciplina.RICHIAMO, Disciplina.di(f));
		assertTrue(f.paga(2) > 0);
		assertFalse(f.inRitardo(LUNEDI + 3, 12), "once for each time");
		f = f.richiamato(LUNEDI + 2);
		assertEquals(Disciplina.SCRITTO, Disciplina.di(f));
		assertEquals(0, f.paga(2));
		f = f.richiamato(LUNEDI + 3);
		assertEquals(Disciplina.CONSEGNA, Disciplina.di(f));
		assertEquals(f, f.prenota(LUNEDI + 4, 8.5), "kept in: no other shifts");
		assertFalse(Disciplina.passata(f, LUNEDI + 6));
		assertTrue(Disciplina.passata(f, LUNEDI + 7), "until the Monday");
		assertEquals(Disciplina.NIENTE, Disciplina.di(f.perdonato()));
		assertTrue(Disciplina.passata(servizio().richiamato(LUNEDI), LUNEDI + CityCalendar.CYCLE), "a word is forgotten in a year");
	}

	@Test
	void theLeaveAndTheOtherBarracks() {
		Ferma f = servizio().prenota(LUNEDI + 1, 8.5);
		assertEquals(2, f.licenza(LUNEDI));
		f = f.inLicenza(LUNEDI);
		assertEquals(1, f.licenza(LUNEDI));
		assertFalse(f.inRitardo(LUNEDI + 1, 12), "nobody is late on a day of leave");
		f = f.inLicenza(LUNEDI);
		assertEquals(f, f.inLicenza(LUNEDI), "two a year");
		assertEquals(2, f.licenza(LUNEDI + CityCalendar.CYCLE), "and two the year after");
		assertEquals("birgi", f.trasferito("birgi").servizio().sede());
		assertEquals("birgi", Ferme.zona(f.trasferito("birgi")).id());
		assertEquals(Passo.FUORI, f.congedo(LUNEDI).passo());
	}

	@Test
	void theQuestions() {
		for (Quesiti.Serie s : Quesiti.Serie.values()) {
			for (long seed = 0; seed < 300; seed++) {
				Set<String> asked = new HashSet<>();
				for (int n = 0; n < s.quante; n++) {
					Quesiti.Domanda q = Quesiti.di(s, seed, n);
					assertEquals(q.risposte().size(), q.vale().length);
					assertTrue(java.util.Arrays.stream(q.vale()).max().orElse(0) == 2, "one can always do well");
					if (s != Quesiti.Serie.COLLOQUIO && s != Quesiti.Serie.MOTIVI) {
						assertEquals(1, java.util.Arrays.stream(q.vale()).filter(v -> v == 2).count(), s + " has one right answer");
					}
					if (!EnumSet.of(Quesiti.Serie.ACCOGLIENZA, Quesiti.Serie.MAGAZZINO, Quesiti.Serie.SCADENZE, Quesiti.Serie.SCHEDE, Quesiti.Serie.APPELLO, Quesiti.Serie.VEDETTA, Quesiti.Serie.FONDALE, Quesiti.Serie.VENTI, Quesiti.Serie.CARTA, Quesiti.Serie.GUARDIA).contains(s)) { // what these ask is in the drawing
						assertTrue(asked.add(q.testo().getFirst().toString()), "never the same twice");
					}
					assertEquals(new HashSet<>(q.risposte().stream().map(Object::toString).toList()).size(), q.risposte().size(), "the answers differ");
				}
			}
			assertEquals(2, Quesiti.voto(s, s.quante * 2));
			assertEquals(0, Quesiti.voto(s, 0));
		}
	}

	private static String nome(String state) {
		String s = state == null ? "" : state.replaceAll("\\[.*", "").replaceAll(".*:", "");
		return s.equals("air") || s.equals("light") || s.equals("riga_campo") ? "" : s;
	}

	/** The lap of the squad, the marks of the track, the heaps of leaves, the rows and the chairs of the oath: on free ground, in every yard. */
	@Test
	void whatOneDoesIsOnFreeGround() {
		Zona z = ZoneMilitari.di(CasermeAperte.ZONA);
		ZonaMilitare yard = ZonaMilitare.di(z);
		Set<String> wrong = new java.util.TreeSet<>();
		java.util.function.BiConsumer<String, int[]> free = (what, at) -> {
			Column c = yard.plan(z.x(at[0], at[1]), z.z(at[0], at[1]), new Column());
			if (!nome(c.get(1)).isEmpty() || !nome(c.get(2)).isEmpty()) {
				wrong.add(what + " at " + at[0] + " " + at[1] + " is in " + nome(c.get(1)) + nome(c.get(2)));
			}
		};
		assertEquals(74, Lavoro.Riga.giro(), 1);
		double[] before = Lavoro.Riga.punto(0);
		for (double w = 0; w < Lavoro.Riga.giro(); w += 0.25) {
			double[] at = Lavoro.Riga.punto(w);
			assertTrue(Math.hypot(at[0] - before[0], at[1] - before[1]) < 0.3);
			before = at;
			for (int du = -1; du <= 1; du++) {
				for (int dv = -1; dv <= 1; dv++) {
					free.accept("the squad", new int[] {(int) Math.round(at[0]) + du, (int) Math.round(at[1]) + dv});
				}
			}
		}
		for (int[] at : Lavoro.Foglie.DOVE) {
			free.accept("a heap", at);
		}
		Set<String> taken = new HashSet<>();
		taken.add(Giuramento.MIO[0] + " " + Giuramento.MIO[1]);
		free.accept("my place", Giuramento.MIO);
		free.accept("who commands", Giuramento.COMANDA);
		for (int k = 0; k < Giuramento.RECLUTE; k++) {
			free.accept("a recruit", Giuramento.recluta(k));
			assertTrue(taken.add(Giuramento.recluta(k)[0] + " " + Giuramento.recluta(k)[1]), "two recruits in one place: " + k);
		}
		for (int k = 0; k < Giuramento.SEDIE; k++) {
			free.accept("a chair", Giuramento.sedia(k));
			assertTrue(taken.add(Giuramento.sedia(k)[0] + " " + Giuramento.sedia(k)[1]), "two chairs in one place: " + k);
		}
		assertTrue(wrong.isEmpty(), String.join("\n", wrong));
		assertEquals(20, Giuramento.SEDIE);
	}

	@Test
	void theRunIsAlongTheSea() {
		var way = ProvaCorsa.via(CityRepository.get());
		assertNotNull(way);
		System.out.printf("the run: %.0f blocks, %d marks, from %.0f %.0f%n", way.length(), ProvaCorsa.segni(way), ProvaCorsa.partenza(way)[0], ProvaCorsa.partenza(way)[1]);
		assertTrue(way.length() > 360 && way.length() < 460, "about four hundred metres: " + way.length());
		assertTrue(way.streets().contains("Lungomare Dante Alighieri"));
		// who sprints without a rest gets there in the best time, who walks in the last ones
		assertEquals(10, Ferma.puntiCorsa((int) (way.length() / 5.6 * 10)));
		assertTrue(Ferma.puntiCorsa((int) (way.length() / 4.3 * 10)) <= 6);
		int in = 0;
		for (int k = 0; k <= ProvaCorsa.segni(way); k++) {
			double[] at = k == 0 ? ProvaCorsa.partenza(way) : ProvaCorsa.segno(way, k);
			in += CityLocator.buildingAt(CityRepository.get(), (int) Math.floor(at[0]), (int) Math.floor(at[1])) >= 0 ? 1 : 0;
		}
		assertEquals(0, in, "no mark in a house");
	}

	/** They leave on a Saturday and are back before Christmas; meanwhile they are nowhere, and nothing is said of where. */
	@Test
	void whoLeavesComesBack() {
		assertEquals(5, CityCalendar.weekday(Partenze.PARTE));
		assertTrue(Partenze.TORNA > Partenze.PARTE && Tempo.mese(Partenze.TORNA) == 12);
		long out = 28 + Partenze.PARTE, back = 28 + Partenze.TORNA;
		assertFalse(Partenze.lontano(Partenze.PRIMO, out, 6) || Partenze.lontano(3, out + 2, 12));
		assertTrue(Partenze.lontano(Partenze.PRIMO, out, 12) && Partenze.lontano(Partenze.PRIMO, out + 3, 12) && !Partenze.lontano(Partenze.PRIMO, back, 20));
		for (int k = 0; k < 40; k++) {
			assertFalse(Partenze.lontano(k, 28 + 24, 10.5) && Cerimonia.inPiazza(k, 28 + 24, 10.5), "nobody is in the square and away: " + k);
			assertFalse(Partenze.lontano(k, 28 + 24, 10.5) && CasermeAperte.servizio(k) != null);
		}
		for (long day : new long[] {out, back}) {
			for (double h = 6; h < 20; h += 0.01) {
				Set<String> taken = new HashSet<>();
				if (Partenze.momento(day, h) < 0) {
					continue;
				}
				for (int k = 0; k < Partenze.FAMIGLIE; k++) {
					int[] at = Partenze.famiglia(k);
					assertTrue(taken.add(at[0] + " " + at[1]));
					assertTrue(CityLocator.buildingAt(CityRepository.get(), at[0], at[1]) < 0);
				}
				int door = 0;
				for (int k = 0; k < Partenze.QUANTI; k++) {
					int[] at = Partenze.soldato(k, day, h);
					if (at == Partenze.PORTA) {
						door++;
					} else if (at != null) {
						assertTrue(taken.add(at[0] + " " + at[1]), "two in one place: " + k + " " + h);
					}
				}
				assertTrue(door <= 2, "one after the other at the door: " + door + " at " + h);
			}
		}
		for (int k = 0; k < Partenze.QUANTI; k++) {
			assertNotNull(Partenze.soldato(k, out, 8));
			assertNull(Partenze.soldato(k, out, Partenze.VIA + 0.01), "all of them are in when it leaves");
			assertNotNull(Partenze.soldato(k, back, 18.3), "and all of them are back");
		}
	}

	/** About three in a hundred a year have to go and live somewhere else, never those with a family. */
	@Test
	void someAreMovedElsewhere() {
		var city = CityRepository.get();
		var census = it.trapanimafia.residents.gen.CensusGenerator.generate(city.data(), it.trapanimafia.residents.sim.PlaceBook.get(), 20_281L, 3600);
		long serve = census.residents().stream().filter(r -> r.profession() == it.trapanimafia.residents.model.Profession.MILITARE).count();
		int moved = 0, years = 200;
		for (long year = 0; year < years; year++) {
			for (int leave : new int[] {13, 27}) {
				var r = Trasferimenti.comandato(census, year * CityCalendar.CYCLE + leave, Set.of());
				if (r != null) {
					moved++;
					assertEquals(it.trapanimafia.residents.model.Profession.MILITARE, r.profession());
					assertTrue(r.family().spouse() == null && r.family().children().isEmpty());
					var other = Trasferimenti.comandato(census, year * CityCalendar.CYCLE + leave, Set.of(r.id()));
					assertTrue(other == null || !other.id().equals(r.id()), "never one of a player's family");
				}
			}
		}
		double share = moved / (double) years / serve;
		System.out.printf("moved elsewhere: %.1f in a hundred a year, of %d%n", share * 100, serve);
		assertTrue(share > 0.02 && share < 0.04, "about three in a hundred: " + share);
	}

	/** The pages, for tools/preview_casa.py and tools/preview_foglio.py. */
	@Test
	void thePages() throws Exception {
		Map<String, Pagina> all = new LinkedHashMap<>();
		long day = 28 + 13;
		all.put("prima", PaginaConcorsi.prima(Ferma.NIENTE, day, true, null));
		all.put("bando", PaginaConcorsi.bando(Ferma.NIENTE, day, 11, true));
		Ferma f = Ferma.NIENTE.domanda(day).provata(Prova.CORSA, 8, day + 1);
		all.put("prove", PaginaConcorsi.bando(f, day + 1, 11, true));
		f = f.provata(Prova.FORZA, 7, day + 1).provata(Prova.COLLOQUIO, 8, day + 1).graduatoria();
		all.put("graduatoria", PaginaConcorsi.graduatoria(f, "Tu"));
		all.put("gradi", PaginaConcorsi.gradi(f));
		Ferma in = f.passo() == Passo.CORSO ? f : new Ferma(Passo.CORSO, LUNEDI, f.prove(), Ferma.Corso.NIENTE, f.servizio());
		all.put("ordini", PaginaConcorsi.istruttore(in, in.dal(), 9, false));
		Ferma s = servizio();
		for (int k = 0; k < 9; k++) {
			s = s.smonta(2, LUNEDI + k);
		}
		s = s.promosso().promosso();
		all.put("servizio", PaginaConcorsi.bando(s.prenota(LUNEDI + 11, 8.5), LUNEDI + 10, 11, true));
		all.put("turni", PaginaConcorsi.istruttore(s, LUNEDI + 10, 9, false));
		for (int n = 0; n < 4; n++) {
			all.put("mezzo" + n, PaginaConcorsi.quesito(Quesiti.Serie.MANUTENZIONE, Quesiti.di(Quesiti.Serie.MANUTENZIONE, 11, n), n));
		}
		all.put("magazzino", PaginaConcorsi.quesito(Quesiti.Serie.MAGAZZINO, Quesiti.di(Quesiti.Serie.MAGAZZINO, 5, 0), 0));
		all.put("cancello", PaginaConcorsi.quesito(Quesiti.Serie.ACCOGLIENZA, Quesiti.di(Quesiti.Serie.ACCOGLIENZA, 5, 0), 0));
		all.put("colloquio", PaginaConcorsi.quesito(Quesiti.Serie.COLLOQUIO, Quesiti.di(Quesiti.Serie.COLLOQUIO, 5, 0), 0));
		all.put("lettera", PaginaConcorsi.lettera(1));
		all.put("formula", PaginaConcorsi.formula(2));
		PagineScritte.scrive("concorsi", all);
		for (Map.Entry<String, Pagina> e : all.entrySet()) {
			assertTrue(e.getValue().voci().size() < Pagina.MASSIMO, e.getKey());
			for (Pagina.Voce v : e.getValue().voci()) {
				assertTrue(v.azione().length() <= 64, v.azione());
			}
		}
	}
}
