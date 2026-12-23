package it.trapanimafia.events.chiesa;

import com.mojang.serialization.JsonOps;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What comes once a year, the old registers, the Compagnia del Lume (phase 23). */
class RicorrenzeTest {
	@Test
	void onceAYear() {
		Set<Integer> days = new HashSet<>();
		for (int cycle = 1; cycle < 30; cycle++) {
			int suppers = 0, organ = 0, boats = 0;
			for (long d = cycle * 28L; d < cycle * 28L + 28; d++) {
				for (Appuntamenti.Appuntamento a : Appuntamenti.di(d)) {
					switch (a.tipo()) {
						case CENA -> {
							suppers++;
							days.add(CityCalendar.cycleDay(d));
							assertFalse(CityCalendar.solemn(d));
						}
						case ORGANO -> organ++;
						case BARCHE -> {
							boats++;
							assertEquals(6, CityCalendar.weekday(d), "on a Sunday");
						}
					}
				}
			}
			assertEquals(1, suppers);
			assertEquals(1, boats);
			assertEquals(2, organ);
		}
		assertTrue(days.size() > 14, "the supper goes round the year");
	}

	@Test
	void theRegisters() throws java.io.IOException {
		for (long seed = 0; seed < 400; seed++) {
			Archivio a = Archivio.nuovo(seed);
			for (int k = 0; k < Archivio.PASSI; k++) {
				Archivio.Atto now = a.atto(k), before = a.atto(k + 1);
				assertEquals(now.padre(), before.nome(), "the father of one is the child of the next");
				assertEquals(now.anno() - now.eta(), before.anno());
				assertTrue(now.anno() < 1_926, "nobody who may be alive");
				assertEquals(3, new HashSet<>(a.registri()).size());
				int right = a.registri().indexOf(before.anno());
				assertTrue(right >= 0);
				Archivio wrong = a.apre((right + 1) % 3);
				assertEquals(a.passo(), wrong.passo());
				for (Pagina.Voce v : wrong.pagina("Pina (Torino)").voci()) {
					PagineScritte.testo(v.testo());
				}
				a = wrong.apre(right);
			}
			assertTrue(a.finita());
			for (Pagina.Voce v : a.pagina("Pina (Torino)").voci()) {
				PagineScritte.testo(v.testo());
			}
		}
		Archivio a = Archivio.nuovo(12);
		Archivio two = a.apre(a.registri().indexOf(a.atto(1).anno()));
		PagineScritte.scrive("archivio", new java.util.LinkedHashMap<>(Map.of("cerca", two.pagina("Pina (Torino)"))));
	}

	@Test
	void theCompagnia() {
		Compagnia c = Compagnia.nuova(30);
		for (long d = 30; d < 40; d++) {
			c = c.servizio(d).servizio(d);
			assertEquals(d - 29, c.servizi(), "once a day");
			assertEquals(d >= 37, c.confratello(d));
		}
		assertFalse(c.puoScegliere(40), "first the fee");
		c = c.paga(40);
		assertTrue(c.puoScegliere(40));
		c = c.sceglie(40);
		assertFalse(c.puoScegliere(41));
		assertFalse(c.inRegola(57), "every month");
		assertEquals(c, Compagnia.CODEC.parse(JsonOps.INSTANCE, Compagnia.CODEC.encodeStart(JsonOps.INSTANCE, c).getOrThrow()).getOrThrow());
	}
}
