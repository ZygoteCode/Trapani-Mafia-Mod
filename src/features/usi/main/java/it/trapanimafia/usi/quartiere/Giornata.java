package it.trapanimafia.usi.quartiere;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.world.gen.CityHash;

/** The day of who keeps a shop (phase 22 [CO-47]): twenty-five minutes before opening they sweep before the door, on Monday and Thursday they carry in the goods, now and then they stand in the doorway, and when the shutter is down they count the till. Pure. */
public enum Giornata {
	/** Not to be seen: not there yet, behind the counter, gone home. */
	DENTRO, SPAZZA, CONSEGNA, SULLA_PORTA, CASSA;

	static final double PRIMA = 25 / 60.0, DOPO = 20 / 60.0;

	/**
	 * @param hours when the shop is open that day, pairs from-to
	 * @param seed  what makes this one different from the one next door
	 */
	public static Giornata di(double[] hours, long day, double hour, long seed) {
		if (hours.length == 0) {
			return DENTRO;
		}
		if (hour >= hours[0] - PRIMA && hour < hours[0]) {
			return SPAZZA;
		}
		double close = hours[hours.length - 1];
		if (hour >= close && hour < close + DOPO) {
			return CASSA;
		}
		boolean open = false;
		for (int k = 0; k + 1 < hours.length; k += 2) {
			open |= hour >= hours[k] && hour < hours[k + 1];
		}
		if (!open) {
			return DENTRO;
		}
		int w = CityCalendar.weekday(day);
		if ((w == 0 || w == 3) && hour >= hours[0] + 0.5 && hour < hours[0] + 0.95) {
			return CONSEGNA;
		}
		return Math.floorMod(CityHash.mix(seed ^ day * 31 + (long) Math.floor(hour * 3)), 5L) == 0 ? SULLA_PORTA : DENTRO;
	}
}
