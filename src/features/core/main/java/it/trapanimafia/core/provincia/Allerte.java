package it.trapanimafia.core.provincia;

import it.trapanimafia.core.CityWeather;

import java.util.SplittableRandom;

/**
 * The weather alerts of the Protezione civile for the province (phase 20 [PV-40]): green, yellow, orange, red, for the rain, for the wind, for the heat. They follow from the
 * weather of the day ({@link Tempo}), so they are known the afternoon before. With orange and red for rain or wind the schools stay shut. The thresholds are the game's own.
 * Pure.
 */
public final class Allerte {
	public enum Livello {
		VERDE, GIALLA, ARANCIONE, ROSSA
	}

	public enum Motivo {
		PIOGGIA, VENTO, CALDO
	}

	/** The alert of a day: how bad, and for what. */
	public record Allerta(Livello livello, Motivo motivo) {
		public boolean almeno(Livello l) {
			return livello.ordinal() >= l.ordinal();
		}
	}

	/** From how many millimetres of rain, from how many degrees, each level is given. */
	static final int[] RAIN = {14, 28, 45}, HEAT = {35, 38, 41};

	private Allerte() {
	}

	private static Livello level(int value, int[] steps) {
		return Livello.values()[value >= steps[2] ? 3 : value >= steps[1] ? 2 : value >= steps[0] ? 1 : 0];
	}

	public static Allerta di(long day) {
		Tempo.Giorno w = Tempo.di(day);
		Livello rain = level(w.pioggia(), RAIN), heat = level(w.massima(), HEAT), wind = Livello.VERDE;
		if (w.vento() == CityWeather.Wind.MAESTRALE) {
			int gale = new SplittableRandom(day * 0x94D049BB133111EBL ^ 0xA11E7AL).nextInt(100);
			wind = gale < 12 ? Livello.ARANCIONE : gale < 40 ? Livello.GIALLA : Livello.VERDE;
		}
		if (rain.ordinal() >= wind.ordinal() && rain.ordinal() >= heat.ordinal()) {
			return new Allerta(rain, Motivo.PIOGGIA);
		}
		return wind.ordinal() >= heat.ordinal() ? new Allerta(wind, Motivo.VENTO) : new Allerta(heat, Motivo.CALDO);
	}

	/** Whether the schools of the province stay shut for the weather. */
	public static boolean scuoleChiuse(long day) {
		Allerta a = di(day);
		return a.motivo() != Motivo.CALDO && a.almeno(Livello.ARANCIONE);
	}

	/** How many millimetres the day has when it is raining at that hour, else none. */
	public static int piove(long day, double hour) {
		double[] r = pioggia(day);
		return r != null && hour >= r[0] && hour < r[1] ? Tempo.di(day).pioggia() : 0;
	}

	/** From which hour to which it rains on a day, or null on a dry one: the more it rains the longer, from some hour of the night or of the morning. */
	public static double[] pioggia(long day) {
		int mm = Tempo.di(day).pioggia();
		if (mm < 2) {
			return null;
		}
		double long_ = Math.min(15, 1.5 + mm * 0.36), from = 2 + new SplittableRandom(day * 0x9E3779B97F4A7C15L ^ 0x9A17L).nextDouble() * Math.max(1, 20 - long_);
		return new double[] {from, Math.min(23.9, from + long_)};
	}
}
