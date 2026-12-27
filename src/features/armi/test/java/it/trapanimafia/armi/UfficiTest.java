package it.trapanimafia.armi;

import com.google.gson.JsonParser;
import it.trapanimafia.armi.Domande.Domanda;
import it.trapanimafia.armi.Domande.Materia;
import it.trapanimafia.armi.Fauna.Specie;
import it.trapanimafia.armi.Fauna.Stato;
import it.trapanimafia.armi.Pratiche.Fedina;
import it.trapanimafia.armi.Pratiche.Fedina.Reato;
import it.trapanimafia.armi.Pratiche.Motivo;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.SharedConstants;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The offices round a licence (phase 29 [AR-8…AR-11, AR-16]): the exam, the visit, the window of the Questura, the course. */
class UfficiTest {
	private static final long DAY = 28 * 40; // a Monday, the first day of a cycle

	@BeforeAll
	static void bootstrap() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	private static Set<String> scritte(String language) throws Exception {
		Set<String> out = new HashSet<>();
		for (String feature : List.of("armi", "usi")) {
			out.addAll(JsonParser.parseString(Files.readString(Path.of("src", "features", feature, "main", "lang", language + ".json"))).getAsJsonObject().keySet());
		}
		return out;
	}

	@Test
	void theArchiveIsLargeAndEveryWordOfItIsWritten() throws Exception {
		List<Domanda> all = Domande.tutte();
		assertTrue(all.size() >= 200, "questions: " + all.size());
		assertEquals(all.size(), all.stream().map(Domanda::id).distinct().count(), "no question twice");
		for (String language : List.of("it_it", "en_us", "scn_it")) {
			Set<String> known = scritte(language);
			for (Domanda q : all) {
				for (var c : new net.minecraft.network.chat.Component[] {q.testo(), q.risposte().get(0), q.risposte().get(1), q.risposte().get(2)}) {
					if (c.getContents() instanceof TranslatableContents t) {
						assertTrue(known.contains(t.getKey()), language + ": " + t.getKey());
					}
				}
				assertEquals(3, q.risposte().stream().map(Object::toString).distinct().count(), q.id() + ": three different answers");
			}
		}
	}

	@Test
	void twentyQuestionsNeverTwoAlikeAndTheRightOneInNoFixedPlace() {
		Map<Integer, Integer> places = new LinkedHashMap<>();
		Set<String> seen = new HashSet<>();
		for (long seed = 0; seed < 400; seed++) {
			List<Domanda> sheet = Domande.foglio(seed);
			assertEquals((int) Dati.numero("esame.domande"), sheet.size());
			assertEquals(sheet.size(), sheet.stream().map(Domanda::id).distinct().count(), "sheet " + seed);
			Map<Materia, Integer> of = new EnumMap<>(Materia.class);
			Set<String> animals = new HashSet<>();
			for (Domanda q : sheet) {
				of.merge(q.materia(), 1, Integer::sum);
				places.merge(q.giusta(), 1, Integer::sum);
				seen.add(q.id());
				if (q.materia() == Materia.FAUNA) {
					assertTrue(animals.add(q.id().substring(q.id().lastIndexOf('.') + 1)), "an animal twice on a sheet");
				}
				Domanda first = Domande.tutte().stream().filter(o -> o.id().equals(q.id())).findFirst().orElseThrow();
				assertEquals(first.risposte().getFirst(), q.risposte().get(q.giusta()), q.id() + ": the right answer follows its words");
			}
			for (Materia m : Materia.values()) {
				assertEquals(m.nel_foglio, of.get(m), m.name());
			}
		}
		places.values().forEach(n -> assertTrue(n > 2_300 && n < 3_000, "where the right one is: " + places));
		assertTrue(seen.size() > Domande.tutte().size() * 0.95, "nearly all of them come up: " + seen.size());
		assertEquals(Domande.foglio(77), Domande.foglio(77), "the same for the same day and person");
	}

	@Test
	void theAnimalsSayWhatTheCalendarSays() {
		List<Specie> all = Fauna.tutte();
		assertTrue(all.size() >= 20);
		for (Specie s : all) {
			assertEquals(s.stato().siCaccia(), Calendario.di(s.id()) != null, s.id() + ": in the calendar if and only if it may be hunted");
			String plate = Fauna.tavola(s.id(), false).testo();
			assertTrue(Disegno.legge(plate).size() > 8 && plate.length() < 12_000, s.id() + ": its plate, " + plate.length());
			for (Disegno.Forma f : Disegno.legge(plate)) {
				for (int k = 0; k + 1 < f.punti().length; k += 2) {
					assertTrue(f.punti()[k] >= 0 && f.punti()[k] <= Disegno.LARGO && f.punti()[k + 1] >= 0 && f.punti()[k + 1] <= Fauna.ALTA + 8, s.id() + " stays on its sheet");
				}
			}
		}
		assertTrue(all.stream().filter(s -> s.stato() == Stato.TUTELATA).count() >= 12, "more to leave in peace than to take");
		for (String id : List.of("lepre_italica", "coturnice", "fenicottero", "istrice", "cardellino")) {
			assertEquals(Stato.TUTELATA, Fauna.di(id).stato(), id);
			assertNull(Calendario.di(id));
		}
		for (long d = DAY; d < DAY + CityCalendar.CYCLE; d++) {
			int c = CityCalendar.cycleDay(d);
			for (String id : Calendario.specie()) {
				assertFalse(Calendario.di(id).dentro(c) && !Calendario.stagione(d), id + " open out of the season, day " + c);
			}
		}
		assertEquals(1, Calendario.di("coniglio", "tp2").giorno());
		assertEquals(3, Calendario.di("coniglio", "tp1").giorno());
		assertTrue(Calendario.di("coniglio").dentro(23) && !Calendario.di("coniglio", "tp2").dentro(23) && Calendario.di("colombaccio").dentro(0) && !Calendario.di("colombaccio").dentro(1));
	}

	@Test
	void theOfficesHaveHours() {
		int exam = 0, window = 0, range = 0;
		for (long d = DAY; d < DAY + 28; d++) {
			int week = CityCalendar.weekday(d);
			for (double h = 0; h < 24; h += 0.5) {
				if (Uffici.esame(d, h)) {
					exam++;
					assertTrue(week == 2 || week == 4);
				}
				if (Uffici.licenze(d, h)) {
					window++;
					assertTrue(week < 5 && !CityCalendar.holiday(d), "never on a Saturday, a Sunday, a holiday");
				}
				if (Uffici.sezione(d, h)) {
					range++;
					assertTrue(week == 1 || week == 3 || week == 5);
					assertFalse(Uffici.esame(d, h), "the classroom is one");
				}
				assertFalse(Uffici.corso(d, h) && !Uffici.sezione(d, h));
			}
			assertTrue(Pratiche.seduta(d) - d <= 7, "a morning of exams within a week of day " + d);
		}
		assertTrue(exam > 30 && window > 120 && range > 40, exam + " " + window + " " + range);
		double[] next = Uffici.prossima(DAY, 12);
		assertTrue(Uffici.corso((long) next[0], next[1]), "the course begins with the opening");
	}

	@Test
	void theLicenceTakesTheTimeOfWhoAsksAround() {
		Set<Long> waits = new HashSet<>();
		for (long who = 0; who < 200; who++) {
			Pratiche q = Pratiche.NIENTE.chiede(Documento.PORTO_CACCIA, DAY, who * 7919);
			long wait = q.di(Documento.PORTO_CACCIA).pronta() - DAY;
			waits.add(wait);
			assertEquals(Pratiche.Stato.ACCERTAMENTI, q.passa(Fedina.PULITA, 0, DAY + wait - 1).di(Documento.PORTO_CACCIA).stato(), "nobody hurries it");
			assertEquals(Pratiche.Stato.PRONTA, q.passa(Fedina.PULITA, 0, DAY + wait).di(Documento.PORTO_CACCIA).stato());
			assertTrue(q.senza(Documento.PORTO_CACCIA).aperte().isEmpty());
		}
		assertEquals(Set.of(2L, 3L, 4L), waits);
		assertEquals(1, Pratiche.NIENTE.chiede(Documento.TRASPORTO, DAY, 5).di(Documento.TRASPORTO).pronta() - DAY);
		// what comes first
		assertEquals(List.of(Documento.ABILITAZIONE, Documento.CERTIFICATO_MEDICO), Pratiche.manca(Documento.PORTO_CACCIA, Documenti.NIENTE, DAY));
		assertTrue(Pratiche.manca(Documento.PORTO_SPORTIVO, Documenti.NIENTE.rilascia(Documento.MANEGGIO, DAY).rilascia(Documento.CERTIFICATO_MEDICO, DAY), DAY).isEmpty());
	}

	private static Motivo motivo(Fedina f, long ban) {
		Pratiche.Pratica p = Pratiche.NIENTE.chiede(Documento.PORTO_SPORTIVO, DAY, 1).passa(f, ban, DAY + 5).di(Documento.PORTO_SPORTIVO);
		assertEquals(p.motivo() == Motivo.NESSUNO, p.stato() == Pratiche.Stato.PRONTA);
		return p.motivo();
	}

	@Test
	void whoHasDoneSomethingGraveIsToldNo() {
		assertEquals(Motivo.NESSUNO, motivo(Fedina.PULITA, 0));
		assertEquals(Motivo.DIVIETO, motivo(Fedina.PULITA, DAY + 30));
		assertEquals(Motivo.CONDANNA, motivo(new Fedina(List.of(new Reato("corruzione", 3, DAY - 60)), List.of()), 0));
		assertEquals(Motivo.VIOLENZA, motivo(new Fedina(List.of(new Reato("aggressione", 2, DAY - 20)), List.of()), 0));
		assertEquals(Motivo.NESSUNO, motivo(new Fedina(List.of(new Reato("taccheggio", 1, DAY - 2)), List.of()), 0), "a stolen snack is no reason");
		assertEquals(Motivo.NESSUNO, motivo(new Fedina(List.of(new Reato("aggressione", 2, DAY - 60)), List.of()), 0), "and two cycles are enough");
		assertEquals(Motivo.PENDENZE, motivo(new Fedina(List.of(), List.of(new Reato("danneggiamento", 2, DAY - 1))), 0));

		// the Prefetto: yes when nothing is left against it, or when it is old; never sooner because one asks twice
		Fedina open = new Fedina(List.of(), List.of(new Reato("investimento", 2, DAY - 1)));
		Pratiche no = Pratiche.NIENTE.chiede(Documento.PORTO_CACCIA, DAY, 1).passa(open, 0, DAY + 5), written = no.ricorre(Documento.PORTO_CACCIA, DAY + 5);
		assertEquals(Pratiche.Stato.RESPINTA, no.di(Documento.PORTO_CACCIA).stato());
		assertEquals(written, written.ricorre(Documento.PORTO_CACCIA, DAY + 5), "one letter is enough");
		assertEquals(Pratiche.Stato.RICORSO, written.passa(Fedina.PULITA, 0, DAY + 7).di(Documento.PORTO_CACCIA).stato());
		assertEquals(Pratiche.Stato.PRONTA, written.passa(Fedina.PULITA, 0, DAY + 8).di(Documento.PORTO_CACCIA).stato(), "acquitted meanwhile");
		assertEquals(Pratiche.Stato.CHIUSA, written.passa(open, 0, DAY + 8).di(Documento.PORTO_CACCIA).stato());
		Fedina old = new Fedina(List.of(new Reato("corruzione", 3, DAY - 80)), List.of()), worse = new Fedina(List.of(new Reato("omicidio", 5, DAY - 80)), List.of());
		assertEquals(Pratiche.Stato.PRONTA, no(old).passa(old, 0, DAY + 9).di(Documento.PORTO_CACCIA).stato());
		assertEquals(Pratiche.Stato.CHIUSA, no(worse).passa(worse, 0, DAY + 9).di(Documento.PORTO_CACCIA).stato());
	}

	private static Pratiche no(Fedina f) {
		return Pratiche.NIENTE.chiede(Documento.PORTO_CACCIA, DAY, 1).passa(f, 0, DAY + 5).ricorre(Documento.PORTO_CACCIA, DAY + 5);
	}

	@Test
	void theExamCanBeTriedAgainAfterAWhile() {
		Pratiche q = Pratiche.NIENTE.prenota(DAY + 2);
		assertEquals(DAY + 2, q.prenotato());
		Pratiche failed = q.esaminato(false, DAY + 2);
		assertEquals(-1, failed.prenotato());
		assertEquals(DAY + 5, failed.riprova());
		assertEquals(0, failed.esaminato(true, DAY + 9).riprova());
		assertEquals(2, failed.esaminato(true, DAY + 9).prove());
		var json = Pratiche.CODEC.encodeStart(com.mojang.serialization.JsonOps.INSTANCE, failed.chiede(Documento.NULLA_OSTA, DAY, 3)).getOrThrow();
		assertEquals(failed.chiede(Documento.NULLA_OSTA, DAY, 3), Pratiche.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE, json).getOrThrow(), "it is saved as it is");
	}

	@Test
	void theLessonAsksWhichFigureBehaves() {
		for (int step = 0; step < Lezione.PASSI; step++) {
			Set<Integer> places = new HashSet<>();
			for (long seed = 0; seed < 60; seed++) {
				Disegno d = Lezione.disegno(step, seed, "corso_armi:figura/", -1);
				long touch = Disegno.legge(d.testo()).stream().filter(f -> f.tipo() == 'Z').count();
				assertEquals(Lezione.chiede(step) ? 3 : 0, touch);
				if (Lezione.chiede(step)) {
					places.add(Lezione.giusta(step, seed));
				}
			}
			assertEquals(Lezione.chiede(step) ? 3 : 0, places.size(), "the right one moves about");
		}
		for (long seed = 0; seed < 50; seed++) {
			List<Domanda> three = Lezione.domande(seed);
			assertEquals(3, three.size());
			assertTrue(three.stream().allMatch(q -> q.materia() == Materia.SICUREZZA));
		}
	}

	@Test
	void theVisitIsTheSameForEverybodyWhoLooks() {
		for (long seed = 0; seed < 300; seed++) {
			String[] rows = Vista.letture(seed);
			assertEquals(3, Set.of(rows).size(), "three different readings");
			int left = 0, right = 0;
			for (int n = 0; n < Vista.SUONI; n++) {
				left += Vista.suono(seed, n) < 0 ? 1 : 0;
				right += Vista.suono(seed, n) > 0 ? 1 : 0;
			}
			assertEquals(1, left);
			assertEquals(1, right);
		}
	}

	@Test
	void nobodySharesADesk() {
		for (long d = DAY; d < DAY + 60; d++) {
			Set<String> taken = new HashSet<>();
			for (int k = 0; k < Sezione.candidati(d); k++) {
				int[] at = Sezione.banco(d, k);
				assertTrue(taken.add(at[0] + "," + at[1]), "day " + d);
				assertFalse(at[0] == -10 && at[1] == 39, "that is the way in");
			}
			assertTrue(taken.size() <= 7, "there is room for who plays");
		}
	}

	@Test
	void theSheetsAsOneSeesThem() throws Exception {
		Documenti d = Documenti.NIENTE.rilascia(Documento.ABILITAZIONE, DAY).rilascia(Documento.CERTIFICATO_MEDICO, DAY).rilascia(Documento.TESSERA, DAY).prende(120_345, "fucile_caccia", DAY, "");
		Pratiche q = Pratiche.NIENTE.chiede(Documento.PORTO_SPORTIVO, DAY - 1, 4);
		Map<String, Pagina> shown = new LinkedHashMap<>();
		List<Domanda> sheet = Domande.foglio(3);
		Domanda plate = Domande.tutte().stream().filter(o -> o.id().equals("fauna.sagoma.upupa")).findFirst().orElseThrow().mischiata(new java.util.SplittableRandom(4));
		var title = net.minecraft.network.chat.Component.translatable("trapani_mafia.armi.esame.titolo");
		shown.put("domanda", PaginaUffici.domanda("esame_caccia", title, sheet.get(1), 1, 20));
		shown.put("tavola", PaginaUffici.domanda("esame_caccia", title, plate, 15, 20));
		shown.put("esito", PaginaUffici.esito(17, 20, 16, Map.of(Materia.NORME, 1, Materia.FAUNA, 2)));
		shown.put("bocciato", PaginaUffici.esito(12, 20, 16, Map.of(Materia.NORME, 4, Materia.SICUREZZA, 1, Materia.FAUNA, 3)));
		shown.put("manuale", PaginaUffici.manuale(""));
		shown.put("animale", PaginaUffici.manuale("animale/coturnice"));
		shown.put("licenze", PaginaUffici.licenze(d, q, Fascicolo.VUOTO, -1, DAY));
		shown.put("telefono", PaginaDocumenti.prima(d, q.prenota(DAY + 1), DAY, List.of(), true));
		shown.put("segreteria", PaginaUffici.segreteria(Documenti.NIENTE, DAY, true));
		shown.put("lezione", PaginaUffici.lezione(1, 5, -1));
		shown.put("lezione_dopo", PaginaUffici.lezione(3, 5, (Lezione.giusta(3, 5) + 1) % 3));
		shown.put("lezione_linea", PaginaUffici.lezione(5, 5, Lezione.giusta(5, 5)));
		shown.put("lezione_dito", PaginaUffici.lezione(2, 5, -1));
		shown.put("lezione_banco", PaginaUffici.lezione(0, 5, -1));
		shown.put("lezione_fischio", PaginaUffici.lezione(4, 5, -1));
		shown.put("vista", PaginaUffici.visita(0, 11));
		shown.put("udito", PaginaUffici.visita(2, 11));
		shown.put("visitato", PaginaUffici.visitaEsito(true, false, Set.of(1)));
		for (String language : List.of("it_it", "en_us", "scn_it")) {
			Set<String> known = scritte(language);
			for (Pagina p : shown.values()) {
				assertTrue(p.id().length() <= 32, p.id());
				p.voci().forEach(v -> {
					for (var c : List.of(v.testo(), v.valore())) {
						if (c.getContents() instanceof TranslatableContents t) {
							assertTrue(known.contains(t.getKey()), language + ": " + t.getKey());
						}
					}
				});
			}
		}
		it.trapanimafia.realestate.compra.PagineScritte.scrive("uffici_armi", shown);
	}
}
