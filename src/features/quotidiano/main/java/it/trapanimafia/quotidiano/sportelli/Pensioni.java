package it.trapanimafia.quotidiano.sportelli;

import com.google.gson.JsonElement;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.quotidiano.Dati;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;

/**
 * The day of the pension at the post office (phase 32 [AD-7]): by the first letter of the surname, from Monday to Saturday, as many offices have it; whoever falls on a holiday goes the working day after. Monday is the fullest all the
 * same, because half of those of the other days come to see whether it is true. In the game one draws it every week. Pure.
 */
public final class Pensioni {
	static final List<String> TURNI = turni();

	private Pensioni() {
	}

	private static List<String> turni() {
		List<String> out = new ArrayList<>();
		for (JsonElement e : Dati.di("sportelli", "pensioni", "turni").getAsJsonArray()) {
			out.add(e.getAsString());
		}
		return List.copyOf(out);
	}

	/** The letter a surname goes by: without accents, apostrophes or spaces. */
	static char iniziale(String cognome) {
		String plain = Normalizer.normalize(cognome, Normalizer.Form.NFD).replaceAll("[^A-Za-z]", "").toUpperCase(java.util.Locale.ROOT);
		return plain.isEmpty() ? 'A' : plain.charAt(0);
	}

	/** Which turn a surname has: 0 is Monday, 5 is Saturday. */
	public static int turno(String cognome) {
		char c = iniziale(cognome);
		for (int k = 0; k < TURNI.size(); k++) {
			if (TURNI.get(k).indexOf(c) >= 0) {
				return k;
			}
		}
		return 0;
	}

	/** The day on which a turn is, of the week a day belongs to: put off while it falls on a holiday or a Sunday. */
	static long giorno(int turno, long day) {
		long at = day - CityCalendar.weekday(day) + turno;
		while (CityCalendar.weekday(at) == 6 || CityCalendar.holiday(at)) {
			at++;
		}
		return at;
	}

	/** Whether it is the day of a surname; what has been put off at the end of a week falls on the Monday after. */
	public static boolean oggi(String cognome, long day) {
		return giorno(turno(cognome), day) == day || giorno(turno(cognome), day - 7) == day;
	}

	/** The next day of a surname, from a day on. */
	public static long prossimo(String cognome, long day) {
		for (long d = day; d < day + 21; d++) {
			if (oggi(cognome, d)) {
				return d;
			}
		}
		return day + 7;
	}

	/** How many more than usual come to the post office on a day. */
	static double folla(long day) {
		double most = Dati.numero("sportelli", "pensioni", "folla");
		return CityCalendar.weekday(day) == 0 ? most : 1 + (most - 1) * 0.3;
	}

	/** Of a hundred who come on a day, how many are there for the pension. */
	static int pensionati(long day) {
		return CityCalendar.weekday(day) == 0 ? 72 : 46;
	}
}
