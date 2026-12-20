package it.trapanimafia.events.industria;

/**
 * The industrial zone of Via Culcasi (phase 19 [UL-30]): its warehouses for rent through the regional agency of the industrial areas (the IRSAP, a real
 * institution, named as such; the firms are invented), the rent by the square metre, the deposit, the cut of the special economic zone (ZES) for who
 * starts there, and what each activity makes in a day: the depot of the logistics, the joinery, the workshop, the cold store. Closed on Sundays. Figures of
 * the game, to be checked. Pure.
 */
public final class ZonaIndustriale {
	/** An activity one may put in a warehouse: its key and how many times the rent it makes on a working day. */
	public enum Attivita {
		DEPOSITO(1.35), FALEGNAMERIA(1.5), OFFICINA(1.55), FRIGORIFERO(1.65);

		public final double yield;

		Attivita(double yield) {
			this.yield = yield;
		}

		public String key() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	/** The rent of a square metre a day (cents); the deposit in days of rent; the cut of the ZES and for how many days; the smallest warehouse. */
	public static final double RATE = 4.5;
	public static final int DEPOSIT_DAYS = 5, ZES_DAYS = 14, MIN_AREA = 250;
	public static final double ZES_CUT = 0.2;

	private ZonaIndustriale() {
	}

	/** The rent of a warehouse a day, without the cut, rounded to the euro; at least ten euros. */
	public static long rent(int areaM2) {
		return Math.max(1_000, Math.round(areaM2 * RATE / 100.0) * 100);
	}

	/** The rent of a day of the lease: a fifth less in the first fourteen days, the special economic zone. */
	public static long rent(int areaM2, long since, long day) {
		long full = rent(areaM2);
		return day - since < ZES_DAYS ? Math.round(full * (1 - ZES_CUT) / 100.0) * 100 : full;
	}

	public static long deposit(int areaM2) {
		return rent(areaM2) * DEPOSIT_DAYS;
	}

	/** What an activity makes in a day in a warehouse: so many times the full rent on working days, nothing on Sundays. {@code weekday} 0 is Monday. */
	public static long income(Attivita a, int areaM2, int weekday) {
		return weekday == 6 ? 0 : Math.round(rent(areaM2) * a.yield / 100.0) * 100;
	}

	/** What is left in a week of six working days and a Sunday, the full rent paid every day. */
	public static long week(Attivita a, int areaM2) {
		long made = 0;
		for (int w = 0; w < 7; w++) {
			made += income(a, areaM2, w) - rent(areaM2);
		}
		return made;
	}

	/** Whether a building is big enough to be a warehouse for rent. */
	public static boolean warehouse(int areaM2) {
		return areaM2 >= MIN_AREA;
	}
}
