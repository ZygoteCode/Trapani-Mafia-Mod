package it.trapanimafia.sanita;

import it.trapanimafia.sanita.Condizione.Esito;
import it.trapanimafia.sanita.Percorso.Fase;
import it.trapanimafia.sanita.Percorso.Tappa;
import it.trapanimafia.sanita.TriageSala.Arrivo;
import it.trapanimafia.sanita.TriageSala.Visita;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The way through a hospital [OS-7…OS-12]: the queue calls the gravest first and nobody waits for ever, every condition has its steps in rooms every hospital has, the days in a ward go by. */
class PercorsoTest {
	private static double media(List<Visita> all, int code) {
		return all.stream().filter(v -> v.chi().codice() == code).mapToInt(Visita::attesa).average().orElse(0);
	}

	@Test
	void fiveHundredInADay() {
		Random rng = new Random(27);
		List<Arrivo> in = new ArrayList<>();
		for (int k = 0; k < 500; k++) {
			int roll = rng.nextInt(100), code = roll < 2 ? 1 : roll < 16 ? 2 : roll < 50 ? 3 : roll < 86 ? 4 : 5;
			in.add(new Arrivo(rng.nextInt(1440), code, false));
		}
		in.sort(Comparator.comparingInt(Arrivo::minuto));
		List<Visita> out = TriageSala.coda(in, Presidio.TRAPANI);
		assertEquals(0, media(out, 1), "a red one does not wait");
		assertTrue(out.stream().filter(v -> v.chi().codice() == 2).allMatch(v -> v.attesa() <= 15), "an orange one a quarter of an hour at the most");
		assertTrue(media(out, 3) <= media(out, 4) + 1 && media(out, 3) > media(out, 2), "the blue ones after the orange ones: " + media(out, 3));
	}

	@Test
	void anOrdinaryDayIsLikeADay() {
		for (Presidio p : Presidio.tutti()) {
			int people = 0, longest = 0;
			double wait = 0;
			for (long day = 0; day < 28; day++) {
				List<Arrivo> in = TriageSala.giornata(p.id(), day);
				assertEquals(in, TriageSala.giornata(p.id(), day), "the same day is the same for everybody");
				List<Visita> out = TriageSala.coda(in, p.id());
				assertEquals(in.size(), out.size(), "everybody is seen");
				people += in.size();
				longest = Math.max(longest, out.stream().mapToInt(Visita::attesa).max().orElse(0));
				wait += out.stream().mapToInt(Visita::attesa).average().orElse(0);
			}
			System.out.println(p.id() + ": " + people / 28 + " al giorno, attesa media " + Math.round(wait / 28) + " minuti, la piu' lunga " + longest);
			assertTrue(people / 28 >= 8, p.id());
			assertTrue(wait / 28 < 150 && longest < 720, p.id() + ": nobody waits a day " + longest);
		}
		assertTrue(TriageSala.folla(0, 3) > 2, "the night of the fireworks");
	}

	@Test
	void whoComesInKnowsHowLong() {
		assertEquals(0, TriageSala.attesa(Presidio.TRAPANI, 5, 10, 1).minuti());
		int two = 0, five = 0;
		for (long day = 0; day < 28; day++) {
			two += TriageSala.attesa(Presidio.TRAPANI, day, 11, 2).minuti();
			five += TriageSala.attesa(Presidio.TRAPANI, day, 11, 5).minuti();
		}
		assertTrue(two / 28 <= 15 && five > two, two / 28 + " " + five / 28);
		assertEquals(0, TriageSala.ticks(0));
		assertTrue(TriageSala.ticks(600) <= 1_800 && TriageSala.ticks(3) >= 100);
		assertTrue(TriageSala.numero(9.4, 27).matches("[A-T]\\d\\d"));
	}

	@Test
	void everyConditionHasItsWay() {
		for (Condizione c : Condizione.tutte()) {
			for (boolean carried : new boolean[] {false, true}) {
				List<Tappa> way = Percorso.di(c, carried);
				assertTrue(way.stream().anyMatch(t -> t.fase() == Fase.VISITA) && way.stream().anyMatch(t -> t.fase() == Fase.ESITO), c.id());
				assertFalse(carried && way.stream().anyMatch(t -> t.fase() == Fase.ATTESA), c.id() + ": nobody waits on a stretcher");
				assertEquals(c.esami().size(), way.stream().filter(t -> t.fase() == Fase.ESAME).count(), c.id());
				assertEquals(c.giorni() > 0, way.getLast().fase() == Fase.RICOVERO, c.id());
				assertEquals(c.esito() == Esito.OPERAZIONE, way.stream().anyMatch(t -> t.fase() == Fase.OPERAZIONE), c.id());
				for (Tappa t : way) {
					assertFalse(t.dove(c.livello()).isEmpty());
					assertTrue(t.fase() == Fase.ATTESA || Percorso.dura(t, c) >= 100, c.id() + " " + t);
					assertTrue(Percorso.dura(t, c) <= 20 * 60 * 20, "never more than twenty minutes: " + c.id());
				}
			}
			for (Presidio p : Presidio.tutti()) {
				assertTrue(p.reparti().contains(Percorso.reparto(c, p)), c.id() + " at " + p.id());
			}
		}
	}

	@Test
	void theDaysOfTheWardGoBy() {
		assertTrue(Degenza.visita(14) && Degenza.visita(18.2) && !Degenza.visita(10) && !Degenza.visita(22));
		assertEquals(Degenza.Momento.MATTINA, Degenza.momento(0));
		assertEquals(Degenza.Momento.NOTTE, Degenza.momento(Degenza.giornoTick() - 1));
		assertEquals(1, Degenza.giorno(0, 4));
		assertEquals(4, Degenza.giorno(Degenza.giornoTick() * 9, 4));
		double before = 6;
		for (int t = 0; t < Degenza.giornoTick(); t += 50) {
			double now = Degenza.ora(t);
			assertTrue(now >= before || Degenza.momento(t) == Degenza.Momento.NOTTE, t + ": " + now);
			before = now;
		}
		assertEquals("13:30", Degenza.orologio(13.5));
		assertNotNull(Degenza.orari());
	}
}
