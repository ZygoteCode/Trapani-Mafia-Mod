package it.trapanimafia.sanita;

import it.trapanimafia.core.CityWeather.Wind;
import it.trapanimafia.core.provincia.Allerte;
import it.trapanimafia.core.provincia.Allerte.Livello;
import it.trapanimafia.core.provincia.Allerte.Motivo;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.world.gen.CityHash;

/**
 * Whether one flies (phase 27 [OS-27]): the wind, the storm, the night, the lamps of the place one comes down at. When one does not, it is said at once, with what comes instead: no false promise. Rules of
 * the game. Pure.
 */
public final class FinestraDiVolo {
	/** What the operations centre says. */
	public enum Stato {
		/** It flies; it flies from another base, farther off; it tries, and at the first gust it goes back; it stays on the ground. */
		VOLA, DA_LONTANO, TENTA, FERMO;

		public String key() {
			return "trapani_mafia.volo.stato." + name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	private FinestraDiVolo() {
	}

	/** Whether it is dark: the helicopter of the island of Pantelleria is there only by day. */
	public static boolean notte(double hour) {
		return hour >= 20 || hour < 7.5;
	}

	/** How strong the wind is on a day, from 0 to 3. */
	public static int vento(long day) {
		var a = Allerte.di(day);
		if (a.motivo() == Motivo.VENTO && a.almeno(Livello.ARANCIONE)) {
			return 3;
		}
		Wind w = Tempo.di(day).vento();
		return a.motivo() == Motivo.VENTO && a.almeno(Livello.GIALLA) ? 2 : w == Wind.CALMO ? 0 : 1;
	}

	/** For a flight from a place to another. */
	public static Stato di(Piazzola from, Piazzola to, long day, double hour) {
		int wind = vento(day);
		boolean storm = Allerte.di(day).motivo() == Motivo.PIOGGIA && Allerte.di(day).almeno(Livello.ARANCIONE) && Allerte.piove(day, hour) > 0;
		if (wind >= 3 || storm) {
			return Stato.FERMO;
		}
		boolean dark = notte(hour);
		if (dark && (!from.notte() || !to.notte())) {
			return Stato.FERMO;
		}
		if (wind == 2 && from.isola().equals("marettimo")) { // the wind comes down from the mountain
			return Math.floorMod(CityHash.mix(day * 31L + (long) hour), 2L) == 0 ? Stato.TENTA : Stato.VOLA;
		}
		return dark && from.isola().equals("pantelleria") ? Stato.DA_LONTANO : Stato.VOLA;
	}
}
