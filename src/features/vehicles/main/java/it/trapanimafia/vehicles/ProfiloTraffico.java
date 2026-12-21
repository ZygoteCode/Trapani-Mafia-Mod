package it.trapanimafia.vehicles;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DailyEvents;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/**
 * How much traffic the town has hour by hour (phase 19 [UL-16]), from {@code data/trapani_mafia/traffico/profilo.json}; pure. A share of the most the
 * traffic director keeps around a player, never more: the peaks at eight, at one and between six and seven in the evening; the afternoon rest of the
 * summer emptier; on Saturday evening everybody on the seafront; by the schools at the bell, coming in and going out, as many as can be.
 */
public final class ProfiloTraffico {
	static final String FILE = "/data/trapani_mafia/traffico/profilo.json";
	private static final double[] WEEKDAY = new double[24], SUNDAY = new double[24];
	static final double REST_FROM, REST_TO, REST, SATURDAY_FROM, SEAFRONT, ELSEWHERE, NEAR_SCHOOL;
	static final double[][] SCHOOL;

	static {
		JsonObject root;
		try (var in = ProfiloTraffico.class.getResourceAsStream(FILE)) {
			root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
		} catch (Exception e) {
			throw new IllegalStateException("profilo.json", e);
		}
		for (int h = 0; h < 24; h++) {
			WEEKDAY[h] = root.getAsJsonArray("feriale").get(h).getAsDouble();
			SUNDAY[h] = root.getAsJsonArray("domenica").get(h).getAsDouble();
		}
		JsonArray rest = root.getAsJsonArray("controra_estate");
		REST_FROM = rest.get(0).getAsDouble();
		REST_TO = rest.get(1).getAsDouble();
		REST = rest.get(2).getAsDouble();
		JsonObject sat = root.getAsJsonObject("sabato_sera");
		SATURDAY_FROM = sat.get("dalle").getAsDouble();
		SEAFRONT = sat.get("lungomare").getAsDouble();
		ELSEWHERE = sat.get("altrove").getAsDouble();
		JsonArray s = root.getAsJsonArray("scuole");
		SCHOOL = new double[s.size()][];
		for (int k = 0; k < s.size(); k++) {
			SCHOOL[k] = new double[] {s.get(k).getAsJsonArray().get(0).getAsDouble(), s.get(k).getAsJsonArray().get(1).getAsDouble()};
		}
		NEAR_SCHOOL = root.get("vicino_scuola").getAsDouble();
	}

	private ProfiloTraffico() {
	}

	/** Whether an hour is one of the bells of the schools. */
	static boolean bell(double hour) {
		for (double[] b : SCHOOL) {
			if (hour >= b[0] && hour < b[1]) {
				return true;
			}
		}
		return false;
	}

	/** What the traffic plan of the town leaves of the cars in a quarter, and at the bells of the schools (phase 19 [UL-46]): one with no plan. */
	public static volatile java.util.function.ToDoubleFunction<String> plan = quarter -> 1;
	public static volatile double bells = 1;

	/** The share of the most traffic at an hour of a day, in a quarter, near a school or not: from a little to one, never more. */
	public static double factor(long day, double hour, String quarter, boolean nearSchool) {
		int wd = CityCalendar.weekday(day), h = (int) Math.floorMod((long) Math.floor(hour), 24L);
		boolean sunday = wd == 6 || CityCalendar.holiday(day);
		double f = (sunday ? SUNDAY : WEEKDAY)[h];
		if (DailyEvents.bathing(day) && hour >= REST_FROM && hour < REST_TO) {
			f *= REST;
		}
		if (wd == 5 && hour >= SATURDAY_FROM) {
			f = "LUNGOMARE".equals(quarter) ? Math.max(f, SEAFRONT) : f * ELSEWHERE;
		}
		if (nearSchool && !sunday && DailyEvents.school(day) && bell(hour)) {
			f = bells;
		}
		return Math.clamp(f * plan.applyAsDouble(quarter), 0.0, 1.0);
	}

	/** How many vehicles around a player at most, for a share: at least one, never more than the cap. */
	static int limit(int cap, double factor) {
		return Math.clamp(Math.round(cap * factor), 1, cap);
	}
}
