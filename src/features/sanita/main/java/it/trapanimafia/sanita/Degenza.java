package it.trapanimafia.sanita;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Some days in a ward (phase 27 [OS-12]): the same things every day at the same hours, the round of the doctors, lunch, the two hours when who loves you may come in, the night. A day goes by in a
 * little more than a minute; the clock of the town does not move for it. Pure.
 */
public final class Degenza {
	/** What happens in a day, in order. */
	public enum Momento {
		MATTINA(7), GIRO(9.5), PRANZO(12.5), VISITE(13.5), POMERIGGIO(16), SERA(18.5), NOTTE(22);

		/** At which hour of the ward's clock it begins. */
		public final double ora;

		Momento(double hour) {
			ora = hour;
		}

		public String key() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	private Degenza() {
	}

	/** How many ticks a day of ward is. */
	public static int giornoTick() {
		return Dati.leggi("pronto").get("giorno_di_reparto").getAsInt();
	}

	/** The hours when one may visit: {from, to}, each. */
	public static List<double[]> orari() {
		List<double[]> out = new ArrayList<>();
		for (JsonElement e : Dati.leggi("pronto").getAsJsonArray("visite")) {
			JsonArray a = e.getAsJsonArray();
			out.add(new double[] {a.get(0).getAsDouble(), a.get(1).getAsDouble()});
		}
		return out;
	}

	/** Whether the public may go up to the wards now. */
	public static boolean visita(double hour) {
		return orari().stream().anyMatch(o -> hour >= o[0] && hour < o[1]);
	}

	/** How many may sit by a bed. */
	public static int visitatori() {
		return Dati.leggi("pronto").get("visitatori").getAsInt();
	}

	/** Which day of the stay it is, from 1, after so many ticks. */
	public static int giorno(int gone, int days) {
		return Math.clamp(gone / giornoTick() + 1, 1, Math.max(1, days));
	}

	/** What is going on in the ward after so many ticks. */
	public static Momento momento(int gone) {
		int into = Math.floorMod(gone, giornoTick()) * Momento.values().length / giornoTick();
		return Momento.values()[into];
	}

	/** The hour of the ward's clock, for who looks at it from the bed. */
	public static double ora(int gone) {
		Momento m = momento(gone);
		int each = giornoTick() / Momento.values().length;
		double part = Math.floorMod(gone, giornoTick()) % each / (double) each, next = m == Momento.NOTTE ? 24 + 7 : Momento.values()[m.ordinal() + 1].ora;
		return (m.ora + (next - m.ora) * part) % 24;
	}

	/** An hour as it is read: 13:30. */
	public static String orologio(double hour) {
		int minutes = (int) Math.round(hour * 60);
		return String.format(Locale.ROOT, "%d:%02d", minutes / 60 % 24, minutes % 60);
	}
}
