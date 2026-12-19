package it.trapanimafia.civic;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Fear lasts up to three days, less where the street is bolder. */
class PauraTest {
	@Test
	void fearLastsLessWhereTheStreetIsBold() {
		assertEquals(3, Paura.waitDays(0, false), "alone and afraid");
		assertEquals(2, Paura.waitDays(12, false), "the radio laughs at the bosses");
		assertEquals(2, Paura.waitDays(0, true), "the shop is in the committee");
		assertEquals(1, Paura.waitDays(20, true), "both");
	}
}
