package it.trapanimafia.provincia.impresa;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The check of the Prefecture between a tender that is won and its work (phase 12 [SO 21], [MP 12, 13]). */
class VerificaAntimafiaTest {
	/** A firm at work that has just won, on a day on which nothing else would be found out. */
	private static Impresa vincitrice(long day) {
		Impresa i = Impresa.nuova("00000000-0000-0000-0000-000000000001", "Prova", Forma.values()[0], "salemi", day - 40);
		i.passi = Impresa.PASSI.length;
		i.aperta = day - 30;
		i.annoDal = day;
		i.giorno = day;
		i.cassa = 100_000_00;
		i.lista = true;
		i.dipendenti = Gara.SERVONO;
		i.gara = Gara.subappalto("verde", 10_000, 9);
		i.gara.verifica = day + 1;
		return i;
	}

	private static long tranquillo() {
		long day = 100;
		while (!vincitrice(day).antimafia(day + 1).equals("libera")) {
			day++;
		}
		return day;
	}

	@Test
	void whoIsCleanBegins() {
		long day = tranquillo();
		Impresa i = vincitrice(day);
		i.fino(day + 1);
		assertTrue(i.notizie.contains("antimafia_libera"), i.notizie.toString());
		assertNotNull(i.gara);
		assertEquals(-1, i.gara.verifica);
		assertEquals(-1, i.tutoraggio);
	}

	@Test
	void whoHasMadeAPactLosesIt() {
		long day = tranquillo();
		Impresa i = vincitrice(day);
		i.scoperto = day + 9;
		i.fino(day + 1);
		assertTrue(i.notizie.contains("antimafia_interdittiva"), i.notizie.toString());
		assertNull(i.gara);
		assertFalse(i.lista);
	}

	@Test
	void whoHasBeenAskedAndHasNotSaidSoIsHelped() {
		long day = tranquillo();
		Impresa i = vincitrice(day);
		i.richiesta = day - 6;
		i.danno = 1_000;
		i.fino(day + 1);
		assertTrue(i.notizie.contains("antimafia_collabora"), i.notizie.toString());
		assertNotNull(i.gara, "it works on");
		assertTrue(i.tutoraggio > day);
		i.fino(day + 2 + Impresa.TUTORAGGIO);
		assertEquals(-1, i.tutoraggio);
		assertTrue(i.notizie.contains("tutoraggio_fine"), i.notizie.toString());
	}
}
