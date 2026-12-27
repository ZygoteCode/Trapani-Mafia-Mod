package it.trapanimafia.quotidiano.studi;

import it.trapanimafia.arredi.GameBlocks;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.gen.OurPlaces;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The university and the library (phase 32 [AD-29, AD-30, AD-32]): whoever has listened passes, whoever guesses seldom does, and everybody gets there in the end. */
class StudiTest {
	@BeforeAll
	static void load() throws Exception {
		GameBlocks.containers();
	}

	private static String t(String key, Object... args) {
		return PagineScritte.testo(Component.translatable("trapani_mafia." + key, args));
	}

	private static void parole(Pagina p) {
		p.voci().forEach(v -> {
			PagineScritte.testo(v.testo());
			PagineScritte.testo(v.valore());
		});
	}

	@Test
	void whatIsAskedHasBeenTaught() {
		for (String m : Esame.MATERIE) {
			Set<String> questions = new HashSet<>();
			for (int f = 0; f < Esame.FATTI; f++) {
				String taught = t("studi." + m + "." + f + ".fatto");
				assertTrue(questions.add(t("studi." + m + "." + f + ".domanda")), m + " asks twice the same");
				Set<String> answers = new HashSet<>();
				for (int a = 0; a < Esame.RISPOSTE; a++) {
					answers.add(t("studi." + m + "." + f + ".risposta." + a));
				}
				assertEquals(Esame.RISPOSTE, answers.size(), m + " " + f);
				assertFalse(taught.isBlank());
			}
			for (int l = 0; l < Esame.LEZIONI; l++) {
				Pagina p = Polo.lezione(m, l, Polo.LEZIONE);
				parole(p);
				assertTrue(p.voci().stream().anyMatch(v -> v.azione().endsWith("fatta")));
			}
		}
		for (long seed = 0; seed < 3_000; seed++) {
			int[] asked = Esame.domande(seed);
			assertEquals(Esame.DOMANDE, Arrays.stream(asked).distinct().filter(q -> q >= 0 && q < Esame.FATTI).count());
			int[] order = Esame.ordine(seed, (int) (seed % 5));
			assertEquals(3, Arrays.stream(order).distinct().count());
		}
	}

	@Test
	void whoListensPassesAndWhoGuessesSeldomDoes() {
		Random r = new Random(5);
		int guessed = 0, many = 20_000;
		Set<Integer> marks = new HashSet<>();
		for (int k = 0; k < many; k++) {
			Polo.Orale o = new Polo.Orale(Esame.MATERIE.get(k % 6), r.nextLong(), 0);
			while (!o.finito()) {
				o.risponde(r.nextInt(3), r.nextInt(26));
			}
			guessed += o.voto() > 0 ? 1 : 0;
			marks.add(o.voto());
		}
		assertTrue(guessed * 100 / many <= 25, "too easy: " + guessed);
		assertTrue(marks.containsAll(Set.of(0, 18, 20, 22, 25, 26, 27)), "" + marks);
		Polo.Orale good = new Polo.Orale("storia", 77, 0);
		while (!good.finito()) {
			int[] order = Esame.ordine(good.seme, good.n);
			int right = order[0] == 0 ? 0 : order[1] == 0 ? 1 : 2;
			parole(Polo.orale(good));
			good.risponde(right, 4);
		}
		assertEquals(Esame.LODE, good.voto());
		parole(Polo.orale(good));
		Polo.Orale silent = new Polo.Orale("arte", 5, 0);
		while (!silent.finito()) {
			silent.risponde(-1, 26);
			parole(Polo.orale(silent));
		}
		assertEquals(0, silent.voto());
		silent.risponde(0, 1);
		assertEquals(Esame.DOMANDE, silent.n, "nothing after the end");
	}

	@Test
	void theDegreeIsWorthItsMarks() {
		assertEquals(Esame.CENTODIECI_E_LODE, Esame.laurea(List.of(31, 31, 31, 31, 31, 30), 4));
		assertEquals(110, Esame.laurea(List.of(30, 30, 30, 30, 30, 30), 2));
		assertTrue(Esame.laurea(List.of(18, 18, 18, 18, 18, 18), 2) >= 66 && Esame.laurea(List.of(18, 18, 18, 18, 18, 18), 6) < 80);
		int last = 0;
		for (int v = 18; v <= 30; v++) {
			int now = Esame.laurea(List.of(v, v, v, v, v, v), 3);
			assertTrue(now >= last && now <= 111);
			last = now;
		}
		for (int k = 0; k < 400; k++) {
			for (int b = 0; b < 3; b++) {
				int points = Laurea.tesi(new UUID(k * 7_919L, k), k % 3, b);
				assertTrue(points >= 2 && points <= 6);
			}
		}
		assertEquals("30L", Esame.scritto(31));
	}

	/** From the first day to the laurel, for somebody who goes there when it is open. */
	@Test
	void everybodyGetsThereInTheEnd() {
		int longest = 0;
		for (long start = 0; start < 56; start += 5) {
			Studente s = Studente.NESSUNO.iscrive(start);
			long day = start;
			for (; !s.finiti() && day < start + 200; day++) {
				boolean sat = false;
				for (double hour : new double[] {9.5, 11.5, 15.5}) {
					if (Polo.appello(day, hour) && !sat) {
						for (String m : Esame.MATERIE) {
							if (s.pronto(m)) {
								s = s.accetta(m, 27);
								sat = true;
								break;
							}
						}
					}
					if (Polo.fascia(day, hour) >= 0) {
						for (String m : Esame.MATERIE) {
							int next = s.prossima(m);
							if (next >= 0) {
								assertFalse(s.pronto(m));
								s = s.segue(m, next);
								break;
							}
						}
					}
				}
			}
			assertTrue(s.finiti(), "never from " + start);
			longest = Math.max(longest, (int) (day - start));
			long when = Laurea.prossima(day + 1);
			assertTrue(when > day && when < day + 20, "no day of degrees after " + day);
			s = s.sceglie(1, when).proclamato(when, 104);
			assertFalse(s.studia());
			assertEquals(when, s.laurea());
			long sitting = Polo.prossimoAppello(start);
			assertTrue(sitting >= start && sitting < start + 16);
		}
		assertTrue(longest >= 14 && longest <= 60, "days: " + longest);
		assertEquals(-1, Polo.fascia(5, 10), "on Saturday nobody");
	}

	@Test
	void aBookForAWeek() {
		Biblioteca.Tessera c = Biblioteca.Tessera.NUOVA.prende(3, 10);
		assertEquals(17, c.entro());
		Biblioteca.Tessera back = c.rende(17);
		assertEquals(-1, back.libro());
		assertTrue(back.sospeso() < 17 && back.letti().equals(List.of(3)));
		Biblioteca.Tessera late = c.rende(20);
		assertEquals(23, late.sospeso(), "as many days as one has been late");
		assertEquals(1, late.prende(3, 30).rende(31).letti().size(), "the same book counts once");
		for (int b = 0; b < Biblioteca.LIBRI; b++) {
			for (int k = 0; k < Biblioteca.PAGINE; k++) {
				String page = t("biblioteca.pagina." + b + "." + k);
				assertTrue(page.length() < 256, b + "." + k + " does not fit on a page");
			}
			t("biblioteca.breve." + b);
			t("biblioteca.dice.reso." + b);
		}
		assertTrue(Biblioteca.aperta(1, 10) && !Biblioteca.aperta(1, 14) && !Biblioteca.aperta(6, 10));
		assertEquals("storia", Biblioteca.ripasso(Studente.NESSUNO.iscrive(1)));
		assertEquals("", Biblioteca.ripasso(Studente.NESSUNO));
	}

	/** The door is near the steps where the degrees are celebrated. */
	@Test
	void whereThePoloIs() {
		OurPlaces.Place at = Polo.luogo();
		assertNotNull(at, "no ground floor for the Polo");
		assertNotNull(CityRepository.get());
		var steps = Polo.giorno().posto();
		assertTrue(Math.hypot(at.doorX() - steps.x(), at.doorZ() - steps.z()) < 170, at + " from " + steps);
		System.out.println("POLO " + at);
	}

	@Test
	void whatOneReads() throws Exception {
		Map<String, Pagina> out = new LinkedHashMap<>();
		Studente s = Studente.NESSUNO;
		out.put("nuovo", Polo.libretto(s, Polo.APP, 1, 10, true, false, false));
		s = s.iscrive(1).segue("storia", 0).segue("storia", 1).accetta("storia", 31).segue("saline", 0).segue("saline", 1).segue("lingua", 0);
		out.put("libretto", Polo.libretto(s, Polo.FOGLIO, 2, 10, true, false, false));
		out.put("lezione", Polo.lezione("saline", 1, Polo.LEZIONE));
		out.put("lavagna", Polo.lezione("storia", 0, Polo.LEZIONE));
		Polo.Orale o = new Polo.Orale("lingua", 12, 0);
		o.risponde(0, 3);
		out.put("orale", Polo.orale(o));
		for (String m : Esame.MATERIE) {
			s = s.segue(m, 0).segue(m, 1).accetta(m, 30);
		}
		out.put("tesi", Polo.libretto(s, Polo.APP, 2, 10, false, false, false));
		out.put("commissione", Laurea.inizio(1));
		out.put("papiro", Laurea.papiro("Rosalia", new int[] {214, 87, 41, 6, 0}, 111));
		out.put("biblioteca", Biblioteca.scaffale(new Biblioteca.Tessera(-1, 0, -1, List.of(0, 6), false), 30, "arte"));
		s = s.sceglie(2, 40).proclamato(40, 111);
		parole(Polo.libretto(s, Polo.APP, 60, 10, true, false, false));
		for (int[] counts : List.of(new int[] {0, 0, 0, 0, 0}, new int[] {3, 2, 1, 4, 9})) {
			for (int mark : new int[] {80, 104, 110}) {
				parole(Laurea.papiro("x", counts, mark));
			}
		}
		out.values().forEach(StudiTest::parole);
		PagineScritte.scrive("studi", out);
		assertNotEquals(0, out.size());
	}
}
