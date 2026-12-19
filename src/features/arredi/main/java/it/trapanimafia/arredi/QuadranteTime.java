package it.trapanimafia.arredi;

import it.trapanimafia.core.CityCalendar;

/**
 * What the dials of the monuments tell (TF-19), from the time of the world alone. The angles are degrees clockwise from
 * the top, as one reads them from the street.
 */
public enum QuadranteTime {
	/** Palazzo Senatorio, on the right: the hours and the minutes. */
	ORE,
	/** Palazzo Senatorio, on the left: the day of the month, on thirty-one marks. */
	DATA,
	/** Torre dell'Orologio, above: the sun goes round once a day, noon at the top. */
	SOLE,
	/** Torre dell'Orologio, below: the age of the moon, on twenty-nine marks, and its face in the round hole. */
	LUNA;

	/** Minutes since midnight: the world starts at six in the morning. */
	static double minutes(double time) {
		double ticks = (time + 6000) % 24000;
		return (ticks < 0 ? ticks + 24000 : ticks) * 60 / 1000;
	}

	/** The days go from midnight to midnight, as everywhere in the city. */
	static long day(double time) {
		return (long) Math.floor((time + 6000) / 24000);
	}

	/** The angle of the main hand. */
	public double hand(double time) {
		return switch (this) {
			case ORE -> minutes(time) / 720 % 1 * 360;
			case DATA -> (CityCalendar.cycleDay(day(time)) + 1) * 360.0 / 31;
			case SOLE -> (minutes(time) / 1440 + 0.5) % 1 * 360;
			case LUNA -> phase(time) * 360 / 8.0;
		};
	}

	/** The angle of the hand of the minutes; NaN where there is none. */
	public double minuteHand(double time) {
		return this == ORE ? minutes(time) / 60 % 1 * 360 : Double.NaN;
	}

	/** The phase of the moon of the game, 0 full to 7, the one the sky shows that night. */
	public static int phase(double time) {
		return (int) Math.floorMod((long) Math.floor(time / 24000), 8L);
	}
}
