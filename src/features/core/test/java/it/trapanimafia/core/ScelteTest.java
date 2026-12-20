package it.trapanimafia.core;

import org.junit.jupiter.api.Test;

import java.security.SecureRandom;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The tokens of the quick choices: good once, for that player only, for a while, for the options there are. */
class ScelteTest {
	@Test
	void aTokenIsGoodOnceForItsPlayerForAWhile() {
		Scelte.Registro r = new Scelte.Registro(new SecureRandom(new byte[] {1, 2, 3}));
		UUID me = UUID.randomUUID(), other = UUID.randomUUID();
		String t = r.put(me, 2, 100, 6000);
		assertEquals(-1, r.take(t, other, 0, 200), "not somebody else's");
		assertEquals(0, r.take(t, me, 0, 200), "somebody else trying it does not spoil it for its player");
		String u = r.put(me, 2, 100, 6000);
		assertEquals(1, r.take(u, me, 1, 200));
		assertEquals(-1, r.take(u, me, 1, 210), "once only");
		String late = r.put(me, 2, 100, 50);
		assertEquals(-1, r.take(late, me, 0, 200), "gone after its time");
		String wrong = r.put(me, 2, 100, 6000);
		assertEquals(-1, r.take(wrong, me, 5, 200), "an option that is not there");
		assertEquals(-1, r.take("nonesiste", me, 0, 200));
	}

	@Test
	void tokensAreManyAndDifferent() {
		Scelte.Registro r = new Scelte.Registro(new SecureRandom());
		Set<String> seen = new HashSet<>();
		for (int k = 0; k < 2000; k++) {
			String t = r.put(UUID.randomUUID(), 2, k, 1_000_000);
			assertEquals(10, t.length());
			assertTrue(seen.add(t), "a token twice");
		}
		r.put(UUID.randomUUID(), 2, 2_000_000, 10);
		assertEquals(1, r.size(), "the old ones are thrown away");
	}
}
