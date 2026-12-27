package it.trapanimafia.quotidiano;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Nobody becomes a friend by doing the same thing twenty times in a day (phase 32). */
class VitaTest {
	private static int giornata(int each, int times) {
		int had = 0;
		for (int k = 0; k < times; k++) {
			had += Vita.conta(had, each);
		}
		return had;
	}

	@Test
	void somebodyLikesYouSoMuchInADay() {
		assertEquals(2, giornata(2, 1));
		assertEquals(Vita.AL_GIORNO, giornata(1, 40));
		assertEquals(Vita.AL_GIORNO, giornata(4, 9));
		assertEquals(12, giornata(12, 5)); // a promise kept: whole, once
		assertEquals(0, Vita.conta(12, 3));
		assertEquals(-2, Vita.conta(6, -2)); // to be disliked there is no limit
	}
}
