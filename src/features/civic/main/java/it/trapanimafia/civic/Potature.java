package it.trapanimafia.civic;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.NameDays;
import it.trapanimafia.world.gen.CityHash;

import java.util.ArrayList;
import java.util.List;

/**
 * The pruning of the trees of the streets (phase 19 [UL-35]); pure. In winter — the days of the cycle that fall from December to February — the crew of
 * the public gardens prunes the trees of each street on a day of its own, always the same for the same street; a third of the leaves of a crown goes,
 * always the same leaves; twelve days later the crown is full again.
 */
final class Potature {
	static final int REGROW = 12, THIN = 3;
	/** The days of the cycle in winter. */
	static final List<Integer> WINTER = new ArrayList<>();

	static {
		for (int c = 0; c < CityCalendar.CYCLE; c++) {
			int d = NameDays.dayOfYear(c);
			if (d >= 334 || d < 59) {
				WINTER.add(c);
			}
		}
	}

	private Potature() {
	}

	static boolean winter(long day) {
		return WINTER.contains(CityCalendar.cycleDay(day));
	}

	/** The day of the cycle the trees of a street are pruned. */
	static int dayOf(String street) {
		return WINTER.get((int) Math.floorMod(CityHash.mix(street.hashCode() * 0x7F4AL + 5), (long) WINTER.size()));
	}

	/** Whether the trees of a street are pruned on a day. */
	static boolean today(String street, long day) {
		return winter(day) && CityCalendar.cycleDay(day) == dayOf(street);
	}

	/** Whether a leaf of a crown (its position as a long) goes with the pruning. */
	static boolean thin(long leaf) {
		return Math.floorMod(CityHash.mix(leaf * 17 + 3), (long) THIN) == 0;
	}

	/** Whether a crown pruned on a day is full again on another. */
	static boolean regrown(long pruned, long day) {
		return day - pruned >= REGROW;
	}
}
