package it.trapanimafia.core.provincia;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Allerte.Livello;
import it.trapanimafia.core.provincia.Allerte.Motivo;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The weather alerts and the hours of the rain (phase 20 [PV-40]). */
class AllerteTest {
	@Test
	void howOften() {
		int[][] n = new int[Motivo.values().length][Livello.values().length];
		int shut = 0, days = 200 * CityCalendar.CYCLE, wet = 0;
		for (long day = 0; day < days; day++) {
			Allerte.Allerta a = Allerte.di(day);
			n[a.motivo().ordinal()][a.livello().ordinal()]++;
			shut += Allerte.scuoleChiuse(day) ? 1 : 0;
			assertEquals(a, Allerte.di(day), "always the same");
			double[] r = Allerte.pioggia(day);
			int mm = Tempo.di(day).pioggia();
			if (mm < 2) {
				assertNull(r, "a dry day");
				continue;
			}
			wet++;
			assertTrue(r[0] >= 0 && r[1] <= 24 && r[1] - r[0] >= 1.4, r[0] + " " + r[1]);
			assertEquals(mm, Allerte.piove(day, (r[0] + r[1]) / 2));
			assertEquals(0, Allerte.piove(day, r[0] - 0.01));
			assertEquals(0, Allerte.piove(day, r[1] + 0.01));
		}
		StringBuilder out = new StringBuilder();
		for (Motivo m : Motivo.values()) {
			out.append(m).append(' ').append(java.util.Arrays.toString(n[m.ordinal()])).append(' ');
		}
		System.out.println("allerte in " + days + " giorni: " + out + ", scuole chiuse " + shut + ", giorni di pioggia " + wet);
		for (Motivo m : Motivo.values()) {
			assertTrue(n[m.ordinal()][Livello.GIALLA.ordinal()] > n[m.ordinal()][Livello.ARANCIONE.ordinal()], m + ": the worse the rarer");
		}
		assertTrue(n[Motivo.PIOGGIA.ordinal()][Livello.ROSSA.ordinal()] > 0, "a red one comes sooner or later");
		assertTrue(shut < days * 0.07 && shut > days * 0.01, "the schools do not shut every week: " + shut);
	}

	@Test
	void byHand() {
		long day = 4_000_003;
		Tempo.forza(day, 60);
		assertEquals(Livello.ROSSA, Allerte.di(day).livello());
		assertEquals(Motivo.PIOGGIA, Allerte.di(day).motivo());
		assertTrue(Allerte.scuoleChiuse(day));
		Tempo.forza(day, 0);
		assertNull(Allerte.pioggia(day));
		assertFalse(Allerte.di(day).motivo() == Motivo.PIOGGIA && Allerte.scuoleChiuse(day));
		Tempo.forza(Long.MIN_VALUE, 0);
	}
}
