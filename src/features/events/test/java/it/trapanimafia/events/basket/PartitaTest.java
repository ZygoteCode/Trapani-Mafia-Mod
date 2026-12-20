package it.trapanimafia.events.basket;

import it.trapanimafia.core.CityCalendar;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The Sunday match: the score of a real match with the winner the Gazzetta tells, everybody on the floor and at a human pace, the ball where it should be. */
class PartitaTest {
	private static long sunday(int k) {
		long found = -1;
		int n = 0;
		for (long d = 0; d < 4000; d++) {
			if (Partita.played(d) && n++ == k) {
				found = d;
				break;
			}
		}
		return found;
	}

	@Test
	void theScoreIsThatOfARealMatchAndEndsAsTheGazzettaSays() {
		int wins = 0;
		for (int k = 0; k < 30; k++) {
			long day = sunday(k);
			int[] end = Partita.finale(day);
			assertTrue(end[0] >= 55 && end[0] <= 95 && end[1] >= 40 && end[1] <= 110, java.util.Arrays.toString(end));
			assertEquals(Partita.won(day), end[0] > end[1], "the winner of the board is the one of the news");
			wins += Partita.won(day) ? 1 : 0;
			int[] before = {0, 0};
			for (double t = -100; t <= Partita.TICKS + 50; t += 3) {
				Partita.Momento m = Partita.at(day, t);
				assertTrue(m.home() >= before[0] && m.away() >= before[1], "the score never goes down");
				before = new int[] {m.home(), m.away()};
				assertTrue(m.quarter() >= 1 && m.quarter() <= Partita.QUARTERS);
			}
			assertArrayEquals(end, before, "the board at the end is the final score");
		}
		assertTrue(wins > 8 && wins < 26, "the team wins about half: " + wins);
	}

	@Test
	void everybodyStaysOnTheFloorAtAHumanPace() {
		long day = sunday(3);
		Partita.Momento last = null;
		double fastest = 0;
		for (double t = -20; t < Partita.TICKS + 20; t += 1) {
			Partita.Momento m = Partita.at(day, t);
			for (int k = 0; k < Partita.PLAYERS; k++) {
				Partita.Persona p = m.people()[k];
				assertTrue(Math.abs(p.x()) <= Partita.HALF + 1 && Math.abs(p.z()) <= Partita.WIDTH + 1.5, "off the floor: " + k + " " + p);
				if (last != null) {
					double step = Math.hypot(p.x() - last.people()[k].x(), p.z() - last.people()[k].z());
					fastest = Math.max(fastest, step);
				}
			}
			Partita.Palla b = m.ball();
			assertTrue(b.y() >= 0 && b.y() <= Partita.RING_Y + 3, "the ball too high or under the floor: " + b);
			assertTrue(Math.abs(b.x()) <= Partita.HALF + 1 && Math.abs(b.z()) <= Partita.WIDTH + 1.5, "the ball off the floor: " + b);
			last = m;
		}
		System.out.printf("il più veloce: %.2f blocchi a tick%n", fastest);
		assertTrue(fastest < 1.0, "nobody runs faster than a block a tick: " + fastest);
	}

	@Test
	void theBallIsInTheHandsOfWhoHasItAndFliesToTheRing() {
		long day = sunday(5);
		int shots = 0, inHands = 0;
		for (int p = 0; p < Partita.POSSESSIONS; p++) {
			double t0 = p * Partita.POSSESSION;
			Partita.Momento dribble = Partita.at(day, t0 + Partita.POSSESSION * 0.3);
			Partita.Persona carrier = dribble.people()[Partita.team(p) * 5 + Partita.carrier(day, p)];
			assertEquals(Partita.Atto.PALLEGGIO, carrier.act());
			assertTrue(!dribble.ball().free() && Math.hypot(dribble.ball().x() - carrier.x(), dribble.ball().z() - carrier.z()) < 0.01, "the ball with who dribbles");
			inHands++;
			Partita.Momento atRing = Partita.at(day, t0 + Partita.POSSESSION * (Partita.RINGED - 0.001));
			assertTrue(atRing.ball().free() && Math.abs(Math.abs(atRing.ball().x()) - Partita.RING) < 1.2, "the shot reaches the ring: " + atRing.ball());
			Partita.Persona shooter = Partita.at(day, t0 + Partita.POSSESSION * (Partita.SHOT + 0.02)).people()[Partita.team(p) * 5 + Partita.shooter(day, p)];
			assertEquals(Partita.Atto.TIRO, shooter.act());
			shots++;
		}
		assertEquals(Partita.POSSESSIONS, shots);
		assertTrue(CityCalendar.weekday(day) == 6);
		assertEquals(Partita.POSSESSIONS, inHands);
	}

	@Test
	void everyDayEndsEvenTheFirst() {
		// a day whose hash is nothing must not hang the match
		for (long day = 0; day < 40; day++) {
			int[] end = Partita.finale(day);
			Partita.Momento m = Partita.at(day, Partita.TICKS + 10);
			org.junit.jupiter.api.Assertions.assertArrayEquals(end, new int[] {m.home(), m.away()});
		}
	}
}
