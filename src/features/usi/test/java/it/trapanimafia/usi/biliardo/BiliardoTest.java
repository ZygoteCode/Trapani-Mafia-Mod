package it.trapanimafia.usi.biliardo;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The billiards of the club: the balls stay on the cloth and stop, the points are those of the five pins, and the same shot always runs the same way. */
class BiliardoTest {
	private static final double L = Biliardo.LONG, W = Biliardo.WIDE, R = Biliardo.R;

	@Test
	void theSameShotRunsTheSameWay() {
		Random random = new Random(5);
		double[] balls = Biliardo.start();
		double longest = 0;
		for (int k = 0; k < 400; k++) {
			double angle = random.nextDouble() * Math.PI * 2, power = random.nextDouble();
			double[] time = {0};
			Biliardo.Esito a = Biliardo.play(balls, k % 2, angle, power, (t, p, down) -> {
				time[0] = t;
				for (int b = 0; b < 3; b++) {
					assertTrue(p[b * 2] > -0.01 && p[b * 2] < L + 0.01 && p[b * 2 + 1] > -0.01 && p[b * 2 + 1] < W + 0.01, "a ball off the table");
				}
			}), b = Biliardo.play(balls, k % 2, angle, power, null);
			assertArrayEquals(a.balls(), b.balls(), 0.0);
			assertEquals(a.down(), b.down());
			assertTrue(a.mine() >= 0 && a.theirs() >= 0 && a.mine() <= 12 + 7 && a.theirs() <= 14);
			for (int i = 0; i < 3; i++) {
				for (int j = i + 1; j < 3; j++) {
					assertTrue(Math.hypot(a.balls()[i * 2] - a.balls()[j * 2], a.balls()[i * 2 + 1] - a.balls()[j * 2 + 1]) > 2 * R - 0.004, "two balls in the same place");
				}
			}
			longest = Math.max(longest, time[0]);
			balls = a.balls();
		}
		System.out.println("biliardo: the longest shot rolls for " + longest + " seconds");
		assertTrue(longest > 4 && longest < 16, "the balls stop: " + longest);
	}

	@Test
	void theRulesOfTheFivePins() {
		// the other's ball just before the pins, mine behind it: straight into the cross
		double[] line = {0.4, W / 2, 1.1, W / 2, L - 0.2, 0.2};
		Biliardo.Esito pins = Biliardo.play(line, 0, 0, 0.45, null);
		assertTrue((pins.down() & 1) == 1 && pins.mine() >= 6 && pins.theirs() == 0 || pins.theirs() > 0 && pins.mine() > 0, "the other's ball knocks down the middle ones: " + pins);
		// nothing hit: a foul, two points to the other
		Biliardo.Esito miss = Biliardo.play(line, 0, Math.PI, 0.08, null);
		assertEquals("fallo", miss.event());
		assertEquals(0, miss.mine());
		assertEquals(2, miss.theirs());
		// the red ball first: a foul
		Biliardo.Esito red = Biliardo.play(new double[] {0.4, 0.3, L - 0.3, W - 0.2, 0.9, 0.3}, 0, 0, 0.2, null);
		assertEquals("fallo", red.event());
		// the other's ball, then the red one: a carom
		double[] three = {0.3, 0.25, 0.8, 0.25 + R * 1.2, 0.8 + 0.5, 0.25 - 0.36};
		three[5] = 0.25 - 0.24;
		boolean carom = false;
		for (double a = -0.05; a < 0.09 && !carom; a += 0.002) {
			Biliardo.Esito e = Biliardo.play(three, 0, a, 0.5, null);
			carom = e.event().equals("carambola") && e.mine() >= 3;
		}
		assertTrue(carom, "one of those shots makes a carom");
	}

	@Test
	void whoKnowsHowToPlayWins() {
		Random random = new Random(11);
		int wins = 0, games = 24, shots = 0;
		long begin = System.nanoTime();
		for (int g = 0; g < games; g++) {
			double[] balls = Biliardo.start();
			int[] points = {0, 0};
			int who = g % 2;
			while (points[0] < Biliardo.GAME && points[1] < Biliardo.GAME) {
				double[] shot = Biliardo.think(balls, who, who == 0 ? 0.9 : 0.1, random);
				Biliardo.Esito e = Biliardo.play(balls, who, shot[0], shot[1], null);
				points[who] += e.mine();
				points[1 - who] += e.theirs();
				balls = e.balls();
				who = 1 - who;
				shots++;
				assertTrue(shots < 4000, "a game that never ends");
			}
			wins += points[0] > points[1] ? 1 : 0;
		}
		System.out.printf("biliardo: who plays well wins %d of %d games, %d shots a game, %.1f ms to think%n", wins, games, shots / games, (System.nanoTime() - begin) / 1e6 / shots);
		assertTrue(wins >= games * 0.7, wins + " of " + games);
	}
}
