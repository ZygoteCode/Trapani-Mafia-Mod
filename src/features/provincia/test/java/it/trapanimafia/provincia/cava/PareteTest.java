package it.trapanimafia.provincia.cava;

import it.trapanimafia.provincia.cava.Parete.Taglio;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The face of the marble (phase 20 [PV-23]): always the same for a number, always with something to gain for who looks, never a fortune. */
class PareteTest {
	@Test
	void thereIsAlwaysSomethingToGain() {
		long low = Long.MAX_VALUE, high = 0, sum = 0;
		int blind = 0;
		for (int s = 0; s < 120; s++) {
			Parete p = new Parete(s * 977L + 3);
			assertEquals(p.peli().size(), new Parete(s * 977L + 3).peli().size());
			List<Taglio> best = p.migliori();
			assertTrue(!best.isEmpty() && Parete.validi(best) && best.stream().noneMatch(p::crepato), "what an old hand draws is whole");
			long pay = Parete.GIORNATA + best.stream().mapToLong(p::valore).sum();
			low = Math.min(low, pay);
			high = Math.max(high, pay);
			sum += pay;
			// who draws three large blocks without looking
			for (Taglio t : List.of(new Taglio(0, 0, 44, 30), new Taglio(44, 0, 44, 30), new Taglio(84, 32, 44, 30))) {
				blind += p.crepato(t) ? 1 : 0;
			}
		}
		System.out.printf("parete: la giornata migliore da %d a %d, in media %d; alla cieca %d blocchi su 360 si rompono%n", low, high, sum / 120, blind);
		assertTrue(low >= 3_000 && high <= 8_000 && sum / 120 > 4_500, low + ".." + high);
		assertTrue(blind > 180, "without water one breaks more than half of them: " + blind);
	}

	@Test
	void whatMayBeCut() {
		assertTrue(Parete.validi(List.of(new Taglio(0, 0, 16, 12), new Taglio(16, 0, 16, 12))), "side by side");
		assertFalse(Parete.validi(List.of()));
		assertFalse(Parete.validi(List.of(new Taglio(0, 0, 16, 12), new Taglio(15, 0, 16, 12))), "one in the other");
		assertFalse(Parete.validi(List.of(new Taglio(0, 0, 60, 12))), "too long for the wire");
		assertFalse(Parete.validi(List.of(new Taglio(120, 0, 16, 12))), "past the edge");
		assertFalse(Parete.validi(List.of(new Taglio(0, 0, 16, 12), new Taglio(20, 0, 16, 12), new Taglio(40, 0, 16, 12), new Taglio(60, 0, 16, 12))), "more than the day has time for");
		Parete p = new Parete(5);
		double[] a = p.peli().getFirst().get(4);
		Taglio over = new Taglio((int) Math.clamp(a[0] - 10, 0, Parete.LARGA - 20), (int) Math.clamp(a[1] - 8, 0, Parete.ALTA - 16), 20, 16);
		assertTrue(p.crepato(over) && p.valore(over) < 20 * 16, "a block across a crack is worth little");
	}
}
