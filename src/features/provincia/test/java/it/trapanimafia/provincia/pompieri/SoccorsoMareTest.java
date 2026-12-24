package it.trapanimafia.provincia.pompieri;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.core.CityWeather;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.provincia.Piazze;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.geo.TrapaniGrid;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The rescues at sea (phase 26 [VF-29]): the dinghy never crosses the land, nobody is farther out than it can go, and there is a shore to set off from in the towns of the coast. */
class SoccorsoMareTest {
	private static void siNaviga(SoccorsoMare r, SoccorsoMare.Acqua water, int x, int z, String who) {
		assertTrue(Math.hypot(r.varo()[0] - x, r.varo()[1] - z) <= 18, who);
		double far = Math.hypot(r.loro()[0] - r.varo()[0], r.loro()[1] - r.varo()[1]);
		assertTrue(far >= 56 && far <= 114, who + " " + far);
		assertTrue(r.lungo() >= far - 0.01 && r.lungo() < 420, who + " " + r.lungo());
		double[] before = null;
		for (double s = 0; s <= r.lungo(); s += 0.5) {
			double[] p = r.punto(s);
			assertTrue(water.qui((int) Math.floor(p[0]), (int) Math.floor(p[1])), who + ": on land at " + p[0] + "," + p[1]);
			if (before != null) {
				assertTrue(Math.hypot(p[0] - before[0], p[1] - before[1]) < 0.8, who);
			}
			before = p;
		}
		assertEquals(r.lungo(), r.presso(r.loro()[0], r.loro()[1]), 1.6, who);
		assertEquals(0, r.presso(r.varo()[0], r.varo()[1]), 1.6, who);
	}

	@Test
	void roundAPier() {
		// a coast to the south, a pier that goes out, a rock
		SoccorsoMare.Acqua water = (x, z) -> z < 0 && !(x >= 10 && x <= 16 && z > -60) && Math.hypot(x + 30, z + 50) > 9;
		int found = 0;
		for (int k = 0; k < 40; k++) {
			SoccorsoMare r = SoccorsoMare.di(water, 2, 4, k * 7919L);
			assertNotNull(r);
			siNaviga(r, water, 2, 4, "prova " + k);
			found += r.lungo() > Math.hypot(r.loro()[0] - r.varo()[0], r.loro()[1] - r.varo()[1]) + 3 ? 1 : 0;
		}
		assertTrue(found > 2, "sometimes it has to go round the pier: " + found);
		assertNull(SoccorsoMare.di((x, z) -> Math.hypot(x, z) < 30, 0, 0, 5), "a pond is not the sea");
		assertNull(SoccorsoMare.di((x, z) -> false, 0, 0, 5));
	}

	/** The point of the sea nearest to the middle of a town, or null. */
	private static int[] mareDi(int[] mid) {
		for (int far = 40; far < 4_200; far += 40) {
			for (int k = 0; k < 48; k++) {
				int x = (int) (mid[0] + Math.cos(k * Math.PI / 24) * far), z = (int) (mid[1] + Math.sin(k * Math.PI / 24) * far);
				CityRepository.Loaded data = CityRepository.over(x, z, x, z);
				if (data != null && Posto.mareQui(data, x, z)) {
					return new int[] {x, z};
				}
			}
		}
		return null;
	}

	/** Most of the towns of the coast have somewhere to set off from; Salemi has not. */
	@Test
	void alongTheCoast() {
		int towns = 0, all = 0;
		StringBuilder said = new StringBuilder();
		long spent = 0;
		for (Comuni.Profilo town : Comuni.all()) {
			int[] shore = town.costa() ? mareDi(town.id().equals("favignana") ? new int[] {-16630, 9328} : Piazze.centro(town.id())) : null;
			if (shore == null) {
				continue;
			}
			all++;
			int here = 0;
			Sedi.Sede s = Sedi.vicina(shore[0], shore[1]);
			for (int k = 0; k < 40 && here < 2; k++) {
				double a = k * 0.7, far = k * 24;
				int x = (int) (shore[0] + Math.cos(a) * far), z = (int) (shore[1] + Math.sin(a) * far);
				CityRepository.Loaded data = CityRepository.over(x - 220, z - 220, x + 220, z + 220);
				if (data == null) {
					continue;
				}
				long t = System.nanoTime();
				Posto p = Posto.cerca(data, Caso.MARE, x, z, new int[] {s.x(), s.z()}, k * 31L);
				spent = Math.max(spent, System.nanoTime() - t);
				if (p == null) {
					continue;
				}
				here++;
				SoccorsoMare.Acqua sea = (qx, qz) -> Posto.mareQui(data, qx, qz);
				SoccorsoMare r = SoccorsoMare.di(sea, p.x(), p.z(), Posto.seme(p.x(), p.z()));
				siNaviga(r, sea, p.x(), p.z(), town.id());
				assertTrue(CityTerrain.standY(p.x(), p.z()) <= TrapaniGrid.SEA_SURFACE_Y + 4, town.id());
				if (System.getenv("TRAPANI_CASA") != null) {
					System.out.println("MARE " + town.id() + " vvf/mare/" + x + "/" + z + "/" + k * 31 + " a " + p.x() + "," + p.z() + " varo " + (int) r.varo()[0] + "," + (int) r.varo()[1] + " loro " + (int) r.loro()[0] + "," + (int) r.loro()[1] + " via " + p.via() + " rotta " + Math.round(r.lungo()));
				}
			}
			towns += here > 0 ? 1 : 0;
			said.append(' ').append(town.id()).append(' ').append(here);
		}
		System.out.println("  mare:" + said + "; la ricerca più lunga " + spent / 1_000_000 + " ms");
		assertTrue(all >= 8 && towns >= all - 3, said.toString());
		int[] inland = Piazze.centro("salemi");
		CityRepository.Loaded data = CityRepository.over(inland[0] - 100, inland[1] - 100, inland[0] + 100, inland[1] + 100);
		assertNull(Posto.cerca(data, Caso.MARE, inland[0], inland[1], new int[] {inland[0], inland[1]}, 3));
	}

	@Test
	void whenOneBathes() throws IOException {
		assertTrue(!SoccorsoMare.siEsce(CityWeather.Wind.MAESTRALE) && SoccorsoMare.siEsce(CityWeather.Wind.SCIROCCO));
		assertEquals(SoccorsoMare.Cosa.CANOA, SoccorsoMare.Cosa.di(4, 7));
		int pink = 0;
		for (int k = 0; k < 60; k++) {
			SoccorsoMare.Cosa c = SoccorsoMare.Cosa.di(8, k * 101L);
			assertTrue(c != SoccorsoMare.Cosa.CANOA);
			pink += c == SoccorsoMare.Cosa.FENICOTTERO ? 1 : 0;
		}
		assertTrue(pink > 25 && pink < 55, "" + pink);
		int sea = 0, summer = 0;
		for (long day = 0; day < 560; day++) {
			for (Comuni.Profilo c : Comuni.all()) {
				for (Uscite.Uscita u : Uscite.del(day, c)) {
					if (u.caso() == Caso.MARE) {
						assertTrue(c.costa(), c.id());
						assertTrue(CityWeather.of(day) != CityWeather.Wind.MAESTRALE, "nobody goes out with the maestrale");
						sea++;
						int m = it.trapanimafia.core.provincia.Tempo.mese(day);
						summer += m >= 6 && m <= 9 ? 1 : 0;
					}
				}
			}
		}
		System.out.println("  mare: " + sea + " chiamate in 560 giorni, d'estate " + summer);
		assertTrue(sea > 60 && summer * 2 > sea, sea + " " + summer);
		for (String lang : List.of("it_it", "en_us", "scn_it")) {
			JsonObject words = JsonParser.parseString(Files.readString(Path.of("src/features/provincia/main/lang/" + lang + ".json"))).getAsJsonObject();
			for (SoccorsoMare.Cosa c : SoccorsoMare.Cosa.values()) {
				String id = c.name().toLowerCase(Locale.ROOT);
				assertTrue(words.has(Pompieri.K + "mare.dove." + id) && words.has(Pompieri.K + "mare.preso." + id), lang + " " + id);
			}
		}
	}
}
