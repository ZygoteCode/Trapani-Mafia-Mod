package it.trapanimafia.provincia;

import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Fermate;
import it.trapanimafia.world.geo.TrapaniGrid;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The sea of the Egadi as the law divides it (phase 20 [NC3-120]). */
class EgadiTest {
	private static Egadi.Zona at(double lat, double lon) {
		double[] b = TrapaniGrid.toBlock(lat, lon);
		return Egadi.di(b[0], b[1]);
	}

	@Test
	void theZonesAreWhereTheDecreePutsThem() {
		assertEquals(Egadi.Zona.A, at(37.9885, 12.4133), "the islet of Maraone");
		assertEquals(Egadi.Zona.A, at(37.975, 12.030), "off the west coast of Marettimo");
		assertEquals(Egadi.Zona.B, at(37.9886, 12.430), "Formica");
		assertEquals(Egadi.Zona.B, at(38.012, 12.025), "north of Marettimo");
		assertEquals(Egadi.Zona.B, at(37.955, 12.308), "Punta Faraglione, Favignana");
		assertEquals(Egadi.Zona.B, at(37.995, 12.319), "the west side of Levanzo");
		assertEquals(Egadi.Zona.RESTO, at(37.90, 12.20), "between the islands");
		assertEquals(Egadi.Zona.FUORI, at(38.0167, 12.51), "the harbour of Trapani");
		for (Fermate.Fermata f : Fermate.all()) {
			if (f.mezzo() == Fermate.Mezzo.NAVE) {
				boolean egadi = java.util.Set.of("favignana", "levanzo", "marettimo").contains(f.comune());
				assertEquals(egadi ? Egadi.Zona.RESTO : Egadi.Zona.FUORI, Egadi.di(f.x(), f.z()), f.nome());
			}
		}
		for (Comuni.Profilo c : Comuni.all()) {
			int[] at = {it.trapanimafia.core.provincia.Mappa.get().confini(c.istat()).x(), it.trapanimafia.core.provincia.Mappa.get().confini(c.istat()).z()};
			assertTrue(c.id().equals("favignana") || Egadi.di(at[0], at[1]) == Egadi.Zona.FUORI, c.id());
		}
	}

	@Test
	void theRodStopsWhereItMust() {
		for (boolean permit : new boolean[] {false, true}) {
			for (boolean islander : new boolean[] {false, true}) {
				assertEquals(Egadi.Esito.ZONA_A, Egadi.canna(Egadi.Zona.A, permit, islander, 0), "nobody, ever");
				assertEquals(Egadi.Esito.LIBERA, Egadi.canna(Egadi.Zona.FUORI, permit, islander, 99_000), "elsewhere one fishes as before");
				assertEquals(permit ? Egadi.Esito.LIBERA : Egadi.Esito.SENZA_PERMESSO, Egadi.canna(Egadi.Zona.RESTO, permit, islander, 0));
			}
		}
		assertEquals(Egadi.Esito.NON_RESIDENTE, Egadi.canna(Egadi.Zona.B, true, false, 0));
		assertEquals(Egadi.Esito.LIBERA, Egadi.canna(Egadi.Zona.B, true, true, 2_999));
		assertEquals(Egadi.Esito.BASTA, Egadi.canna(Egadi.Zona.B, true, true, 3_000));
	}

	@Test
	void mostFishAreForThePanAndAFewForTheStories() {
		int sum = 0, big = 0;
		for (int k = 0; k < 4_000; k++) {
			int g = Egadi.peso(k * 7_919L);
			assertTrue(g >= 100 && g <= 3_700, "a fish of " + g + " g");
			sum += g;
			big += g > 1_700 ? 1 : 0;
		}
		assertTrue(sum / 4_000 > 300 && sum / 4_000 < 700, "on average " + sum / 4_000 + " g");
		assertTrue(big > 50 && big < 160, big + " stories in 4,000");
	}

	@Test
	void thePermitTakesSomeDaysAndEnds() {
		long ready = Pratica.pronta("favignana", Pratica.PESCA, 0);
		assertTrue(ready >= 3 && ready <= 8, "ready on day " + ready);
		assertEquals(28, Pratica.DURATA_PESCA);
		assertTrue(new Municipio.Fascicolo("", Map.of("pesca_egadi", 30L), java.util.List.of(), Map.of()).suolo().get("pesca_egadi") >= 30);
	}
}
