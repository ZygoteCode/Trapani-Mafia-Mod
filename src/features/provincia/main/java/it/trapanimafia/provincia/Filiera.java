package it.trapanimafia.provincia;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.CityWeather;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.world.gen.CityHash;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * What the province makes (phase 20 [PV-19]): the wine, the oil, the wheat, the yellow melons, the red garlic, the capers, the salt, the fish, the cheese, the marble; where, in which months,
 * and how the year goes. The rain, the drought or the wind of the months before make the harvest rich or poor, and the price goes the other way: nobody earns twice. All in data
 * (comuni/filiere.json), the prices of the game and declared so. Pure: the same day always has the same price.
 *
 * @param prezzo   what a kilo is worth in an ordinary year, in cents
 * @param raccolta from which month to which one it is gathered, {@code lavora} it is worked; a month and its tenths, past twelve for what goes over the new year
 * @param teme     what makes a poor year: pioggia, secco, vento
 * @param comuni   where, and how much of it
 */
public record Filiera(String id, long prezzo, double[] raccolta, double[] lavora, String teme, Map<String, Integer> comuni) {
	private static volatile List<Filiera> all;

	/** Every one of them, in the order of the data. */
	public static List<Filiera> tutte() {
		List<Filiera> known = all;
		if (known == null) {
			known = new ArrayList<>();
			for (JsonElement e : Comuni.json("filiere").getAsJsonArray("filiere")) {
				JsonObject o = e.getAsJsonObject();
				Map<String, Integer> where = new LinkedHashMap<>();
				o.getAsJsonObject("comuni").entrySet().forEach(c -> where.put(c.getKey(), c.getValue().getAsInt()));
				known.add(new Filiera(o.get("id").getAsString(), o.get("prezzo").getAsLong(), mesi(o.getAsJsonArray("raccolta")), mesi(o.getAsJsonArray("lavora")), o.get("teme").getAsString(), where));
			}
			all = known = List.copyOf(known);
		}
		return known;
	}

	private static double[] mesi(JsonArray a) {
		return new double[] {a.get(0).getAsDouble(), a.get(1).getAsDouble()};
	}

	public static Filiera di(String id) {
		return tutte().stream().filter(f -> f.id.equals(id)).findFirst().orElseThrow();
	}

	/** The month a day of the cycle is in, with how far into it: the four days of August are its four weeks. */
	public static double mese(long day) {
		int m = Tempo.mese(day), before = 0, all = 1;
		for (long d = day - 1; Tempo.mese(d) == m && all < CityCalendar.CYCLE; d--) {
			before++;
			all++;
		}
		for (long d = day + 1; Tempo.mese(d) == m && all < CityCalendar.CYCLE; d++) {
			all++;
		}
		return m + (before + 0.5) / all;
	}

	private static boolean dentro(double[] span, long day) {
		return dentro(span, mese(day));
	}

	private static boolean dentro(double[] span, double m) {
		return m >= span[0] && m < span[1] || m + 12 >= span[0] && m + 12 < span[1];
	}

	/** What is done of it in a month, from 1 to 12: 2 it is gathered, 1 it is worked, 0 nothing. For the calendar. */
	public int nelMese(int month) {
		int best = 0;
		for (double part = 0.1; part < 1; part += 0.2) {
			best = Math.max(best, dentro(raccolta, month + part) ? 2 : dentro(lavora, month + part) ? 1 : 0);
		}
		return best;
	}

	/** Whether it is being gathered on a day: the season, and for what is gathered in the fields no Sunday and no heavy rain. */
	public boolean raccoglie(long day) {
		return dentro(raccolta, day);
	}

	/** Whether the winery, the mill, the dairy work on a day. */
	public boolean lavora(long day) {
		return dentro(lavora, day);
	}

	/** Whether people are at work on it in the open on a day. */
	public boolean alLavoro(long day) {
		return raccoglie(day) && CityCalendar.weekday(day) != 6 && !CityCalendar.holiday(day) && Tempo.di(day).pioggia() < 8;
	}

	/**
	 * How the year is going, as far as one can tell on a day: one is an ordinary one. Counted on the four weeks before the harvest of that year began, or before the day itself for what is
	 * gathered all the time; by how many days there were of what it fears.
	 */
	public double annata(long day) {
		long year = Math.floorDiv(day, (long) CityCalendar.CYCLE) * CityCalendar.CYCLE, start = day;
		if (raccolta[1] - raccolta[0] < 11) {
			// the first day of the last harvest that has begun
			for (int back = 0; back < 2 * CityCalendar.CYCLE; back++) {
				if (raccoglie(day - back) && !raccoglie(day - back - 1)) {
					start = day - back;
					break;
				}
			}
		} else {
			start = Math.floorDiv(day, 7L) * 7;
		}
		int bad = 0;
		for (long d = start - 14; d < start; d++) {
			Tempo.Giorno w = Tempo.di(d);
			bad += switch (teme) {
				case "pioggia" -> w.pioggia() >= 5 ? 1 : 0;
				case "secco" -> w.pioggia() == 0 ? 1 : 0;
				default -> w.vento() == CityWeather.Wind.MAESTRALE ? 1 : 0;
			};
		}
		double usual = teme.equals("secco") ? 10.5 : teme.equals("pioggia") ? 1.6 : 2.3, each = teme.equals("secco") ? 0.055 : 0.075;
		double luck = (Math.floorMod(CityHash.mix(start * 31 + id.hashCode()), 100L) - 50) / 500.0;
		assert year <= day;
		return Math.clamp(1 - (bad - usual) * each + luck, 0.62, 1.35);
	}

	/** What a kilo is worth on a day, in cents: more in a poor year, a little up and down week by week. */
	public long quota(long day) {
		double week = (Math.floorMod(CityHash.mix(Math.floorDiv(day, 7L) * 131 + id.hashCode()), 100L) - 50) / 600.0;
		return Math.max(1, Math.round(prezzo * Math.pow(annata(day), -0.8) * (1 + week)));
	}

	/** How many hundredths a comune has of the whole. */
	public int parte(String comune) {
		int all = comuni.values().stream().mapToInt(Integer::intValue).sum();
		return 100 * comuni.getOrDefault(comune, 0) / Math.max(1, all);
	}

	/** Those a comune lives on. */
	public static List<Filiera> del(String comune) {
		return tutte().stream().filter(f -> f.comuni.containsKey(comune)).sorted(java.util.Comparator.comparingInt((Filiera f) -> -f.comuni.get(comune))).toList();
	}
}
