package it.trapanimafia.civic;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.NameDays;
import it.trapanimafia.world.gen.CityHash;

/**
 * The potholes of the streets (phase 19 [UL-20]); pure. Every cycle some streets get one, more after the rains (from November to March): always the same
 * street, the same point of it and the same day for the same cycle. The crew comes with the hot asphalt from two days to three weeks later, two days
 * after somebody has told the Comune, and the patch stays darker.
 */
final class BucheStradali {
	/** One street in so many gets a pothole in a cycle, in the dry months and after the rains; how many days at least and at most until the patch. */
	static final int DRY = 40, WET = 14, LEAST = 2, MOST = 21, TOLD = 2;

	private BucheStradali() {
	}

	/** Whether a day is in the months after the rains. */
	static boolean wet(long day) {
		int d = NameDays.dayOfYear(CityCalendar.cycleDay(day));
		return d >= 305 || d < 90;
	}

	/** Whether a street (its index) gets a pothole in the cycle of a day. */
	static boolean has(int road, long day) {
		long cycle = Math.floorDiv(day, CityCalendar.CYCLE);
		return Math.floorMod(CityHash.mix(road * 0x9E37L ^ cycle * 0x51ED27L), (long) (wet(day) ? WET : DRY)) == 0;
	}

	/** The day of its cycle the pothole of a street opens. */
	static long opens(int road, long day) {
		long cycle = Math.floorDiv(day, CityCalendar.CYCLE);
		return cycle * CityCalendar.CYCLE + Math.floorMod(CityHash.mix(road * 31L + cycle), (long) CityCalendar.CYCLE);
	}

	/** How far along the street it is, from a tenth to nine tenths of its line. */
	static double along(int road, long day) {
		return 0.1 + 0.8 * Math.floorMod(CityHash.mix(road * 131L + Math.floorDiv(day, CityCalendar.CYCLE) * 7L), 1000L) / 1000.0;
	}

	/** The day the patch comes: two days to three weeks after, or two days after it was told, whichever is first. */
	static long patched(int road, long opened, long told) {
		long wait = LEAST + Math.floorMod(CityHash.mix(road * 977L + opened), (long) (MOST - LEAST + 1));
		long plain = opened + wait;
		return told == Long.MIN_VALUE ? plain : Math.min(plain, Math.max(opened, told) + TOLD);
	}
}
