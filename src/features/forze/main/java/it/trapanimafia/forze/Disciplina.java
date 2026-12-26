package it.trapanimafia.forze;

import it.trapanimafia.core.CityCalendar;

import java.util.Locale;

/**
 * What happens to who puts their name down for a shift and does not come (phase 28 [FA-26]): the first time a word, the second a sheet of paper and a shift without pay, the third a week-end kept in, to rake the leaves of the yard. There is no
 * prison in it; what is a crime is a matter for the town, as for everybody. Pure.
 */
public enum Disciplina {
	NIENTE, RICHIAMO, SCRITTO, CONSEGNA;

	/** After how many days a reprimand is forgotten. */
	static final int DIMENTICA = CityCalendar.CYCLE;

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	public static Disciplina di(Ferma f) {
		return !f.inServizio() ? NIENTE : values()[Math.clamp(f.servizio().richiami(), 0, 3)];
	}

	/** Whether what was is over: a cycle has gone by, or the week-end in the barracks. */
	static boolean passata(Ferma f, long day) {
		Disciplina d = di(f);
		return d != NIENTE && (day - f.servizio().ultimo() >= DIMENTICA || d == CONSEGNA && day > lunedi(f.servizio().ultimo()) - 1);
	}

	/** The Monday after a day: until then one is kept in. */
	static long lunedi(long day) {
		return day + 7 - CityCalendar.weekday(day);
	}
}
