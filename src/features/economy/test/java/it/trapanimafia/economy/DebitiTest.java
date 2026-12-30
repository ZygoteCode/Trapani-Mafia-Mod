package it.trapanimafia.economy;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DebitiTest {
	/** Never more than there is, never more than is owed; and what is left is what was not taken [NC3-350]. */
	@Test
	void oneGivesBackWhatOneHas() {
		assertEquals(300, Debiti.parte(300, 5_000));
		assertEquals(120, Debiti.parte(300, 120));
		assertEquals(0, Debiti.parte(300, 0));
		assertEquals(0, Debiti.parte(0, 500));
		long owed = 1_000, taken = 0;
		for (long pocket : new long[] {0, 250, 0, 900, 700}) {
			long now = Debiti.parte(owed, pocket);
			owed -= now;
			taken += now;
		}
		assertEquals(0, owed);
		assertEquals(1_000, taken);
	}
}
