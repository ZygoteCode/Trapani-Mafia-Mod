package it.trapanimafia.events;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.world.CityRepository;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The regatta on its day of the cycle, never with the maestrale, watched from a real quay. */
class RegataTest {
	@Test
	void onItsDayFromARealQuay() {
		int held = 0;
		for (int cycle = 0; cycle < 20; cycle++) {
			long day = (long) cycle * CityCalendar.CYCLE + Regata.DAY;
			held += Regata.held(day) ? 1 : 0;
			assertFalse(Regata.held(day + 1), "only on its day");
		}
		assertTrue(held > 0, "held in some cycles");
		assertNotNull(CityRepository.get().streetMidpoint(Regata.QUAY), "the quay on the map");
	}

	@Test
	void theCourseIsOutAtSeaAndTheRaceIsFair() {
		CityRepository.Loaded city = CityRepository.get();
		int[] quay = city.streetMidpoint(Regata.QUAY);
		it.trapanimafia.events.regata.Corsa.Percorso p = it.trapanimafia.events.regata.Corsa.percorso(city.data().landMask(), quay[0], quay[1]);
		if (p == null) {
			var land = city.data().landMask();
			for (int[] w : new int[][] {{0, -1}, {0, 1}, {1, 0}, {-1, 0}, {1, -1}, {-1, -1}}) {
				StringBuilder row = new StringBuilder();
				for (int k = 0; k <= 160; k += 4) {
					row.append(land.isLand(quay[0] + w[0] * k, quay[1] + w[1] * k) ? '#' : '~');
				}
				System.out.println("molo " + quay[0] + "," + quay[1] + " verso " + w[0] + "," + w[1] + ": " + row);
			}
		}
		assertNotNull(p, "a course before the quay");
		double[] near = p.at(p.length() / 2, 0), far = p.at(p.length() / 2, it.trapanimafia.events.regata.Corsa.LANES - 1);
		System.out.printf("percorso: dal molo %d,%d al centro della prima corsia %.0f,%.0f (%.0f blocchi), verso %.2f,%.2f%n", quay[0], quay[1], near[0], near[1],
				Math.hypot(near[0] - quay[0], near[1] - quay[1]), p.dx(), p.dz());
		assertTrue(Math.hypot(near[0] - quay[0], near[1] - quay[1]) < Math.hypot(far[0] - quay[0], far[1] - quay[1]), "the first lane is the nearest to the quay");
		for (int lane = 0; lane < it.trapanimafia.events.regata.Corsa.LANES; lane++) {
			for (double along = 0; along <= p.length() + it.trapanimafia.events.regata.Corsa.RUN_OUT; along += 2) {
				double[] at = p.at(along, lane);
				assertFalse(city.data().landMask().isLand((int) Math.floor(at[0]), (int) Math.floor(at[1])), "a lane on land at " + along);
			}
		}
		int[] wins = new int[it.trapanimafia.events.regata.Corsa.LANES];
		for (long day = Regata.DAY; day < Regata.DAY + CityCalendar.CYCLE * 40L; day += CityCalendar.CYCLE) {
			assertEquals(4, new java.util.HashSet<>(it.trapanimafia.events.regata.Corsa.crews(day)).size(), "four quarters");
			assertEquals(it.trapanimafia.events.regata.Corsa.crews(day), it.trapanimafia.events.regata.Corsa.crews(day), "the same crews all day");
			for (int lane = 0; lane < it.trapanimafia.events.regata.Corsa.LANES; lane++) {
				double before = 0;
				for (double t = 0; t < 2000; t += 5) {
					double a = it.trapanimafia.events.regata.Corsa.along(day, lane, t);
					assertTrue(a >= before - 1e-9, "a boat going back");
					before = a;
				}
				assertEquals(0, it.trapanimafia.events.regata.Corsa.along(day, lane, -40), "still before the start");
				double finish = it.trapanimafia.events.regata.Corsa.finish(day, lane);
				assertTrue(finish > 1000 && finish < (it.trapanimafia.events.regata.Corsa.END - it.trapanimafia.events.regata.Corsa.START) * 1000 - 100,
						"everybody arrives before the regatta is put away: " + finish);
				assertEquals(it.trapanimafia.events.regata.Corsa.Atto.FERMO, it.trapanimafia.events.regata.Corsa.act(day, lane, -10));
				assertEquals(it.trapanimafia.events.regata.Corsa.Atto.VOGA, it.trapanimafia.events.regata.Corsa.act(day, lane, 200));
				assertEquals(lane == it.trapanimafia.events.regata.Corsa.winner(day) ? it.trapanimafia.events.regata.Corsa.Atto.FESTA : it.trapanimafia.events.regata.Corsa.Atto.FERMO,
						it.trapanimafia.events.regata.Corsa.act(day, lane, finish + 20));
			}
			wins[it.trapanimafia.events.regata.Corsa.winner(day)]++;
		}
		System.out.println("vittorie per corsia in 40 regate: " + java.util.Arrays.toString(wins));
		for (int w : wins) {
			assertTrue(w > 0, "every lane can win: " + java.util.Arrays.toString(wins));
		}
	}
}
