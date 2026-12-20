package it.trapanimafia.events.posta;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.events.corrieri.GiroCorrieri;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * The post office and the post (phase 19 [UL-11]): the hours of the office and of the postman, the fares of the counter (a parcel, a registered letter,
 * the commission of a payment slip), the bills of who has a home (electricity, water, the waste tax) every seven days of the game with ten days to pay
 * them and a late fee after, the queue of the pensions on Monday, the round of the postman from letterbox to letterbox. Figures of
 * {@code data/trapani_mafia/servizi/posta.json}, of the game and to be checked. Pure.
 */
public final class SportelloPosta {
	static final String FILE = "/data/trapani_mafia/servizi/posta.json";
	static final double[] OFFICE_WEEKDAY, OFFICE_SATURDAY, ROUND_WEEKDAY, ROUND_SATURDAY;
	static final double MINUTES_A_BOX;
	static final int BOXES, EVERY, WITHIN, LATE_PERCENT;
	public static final long PACCO, RACCOMANDATA, COMMISSIONE;
	/** The bills, in the order they come: the kind and the amount (cents). */
	public static final List<String> KINDS = List.of("luce", "acqua", "tari");
	static final long[] AMOUNTS = new long[3];

	static {
		JsonObject root;
		try (var in = SportelloPosta.class.getResourceAsStream(FILE)) {
			root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
		} catch (Exception e) {
			throw new IllegalStateException(FILE, e);
		}
		OFFICE_WEEKDAY = pair(root.getAsJsonObject("ufficio"), "feriale");
		OFFICE_SATURDAY = pair(root.getAsJsonObject("ufficio"), "sabato");
		JsonObject postman = root.getAsJsonObject("postino");
		ROUND_WEEKDAY = pair(postman, "feriale");
		ROUND_SATURDAY = pair(postman, "sabato");
		MINUTES_A_BOX = postman.get("minuti_cassetta").getAsDouble();
		BOXES = postman.get("cassette").getAsInt();
		JsonObject fares = root.getAsJsonObject("tariffe");
		PACCO = fares.get("pacco").getAsLong();
		RACCOMANDATA = fares.get("raccomandata").getAsLong();
		COMMISSIONE = fares.get("commissione_bollettino").getAsLong();
		JsonObject bills = root.getAsJsonObject("bollette");
		EVERY = bills.get("ogni").getAsInt();
		WITHIN = bills.get("entro").getAsInt();
		LATE_PERCENT = bills.get("mora_percento").getAsInt();
		for (int k = 0; k < KINDS.size(); k++) {
			AMOUNTS[k] = bills.get(KINDS.get(k)).getAsLong();
		}
	}

	private SportelloPosta() {
	}

	private static double[] pair(JsonObject o, String key) {
		var a = o.getAsJsonArray(key);
		return new double[] {a.get(0).getAsDouble(), a.get(1).getAsDouble()};
	}

	/** Whether the office is open: weekdays and Saturday morning, never on Sundays and holidays. {@code weekday} 0 is Monday. */
	public static boolean open(int weekday, boolean holiday, double hour) {
		if (holiday || weekday == 6) {
			return false;
		}
		double[] h = weekday == 5 ? OFFICE_SATURDAY : OFFICE_WEEKDAY;
		return hour >= h[0] && hour < h[1];
	}

	/** Whether the postman goes round. */
	public static boolean round(int weekday, boolean holiday, double hour) {
		if (holiday || weekday == 6) {
			return false;
		}
		double[] h = weekday == 5 ? ROUND_SATURDAY : ROUND_WEEKDAY;
		return hour >= h[0] && hour < h[1];
	}

	/** The day of the pensions: the first working day of the week, when the queue is long and people know each other. */
	public static boolean pensioni(int weekday) {
		return weekday == 0;
	}

	/** How many wait at the office at an hour: more in the morning, three times as many on the day of the pensions. */
	public static int queue(int weekday, boolean holiday, double hour) {
		if (!open(weekday, holiday, hour)) {
			return 0;
		}
		int base = hour < 12 ? 6 : hour < 15 ? 3 : 4;
		return pensioni(weekday) ? base * 3 : base;
	}

	/** The amount of a bill of a kind. */
	public static long amount(String kind) {
		return AMOUNTS[KINDS.indexOf(kind)];
	}

	/** Whether the bills come on a day for whoever has the phase given by their name: every {@code EVERY} days. */
	public static boolean billsDay(long day, int phase) {
		return Math.floorMod(day - phase, (long) EVERY) == 0;
	}

	/** What a bill costs at the counter on a day: the amount, the commission of the slip, the late fee after the days to pay it. */
	public static long due(long amount, long issued, long day) {
		long late = day > issued + WITHIN ? amount * LATE_PERCENT / 100 : 0;
		return amount + late + COMMISSIONE;
	}

	/** The round of the postman: the letterboxes from the office, each the nearest not yet done, at most {@code BOXES}. */
	public static List<int[]> giro(List<int[]> doors, int officeX, int officeZ) {
		List<int[]> near = new ArrayList<>(doors);
		near.sort(java.util.Comparator.comparingDouble(d -> Math.hypot(d[0] - officeX, d[1] - officeZ)));
		return GiroCorrieri.order(near.subList(0, Math.min(BOXES, near.size())), officeX, officeZ);
	}

	/** Which letterbox of the round the postman is at an hour of a round that began at {@code start}; -1 before, the size after. */
	public static int at(int boxes, double start, double hour) {
		if (hour < start) {
			return -1;
		}
		return (int) Math.min(boxes, Math.floor((hour - start) * 60 / MINUTES_A_BOX));
	}
}
