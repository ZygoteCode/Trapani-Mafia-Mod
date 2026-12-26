package it.trapanimafia.sanita;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import it.trapanimafia.core.CityCalendar;

import java.util.ArrayList;
import java.util.List;

/**
 * Giving blood (phase 27 [OS-36]): how long one waits between one time and the next, how many times in a year, where one can, the days of the mobile unit, when what one has given is of use to somebody. The rules are those told to
 * everybody, in days of the game. Pure.
 */
public final class Donazione {
	/** A day of the mobile unit: which of the cycle, where it stands, whether it is the feast of the donors. */
	public record Sosta(String id, int giorno, String nome, double x, double z, float yaw, boolean festa) {
	}

	private static List<Sosta> all;
	/** After how many times one is thanked in a special way. */
	private static final int[] TAPPE = {1, 4, 8, 16, 30};

	private Donazione() {
	}

	public static synchronized List<Sosta> soste() {
		if (all == null) {
			List<Sosta> out = new ArrayList<>();
			for (JsonElement e : Territorio.di("sangue").getAsJsonArray("autoemoteca")) {
				JsonObject o = e.getAsJsonObject();
				out.add(new Sosta(o.get("id").getAsString(), o.get("giorno").getAsInt(), o.get("nome").getAsString(), o.get("x").getAsDouble(), o.get("z").getAsDouble(), o.get("yaw").getAsFloat(), o.get("festa").getAsBoolean()));
			}
			all = List.copyOf(out);
		}
		return all;
	}

	/** Where the mobile unit is on a day, or null. */
	public static Sosta oggi(long day) {
		return soste().stream().filter(s -> s.giorno == CityCalendar.cycleDay(day)).findFirst().orElse(null);
	}

	/** The next day of the mobile unit, this one included. */
	public static long prossima(long day) {
		for (long d = day; ; d++) {
			if (oggi(d) != null) {
				return d;
			}
		}
	}

	public static boolean ora(double hour) {
		return hour >= Territorio.di("sangue").getAsJsonArray("ore").get(0).getAsDouble() && hour < Territorio.di("sangue").getAsJsonArray("ore").get(1).getAsDouble();
	}

	/** From which day one can give again, given the days on which one has, the last first; today when one can. */
	public static long quando(List<Long> done, long day) {
		if (done.isEmpty()) {
			return day;
		}
		int year = (int) Territorio.numero("sangue", "anno");
		long from = done.getFirst() + (long) Territorio.numero("sangue", "intervallo");
		if (done.size() >= year) { // so many within a year, and no more
			from = Math.max(from, done.get(year - 1) + CityCalendar.CYCLE);
		}
		return Math.max(day, from);
	}

	/** After how many days what was given on one is of use to somebody. */
	static int usata(long day) {
		int a = Territorio.di("sangue").getAsJsonArray("usata").get(0).getAsInt(), b = Territorio.di("sangue").getAsJsonArray("usata").get(1).getAsInt();
		return a + (int) Math.floorMod(it.trapanimafia.world.gen.CityHash.mix(day * 7_919L), (long) (b - a + 1));
	}

	/** Which thanks go with a number of times, or -1. */
	static int tappa(int times) {
		for (int k = 0; k < TAPPE.length; k++) {
			if (TAPPE[k] == times) {
				return k;
			}
		}
		return -1;
	}
}
