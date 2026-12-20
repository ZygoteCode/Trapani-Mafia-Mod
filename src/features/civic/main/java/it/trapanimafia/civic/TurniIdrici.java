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
 * The water by turns (phase 19 [UL-5, UL-8]), from {@code data/trapani_mafia/servizi/acqua.json}; pure. Every two cycles, at the end of the summer, a crisis
 * of eight days: two of alert (the water is there, the town is asked to save it), four of turns (the old town and its quarters on the even days, the new
 * town on the odd ones, from six in the morning to ten at night: never more than thirty-two hours without), two of return (wider windows for everybody).
 * Outside the crisis the water is always there.
 */
final class TurniIdrici {
	static final String FILE = "/data/trapani_mafia/servizi/acqua.json";

	/** The phases of the crisis. */
	enum Fase {
		NESSUNA, ALLERTA, TURNI, RIENTRO
	}

	static final int EVERY, CYCLE, START, ALERT, TURNS, RETURN;
	static final double FROM, TO, BACK_FROM, BACK_TO;
	static final double USE, USE_SAVING, REFILL;
	/** The share of a home in the old blocks of flats without a tank of their own, in litres. */
	static final int NO_TANK;
	private static final Map<String, String> GROUPS = new HashMap<>();
	static final Map<String, Integer> TANKS = new HashMap<>();

	static {
		JsonObject root;
		try (var in = TurniIdrici.class.getResourceAsStream(FILE)) {
			root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
		} catch (Exception e) {
			throw new IllegalStateException("acqua.json", e);
		}
		JsonObject c = root.getAsJsonObject("crisi");
		EVERY = c.get("ogni_cicli").getAsInt();
		CYCLE = c.get("ciclo").getAsInt();
		START = c.get("inizio").getAsInt();
		ALERT = c.get("allerta").getAsInt();
		TURNS = c.get("turni").getAsInt();
		RETURN = c.get("rientro").getAsInt();
		for (var g : root.getAsJsonObject("gruppi").entrySet()) {
			g.getValue().getAsJsonArray().forEach(q -> GROUPS.put(q.getAsString(), g.getKey()));
		}
		JsonArray w = root.getAsJsonArray("finestra"), b = root.getAsJsonArray("rientro");
		FROM = w.get(0).getAsDouble();
		TO = w.get(1).getAsDouble();
		BACK_FROM = b.get(0).getAsDouble();
		BACK_TO = b.get(1).getAsDouble();
		root.getAsJsonObject("serbatoi").entrySet().forEach(e -> TANKS.put(e.getKey(), e.getValue().getAsInt()));
		NO_TANK = root.get("senza_serbatoio").getAsInt();
		USE = root.get("consumo_ora").getAsDouble();
		USE_SAVING = root.get("consumo_crisi_ora").getAsDouble();
		REFILL = root.get("riempimento_ora").getAsDouble();
	}

	private TurniIdrici() {
	}

	/** The quarters of the turns. */
	static java.util.Set<String> quarters() {
		return GROUPS.keySet();
	}

	/** The group of a quarter in the turns: "A" (the old town) or "B" (the new town). */
	static String group(String quarter) {
		return GROUPS.getOrDefault(quarter, "B");
	}

	/** The first day of the crisis a day falls in, or Long.MIN_VALUE when it falls in none. */
	static long start(long day) {
		long cycle = Math.floorDiv(day, CityCalendar.CYCLE), first = cycle * CityCalendar.CYCLE + START;
		if (Math.floorMod(cycle, (long) EVERY) != CYCLE) {
			return Long.MIN_VALUE;
		}
		return day >= first && day < first + ALERT + TURNS + RETURN ? first : Long.MIN_VALUE;
	}

	/** The phase of the crisis on a day. */
	static Fase fase(long day) {
		long s = start(day);
		if (s == Long.MIN_VALUE) {
			return Fase.NESSUNA;
		}
		long k = day - s;
		return k < ALERT ? Fase.ALLERTA : k < ALERT + TURNS ? Fase.TURNI : Fase.RIENTRO;
	}

	/** Whether the taps of a quarter give water at an hour of a day. */
	static boolean acqua(String quarter, long day, double hour) {
		return switch (fase(day)) {
			case NESSUNA, ALLERTA -> true;
			case RIENTRO -> hour >= BACK_FROM && hour < BACK_TO;
			case TURNI -> {
				long k = day - start(day) - ALERT;
				boolean even = Math.floorMod(k, 2L) == 0;
				yield even == group(quarter).equals("A") && hour >= FROM && hour < TO;
			}
		};
	}

	/** Whether the water is there for a quarter on a whole day of the turns (the message of the evening before says so). */
	static boolean dayWithWater(String quarter, long day) {
		return fase(day) != Fase.TURNI || acqua(quarter, day, (FROM + TO) / 2);
	}

	/** The longest stretch in hours a quarter stays without water across a crisis, counted hour by hour. */
	static int longestDry(String quarter, long anyDayOfTheCrisis) {
		long s = start(anyDayOfTheCrisis);
		int longest = 0, now = 0;
		for (long day = s - 1; day <= s + ALERT + TURNS + RETURN; day++) {
			for (int h = 0; h < 24; h++) {
				now = acqua(quarter, day, h + 0.5) ? 0 : now + 1;
				longest = Math.max(longest, now);
			}
		}
		return longest;
	}
}
