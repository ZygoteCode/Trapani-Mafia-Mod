package it.trapanimafia.world;

import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.world.guide.Guida;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/** One arrives in the square of each of the towns of the province, not in a kitchen (phase 33). */
class InPiazzaTest {
	/** The name of the square a column is in. */
	private static String piazza(CityRepository.Loaded data, int[] at) {
		String best = "-";
		double least = 45;
		for (var a : data.data().areas()) {
			String n = data.data().string(a.name());
			double[] c = a.shape().centroid();
			double far = Math.hypot(c[0] / 10 - at[0], c[1] / 10 - at[1]);
			if (n != null && far < least && n.matches("(Piazza|Largo|Piazzetta) .*")) {
				least = far;
				best = n;
			}
		}
		for (int r : data.index().roads(at[0] - 20, at[1] - 20, at[0] + 20, at[1] + 20)) {
			String n = data.data().string(data.data().roads().get(r).name());
			if (best.equals("-") && n != null && n.matches("(Piazza|Largo|Piazzetta) .*")) {
				best = n;
			}
		}
		return best;
	}

	@Test
	void oneArrivesInTheOpenInEveryTown() {
		List<String> inside = new ArrayList<>();
		long began = System.nanoTime();
		for (Comuni.Profilo c : Comuni.all()) {
			if (c.id().equals("trapani")) {
				continue; // there one arrives on the Corso
			}
			Guida.Found f = Guida.byId(CityRepository.get(), "paese:" + c.nome(), "it_it");
			assertNotNull(f, c.nome());
			int[] at = InPiazza.di(f.x(), f.z());
			CityRepository.Loaded data = CityRepository.at(at[0], at[1]);
			int b = CityLocator.buildingAt(data, at[0], at[1]), away = (int) Math.hypot(at[0] - f.x(), at[1] - f.z());
			System.out.println("  " + c.nome() + ": " + piazza(data, at) + " " + at[0] + " " + at[1] + " verso " + at[2] + ", a " + away + " m dal punto della mappa" + (CityLocator.buildingAt(data, f.x(), f.z()) >= 0 ? ", che è in una casa" : ""));
			if (b >= 0 || !it.trapanimafia.world.live.OpenGround.free(data.data(), data.index(), at[0], at[1], it.trapanimafia.world.live.OpenGround.Where.PEOPLE)) {
				inside.add(c.nome());
			}
		}
		System.out.println("  in " + (System.nanoTime() - began) / 1_000_000 + " ms, con le mappe da leggere");
		assertEquals(List.of(), inside);
	}
}
