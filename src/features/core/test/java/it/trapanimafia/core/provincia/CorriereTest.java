package it.trapanimafia.core.provincia;

import it.trapanimafia.core.CityCalendar;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The coaches of the towns and who takes them every morning (phase 20 [PV-6]). */
class CorriereTest {
	/** A working day in winter, one in summer, a Sunday. */
	private static final long WINTER = 28 * 4 + 21, SUMMER = 28 * 4 + 15, SUNDAY = 28 * 4 + 20;

	@Test
	void theTimetable() {
		assertEquals(Corriere.Tabella.INVERNO, Corriere.tabella(WINTER));
		assertEquals(Corriere.Tabella.ESTATE, Corriere.tabella(SUMMER));
		assertEquals(Corriere.Tabella.FESTIVO, Corriere.tabella(SUNDAY));
		Set<String> codes = new HashSet<>();
		for (Corriere.Linea l : Corriere.all()) {
			assertTrue(codes.add(l.codice()), l.codice());
			for (int[] t : List.of(l.inverno(), l.estate(), l.festivo())) {
				for (int i = 0; i < t.length; i++) {
					assertTrue(t[i] >= 5 * 60 && t[i] <= 22 * 60 + 30, l.codice() + " at " + Corriere.ora(t[i]));
					assertTrue(i == 0 || t[i] - t[i - 1] >= 30, l.codice() + ": runs too near");
				}
			}
			assertTrue(l.inverno().length >= 3 && l.inverno().length <= 6, "three to six runs on working days: " + l.codice());
			assertTrue(l.festivo().length < l.inverno().length, "fewer on Sundays: " + l.codice());
			for (int i = 1; i < l.tappe().size(); i++) {
				assertTrue(l.tappe().get(i).minuti() > l.tappe().get(i - 1).minuti() && l.tappe().get(i).prezzo() > l.tappe().get(i - 1).prezzo(), l.codice());
			}
		}
		assertEquals("7:05", Corriere.ora(425));
	}

	@Test
	void everyTownIsReached() {
		for (Comuni.Profilo c : Comuni.all()) {
			if (c.id().equals("trapani") || c.isola()) {
				continue;
			}
			assertTrue(Corriere.serve(c.id()), "a coach for " + c.nome());
			List<Corriere.Corsa> in = Corriere.ritorno(c.id(), WINTER), out = Corriere.andata(c.id(), WINTER);
			assertEquals(out.size(), in.size(), "no run without its way back: " + c.nome());
			assertTrue(in.getFirst().arriva() <= 8 * 60 + 5, "in time for school from " + c.nome() + ": " + Corriere.ora(in.getFirst().arriva()));
			assertTrue(in.getFirst().parte() >= 4 * 60 + 40, "nobody gets up in the middle of the night in " + c.nome() + ": " + Corriere.ora(in.getFirst().parte()));
			assertTrue(out.getLast().parte() >= 16 * 60 + 30, "home after work to " + c.nome());
		}
		// a line may skip the middle of the day in summer
		assertTrue(Corriere.all().stream().anyMatch(l -> l.estate().length < l.inverno().length));
	}

	@Test
	void theCommutersOfTheCensus() {
		List<Pendolari.Flusso> in = Pendolari.verso("trapani");
		assertEquals("erice", in.getFirst().da(), "most come from Casa Santa");
		int people = in.stream().mapToInt(Pendolari.Flusso::persone).sum();
		System.out.printf("verso Trapani: %d persone; per esempio Mazara %s%n", people, in.stream().filter(f -> f.da().equals("mazara_del_vallo")).findFirst().orElseThrow());
		assertTrue(people > 12_000 && people < 18_000, "people: " + people);
		for (Pendolari.Flusso f : Pendolari.all()) {
			assertFalse(f.da().equals(f.a()));
			assertTrue(f.persone() >= 5 && f.corriera() + f.treno() + f.auto() + f.barca() <= 101, f.toString());
		}
		assertTrue(in.stream().filter(f -> f.da().equals("mazara_del_vallo")).findFirst().orElseThrow().treno() > 50, "from Mazara by train");
		assertEquals(CityCalendar.weekday(WINTER), 0);
	}
}
