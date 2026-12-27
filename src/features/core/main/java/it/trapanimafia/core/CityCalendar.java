package it.trapanimafia.core;

/**
 * The compressed city calendar shared by the features: a cycle of 28 game days with the fixed days of the city
 * (see docs/EVENTS.md).
 */
public final class CityCalendar {
	public static final int CYCLE = 28;
	/**
	 * 21 March, Giornata della memoria e dell'impegno in ricordo delle vittime innocenti delle mafie (law 20/2017):
	 * a silent march, no jobs from the organisations.
	 */
	public static final int MEMORIA_DAY = 4;
	/** Good Friday: the Processione dei Misteri. */
	public static final int MISTERI_DAY = 7;
	/** Easter, two days after the Misteri have left. */
	public static final int EASTER_DAY = 9;
	/** San Francesco di Paola, "Santu Patri", the patron of who goes to sea: the third Sunday of Easter, down to the port. */
	public static final int SANTU_PATRI_DAY = 11;
	/** Sant'Alberto (7 August), patron of Trapani: a holiday, the day before the feast of the Madonna in this calendar. */
	public static final int SANT_ALBERTO_DAY = 16;
	/** The feast of the Madonna di Trapani. */
	public static final int FESTA_DAY = 17;
	/** The days of the rest of the year in the cycle (phase 11): Carnival in February, a Friday of Lent with its «scinnuta», San Giuseppe on the 19th of March, the Dead on the 2nd of November. */
	public static final int CARNEVALE_DAY = 1, SCINNUTA_DAY = 2, SAN_GIUSEPPE_DAY = 3, MORTI_DAY = 23;

	/** Santa Barbara, the 4th of December, patron of the fire brigade and of who goes to sea (phase 26 [VF-43]); the Saturday of June on which the fire brigade opens its doors [VF-44]. */
	public static final int SANTA_BARBARA_DAY = 25, PORTE_APERTE_DAY = 12;

	/** The feast of a day as the people live it, by its name: carnevale, scinnuta, san_giuseppe, morti, natale, or empty. */
	public static String festa(long day) {
		int cycle = cycleDay(day);
		return cycle == CARNEVALE_DAY ? "carnevale" : cycle == SCINNUTA_DAY ? "scinnuta" : cycle == SAN_GIUSEPPE_DAY ? "san_giuseppe" : cycle == MORTI_DAY ? "morti"
				: DailyEvents.christmas(day) ? "natale" : "";
	}

	/** Which day it is now, once somebody has said it. */
	private static volatile long corrente = Long.MIN_VALUE;

	private CityCalendar() {
	}

	/** Says which day it is now: the server every two seconds, a screen when it is told. */
	public static void corrente(long day) {
		corrente = day;
	}

	/**
	 * Whether a day is now, or right before or after it. With a real calendar (HolyWeek, SanSilvestro) every day of the game is what today is, but those to come are not: whoever looks for the next working day on a real Easter would look for
	 * ever. While nobody has said which day it is, every day is now.
	 */
	static boolean adesso(long day) {
		long now = corrente;
		return now == Long.MIN_VALUE || Math.abs(day - now) <= 1;
	}

	/** Hour of day (0-24) from the overworld clock (tick 0 = 06:00). */
	/** An hour of the day as a clock says it: 8.5 is «08:30». */
	public static String clock(double hour) {
		int minutes = (int) Math.floor(Math.floorMod((long) Math.floor(hour * 60), 1440L));
		return String.format(java.util.Locale.ROOT, "%02d:%02d", minutes / 60, minutes % 60);
	}

	public static double hour(long clockTime) {
		return ((Math.floorMod(clockTime, 24000L) / 1000.0) + 6.0) % 24.0;
	}

	/** The day of the city from the overworld clock: it begins at midnight. */
	public static long day(long clockTime) {
		return Math.floorDiv(clockTime + 6000L, 24000L);
	}

	/** 0 = Monday ... 6 = Sunday. */
	public static int weekday(long day) {
		return (int) Math.floorMod(day, 7L);
	}

	/** The day of the cycle, 0 to 27; with the real calendar of Holy Week the day of the Misteri comes when it comes (HolyWeek). */
	public static int cycleDay(long day) {
		return HolyWeek.cycleDay(day);
	}

	/** A holiday of the town (the patron saint, the first of January; Easter, with the real calendar): offices closed, people live it like a Sunday. */
	public static boolean holiday(long day) {
		return cycleDay(day) == SANT_ALBERTO_DAY || HolyWeek.of(day) == HolyWeek.Phase.EASTER || SanSilvestro.di(day) == SanSilvestro.Fase.PRIMO;
	}

	/** A day that has something of its own, of the whole town: nothing else is put on it, neither a strike nor a concert. */
	public static boolean solemn(long day) {
		int cycle = cycleDay(day);
		return cycle == MEMORIA_DAY || cycle == SANT_ALBERTO_DAY || cycle == FESTA_DAY || cycle == SANTU_PATRI_DAY || HolyWeek.of(day) != HolyWeek.Phase.NONE && HolyWeek.of(day) != HolyWeek.Phase.HOLY_WEEK;
	}

	/** A day without the organisations' jobs: the day of memory. */
	public static boolean quiet(long day) {
		return cycleDay(day) == MEMORIA_DAY;
	}
}
