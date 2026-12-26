package it.trapanimafia.sanita;

import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import it.trapanimafia.vehicles.Soste.Sosta;
import it.trapanimafia.world.CityTerrain;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The life of a hospital round the cures (phase 27 [OS-13, OS-15, OS-16]): the car park, the boards one reads, the site behind the one of Marsala. */
class VitaOspedaleTest {
	private static long full(long day, double hour) {
		return Parcheggio.oggi(day).stream().filter(s -> hour >= s.from() && hour < s.to()).count();
	}

	@Test
	void theCarParkIsFullAtTheHoursOfTheVisits() {
		int morning = 0, evening = 0, night = 0;
		for (long day = 0; day < 56; day++) {
			if (day % 7 != 6) {
				morning += (int) full(day, 11);
			}
			evening += (int) full(day, 18.7);
			night += (int) full(day, 3);
			for (double hour = 0; hour < 24; hour += 0.5) { // never two cars in a place
				Set<Double> taken = new HashSet<>();
				for (Sosta s : Parcheggio.oggi(day)) {
					if (hour >= s.from() && hour < s.to()) {
						assertTrue(taken.add(s.z()), "two cars at " + s.z() + " on day " + day + " at " + hour);
					}
				}
			}
		}
		System.out.println("parcheggio: mattina " + morning / 48.0 + ", sera " + evening / 56.0 + ", notte " + night / 56.0 + " su " + Parcheggio.RIGHE.length);
		assertTrue(evening / 56.0 > Parcheggio.RIGHE.length * 0.85 && morning / 48.0 > Parcheggio.RIGHE.length * 0.8 && night / 56.0 < Parcheggio.RIGHE.length * 0.5);
		// all of them on the level ground of the car park, wheels included
		Set<Integer> levels = new HashSet<>();
		for (Sosta s : Parcheggio.oggi(1)) {
			for (int dx : new int[] {-2, 0, 1}) {
				levels.add((int) CityTerrain.standY(s.x() + dx, s.z()));
			}
		}
		assertEquals(1, levels.size(), "the car park is not level: " + levels);
	}

	@Test
	void theBoardsOnTheWalls() throws Exception {
		assertEquals("ospedale_nome:", Cartelli.pagina(Identifier.parse("trapani_mafia:targa_borsellino"), 0, 0));
		assertEquals("ospedale_reparti:abele_ajello", Cartelli.pagina(Identifier.parse("trapani_mafia:tabella_abele_ajello"), 0, 0));
		Presidio big = Presidio.di(Presidio.TRAPANI);
		assertEquals("ospedale_coda:" + Presidio.TRAPANI, Cartelli.pagina(Identifier.parse("trapani_mafia:tabellone_attesa"), big.ps()[0], big.ps()[1]));
		assertNull(Cartelli.pagina(Identifier.parse("trapani_mafia:tabella_ottica"), big.x(), big.z()));
		assertNull(Cartelli.pagina(Identifier.parse("trapani_mafia:eliminacode"), 0, 0), "the ticket machine of a post office is not that of a hospital");
		Map<String, Pagina> pages = new LinkedHashMap<>();
		pages.put("reparti", Cartelli.reparti(Presidio.di(Presidio.MARSALA)));
		pages.put("coda", Cartelli.coda(big, 3, 11.2));
		pages.put("nome", Cartelli.nome());
		pages.values().forEach(p -> assertNotNull(p));
		PagineScritte.scrive("ospedale", pages);
	}

	@Test
	void theSiteIsWhereNoCarGoes() {
		int[] c = Ingressi.CANTIERE;
		var d = it.trapanimafia.world.CityRepository.over(c[0] - 60, c[1] - 60, c[0] + 80, c[1] + 80);
		List<String> wrong = new java.util.ArrayList<>();
		for (int x = c[0]; x <= c[0] + c[2]; x++) {
			for (int z = c[1]; z <= c[1] + c[3] + 1; z++) {
				var road = it.trapanimafia.provincia.pompieri.Posto.via(d, x, z, 12);
				if (CityTerrain.built(d.data(), d.index(), x, z) || road != null && road.distance() < road.road().widthDm() / 20.0 + 1.5) {
					wrong.add(x + "," + z);
				}
			}
		}
		assertTrue(wrong.isEmpty(), "in the way: " + wrong);
	}
}
