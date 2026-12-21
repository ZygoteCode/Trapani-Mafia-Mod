package it.trapanimafia.provincia.fuoco;

import it.trapanimafia.core.CityWeather;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Comuni.Problema;
import it.trapanimafia.core.provincia.Tempo;

/**
 * How easily the open country catches fire on a day (phase 20 [PV-15], phase 26 [VF-7]): the season, the days since the last good rain, the heat, the wind; then the comune,
 * by its woods and by how clean its edges are kept. A scale of the game's own. Pure.
 */
public final class Rischio {
	public enum Livello {
		BASSO, MEDIO, ALTO, ESTREMO
	}

	private Rischio() {
	}

	/** How many days ago it last rained at least five millimetres, up to twelve. */
	public static int asciutto(long day) {
		for (int k = 0; k < 12; k++) {
			if (Tempo.di(day - k).pioggia() >= 5) {
				return k;
			}
		}
		return 12;
	}

	/** The danger of a day over the whole province, 0 to 100. */
	public static int di(long day) {
		int month = Tempo.mese(day);
		int season = switch (month) {
			case 7, 8 -> 40;
			case 6, 9 -> 30;
			case 5, 10 -> 14;
			default -> 0;
		};
		Tempo.Giorno w = Tempo.di(day);
		if (season == 0 || w.pioggia() >= 5) {
			return Math.min(12, season / 3);
		}
		int wind = w.vento() == CityWeather.Wind.SCIROCCO ? 20 : w.vento() == CityWeather.Wind.MAESTRALE ? 14 : 0;
		return Math.clamp(season + asciutto(day) * 2 + Math.max(0, w.massima() - 27) * 2 + wind, 0, 100);
	}

	/** The danger in a comune: more where there is more to burn, less where the edges of the fields are clean ({@code pulito}, 0 to 100). */
	public static int di(long day, Comuni.Profilo c, double pulito) {
		return (int) Math.clamp(di(day) * (0.72 + 0.12 * c.problema(Problema.INCENDI)) * (1.18 - pulito / 280), 0, 100);
	}

	public static Livello livello(int danger) {
		return danger >= 80 ? Livello.ESTREMO : danger >= 58 ? Livello.ALTO : danger >= 34 ? Livello.MEDIO : Livello.BASSO;
	}

	/** Which way the wind pushes a fire on a day, {x, z}, as long as it is strong: 1 for the scirocco and the maestrale, a breath of breeze on the other days. */
	public static double[] vento(long day) {
		return switch (CityWeather.of(day)) {
			case SCIROCCO -> new double[] {-0.66, -0.72};
			case MAESTRALE -> new double[] {0.74, 0.7};
			case CALMO -> {
				double a = Math.floorMod(day * 7919, 628) / 100.0;
				yield new double[] {0.28 * Math.cos(a), 0.28 * Math.sin(a)};
			}
		};
	}
}
