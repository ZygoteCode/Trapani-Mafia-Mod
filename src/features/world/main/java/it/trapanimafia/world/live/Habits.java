package it.trapanimafia.world.live;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.CityWeather;
import it.trapanimafia.core.CityWeather.Wind;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.gen.interior.Use;

/**
 * How a family lives behind its windows (NC-15, NC-16): when they get up and go to bed, when the kitchen is lit and when the
 * television, when the shutters come down and the washing goes out. Every dwelling of the town has a family of some kind, always the
 * same; only some of them are in the census, and those are looked at one by one (LotLife). Pure functions of the family, the day
 * and the hour, so everybody sees the same town.
 */
public final class Habits {
	/** The kinds of family, and how many in a hundred. */
	public enum Family {
		/** Nobody lives there: the children are in the north, the house waits for August. */
		EMPTY(12), ELDERLY(21), FAMILY(38), DAWN(8), YOUNG(13), FISHERS(3), NIGHT(5);

		final int share;

		Family(int share) {
			this.share = share;
		}
	}

	private static final Family[] KINDS = Family.values();
	/** From when one needs a lamp, and until when. */
	private static final double DUSK = 17.8, DAYBREAK = 6.4;

	private Habits() {
	}

	/** The family of a dwelling; near the fishing harbour there are more of those who go out at three in the morning. */
	public static Family family(long seed, boolean harbour) {
		int roll = (int) Math.floorMod(CityHash.mix(seed ^ 0x51A7L), 100L);
		if (harbour && roll >= 33 && roll < 45) {
			return Family.FISHERS;
		}
		for (Family f : KINDS) {
			roll -= f.share;
			if (roll < 0) {
				return f;
			}
		}
		return Family.FAMILY;
	}

	/** A number between -1 and 1 that belongs to a family, for one of its habits. */
	private static double own(long seed, int what) {
		return Math.floorMod(CityHash.mix(seed * 31 + what * 0x9E3779B9L), 2001L) / 1000.0 - 1;
	}

	/** Whether something that comes and goes is happening: in each stretch of {@code hours} of a day, {@code share} times in a hundred. */
	private static boolean now(long seed, int what, long day, double hour, double hours, int share) {
		long slot = (long) Math.floor((day * 24 + hour + own(seed, what) * hours) / hours);
		return Math.floorMod(CityHash.mix(seed ^ slot * 0xC2B2AE3D27D4EB4FL ^ what * 131L), 100L) < share;
	}

	// ------------------------------------------------------------------ the day

	/** When they get up on a day. */
	static double wake(Family f, long seed, long day) {
		boolean rest = CityCalendar.weekday(day) == 6 || CityCalendar.holiday(day);
		double at = switch (f) {
			case ELDERLY -> 6.1;
			case FAMILY -> rest ? 8.2 : 6.8;
			case DAWN -> rest ? 6.5 : 4.3;
			case YOUNG -> rest ? 10.2 : 8.2;
			case FISHERS -> rest ? 6.0 : 3.5;
			case NIGHT -> 10.5;
			case EMPTY -> 30;
		};
		return at + own(seed, 1) * 0.5 + own(seed ^ day * 7919, 2) * 0.2;
	}

	/** When they go to bed, over 24 when it is after midnight; later on a Saturday and on the evening of a feast. */
	static double bed(Family f, long seed, long day) {
		boolean late = CityCalendar.weekday(day) == 5 || CityCalendar.cycleDay(day) == CityCalendar.FESTA_DAY || CityCalendar.cycleDay(day) == CityCalendar.MISTERI_DAY;
		double at = switch (f) {
			case ELDERLY -> 22.1;
			case FAMILY -> 23.0;
			case DAWN -> 21.6;
			case YOUNG -> 24.7;
			case FISHERS -> 21.2;
			case NIGHT -> 28.3;
			case EMPTY -> -10;
		};
		return at + (late && f != Family.DAWN && f != Family.FISHERS ? 0.9 : 0) + own(seed, 3) * 0.6 + own(seed ^ day * 104729, 4) * 0.25;
	}

	public static boolean awake(Family f, long seed, long day, double hour) {
		return hour >= wake(f, seed, day) && hour < bed(f, seed, day) || hour + 24 < bed(f, seed, day - 1);
	}

	/** Whether somebody is at home, among those who are awake: in the evening nearly everybody, except on a Saturday. */
	static boolean home(Family f, long seed, long day, double hour) {
		if (f == Family.EMPTY) {
			return false;
		}
		if (f == Family.FISHERS && hour >= 4.2 && hour < 12 && CityCalendar.weekday(day) != 6) {
			return false;
		}
		if (hour >= 20.5 && CityCalendar.weekday(day) == 5 && (f == Family.YOUNG || f == Family.FAMILY || f == Family.NIGHT)) {
			return !now(seed, 5, day, 12, 24, f == Family.FAMILY ? 30 : 60); // the pizza, the Corso
		}
		return hour >= 19 || hour < 8 || !now(seed, 6, day, hour, 3, f == Family.ELDERLY ? 25 : 55);
	}

	public static boolean dark(double hour) {
		return hour >= DUSK || hour < DAYBREAK;
	}

	// ------------------------------------------------------------------ what one sees from the street

	/**
	 * Whether the lamp of a room is on.
	 *
	 * @param blind whether the room has no window: there one needs a lamp by day too
	 * @param room  its number, so that the bathrooms of a house do not light up together
	 * @param home  whether somebody is at home and awake, for a family of the census; null to go by the habits
	 */
	public static boolean lamp(Family f, long seed, Use use, boolean blind, int room, long day, double hour, Boolean home) {
		if (f == Family.EMPTY && home == null) {
			return false;
		}
		boolean up = home != null ? home : awake(f, seed, day, hour) && home(f, seed, day, hour);
		if (!up) {
			return false;
		}
		double wake = wake(f, seed, day), bed = bed(f, seed, day), h = hour < 6 && hour < wake ? hour + 24 : hour;
		if (hour < 6 && hour < wake) {
			bed = bed(f, seed, day - 1);
		}
		boolean dark = dark(hour), morning = hour >= wake && hour < wake + 0.8, night = h >= bed - 0.7 && h < bed;
		long own = seed * 61 + room;
		return switch (use) {
			case LIVING, LIVING_KITCHEN, STUDIO -> dark && !night && (!morning || use != Use.LIVING) && now(own, 11, day, hour, 0.8, f == Family.ELDERLY ? 70 : 86);
			case DINING -> dark && h >= 19.6 && h < 21.8 && now(own, 12, day, 20, 24, 70);
			case KITCHEN -> dark ? morning || h >= 18.9 + own(seed, 7) * 0.5 && h < 21.4 + own(seed, 8) * 0.6 || now(own, 13, day, hour, 0.4, 12) : blind && now(own, 13, day, hour, 0.5, 35);
			case BEDROOM -> dark && (morning && hour < wake + 0.45 || night && h < bed - 0.2 || now(own, 14, day, hour, 0.35, 10));
			case CHILDREN -> dark && (hour >= wake + 0.15 && hour < wake + 0.8 || h >= 18.2 && h < 21.4 + own(seed, 9) * 0.4 && now(own, 15, day, hour, 1.1, 68));
			case STUDY -> dark && !night && now(own, 16, day, hour, 1.3, 38);
			case BATH -> (dark || blind) && (hour >= wake + 0.1 && hour < wake + 0.5 || h >= bed - 0.65 && h < bed - 0.3 || now(own, 17, day, hour, 0.2, 13));
			case CORRIDOR -> (dark || blind) && now(own, 18, day, hour, 0.6, dark ? 42 : 14);
			case CLOSET -> now(own, 19, day, hour, 0.1, 3);
			default -> true;
		};
	}

	/** Whether the television is on: after dinner in most houses, at lunch and in the late afternoon where the old people live. */
	public static boolean television(Family f, long seed, long day, double hour, Boolean home) {
		if (f == Family.EMPTY && home == null || !(home != null ? home : awake(f, seed, day, hour) && home(f, seed, day, hour))) {
			return false;
		}
		double bed = bed(f, seed, hour < 5 ? day - 1 : day), h = hour < 5 ? hour + 24 : hour;
		if (h >= 19.9 && h < bed - 0.2) {
			return now(seed, 21, day, 20, 24, 78);
		}
		return f == Family.ELDERLY && (hour >= 12.9 && hour < 15 || hour >= 17.2) && now(seed, 22, day, hour, 2, 60);
	}

	/** Whether the little lamp by a bed is on: one reads a page before sleeping. */
	public static boolean bedside(Family f, long seed, int room, long day, double hour, Boolean home) {
		if (f == Family.EMPTY) {
			return false;
		}
		double bed = bed(f, seed, hour < 5.5 ? day - 1 : day) + own(seed * 61 + room, 23) * 0.2, h = hour < 5.5 ? hour + 24 : hour;
		return h >= bed - 0.25 && h < bed + 0.3 && now(seed * 61 + room, 24, day, 12, 24, 65) && (home == null || home);
	}

	/**
	 * Whether the shutters of a window are open.
	 *
	 * @param usually how they are by day: there are windows nobody has opened for years
	 */
	public static boolean shutters(Family f, long seed, Use use, int window, boolean usually, long day, double hour) {
		if (!usually || f == Family.EMPTY) {
			return false;
		}
		Wind wind = CityWeather.of(day);
		if (wind == Wind.SCIROCCO && hour >= 11.5 && hour < 18.2 || wind == Wind.MAESTRALE && Math.floorMod(CityHash.mix(seed + window), 10L) < 4) {
			return wind == Wind.SCIROCCO && Math.floorMod(CityHash.mix(seed + window), 10L) == 0;
		}
		double wake = wake(f, seed, day) + 0.15 + own(seed + window, 31) * 0.2, bed = bed(f, seed, day) + own(seed + window, 32) * 0.15;
		boolean sleeping = use == Use.BEDROOM || use == Use.CHILDREN;
		if (hour < wake) {
			// since last night: those who leave them open sleep with the air
			return hour + 24 < bed(f, seed, day - 1) - 0.4 || !sleeping && Math.floorMod(CityHash.mix(seed * 3 + window), 10L) < 4;
		}
		return hour < bed - (sleeping ? 0.5 : 0.1) || !sleeping && Math.floorMod(CityHash.mix(seed * 3 + window), 10L) < 4;
	}

	/** Whether the washing is out: in the hours of the sun, every family on its days, never when it rains or the maestrale blows. */
	public static boolean washing(long seed, long day, double hour, boolean rain) {
		return !rain && CityWeather.of(day) != Wind.MAESTRALE && hour >= 8.4 + own(seed, 41) * 0.8 && hour < 18.1 + own(seed, 42) * 0.8
				&& Math.floorMod(CityHash.mix(seed ^ day * 6151), 10L) < 6;
	}
}
