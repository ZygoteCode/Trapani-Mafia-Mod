package it.trapanimafia.vehicles;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Damage and breakdowns: a knock only when one runs into something at speed, a weak engine that smokes and stalls, the garage that asks for what is broken. */
class DanniTest {
	@Test
	void aKnockOnlyRunningIntoSomethingAtSpeed() {
		float max = VehicleType.UTILITARIA.maxSpeed();
		assertEquals(0, Danni.knock(max * 0.3, 0, max), "slow: nothing");
		assertEquals(0, Danni.knock(max * 0.9, max * 0.8, max), "braking by oneself: nothing");
		int soft = Danni.knock(max * 0.6, 0, max), hard = Danni.knock(max, 0, max);
		assertTrue(soft >= 8 && hard <= 40 && hard > soft, soft + " / " + hard);
		// three hard knocks and the car is down
		int state = 100;
		for (int k = 0; k < 3; k++) {
			state = Math.max(0, state - hard);
		}
		assertTrue(state < Danni.WEAK, "three hard knocks leave it weak: " + state);
	}

	@Test
	void aWeakEngineSmokesStallsAndGoesSlower() {
		assertEquals(0, Danni.smoke(100));
		assertEquals(0, Danni.smoke(Danni.SMOKES));
		assertTrue(Danni.smoke(10) > 0 && Danni.smoke(10) < Danni.smoke(50), "the worse, the more often");
		assertEquals(1f, Danni.pace(80));
		assertEquals(0f, Danni.pace(0), "broken down: it does not go");
		assertTrue(Danni.pace(10) < Danni.pace(30) && Danni.pace(30) < 1f);
		int stalls = 0;
		for (int t = 0; t < 9000; t++) {
			stalls += Danni.stalls(20, t, 5) ? 1 : 0;
			assertTrue(!Danni.stalls(80, t, 5), "a sound engine never stalls");
		}
		assertEquals(10, stalls, "about once in forty-five seconds");
	}

	@Test
	void theGarageAsksForWhatIsBroken() {
		assertEquals(0, Danni.repair(100));
		assertEquals(100 * Danni.POINT, Danni.repair(0));
		assertEquals(40 * Danni.POINT, Danni.repair(60));
	}
}
