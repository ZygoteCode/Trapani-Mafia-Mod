package it.trapanimafia.provincia.pompieri;

import it.trapanimafia.core.CityWeather;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Tempo;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;
import java.util.stream.DoubleStream;

/**
 * The calls of a day in a town (phase 26 [VF-2, VF-3]): how many, for what, at what hour, and after how long the crew is there. The same for everybody, so that the board of the station tells of the past days
 * without anything being kept. A great town has two or three a day, a village one every other day; the wind brings the branches down, a heavy rain fills the cellars. Pure.
 */
public final class Uscite {
	/** A call: the hour, for what, its number in the day. */
	public record Uscita(int numero, double ora, Caso caso) {
		/** How many minutes they were out, for the board: the way and the work. */
		public int minuti(double km) {
			return (int) Math.round(12 + km * 1.6 + caso.secondi / 3.0 + Math.floorMod(numero * 7 + (int) (ora * 10), 9));
		}
	}

	/** From when to when they are called to see something: at night they go too, but nobody is about. */
	public static final double DALLE = 7.5, ALLE = 21.5;
	/** The rain that fills a cellar, in millimetres; the most calls in a day in one town. */
	static final int CANTINE = 18, MASSIMO = 5;

	private Uscite() {
	}

	/** How many one expects in a day of ordinary weather. */
	static double attese(int people) {
		return 0.35 + people / 26_000.0;
	}

	/** How often each thing happens on a day of that weather, by the order of {@link Caso}: lifts are where the houses are high, a child is shut in a car all the year round. */
	static double[] pesi(Tempo.Giorno w, int people) {
		return pesi(w.vento() == CityWeather.Wind.MAESTRALE, w.pioggia() >= CANTINE, people);
	}

	private static double[] pesi(boolean wind, boolean flood, int people) {
		double town = Math.min(1, people / 30_000.0);
		return new double[] {3, wind ? 6 : 0, 3, 2, 2.5, flood ? 8 : 0, 1 + town, 0.8 + 0.8 * town, wind ? 2 : 0.7, wind ? 2.5 : 0, 0.6 + town, people < 12_000 ? 0 : 0.4 + 1.6 * town, 0.7, 0.5 + 0.7 * town,
				1.1 - 0.7 * town, 0.7 - 0.4 * town, 1.0 - 0.5 * town, 0.8, 0.6, 0.9, 0.6 - 0.35 * town, wind ? 0 : 0.8, flood ? 1.6 : 0.35 + 0.3 * town, wind ? 0 : 0.5};
	}

	public static List<Uscita> del(long day, Comuni.Profilo town) {
		return del(day, town.id(), town.abitanti(), town.costa(), Tempo.di(day));
	}

	static List<Uscita> del(long day, String town, int people, boolean coast, Tempo.Giorno w) {
		SplittableRandom rng = new SplittableRandom(day * 0x9E3779B97F4A7C15L ^ town.hashCode() * 0x5DEECE66DL ^ 0x115L);
		double[] weights = pesi(w, people);
		weights[Caso.GABBIANO.ordinal()] *= coast ? 1 : 0; // where there is no quay
		weights[Caso.MARE.ordinal()] *= mare(coast, Tempo.mese(day));
		weights[Caso.FONDALE.ordinal()] *= coast ? 1 : 0;
		double sum = DoubleStream.of(weights).sum();
		// the bad weather does not take the place of the rest, it comes on top of it
		double expected = attese(people) * sum / DoubleStream.of(pesi(false, false, people)).sum();
		int n = Math.min(MASSIMO, (int) expected + (rng.nextDouble() < expected - Math.floor(expected) ? 1 : 0));
		List<Uscita> out = new ArrayList<>();
		for (int k = 0; k < n; k++) {
			double pick = rng.nextDouble() * sum;
			int c = 0;
			while (c < weights.length - 1 && pick >= weights[c]) {
				pick -= weights[c++];
			}
			// one after the other: the day in as many parts as there are calls
			double part = (ALLE - DALLE) / n;
			out.add(new Uscita(k, DALLE + part * (k + 0.1 + rng.nextDouble() * 0.7), Caso.values()[c]));
		}
		return out;
	}

	/** How often the sea takes somebody out, by the month: in summer three times as often. */
	static double mare(boolean coast, int month) {
		return !coast ? 0 : month >= 6 && month <= 9 ? 1.8 : month >= 4 && month <= 10 ? 0.6 : 0.15;
	}

	/** The name of a call of a day, for who has helped in it. */
	static String nome(long day, String town, int number) {
		return day + "/" + town + "/" + number;
	}

	/** After how many seconds of play the crew is in sight, by the kilometres of the way. */
	public static int attesa(double km) {
		return (int) Math.round(Math.min(60, 16 + km * 1.7));
	}

	/** Which of the four shifts is on duty on a day, or in the night that begins that evening: twelve hours by day, the night of the day after, then two days of rest. */
	public static char turno(long day, boolean night) {
		return (char) ('A' + Math.floorMod(night ? day - 1 : day, 4));
	}
}
