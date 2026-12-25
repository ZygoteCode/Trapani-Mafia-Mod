package it.trapanimafia.justice;

import it.trapanimafia.arredi.GameBlocks;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The last stretch to the prison, on foot (phase 16 [NC-79]): a real street, that one can walk to the end, with the van behind and the gate at the end. */
class TraduzioneTest {
	@BeforeAll
	static void load() throws Exception {
		GameBlocks.containers();
	}

	@Test
	void theStreetCanBeWalkedToTheGate() {
		Poi prison = Places.nearest(PoiKind.PRISON, 0, 0);
		assertNotNull(prison);
		Traduzione.Via via = Traduzione.verso(CityRepository.get(), prison.blockX(), prison.blockZ());
		assertNotNull(via, "no way to walk to the prison");
		double[] first = via.punti().getFirst(), last = via.punti().getLast();
		double whole = via.da(first[0], first[1])[1];
		System.out.printf(java.util.Locale.ROOT, "traduzione: cancello %.1f,%.1f, furgone %.1f,%.1f yaw %.0f, %d punti, %.0f metri%n", last[0], last[1], via.x(), via.z(), via.yaw(), via.punti().size(), whole);
		assertTrue(Math.hypot(last[0] - prison.blockX(), last[1] - prison.blockZ()) < 170, "a gate of the prison");
		assertTrue(whole > 40 && whole < 95, "metres to walk: " + whole);
		// the van is near where one gets off, and looks towards the gate
		assertTrue(Math.hypot(via.x() - first[0], via.z() - first[1]) < 14, "the van is not there");
		assertTrue((last[0] - via.x()) * via.hx() + (last[1] - via.z()) * via.hz() > 0, "the van looks away");
		// along the way what is left only gets less, and one is never far from it
		double left = Double.MAX_VALUE;
		for (double[] p : via.punti()) {
			double[] d = via.da(p[0], p[1]);
			assertEquals(0, d[0], 1e-6);
			assertTrue(d[1] <= left + 1e-6);
			left = d[1];
		}
		assertTrue(via.da(first[0] + 40, first[1] + 40)[0] > Traduzione.STACCA || via.da(first[0] - 40, first[1] + 40)[0] > Traduzione.STACCA, "who strays is noticed");
	}
}
