package it.trapanimafia.civic;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Allerte;
import it.trapanimafia.world.gen.CityHash;

import java.util.List;

/**
 * The street lights that fail (phase 19 [UL-33]); pure. A lamp post goes out about once in a hundred and sixty days, always on the same days for the
 * same post; the electricians come two days later, the day after when somebody has told the Comune. Once a cycle, on a summer evening, a quarter has a
 * blackout of three to five hours, the heat and the air conditioners: always the same quarter for the same cycle.
 */
final class GuastiLuci {
	static final int ONE_IN = 160, REPAIR = 2, REPAIR_TOLD = 1, BLACKOUT_DAY = 14, BLACKOUT_FROM = 19;
	static final List<String> QUARTERS = List.of("CENTRO", "SAN_PIETRO", "BORGO", "LUNGOMARE", "CAPPUCCINELLI", "ANNUNZIATA", "SANT_ALBERTO", "FONTANELLE_SUD",
			"FONTANELLE_MILO", "VILLA_ROSINA", "XITTA", "CONTRADE");

	private GuastiLuci() {
	}

	/** Whether a lamp post (its position as a long) goes out on a day. */
	static boolean fails(long lamp, long day) {
		return Math.floorMod(CityHash.mix(lamp * 31 ^ day * 0x5DEECE66DL), (long) ONE_IN) == 0;
	}

	/** The day the electricians mend a lamp post gone out on a day: two days later, or the day after it was told to the Comune. */
	static long repairDay(long failed, long told) {
		long plain = failed + REPAIR;
		return told == Long.MIN_VALUE ? plain : Math.min(plain, Math.max(failed, told) + REPAIR_TOLD);
	}

	/** The quarter in the dark on a day, or null: one a cycle, on a summer evening. */
	static String blackout(long day) {
		if (CityCalendar.cycleDay(day) != BLACKOUT_DAY) {
			return null;
		}
		return QUARTERS.get((int) Math.floorMod(CityHash.mix(Math.floorDiv(day, CityCalendar.CYCLE) * 0xB1ACL + 3), (long) QUARTERS.size()));
	}

	/**
	 * The short one of the days of great heat, when everybody has the air conditioner on (phase 32 [AD-3]): a quarter, three hot days in five, for about an hour; null on the others.
	 */
	static String breve(long day) {
		Allerte.Allerta a = Allerte.di(day);
		if (a.motivo() != Allerte.Motivo.CALDO || !a.almeno(Allerte.Livello.GIALLA) || Math.floorMod(CityHash.mix(day * 0x3D1L + 5), 100L) >= 60) {
			return null;
		}
		return QUARTERS.get((int) Math.floorMod(CityHash.mix(day * 0xC0DL + 7), (long) QUARTERS.size()));
	}

	/** From which hour to which the short one lasts. */
	static double[] breveOre(long day) {
		double from = 13.5 + Math.floorMod(CityHash.mix(day * 0x77L + 1), 600L) / 100.0;
		return new double[] {from, from + 0.9 + Math.floorMod(CityHash.mix(day * 0x79L + 2), 70L) / 100.0};
	}

	/** The quarter without light at an hour of a day, or null. */
	static String buio(long day, double hour) {
		String long_ = blackout(day);
		if (long_ != null && hour >= BLACKOUT_FROM && hour < BLACKOUT_FROM + blackoutHours(day)) {
			return long_;
		}
		if (hour < 13.5 || hour > 21.5) {
			return null;
		}
		double[] h = breveOre(day);
		return hour >= h[0] && hour < h[1] ? breve(day) : null;
	}

	/** How many hours the blackout of a day lasts: three to five, from seven in the evening. */
	static int blackoutHours(long day) {
		return 3 + (int) Math.floorMod(CityHash.mix(day * 0x51L + 9), 3L);
	}

	/** Whether a quarter is in the dark at an hour of a day. */
	static boolean dark(String quarter, long day, double hour) {
		String q = blackout(day);
		return q != null && q.equals(quarter) && hour >= BLACKOUT_FROM && hour < BLACKOUT_FROM + blackoutHours(day);
	}
}
