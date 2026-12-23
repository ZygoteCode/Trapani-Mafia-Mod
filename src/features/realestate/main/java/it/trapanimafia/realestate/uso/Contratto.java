package it.trapanimafia.realestate.uso;

/**
 * The contracts a home is let with (phase 21 [CI-28, CI-29]): how long, for how much at the most of what is asked in the area, which flat tax. A year of the law is a cycle of the game, 28 days;
 * the names, the durations in years and the two rates are the real ones, simplified. Pure.
 */
public enum Contratto {
	LIBERO(4 * 28, 115, 21, 28), CONCORDATO(3 * 28, 85, 10, 14), TRANSITORIO(28, 110, 21, 7), STUDENTI(28, 90, 10, 7);

	/** The days it lasts; the rent at the most, in hundredths of the one of the area; the flat tax, in hundredths; the days of notice. */
	public final int giorni, canone, cedolare, preavviso;
	/** Months of deposit at the most, a month being a week here; within how many days it is to be registered. */
	public static final int DEPOSITO = 3 * 7, REGISTRARE = 2;

	Contratto(int days, int rent, int tax, int notice) {
		giorni = days;
		canone = rent;
		cedolare = tax;
		preavviso = notice;
	}

	public String key() {
		return name().toLowerCase(java.util.Locale.ROOT);
	}

	/** What one may ask with it, for a rent of the area. */
	public long chiede(long area) {
		return Math.round(area * canone / 100.0 / 10) * 10;
	}

	/** What is left of so much after the tax. */
	public long netto(long cents) {
		return cents - cents * cedolare / 100;
	}
}
