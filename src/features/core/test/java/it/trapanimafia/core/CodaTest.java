package it.trapanimafia.core;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Who has called and waits for a vehicle [NC2-20]. */
class CodaTest {
	@Test
	void theGraveOnesThenTheNearest() {
		Coda<String> c = new Coda<>(1);
		assertTrue(c.chiama("primo", 0, 500, 0), "the only one is served at once");
		assertFalse(c.chiama("lontano", 0, 900, 10));
		assertFalse(c.chiama("vicino", 0, 100, 20));
		assertFalse(c.chiama("grave", 2, 2_000, 30));
		assertEquals(List.of("grave", "vicino", "lontano"), c.fila(40));
		assertEquals(0, c.davanti("grave", 40));
		assertEquals(2, c.davanti("lontano", 40));
		assertEquals(-1, c.davanti("primo", 40));
		assertTrue(c.avanza(50).isEmpty(), "a vehicle that has set off is not taken away, not even for a grave one");
		c.libera("primo");
		assertEquals(List.of("grave"), c.avanza(60));
		// after half a minute who has waited longest goes before who is near
		assertEquals("lontano", c.fila(10 + Coda.EQUA).getFirst());
		c.libera("vicino"); // who hangs up is out of it
		assertEquals(List.of("lontano"), c.fila(70));
		assertTrue(c.chiama("grave", 2, 0, 80), "who has one already does not call another");
		assertEquals(1, c.quanti());
	}

	/** However many call, and however grave, nobody waits for ever. */
	@Test
	void nobodyIsLeftBehind() {
		SplittableRandom rng = new SplittableRandom(20);
		for (int round = 0; round < 40; round++) {
			Coda<Integer> c = new Coda<>(2);
			Map<Integer, Long> called = new HashMap<>(), done = new HashMap<>();
			int next = 0;
			long worst = 0;
			List<Integer> plain = new ArrayList<>();
			for (long now = 0; now < 60_000; now += 20) {
				if (rng.nextInt(17) == 0) { // about one every seventeen seconds, for vehicles that take twenty-five
					int grave = rng.nextInt(4) == 0 ? 0 : 2; // most of them grave: the others must come too
					if (c.chiama(next, grave, rng.nextInt(3_000), now)) {
						done.put(next, now);
					}
					called.put(next, now);
					if (grave == 0) {
						plain.add(next);
					}
					next++;
				}
				for (int out : c.fuoriDa(500, now)) {
					c.libera(out);
				}
				for (int who : c.avanza(now)) {
					done.put(who, now);
				}
			}
			for (int k = 0; k < next - 12; k++) {
				assertTrue(done.containsKey(k), "never served: " + k);
				worst = Math.max(worst, done.get(k) - called.get(k));
			}
			assertFalse(plain.isEmpty());
			assertTrue(worst < 5_000, "somebody has waited " + worst / 20 + " seconds");
		}
	}
}
