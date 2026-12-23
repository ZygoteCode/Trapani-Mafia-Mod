package it.trapanimafia.world.guide;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.HolyWeek;
import it.trapanimafia.core.NameDays;

/**
 * The year of the churches in the days of the town (phase 23 [CC-22]): Ash Wednesday the day after Carnival, Lent, the vigil and Easter, Corpus Domini, All Saints and the Dead, Advent, the Immacolata, the
 * mass of Christmas night. The days follow the compressed calendar, so they are near the real ones, not the same. Pure.
 */
public final class Anno {
	/** The time of the year, with the colour the priest wears. */
	public enum Stagione {
		ORDINARIO("verde"), AVVENTO("viola"), NATALE("bianco"), QUARESIMA("viola"), PASQUA("bianco");

		public final String colore;

		Stagione(String colore) {
			this.colore = colore;
		}

		public String key() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	/** A day with a name of its own; whether it is lived as a Sunday, and how much fuller the churches are, in hundredths. */
	public enum Momento {
		EPIFANIA(true, 120), CENERI(false, 500), VEGLIA(false, 400), PASQUA(true, 160), CORPUS(true, 125), OGNISSANTI(true, 120), DEFUNTI(false, 450), IMMACOLATA(true, 125), NATALE(true, 170);

		public final boolean festa;
		public final int affluenza;

		Momento(boolean festa, int affluenza) {
			this.festa = festa;
			this.affluenza = affluenza;
		}

		public String key() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	public static final int CENERI = CityCalendar.CARNEVALE_DAY + 1, CORPUS = 13, OGNISSANTI = CityCalendar.MORTI_DAY - 1, IMMACOLATA = NameDays.cycleDayOf(12, 8), NATALE = CityCalendar.CYCLE - 1;
	/** When the vigil of Easter and the mass of Christmas night begin. */
	public static final double VEGLIA = 22, NOTTE = 23;

	private Anno() {
	}

	/** The moment of a day, or null for a day like the others. */
	public static Momento momento(long day) {
		HolyWeek.Phase phase = HolyWeek.of(day);
		int c = CityCalendar.cycleDay(day);
		return phase == HolyWeek.Phase.EASTER ? Momento.PASQUA : phase == HolyWeek.Phase.SATURDAY ? Momento.VEGLIA : phase != HolyWeek.Phase.NONE ? null : c == 0 ? Momento.EPIFANIA : c == CENERI ? Momento.CENERI
				: c == CORPUS ? Momento.CORPUS : c == OGNISSANTI ? Momento.OGNISSANTI : c == CityCalendar.MORTI_DAY ? Momento.DEFUNTI : c == IMMACOLATA ? Momento.IMMACOLATA : c == NATALE ? Momento.NATALE : null;
	}

	public static Stagione stagione(long day) {
		int c = CityCalendar.cycleDay(day);
		return c == 0 || c == NATALE ? Stagione.NATALE : Messe.quaresima(day) ? Stagione.QUARESIMA : c >= CityCalendar.EASTER_DAY && c < CORPUS - 1 ? Stagione.PASQUA : c > CityCalendar.MORTI_DAY + 1 ? Stagione.AVVENTO : Stagione.ORDINARIO;
	}

	/** The mass of the night of a day, or less than nothing: that of the vigil, that before Christmas. */
	public static double notte(long day) {
		return momento(day) == Momento.VEGLIA ? VEGLIA : CityCalendar.cycleDay(day) == NATALE - 1 ? NOTTE : -1;
	}
}
