package it.trapanimafia.realestate.abitare;

import it.trapanimafia.core.CityCalendar;

/** What breaks in a home, who mends it, and who pays (phase 21 [CI-16]). Pure. */
public enum Guasto {
	/** A pipe that leaks: the water bill grows until it is mended. */
	PERDITA(Artigiano.IDRAULICO, 6_500, false, true),
	/** The boiler that does not light. */
	CALDAIA(Artigiano.IDRAULICO, 11_000, true, false),
	/** The switch that trips every evening. */
	SALVAVITA(Artigiano.ELETTRICISTA, 7_500, true, true),
	/** The key that turns and turns. */
	SERRATURA(Artigiano.FABBRO, 5_500, false, false),
	/** The shutter that does not come up any more. */
	TAPPARELLA(Artigiano.FABBRO, 4_000, false, false),
	/** Damp from the roof: the roof is of everybody. */
	INFILTRAZIONE(Artigiano.MURATORE, 24_000, true, true);

	public enum Artigiano {
		IDRAULICO, ELETTRICISTA, FABBRO, MURATORE;

		public String key() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	public final Artigiano chi;
	public final long costo;
	/** Whether for a tenant the owner pays: the big things; the small ones are the tenant's. */
	public final boolean proprietario;
	/** Whether it gets worse when one lets it be. */
	public final boolean peggiora;
	/** What the hardware shop has for who wants to mend it alone, or null (phase 22 [CO-27]): never for the light, the gas, the roof. */
	public final String kit;

	Guasto(Artigiano who, long cost, boolean landlord, boolean worse) {
		chi = who;
		costo = cost;
		proprietario = landlord;
		peggiora = worse;
		kit = name().equals("SERRATURA") ? "kit_serratura" : name().equals("PERDITA") ? "guarnizioni" : null;
	}

	public String key() {
		return name().toLowerCase(java.util.Locale.ROOT);
	}

	/** Whether the tradesmen work at an hour; on Saturday and Sunday mornings they come, for more. */
	public static boolean lavorano(long day, double hour) {
		return festivo(day) ? hour >= 9 && hour < 12 : hour >= 8 && hour < 13 || hour >= 15 && hour < 18;
	}

	static boolean festivo(long day) {
		return CityCalendar.weekday(day) >= 5 || CityCalendar.holiday(day);
	}

	/** When who is called now can come: in two hours, or when they open again. In hours since the first midnight. */
	public static double viene(double now) {
		for (double t = now + 2; ; t += 0.25) {
			long day = (long) Math.floor(t / 24);
			if (lavorano(day, t - day * 24)) {
				return t;
			}
		}
	}

	/** What it costs when one comes at an hour, for a fault of so many days: four tenths more on a feast day, more for what has been let be. */
	public long prezzo(double when, long since) {
		long day = (long) Math.floor(when / 24);
		double k = festivo(day) ? 1.4 : 1;
		if (peggiora) {
			k *= 1 + 0.08 * Math.clamp(day - since, 0, 10);
		}
		return Math.round(costo * k / 100) * 100;
	}
}
