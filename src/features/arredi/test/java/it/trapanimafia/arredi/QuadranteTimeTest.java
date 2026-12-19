package it.trapanimafia.arredi;

import it.trapanimafia.core.CityCalendar;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The hands of the dials of the monuments (TF-19) at known times of the world, which starts at six in the morning. */
class QuadranteTimeTest {
	private static final double SOON = 1e-6;

	@Test
	void theHoursGoRoundTwiceADay() {
		assertEquals(180, QuadranteTime.ORE.hand(0), SOON, "six in the morning");
		assertEquals(0, QuadranteTime.ORE.hand(6000), SOON, "noon");
		assertEquals(0, QuadranteTime.ORE.hand(18000), SOON, "midnight");
		assertEquals(90, QuadranteTime.ORE.hand(9000), SOON, "three in the afternoon");
		assertEquals(97.5, QuadranteTime.ORE.hand(9250), SOON, "a quarter past three: the hand has moved on");
		assertEquals(90, QuadranteTime.ORE.minuteHand(9250), SOON);
		assertTrue(Double.isNaN(QuadranteTime.SOLE.minuteHand(9250)), "the dial of 1596 has one hand");
	}

	@Test
	void theSunGoesRoundOnceWithNoonAtTheTop() {
		assertEquals(0, QuadranteTime.SOLE.hand(6000), SOON);
		assertEquals(270, QuadranteTime.SOLE.hand(0), SOON, "it rises on the left");
		assertEquals(90, QuadranteTime.SOLE.hand(12000), SOON, "and sets on the right");
		assertEquals(180, QuadranteTime.SOLE.hand(18000), SOON);
	}

	@Test
	void theDateIsTheDayOfTheCityAndChangesAtMidnight() {
		assertEquals(360.0 / 31, QuadranteTime.DATA.hand(0), SOON, "the first day on the first mark");
		assertEquals(QuadranteTime.DATA.hand(0), QuadranteTime.DATA.hand(17999), SOON);
		assertEquals(2 * 360.0 / 31, QuadranteTime.DATA.hand(18000), SOON, "the second day from midnight on");
		assertEquals(QuadranteTime.DATA.hand(0), QuadranteTime.DATA.hand(24000L * CityCalendar.CYCLE), SOON, "the cycle starts again");
	}

	@Test
	void theMoonIsTheOneInTheSky() {
		assertEquals(0, QuadranteTime.phase(13000), "full the first night");
		assertEquals(4, QuadranteTime.phase(24000 * 4 + 13000), "new the fifth");
		assertEquals(0, QuadranteTime.phase(24000 * 8));
		assertEquals(180, QuadranteTime.LUNA.hand(24000 * 4), SOON);
	}
}
