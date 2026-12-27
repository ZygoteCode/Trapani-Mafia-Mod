package it.trapanimafia.armi;

import com.google.gson.JsonObject;
import it.trapanimafia.core.CityCalendar;

/** When the offices of the module are open (phase 29 [AR-8…AR-11]): the window of the licences, the commission of the exam, the section where one shoots at paper. The hours are in {@code armi/pratiche.json}. Pure. */
final class Uffici {
	private Uffici() {
	}

	private static boolean uno(JsonObject o, long day) {
		int week = CityCalendar.weekday(day);
		return week == o.get("giorno_a").getAsInt() || week == o.get("giorno_b").getAsInt();
	}

	private static double h(JsonObject o, String key) {
		return o.get(key).getAsDouble();
	}

	/** The window of the licences: every morning but on Saturdays, Sundays and holidays, and two afternoons. */
	static boolean licenze(long day, double hour) {
		if (CityCalendar.weekday(day) >= 5 || CityCalendar.holiday(day)) {
			return false;
		}
		JsonObject o = Dati.leggi("pratiche").getAsJsonObject("ufficio");
		return hour >= h(o, "dalle") && hour < h(o, "alle") || uno(o, day) && hour >= h(o, "ancora_dalle") && hour < h(o, "ancora_alle");
	}

	/** Whether the commission sits on a day, and whether it sits now. */
	static boolean esame(long day) {
		return Pratiche.seduta(day) == day;
	}

	static boolean esame(long day, double hour) {
		JsonObject o = Dati.leggi("pratiche").getAsJsonObject("esame");
		return hour >= h(o, "dalle") && hour < h(o, "alle") && esame(day);
	}

	/** The section: two evenings and the morning of Saturday. */
	static boolean sezione(long day, double hour) {
		if (CityCalendar.holiday(day) || Ricordi.chiuso(day)) {
			return false;
		}
		JsonObject o = Dati.leggi("pratiche").getAsJsonObject("sezione");
		return uno(o, day) && hour >= h(o, "dalle") && hour < h(o, "alle") || CityCalendar.weekday(day) == 5 && hour >= h(o, "sabato_dalle") && hour < h(o, "sabato_alle");
	}

	/** The race at the paper: every Sunday morning, but for the holidays. */
	static boolean gara(long day) {
		return CityCalendar.weekday(day) == 6 && !CityCalendar.solemn(day) && !CityCalendar.holiday(day) && !Ricordi.chiuso(day);
	}

	static boolean gara(long day, double hour) {
		JsonObject o = Dati.leggi("pratiche").getAsJsonObject("gara");
		return gara(day) && hour >= h(o, "dalle") && hour < h(o, "alle");
	}

	/** The field of the clays: Saturdays, and Sunday mornings. */
	static boolean piattelli(long day, double hour) {
		if (CityCalendar.solemn(day) || CityCalendar.holiday(day) || Ricordi.chiuso(day)) {
			return false;
		}
		JsonObject o = Dati.leggi("pratiche").getAsJsonObject("piattelli");
		int week = CityCalendar.weekday(day);
		return week == 5 && (hour >= h(o, "sabato_dalle") && hour < h(o, "sabato_alle") || hour >= h(o, "sabato_ancora_dalle") && hour < h(o, "sabato_ancora_alle")) || week == 6 && hour >= h(o, "domenica_dalle") && hour < h(o, "domenica_alle");
	}

	/** Its races: the Sundays of spring. */
	static boolean garaPiattelli(long day) {
		JsonObject o = Dati.leggi("pratiche").getAsJsonObject("piattelli");
		int c = CityCalendar.cycleDay(day);
		return gara(day) && c >= o.get("gara_dal").getAsInt() && c <= o.get("gara_al").getAsInt();
	}

	static boolean garaPiattelli(long day, double hour) {
		return garaPiattelli(day) && piattelli(day, hour);
	}

	/** The next day the section opens, from a day on, and its first hour. */
	static double[] prossima(long day, double hour) {
		for (long d = day; ; d++) {
			for (double h = 8; h < 22; h += 0.5) {
				if ((d > day || h > hour) && sezione(d, h) && !sezione(d, h - 0.5)) {
					return new double[] {d, h};
				}
			}
		}
	}

	/** Whether the course is held: the first hour of every opening. */
	static boolean corso(long day, double hour) {
		return sezione(day, hour) && !sezione(day, hour - 1.5);
	}
}
