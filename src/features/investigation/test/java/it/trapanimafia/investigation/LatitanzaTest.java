package it.trapanimafia.investigation;

import com.mojang.serialization.JsonOps;
import it.trapanimafia.world.CityRepository;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The imaginary fugitive: three helpers to find, the farmhouse, the 41-bis. */
class LatitanzaTest {
	@Test
	void threeHelpersThenTheFarmhouse() {
		Latitanza.Data d = new Latitanza.Data("GERLANDO", 50, List.of("a", "b", "c"), List.of(), List.of(), Long.MIN_VALUE);
		assertTrue(d.onTheRun());
		assertFalse(d.found());
		d = d.knows("a").knows("a").knows("x").knows("b");
		assertEquals(List.of("a", "b"), d.known(), "the same helper once, and only the true ones");
		assertFalse(d.found());
		d = d.knows("c");
		assertFalse(d.found(), "known is not enough: the threads have to be cut");
		assertEquals(d, d.cuts("x"), "nobody we know");
		d = d.cuts("a").cuts("a").cuts("b");
		assertFalse(d.found());
		d = d.cuts("c");
		assertTrue(d.found());
		Latitanza.Data caught = d.caughtOn(61);
		assertFalse(caught.onTheRun());
		assertEquals(List.of("GERLANDO"), caught.detained(), "under the 41-bis: gone from the game");
		var json = Latitanza.Data.CODEC.encodeStart(JsonOps.INSTANCE, caught).getOrThrow();
		assertEquals(caught, Latitanza.Data.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
	}

	@Test
	void theFarmhouseIsInTheFields() {
		assertNotNull(CityRepository.get(), "city data");
		var at = Latitanza.farmhouse();
		assertNotNull(at, "a farmhouse in the largest field");
		assertTrue(Math.hypot(at.x, at.z) > 1500, "far from the town: " + at);
	}
}
