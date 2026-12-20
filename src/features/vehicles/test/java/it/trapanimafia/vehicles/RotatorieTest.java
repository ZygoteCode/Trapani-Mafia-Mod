package it.trapanimafia.vehicles;

import it.trapanimafia.world.CityRepository;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The roundabouts (phase 19 [UL-15]): found on the map, small and closed; who is about to enter, who is on the ring. */
class RotatorieTest {
	@Test
	void foundOnTheMap() {
		List<Rotatorie.Anello> rings = Rotatorie.find(CityRepository.get().data());
		assertTrue(rings.size() >= 5, "the roundabouts of the town: " + rings.size());
		for (Rotatorie.Anello a : rings) {
			assertTrue(a.radius() > 3 && a.radius() * 2 <= Rotatorie.LARGEST, "a small ring: " + a);
		}
	}

	@Test
	void enteringAndOnTheRing() {
		Rotatorie.Anello a = new Rotatorie.Anello(0, 0, 10, 0);
		assertTrue(Rotatorie.entering(a, 0, 15, 0, -1), "five blocks before it, heading for it");
		assertFalse(Rotatorie.entering(a, 0, 15, 0, 1), "going away from it");
		assertFalse(Rotatorie.entering(a, 0, 30, 0, -1), "still far");
		assertFalse(Rotatorie.entering(a, 0, 10, 0, -1), "already on the ring");
		assertTrue(Rotatorie.on(a, 10, 0));
		assertFalse(Rotatorie.on(a, 0, 0), "the island in the middle is not the ring");
		assertFalse(Rotatorie.on(a, 15, 0));
	}
}
