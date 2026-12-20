package it.trapanimafia.civic;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.core.CityCalendar;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The calendar of the door-to-door collection (phase 19 [UL-1]): for every quarter the fraction that goes out on the evening of each day of the week, from
 * data (servizi/rifiuti.json, an invented calendar declared as such until the real one of the Comune is checked). The old town collects the same evening,
 * the other quarters at dawn of the next day; on Sunday nothing goes out, and on a holiday the fraction is skipped and goes out the day after. Pure.
 */
public final class RifiutiCalendario {
	static final String FILE = "/data/trapani_mafia/servizi/rifiuti.json";
	/** The five fractions and the colour of their bin (the paints of the arredo «mastello»). */
	public static final List<String> FRACTIONS = List.of("umido", "plastica", "carta", "vetro", "secco");
	/** When the bins go out, and when they are taken: the evening ones from nine to eleven, the others from five to nine of the next morning. */
	public static final double OUT = 20, EVENING_FROM = 21, EVENING_TO = 23, DAWN_FROM = 5, DAWN_TO = 9;

	private record Quarter(boolean evening, String[] week) {
	}

	private static final Map<String, String> COLOURS = new HashMap<>();
	private static final Map<String, Quarter> QUARTERS = load();

	private RifiutiCalendario() {
	}

	private static Map<String, Quarter> load() {
		Map<String, Quarter> out = new HashMap<>();
		try (var in = RifiutiCalendario.class.getResourceAsStream(FILE)) {
			if (in == null) {
				return out;
			}
			JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			root.getAsJsonObject("frazioni").entrySet().forEach(e -> COLOURS.put(e.getKey(), e.getValue().getAsString()));
			for (var e : root.getAsJsonObject("quartieri").entrySet()) {
				JsonObject q = e.getValue().getAsJsonObject();
				JsonArray week = q.getAsJsonArray("settimana");
				String[] days = new String[7];
				for (int k = 0; k < 7 && k < week.size(); k++) {
					days[k] = week.get(k).isJsonNull() ? null : week.get(k).getAsString();
				}
				out.put(e.getKey(), new Quarter(q.get("sera").getAsBoolean(), days));
			}
		} catch (Exception e) {
			return out;
		}
		return out;
	}

	/** The quarters of the calendar. */
	public static java.util.Set<String> quarters() {
		return QUARTERS.keySet();
	}

	/** The fraction that goes out on the evening of a day in a quarter, or null: on Sunday and on holidays none; the day after a holiday, the one skipped. */
	public static String fraction(String quarter, long day) {
		Quarter q = QUARTERS.get(quarter);
		if (q == null || CityCalendar.holiday(day)) {
			return null;
		}
		if (CityCalendar.holiday(day - 1) && q.week()[CityCalendar.weekday(day - 1)] != null) {
			return q.week()[CityCalendar.weekday(day - 1)];
		}
		return q.week()[CityCalendar.weekday(day)];
	}

	/** Whether a quarter collects the same evening (the old town), not at dawn. */
	public static boolean evening(String quarter) {
		Quarter q = QUARTERS.get(quarter);
		return q != null && q.evening();
	}

	/** The colour of the bin of a fraction (the paint of the arredo «mastello»). */
	public static String colour(String fraction) {
		return COLOURS.getOrDefault(fraction, "grigio");
	}

	/**
	 * Whether the bins that went out on the evening of {@code out} are standing in the street at a moment ({@code day}, {@code hour}): from eight in the
	 * evening until they are taken, that same evening in the old town or the morning after elsewhere.
	 */
	public static boolean standing(String quarter, long out, long day, double hour) {
		if (evening(quarter)) {
			return day == out && hour >= OUT && hour < EVENING_FROM;
		}
		return day == out && hour >= OUT || day == out + 1 && hour < DAWN_FROM;
	}

	/** Whether the truck goes round at a moment for the bins put out on the evening of {@code out}. */
	public static boolean collecting(String quarter, long out, long day, double hour) {
		if (evening(quarter)) {
			return day == out && hour >= EVENING_FROM && hour < EVENING_TO;
		}
		return day == out + 1 && hour >= DAWN_FROM && hour < DAWN_TO;
	}
}
