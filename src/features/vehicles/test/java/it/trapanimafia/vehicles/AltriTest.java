package it.trapanimafia.vehicles;

import it.trapanimafia.core.Coda;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The others who take the taxis [NC2-20]. */
class AltriTest {
	/** Who calls a taxi waits at the worst hour, but not for long; at dawn hardly ever. */
	@Test
	void oneWaitsButNotForLong() {
		double[] waited = new double[2];
		int[] queued = new int[2];
		long worst = 0;
		int tries = 200;
		for (int kind = 0; kind < 2; kind++) {
			double hour = kind == 0 ? 19 : 4;
			boolean strike = kind == 0;
			for (int n = 0; n < tries; n++) {
				Coda<UUID> queue = new Coda<>(3);
				Altri others = new Altri(3, 1_100);
				long now = 1_000L * n + 13;
				for (long t = now - 4_000 - n * 37 % 2_200; t < now; t += 20) { // the town has lived before one calls
					others.vivono(queue, t, 40, hour, strike);
					queue.avanza(t);
				}
				UUID me = new UUID(1, n);
				long since = now;
				boolean at = queue.chiama(me, 0, 600, now);
				queued[kind] += at ? 0 : 1;
				while (!at && now - since < 6_000) {
					now += 20;
					others.vivono(queue, now, 40, hour, strike);
					queue.avanza(now);
					at = queue.servito(me);
				}
				assertTrue(at, "nobody comes at " + hour);
				waited[kind] += now - since;
				worst = Math.max(worst, now - since);
			}
		}
		System.out.println("  taxi: alle 19 di un giorno di sciopero aspettano " + queued[0] * 100 / tries + " su 100, in media " + Math.round(waited[0] / tries / 20) + " s, al massimo " + worst / 20 + " s; alle 4 aspettano " + queued[1] * 100 / tries + " su 100");
		assertTrue(queued[0] > tries / 3, "" + queued[0]);
		assertEquals(0, queued[1]);
		assertTrue(worst < 60 * 20 && waited[0] / tries > 100, worst / 20 + " seconds");
	}

	@Test
	void theHours() {
		for (long day = 0; day < 14; day++) {
			for (double h = 0; h < 24; h += 0.5) {
				int calm = Altri.decimi(day, h, false, false);
				assertTrue(calm >= 0 && calm <= 7, day + " " + h + " " + calm);
				assertTrue(Altri.decimi(day, h, true, true) >= calm && Altri.decimi(day, h, true, true) <= 10);
			}
		}
		assertFalse(Altri.decimi(4, 23, false, false) <= Altri.decimi(1, 23, false, false), "Friday night is another thing");
	}
}
