package it.trapanimafia.vehicles;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The tow truck one sees coming: its parts follow each other in order, it passes the car on the left and comes back into its way before stopping. */
class SoccorsoTest {
	@Test
	void thePartsInOrder() {
		long[] plan = Soccorso.plan();
		assertEquals(5, plan.length);
		for (int k = 1; k < plan.length; k++) {
			assertTrue(plan[k] > plan[k - 1], "in order: " + k);
		}
		assertEquals(Soccorso.BED, plan[1] - plan[0], "the bed goes down");
		assertEquals(Soccorso.WINCH, plan[2] - plan[1], "the winch");
		assertTrue(plan[4] < 1200, "all in a minute of the town or so: " + plan[4]);
	}

	@Test
	void passingTheCar() {
		assertEquals(0, Soccorso.aside(0), 1e-9, "on its way at the start");
		assertEquals(Soccorso.PASS, Soccorso.aside(Soccorso.PASSING), 1e-9, "beside the car, on the left");
		assertTrue(Soccorso.aside(Soccorso.FROM) > Soccorso.PASS * 0.8, "still out when level with the car");
		assertEquals(0, Soccorso.aside(Soccorso.FROM + Soccorso.AHEAD), 1e-9, "back in its way where it stops: no jump");
		assertEquals(Soccorso.aside(Soccorso.PASSING - 4), Soccorso.aside(Soccorso.PASSING + 4), 1e-9, "out and back the same way");
		double last = 0;
		for (double d = Soccorso.PASSING - Soccorso.HALF; d <= Soccorso.PASSING; d += 0.5) {
			assertTrue(Soccorso.aside(d) >= last - 1e-12, "out smoothly");
			last = Soccorso.aside(d);
		}
	}
}
