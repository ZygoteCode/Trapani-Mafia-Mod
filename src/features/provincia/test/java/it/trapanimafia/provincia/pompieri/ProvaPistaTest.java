package it.trapanimafia.provincia.pompieri;

import it.trapanimafia.core.CityWeather;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.provincia.pompieri.ProvaPista.Focolaio;
import it.trapanimafia.realestate.compra.PagineScritte;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The drill of the airport and the summer crew of Pantelleria (phase 26 [VF-30, VF-31]). */
class ProvaPistaTest {
	/** Aims from the roof of the truck where it stops, at one fire after the other. */
	private static ProvaPista gioca(double late, double wander) {
		ProvaPista p = new ProvaPista();
		double[] stop = ProvaPista.GIRO[ProvaPista.GIRO.length - 1], from = {stop[0] + 3, 75, stop[1]};
		for (int t = 0; t < late * 20; t++) {
			p.passa(false, from, new double[] {1, 0, 0}, 72);
		}
		for (int t = 0; !p.spento() && !p.asciutto() && !p.tardi(); t++) {
			double[] at = ProvaPista.punto(p.prossimo());
			double dx = at[0] - from[0], dy = 72 + at[1] - from[1] + wander * Math.sin(t * 0.13), dz = at[2] - from[2] + wander * Math.cos(t * 0.21), n = Math.sqrt(dx * dx + dy * dy + dz * dz);
			p.passa(true, from, new double[] {dx / n, dy / n, dz / n}, 72);
		}
		return p;
	}

	@Test
	void aimedWellItGoesOut() {
		ProvaPista good = gioca(18, 0), shaky = gioca(18, 1.4), bad = gioca(18, 5);
		assertTrue(good.spento() && good.secondi() < 18 + 3 * ProvaPista.SPEGNE + 4, "" + good.secondi());
		assertTrue(good.acqua() > 25, "" + good.acqua());
		assertTrue(shaky.spento() && shaky.secondi() >= good.secondi(), shaky.secondi() + " after " + good.secondi());
		assertTrue(!bad.spento() && bad.asciutto(), "who does not aim runs out of water: " + bad.acqua() + " " + bad.secondi());
		// from too far off the water does not get there
		ProvaPista far = new ProvaPista();
		double[] at = ProvaPista.punto(Focolaio.CODA);
		for (int t = 0; t < 200; t++) {
			assertEquals(-1, far.passa(true, new double[] {at[0] - 40, 72 + at[1], at[2]}, new double[] {1, 0, 0}, 72));
		}
		assertEquals(1, far.forza(Focolaio.CODA));
		System.out.println("  pista: mira ferma " + good.secondi() + " s, mira che trema " + shaky.secondi() + " s");
	}

	/** Beside the station the ground is level and free, for the mock-up and for the truck. */
	@Test
	void theGroundOfTheDrill() {
		Sedi.Sede s = Sedi.di("birgi");
		CityRepository.Loaded data = CityRepository.over(s.x() - 150, s.z() - 150, s.x() + 150, s.z() + 150);
		int y = CityTerrain.standY(ProvaPista.X, ProvaPista.Z);
		for (int x = ProvaPista.X - 2; x <= ProvaPista.X; x++) {
			for (int z = ProvaPista.Z - 4; z <= ProvaPista.Z; z++) {
				assertEquals(y, CityTerrain.standY(x, z), x + "," + z);
				assertTrue(Posto.libero(data, x, z), x + "," + z);
			}
		}
		double[] a = {Flotta.fuori(s).getFirst().x(), Flotta.fuori(s).getFirst().z()};
		for (double[] b : ProvaPista.GIRO) {
			double len = Math.hypot(b[0] - a[0], b[1] - a[1]);
			int last = Integer.MIN_VALUE;
			for (double t = 0; t <= len; t += 0.5) {
				for (int side = -1; side <= 1; side++) {
					int x = (int) Math.floor(a[0] + (b[0] - a[0]) * t / len - (b[1] - a[1]) / len * side * 1.4), z = (int) Math.floor(a[1] + (b[1] - a[1]) * t / len + (b[0] - a[0]) / len * side * 1.4);
					assertTrue(Posto.libero(data, x, z), "something in the way at " + x + "," + z);
					if (side == 0) {
						assertTrue(last == Integer.MIN_VALUE || Math.abs(CityTerrain.standY(x, z) - last) <= 1, x + "," + z);
						last = CityTerrain.standY(x, z);
					}
				}
			}
			a = b;
		}
		// all three fires are on the side one comes from, and in reach
		double[] stop = ProvaPista.GIRO[ProvaPista.GIRO.length - 1];
		for (Focolaio f : Focolaio.values()) {
			double[] p = ProvaPista.punto(f);
			assertTrue(Math.hypot(p[0] - stop[0], p[2] - stop[1]) < ProvaPista.GITTATA - 1, f + " " + Math.hypot(p[0] - stop[0], p[2] - stop[1]));
			assertTrue(p[0] < ProvaPista.X + 0.6 && p[0] > ProvaPista.X - 3.2 && p[2] < ProvaPista.Z + 1 && p[2] > ProvaPista.Z - 4.2, f + " " + p[0] + "," + p[2]);
		}
	}

	@Test
	void everyOtherWeek() throws java.io.IOException {
		int n = 0;
		for (long day = 0; day < 280; day++) {
			if (ProvaPista.giorno(day)) {
				n++;
				assertTrue(CityWeather.of(day) != CityWeather.Wind.MAESTRALE);
			}
		}
		assertTrue(n >= 12 && n <= 20, "" + n);
		PagineScritte.scrive("vvf_birgi", Map.of("volontario", PaginaSede.di(Sedi.di("birgi"), 4, 9, Map.of(), null, List.of(), new PaginaSede.Pista(List.of(Map.entry("Alex", 291), Map.entry("Nina", 344)), null)),
				"altri", PaginaSede.di(Sedi.di("pantelleria"), 41, 9, Map.of(), null, List.of(), null)));
	}

	/** They land only on a day the ferry sails, and stay until the end of September. */
	@Test
	void theFerryBringsThem() {
		int waited = 0, there = 0;
		for (long day = 0; day < 1_400; day++) {
			long landed = Rinforzi.arrivati(day);
			int m = Tempo.mese(day);
			boolean summer = m >= 6 && m <= 9;
			assertEquals(summer, Rinforzi.presenti(day) || Rinforzi.aspettano(day), "day " + day);
			if (landed >= 0) {
				assertTrue(Rinforzi.traghetto(landed), "they do not come swimming");
				assertTrue(landed <= day && day - landed < 28);
				there++;
				assertEquals(landed, Rinforzi.arrivati(landed));
			} else if (Rinforzi.aspettano(day)) {
				assertTrue(!Rinforzi.traghetto(day));
				waited++;
			}
		}
		System.out.println("  Pantelleria: sull'isola " + there + " giorni, in attesa a Trapani " + waited);
		assertTrue(there > 300 && waited > 0 && waited < 40, there + " " + waited);
		assertNull(VitaCaserma.altre(Sedi.di("pantelleria"), 0, 10).stream().filter(c -> c.posto().startsWith("rinforzi")).findFirst().orElse(null), "nobody in January");
	}
}
