package it.trapanimafia.provincia.prevenzione;

import it.trapanimafia.core.CityCalendar;

/**
 * The order of the Comune before the summer (phase 26 [VF-34]): whoever has a field mows it by the day the ban on fires begins. A field that is clean does not burn; one that is not costs a fine, and then the Comune mows it and sends the
 * bill. Pure.
 */
public final class Pulizia {
	/** How high the grass may be, in hundredths; how many days before one is told; how many days one has after the first warning. */
	public static final int ERBA = 35, PRIMA = 4, DOPO = 3;

	public enum Esito {
		NIENTE, AVVISO, PULITO, DIFFIDA, MULTA, FINITA
	}

	private Pulizia() {
	}

	/** What happens to a field on a day, by how it is. */
	public static Esito giorno(double grass, boolean clean, long day) {
		int c = CityCalendar.cycleDay(day);
		if (c == Divieto.dal() - PRIMA) {
			return Esito.AVVISO;
		}
		if (c == Divieto.dal()) {
			return grass <= ERBA ? Esito.PULITO : Esito.DIFFIDA;
		}
		if (c > Divieto.dal() && c <= Divieto.dal() + DOPO && !clean) {
			return grass <= ERBA ? Esito.PULITO : c == Divieto.dal() + DOPO ? Esito.MULTA : Esito.NIENTE;
		}
		return c == Divieto.al() + 1 ? Esito.FINITA : Esito.NIENTE;
	}
}
