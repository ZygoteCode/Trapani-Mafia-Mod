package it.trapanimafia.vehicles;

import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Who finds the road closed ([NC2-16]): never for ever, never through it. */
class ManovraTest {
	private static Map<Manovra.Fa, Integer> guida(Manovra m, int ticks, boolean shut, boolean taken, boolean clear, boolean side) {
		Map<Manovra.Fa, Integer> out = new EnumMap<>(Manovra.Fa.class);
		int stalled = 0;
		for (int t = 0; t < ticks; t++) {
			Manovra.Fa f = m.passo(shut, stalled, clear, side);
			stalled = taken && f == Manovra.Fa.AVANTI ? stalled + 1 : 0;
			out.merge(f, 1, Integer::sum);
			if (f == Manovra.Fa.GIRA) {
				break;
			}
		}
		return out;
	}

	@Test
	void beforeALandslide() {
		Manovra m = new Manovra();
		Map<Manovra.Fa, Integer> did = guida(m, 1_000, true, false, true, true);
		assertEquals(1, did.get(Manovra.Fa.GIRA), "it turns round");
		assertTrue(did.get(Manovra.Fa.INDIETRO) > 30 && did.get(Manovra.Fa.FERMO) >= Manovra.GUARDA, did.toString());
		assertFalse(did.containsKey(Manovra.Fa.AVANTI), "and never goes on");
		assertFalse(m.inCorso());
	}

	@Test
	void behindWhatDoesNotMove() {
		Map<Manovra.Fa, Integer> free = guida(new Manovra(), 300, false, true, true, true);
		assertTrue(free.getOrDefault(Manovra.Fa.SCAVALCA, 0) >= 1 && !free.containsKey(Manovra.Fa.GIRA), "it gets by: " + free);
		Map<Manovra.Fa, Integer> blind = guida(new Manovra(), 3_000, false, true, true, false);
		assertEquals(1, blind.get(Manovra.Fa.GIRA), "in a blind lane it gives up at last: " + blind);
		// with somebody behind, it does not drive into them
		Map<Manovra.Fa, Integer> queue = guida(new Manovra(), 3_000, true, false, false, false);
		assertFalse(queue.containsKey(Manovra.Fa.INDIETRO));
		assertEquals(1, queue.get(Manovra.Fa.GIRA));
	}

	@Test
	void onAFreeRoadNothingHappens() {
		assertEquals(Map.of(Manovra.Fa.AVANTI, 2_000), guida(new Manovra(), 2_000, false, false, true, true));
	}
}
