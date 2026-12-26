package it.trapanimafia.civic;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DailyEvents;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * The ordinances of the Comune on the streets (phase 19 [UL-14]), from {@code data/trapani_mafia/servizi/ordinanze.json}; pure. Each has its street,
 * the days of the week, whether only in summer, the hours, the vehicles it stops (all, or a kind) and the fine; who drives against it under the eyes of a
 * vigile is warned, then fined.
 */
public final class Ordinanze {
	static final String FILE = "/data/trapani_mafia/servizi/ordinanze.json";

	public record Ordinanza(String id, String street, List<Integer> weekdays, boolean summer, double from, double to, List<String> vehicles, long fine, String reason) {
		/** Whether it stops a kind of vehicle (its name, as VehicleType says it). */
		boolean stops(String kind) {
			return vehicles.contains("tutti") || vehicles.contains(kind);
		}
	}

	static final List<Ordinanza> ALL = load();
	/** Those of a day alone, that somebody else has asked for: an exercise, a range (phase 28). */
	private static final List<java.util.function.LongFunction<List<Ordinanza>>> ALTRE = new java.util.concurrent.CopyOnWriteArrayList<>();

	/** Whoever needs a street shut on some days says which, day by day: the same for the same day. */
	public static void register(java.util.function.LongFunction<List<Ordinanza>> more) {
		ALTRE.add(more);
	}

	private static List<Ordinanza> altre(long day) {
		return ALTRE.isEmpty() ? List.of() : ALTRE.stream().flatMap(f -> f.apply(day).stream()).toList();
	}

	private Ordinanze() {
	}

	private static List<Ordinanza> load() {
		List<Ordinanza> out = new ArrayList<>();
		try (var in = Ordinanze.class.getResourceAsStream(FILE)) {
			JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			for (JsonElement e : root.getAsJsonArray("ordinanze")) {
				JsonObject o = e.getAsJsonObject();
				List<Integer> days = new ArrayList<>();
				o.getAsJsonArray("settimana").forEach(d -> days.add(d.getAsInt()));
				List<String> vehicles = new ArrayList<>();
				o.getAsJsonArray("veicoli").forEach(v -> vehicles.add(v.getAsString()));
				out.add(new Ordinanza(o.get("id").getAsString(), o.get("via").getAsString(), List.copyOf(days), o.get("estate").getAsBoolean(), o.get("dalle").getAsDouble(),
						o.get("alle").getAsDouble(), List.copyOf(vehicles), o.get("multa").getAsLong(), o.get("motivo").getAsString()));
			}
		} catch (Exception e) {
			throw new IllegalStateException("ordinanze.json", e);
		}
		return List.copyOf(out);
	}

	/** Whether an ordinance holds on a day (its weekdays, and the summer when it says so). */
	static boolean today(Ordinanza o, long day) {
		return o.weekdays().contains(CityCalendar.weekday(day)) && (!o.summer() || DailyEvents.bathing(day));
	}

	/** Whether an ordinance holds at an hour of a day. */
	static boolean active(Ordinanza o, long day, double hour) {
		return today(o, day) && hour >= o.from() && hour < o.to();
	}

	/** The ordinances of a day, in the order of their hours. */
	static List<Ordinanza> of(long day) {
		return java.util.stream.Stream.concat(ALL.stream().filter(o -> today(o, day)), altre(day).stream()).sorted(java.util.Comparator.comparingDouble(Ordinanza::from)).toList();
	}

	/** The ordinance that stops a kind of vehicle in a street at an hour of a day, or null. */
	static Ordinanza against(String street, String kind, long day, double hour) {
		for (Ordinanza o : ALL) {
			if (o.street().equals(street) && o.stops(kind) && active(o, day, hour)) {
				return o;
			}
		}
		for (Ordinanza o : altre(day)) {
			if (o.street().equals(street) && o.stops(kind) && hour >= o.from() && hour < o.to()) {
				return o;
			}
		}
		return null;
	}
}
