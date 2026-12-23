package it.trapanimafia.world.guide;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.world.guide.Messe.Cerimonia;
import it.trapanimafia.world.guide.Messe.Comunita;
import it.trapanimafia.world.guide.Messe.Tipo;
import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The hours of the churches (phase 23): nothing falls on anything else, nobody marries in Lent, every community has its own. */
class MesseTest {
	@Test
	void nothingOverlaps() {
		Map<Tipo, Integer> seen = new EnumMap<>(Tipo.class);
		for (long church = 1; church < 200; church++) {
			for (long d = 28; d < 56; d++) {
				double[] hours = Messe.ore(Comunita.PARROCCHIA, church * 7_919L, d);
				for (int k = 0; k + 1 < hours.length; k++) {
					assertTrue(hours[k] + Messe.dura(d) < hours[k + 1], "one after the other");
				}
				Cerimonia c = Messe.cerimonia(Comunita.PARROCCHIA, church * 7_919L, d);
				if (c == null) {
					continue;
				}
				seen.merge(c.tipo(), 1, Integer::sum);
				assertTrue(!Messe.quaresima(d), "not in Lent");
				for (double h : hours) {
					assertTrue(c.fine() <= h || c.ora() >= h + Messe.dura(d), c + " and the mass of " + h);
				}
			}
		}
		System.out.println("  in 199 chiese, in un ciclo: " + seen);
		assertTrue(seen.size() == 4 && seen.get(Tipo.MATRIMONIO) > 60 && seen.get(Tipo.COMUNIONE) > 100);
	}

	@Test
	void theDays() {
		int good = 28 + CityCalendar.MISTERI_DAY;
		assertEquals(0, Messe.ore(Comunita.PARROCCHIA, 77, good).length, "Good Friday");
		assertEquals(0, Messe.ore(Comunita.NESSUNA, 77, 34).length);
		assertEquals(0, Messe.ore(Comunita.ORTODOSSA, 77, 30).length);
		assertEquals(1, Messe.ore(Comunita.ORTODOSSA, 77, 34).length);
		assertEquals(Comunita.ORTODOSSA, Comunita.di("Chiesa Immacolatella, ortodossa romena."));
		assertEquals(Comunita.NESSUNA, Comunita.di("Museo diocesano Chiesa di Sant'Agostino"));
		assertEquals(Comunita.PARROCCHIA, Comunita.di("San Pietro"));
		assertTrue(Messe.fedeli(70, true) > Messe.fedeli(30, true) && Messe.fedeli(70, false) < 20);
	}
}
