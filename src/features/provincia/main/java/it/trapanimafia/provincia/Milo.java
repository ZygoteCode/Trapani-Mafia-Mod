package it.trapanimafia.provincia;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniConfig;

import java.util.SplittableRandom;

/**
 * The railway that is missing (phase 20 [PV-8]): the line from Trapani to Palermo by Milo, Segesta and Calatafimi, shut by a landslide on the 25th of February 2013
 * and still under works; in the game as in the world the coaches stand in for the trains (the line S1 of the buses, often late, sometimes not at all). The works go on
 * day by day and stumble on what nobody had drawn on the maps; when they are done the trains come back, with a feast. How long it takes is up to who runs the
 * world (gameplay.miloCycles in the configuration; 0: it never opens). Pure, but for the configuration.
 */
public final class Milo {
	public enum Stato {
		LAVORI, COLLAUDO, APERTA
	}

	/** What is saved. */
	public static final class Dati {
		public Stato stato = Stato.LAVORI;
		/** How far the works are, 0 to 1000. */
		public double fatto = 380;
		/** The day the trains came back, or that of the inauguration while it is being tried. */
		public long apertura = Long.MIN_VALUE;
	}

	/** The stations of the line, by the comune they serve, in minutes from Trapani by train. */
	public static final java.util.Map<String, Integer> FERMATE = java.util.Map.of("calatafimi_segesta", 37, "alcamo", 52);
	/** What the works stumble on, by number: the texts are the facts «milo_intoppo.n». */
	static final int INTOPPI = 4;
	/** How many days one tries the line before the feast. */
	static final int COLLAUDO = 6;

	private Milo() {
	}

	static int cycles() {
		return TrapaniConfig.get().gameplay.miloCycles;
	}

	static void avanza(StatoProvincia s, long day) {
		avanza(s, day, cycles());
	}

	/** A day more of works: on working days only, with a stumble now and then that takes some of it back. */
	static void avanza(StatoProvincia s, long day, int cycles) {
		Dati d = s.milo;
		if (d.stato == Stato.APERTA || cycles <= 0) {
			return;
		}
		if (d.stato == Stato.COLLAUDO) {
			if (day >= d.apertura) {
				d.stato = Stato.APERTA;
				s.fatto(day, "trapani", "milo_aperta");
			}
			return;
		}
		if (CityCalendar.weekday(day) >= 5) {
			return;
		}
		SplittableRandom rng = new SplittableRandom(day * 0x9E3779B97F4A7C15L ^ 0x311A0L);
		int before = (int) (d.fatto / 250);
		// twenty working days a cycle; a stumble in a hundred days or so costs a tenth of a cycle's work
		double step = 620.0 / (cycles * 20) * 1.12;
		d.fatto = Math.min(1000, d.fatto + step * (0.7 + rng.nextDouble() * 0.6));
		if (rng.nextInt(100) < 4 && d.fatto < 960) {
			d.fatto = Math.max(200, d.fatto - step * 3);
			s.fatto(day, "calatafimi_segesta", "milo_intoppo", String.valueOf(rng.nextInt(INTOPPI)));
		} else if ((int) (d.fatto / 250) > before && d.fatto < 1000) {
			s.fatto(day, "calatafimi_segesta", "milo_avanza", String.valueOf((int) (d.fatto / 10)));
		}
		if (d.fatto >= 1000) {
			d.stato = Stato.COLLAUDO;
			d.apertura = day + COLLAUDO + Math.floorMod(5 - CityCalendar.weekday(day + COLLAUDO), 7); // the feast is on a Saturday
			s.fatto(day, "trapani", "milo_collaudo", String.valueOf(d.apertura - day));
		}
	}
}
