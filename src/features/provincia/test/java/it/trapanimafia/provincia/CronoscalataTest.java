package it.trapanimafia.provincia;

import com.google.gson.JsonArray;
import it.trapanimafia.arredi.GameBlocks;
import it.trapanimafia.provincia.Cronoscalata.Salita;
import it.trapanimafia.vehicles.VehicleType;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.route.StreetRoute;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The hill climb of Monte Erice [AE 26]. */
class CronoscalataTest {
	private static final Path FILE = Path.of("src/features/provincia/main/resources/data/trapani_mafia/provincia/cronoscalata.json");

	@BeforeAll
	static void load() throws Exception {
		GameBlocks.containers();
	}

	/** {@code TRAPANI_SALITA=1}: writes the way up, along the regional road 1 from where it leaves the plain to the walls. */
	@Test
	void theWay() throws Exception {
		if (System.getenv("TRAPANI_SALITA") == null) {
			return;
		}
		CityRepository.Loaded data = CityRepository.at(6335, -2341);
		var way = StreetRoute.drive(data.data(), data.index(), List.of(StreetRoute.Step.at(8080, -2480), StreetRoute.Step.street("Strada Regionale 1 Immacolatella - Erice"), StreetRoute.Step.at(6335, -2341)), new int[] {5600, -4200, 9000, -1500});
		JsonArray out = new JsonArray();
		for (double[] p : way.line()) {
			JsonArray one = new JsonArray();
			one.add(Math.round(p[0] * 10) / 10.0);
			one.add(Math.round(p[1] * 10) / 10.0);
			out.add(one);
		}
		Files.writeString(FILE, out.toString().replace("],[", "],\n[") + "\n");
		System.out.println("  salita: " + Math.round(way.length()) + " metri, " + way.line().size() + " punti");
	}

	@Test
	void theRealRoadUpWithItsBends() {
		Salita s = Cronoscalata.salita();
		System.out.printf("  %.0f metri, %.0f tick al passo di uno (%s), da quota %d a %d%n", s.lunga(), s.tempo(), Cronoscalata.tempo((int) s.tempo()), quota(s, 0), quota(s, s.lunga()));
		assertEquals(5_730, s.lunga(), 160, "as long as the real one");
		assertTrue(quota(s, s.lunga()) - quota(s, 0) > 350, "and as high");
		assertTrue(s.tempo() > 4_500 && s.tempo() < 8_500, "" + s.tempo());
		double last = -1;
		for (double t = 0; t < s.tempo(); t += 1) {
			double way = s.dove(t);
			assertTrue(way >= last && way - Math.max(0, last) < 1.4, "never back, never a leap: " + way + " after " + last);
			last = way;
		}
		assertEquals(s.lunga(), s.dove(s.tempo() + 5), 1e-6);
		// the last one is home before the road opens again
		var all = Cronoscalata.iscritti(28 + Cronoscalata.GARA);
		double latest = 0;
		for (int k = 0; k < all.size(); k++) {
			latest = Math.max(latest, Cronoscalata.PRIMA + k * Cronoscalata.OGNI + s.tempo() / all.get(k).passo());
		}
		System.out.printf("  l'ultima arriva alle %.1f; prima: %s%n", latest / 1000, Cronoscalata.classifica(28 + Cronoscalata.GARA).getFirst());
		assertTrue(latest < Cronoscalata.RIAPRE * 1000, "" + latest);
		assertEquals(all, Cronoscalata.iscritti(28 + 3), "the same all year long");
	}

	/** The straw stands on the outside of the bends, off the carriageway. */
	@Test
	void theStraw() {
		Salita s = Cronoscalata.salita();
		System.out.println("  tornanti: " + Cronoscalata.tornanti().size() + ", balle " + Cronoscalata.balle().size());
		assertTrue(Cronoscalata.tornanti().size() >= 6, "" + Cronoscalata.tornanti());
		for (var b : Cronoscalata.balle()) {
			double least = Double.MAX_VALUE;
			for (double w = 0; w < s.lunga(); w += 2) {
				double[] p = s.a(w);
				least = Math.min(least, Math.hypot(p[0] - b.x() - 0.5, p[1] - b.z() - 0.5));
			}
			assertTrue(least > 3.4, b.id() + " on the road: " + least);
		}
	}

	private static int quota(Salita s, double way) {
		double[] p = s.a(way);
		return CityTerrain.streetY((int) p[0], (int) p[1]);
	}

	@Test
	void theAmateurs() {
		for (VehicleType kind : List.of(VehicleType.UTILITARIA, VehicleType.MOTORINO, VehicleType.BICI)) {
			int[] r = Cronoscalata.rivali(kind, 28 + Cronoscalata.AMATORI);
			assertEquals(1, Cronoscalata.posto(r[0] - 1, r));
			assertEquals(r.length + 1, Cronoscalata.posto(r[r.length - 1] + 1, r));
			assertTrue(r[0] > Cronoscalata.base(kind), "who drives well can win");
			System.out.println("  " + kind + ": da " + Cronoscalata.tempo(r[0]) + " a " + Cronoscalata.tempo(r[r.length - 1]));
		}
		assertEquals("1'05\"5", Cronoscalata.tempo(1310));
	}
}
