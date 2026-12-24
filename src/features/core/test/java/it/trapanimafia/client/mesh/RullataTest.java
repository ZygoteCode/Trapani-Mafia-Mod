package it.trapanimafia.client.mesh;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The wheels roll as much as the road that goes by, and turn where the vehicle turns (phase 15 [NC3-213]). */
class RullataTest {
	@Test
	void itRollsAsMuchAsItGoes() {
		Rullata r = new Rullata();
		// south is where a yaw of nothing looks
		for (int t = 0; t <= 20; t++) {
			r.avanza(t, 100, 50 + t * 0.4, 0, 2.5f);
		}
		assertEquals(8, r.strada(1), 1e-6);
		assertEquals(7.8, r.strada(0.5f), 1e-6);
		assertEquals(0, r.sterzata(1), 1e-6);
		for (int t = 21; t <= 30; t++) {
			r.avanza(t, 100, 58 - (t - 20) * 0.1, 0, 2.5f); // it backs
		}
		assertEquals(7, r.strada(1), 1e-6);
	}

	@Test
	void itSteersWhereItTurns() {
		Rullata right = new Rullata(), left = new Rullata(), back = new Rullata();
		double x = 0, z = 0, bx = 0, bz = 0;
		for (int t = 0; t <= 60; t++) {
			float yaw = t * 3;
			double a = Math.toRadians(yaw);
			x -= Math.sin(a) * 0.3;
			z += Math.cos(a) * 0.3;
			right.avanza(t, x, z, yaw, 2.5f);
			left.avanza(t, -x, z, -yaw, 2.5f);
			bx += Math.sin(a) * 0.3;
			bz -= Math.cos(a) * 0.3;
			back.avanza(t, bx, bz, yaw, 2.5f); // backwards the same bend is made with the wheels the other way
		}
		assertTrue(right.sterzata(1) > 0.3, "" + right.sterzata(1));
		assertEquals(-right.sterzata(1), left.sterzata(1), 1e-4);
		assertTrue(back.sterzata(1) < -0.3, "" + back.sterzata(1));
		assertTrue(right.piega(1) > 0.05 && left.piega(1) < -0.05);
	}

	/** What is put somewhere else has not driven there. */
	@Test
	void aJumpIsNotAWay() {
		Rullata r = new Rullata();
		r.avanza(0, 0, 0, 0, 2);
		r.avanza(1, 0, 0.5, 0, 2);
		r.avanza(2, 300, 300, 90, 2);
		assertEquals(0, r.strada(1), 1e-9);
		assertEquals(0, r.sterzata(1), 1e-9);
	}
}
