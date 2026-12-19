package it.trapanimafia.world.live.treno;

import it.trapanimafia.world.CityRepository;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The trains to Marsala: on the rails of the map, never two on the one track, crossing at Paceco, standing at the platforms. */
class TreniTest {
	@BeforeAll
	static void load() {
		assertNotNull(CityRepository.get());
	}

	@Test
	void theLineIsTheOneOfTheMap() {
		assertTrue(Ferrovia.LENGTH > 10_000 && Ferrovia.LENGTH < 12_000, "length " + Ferrovia.LENGTH);
		double[] paceco = Ferrovia.at(Ferrovia.PACECO);
		assertTrue(Math.hypot(paceco[0] - 3234.7, paceco[1] - 3006.7) < 30, "Paceco is at " + paceco[0] + ", " + paceco[1]);
		double[] trapani = Ferrovia.at(Ferrovia.TRAPANI);
		assertTrue(Math.hypot(trapani[0] - 600, trapani[1] - 65) < 120, "Trapani is at " + trapani[0] + ", " + trapani[1]);
		// the rails go up and down gently
		for (double s = 0; s < Treni.FAR + 60; s += 2) { // as far as the trains go
			assertTrue(Math.abs(Ferrovia.railY(s + 2) - Ferrovia.railY(s)) < 0.5, "a step at " + s);
		}
	}

	@Test
	void neverTwoOnTheOneTrack() {
		long day = 40;
		int most = 0;
		for (double clock = day * 24000.0 - 6000; clock < day * 24000.0 + 18000; clock += 20) {
			List<Treni.Treno> all = Treni.at(clock);
			most = Math.max(most, all.size());
			for (int a = 0; a < all.size(); a++) {
				for (int b = a + 1; b < all.size(); b++) {
					Treni.Treno x = all.get(a), y = all.get(b);
					double apart = Math.abs(x.middle() - y.middle());
					boolean paceco = Math.abs(x.middle() - Treni.PACECO) < 170 && Math.abs(y.middle() - Treni.PACECO) < 170 && x.out() != y.out(); // the two tracks of Paceco
					assertTrue(apart > Treni.LONG + 10 || paceco, "two trains meet at " + (int) x.middle() + " and " + (int) y.middle() + ", at " + clock);
				}
			}
		}
		assertTrue(most >= 2, "trains on the line at once: " + most);
		System.out.printf("treni: %d corse al giorno, Trapani-Paceco in %.1f ore, un giro ogni %.1f ore%n", Treni.runs(), Treni.HALF / 1000, Treni.PERIOD / 1000);
	}

	@Test
	void aTrainNeverJumps() {
		long day = 41;
		for (long run : new long[] {day * 16, day * 16 + 8 + 1}) {
			Treni.Treno before = null;
			for (double clock = day * 24000.0 - 6000; clock < day * 24000.0 + 18000; clock++) {
				Treni.Treno t = Treni.run(run, clock);
				if (t != null && before != null) {
					assertTrue(Math.abs(t.middle() - before.middle()) <= Treni.TOP + 1e-6, "run " + run + " jumps at " + clock);
				}
				before = t;
			}
		}
		Treni.Treno standing = Treni.run(day * 16, Treni.leaves(day, 0) - 100);
		assertNotNull(standing);
		assertTrue(Treni.standing(standing));
		assertEquals(Treni.TRAPANI, standing.middle(), 1e-9);
	}
}
