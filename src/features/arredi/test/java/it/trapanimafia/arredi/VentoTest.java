package it.trapanimafia.arredi;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The wind that turns the mills of the salt pans: never a jump, strong in the day and weak at night, every day its own. */
class VentoTest {
	@Test
	void theWindNeverJumps() {
		double before = Vento.strength(0, 0);
		for (int t = 20; t < 24000 * 40; t += 20) {
			double now = Vento.strength(t, 0);
			assertTrue(now >= 0 && now <= 1 && Math.abs(now - before) < 0.02, "at " + t + ": " + before + " then " + now);
			before = now;
		}
	}

	@Test
	void theSailsTurnInTheDayAndRestInTheStillNights() {
		int turning = 0, still = 0, days = 60;
		double least = 1, most = 0;
		for (int d = 0; d < days; d++) {
			double noon = Vento.strength(d * 24000L + 7000, 0), midnight = Vento.strength(d * 24000L + 18000, 0);
			assertTrue(noon > midnight, "day " + d + ": " + noon + " at noon, " + midnight + " at night");
			turning += Vento.sails(d * 24000L + 7000, 0) > 0 ? 1 : 0;
			still += Vento.sails(d * 24000L + 18000, 0) == 0 ? 1 : 0;
			least = Math.min(least, noon);
			most = Math.max(most, noon);
		}
		assertEquals(days, turning, "days the mills work");
		assertTrue(still > 2 && still < days / 2, "nights without wind: " + still);
		assertTrue(least < 0.35 && most > 0.85, "from a breath to a maestrale: " + least + " to " + most);
	}

	@Test
	void aMillIsASlowMachine() {
		for (int t = 0; t < 24000 * 30; t += 100) {
			double turns = Vento.sails(t, 1) * 1200 / 360;
			assertTrue(turns <= Vento.FULL_SPEED + 1e-9, "turns a minute: " + turns);
		}
		assertTrue(Vento.strength(7000, 1) > Vento.strength(7000, 0), "the rain comes with the wind");
	}

	/** The days the fishing fleet stays in port are the days the mills go fastest. */
	@Test
	void theMaestraleIsTheStrongest() {
		double calm = 0, maestrale = 1;
		for (int d = 1; d < 200; d++) {
			double noon = Vento.strength(d * 24000L + 6000, 0);
			switch (it.trapanimafia.core.CityWeather.of(d)) {
				case CALMO -> calm = Math.max(calm, noon);
				case MAESTRALE -> maestrale = Math.min(maestrale, noon);
				default -> {
				}
			}
		}
		assertTrue(maestrale > calm, "the weakest maestrale " + maestrale + ", the strongest of the calm days " + calm);
	}
}
