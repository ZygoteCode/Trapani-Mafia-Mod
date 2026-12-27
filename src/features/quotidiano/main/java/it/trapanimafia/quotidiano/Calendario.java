package it.trapanimafia.quotidiano;

import it.trapanimafia.core.CityWeather;
import it.trapanimafia.core.DailyEvents;
import it.trapanimafia.core.HolyWeek;
import it.trapanimafia.core.provincia.Allerte;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.provincia.giornate.Giornate;

/** When the days of this phase come (phase 32 [AD-24, AD-54, AD-74]): the year seen from a beach, from a pine wood, from the walls. For the moments of the province, that ask by name. Pure. */
public final class Calendario {
	private Calendario() {
	}

	/** How much the town is that of who lives there and how much that of who visits it, from 0 in January to 1 in August [AD-24]. */
	public static double turisti(long day) {
		int month = Tempo.mese(day);
		double summer = Math.exp(-Math.pow((month - 8) / 1.7, 2)), spring = 0.35 * Math.exp(-Math.pow((month - 5) / 1.3, 2)), christmas = month == 12 ? 0.16 : 0;
		return Math.min(1, 0.06 + summer + spring + christmas);
	}

	/** The great sea of the winter against the walls: the maestrale with an alert of wind, out of the bathing season; rare. */
	public static boolean mareggiata(long day) {
		return CityWeather.of(day) == CityWeather.Wind.MAESTRALE && !DailyEvents.bathing(day) && Allerte.di(day).almeno(Allerte.Livello.GIALLA);
	}

	/** The Monday after Easter, when it does not rain. */
	public static boolean pasquetta(long day) {
		return HolyWeek.of(day - 1) == HolyWeek.Phase.EASTER && Tempo.di(day).pioggia() == 0;
	}

	static void register() {
		Giornate.quando("mareggiata", Calendario::mareggiata);
		Giornate.quando("pasquetta", Calendario::pasquetta);
		Giornate.quando("estate", DailyEvents::summer);
		Giornate.quando("scuola", DailyEvents::school);
		Giornate.quando("natale", DailyEvents::christmas);
		Giornate.quando("turisti", day -> turisti(day) > 0.4);
	}
}
