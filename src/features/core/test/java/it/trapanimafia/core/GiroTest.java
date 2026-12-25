package it.trapanimafia.core;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

/** The round without repeats (phase 16 [NC3-348]). */
class GiroTest {
	@Test
	void everybodyOnceAndNeverTwiceInARow() {
		for (int count = 2; count < 12; count++) {
			for (long seed = 0; seed < 60; seed++) {
				int last = -1;
				for (int round = -3; round < 12; round++) {
					Set<Integer> seen = new HashSet<>();
					for (int k = 0; k < count; k++) {
						int now = Giro.di(seed, (long) round * count + k, count);
						assertNotEquals(last, now, "twice in a row: " + count + " " + seed);
						seen.add(now);
						last = now;
					}
					assertEquals(count, seen.size(), "all of them, in a round");
				}
			}
		}
		assertEquals(0, Giro.di(5, 77, 1));
	}
}
