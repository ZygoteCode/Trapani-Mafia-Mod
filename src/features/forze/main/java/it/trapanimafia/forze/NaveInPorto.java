package it.trapanimafia.forze;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.CityWeather;
import it.trapanimafia.core.DailyEvents;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * When the survey ship «Zefira» is in the harbour (phase 28 [FA-39]): three times a year, a day at a time, at the quay of the cruise ships, that never come together with her; when one can go aboard. No ship of the navy has this name, and
 * what she does is to draw the bottom of the sea. Pure, the same on both sides.
 */
public final class NaveInPorto {
	/** Something one looks for from the bridge: where it is. */
	record Meta(String id, int x, int z) {
	}

	private static List<Integer> giorni;
	private static double[][] visite;
	private static List<Meta> mete;
	private static boolean verificato;
	/** For how many days she waits for a free quay and for the wind to drop, before she goes on without stopping. */
	private static final int ASPETTA = 2;

	private NaveInPorto() {
	}

	private static synchronized void leggi() {
		if (giorni != null) {
			return;
		}
		try (InputStream in = NaveInPorto.class.getResourceAsStream("/data/trapani_mafia/forze/mare.json")) {
			JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject(), ship = o.getAsJsonObject("nave");
			List<double[]> open = new ArrayList<>();
			for (JsonElement w : ship.getAsJsonArray("visite")) {
				open.add(new double[] {w.getAsJsonArray().get(0).getAsDouble(), w.getAsJsonArray().get(1).getAsDouble()});
			}
			List<Meta> places = new ArrayList<>();
			for (JsonElement e : o.getAsJsonArray("mete")) {
				JsonArray at = e.getAsJsonObject().getAsJsonArray("dove");
				places.add(new Meta(e.getAsJsonObject().get("id").getAsString(), at.get(0).getAsInt(), at.get(1).getAsInt()));
			}
			visite = open.toArray(double[][]::new);
			mete = List.copyOf(places);
			verificato = o.get("verificato").getAsBoolean();
			giorni = ship.getAsJsonArray("giorni").asList().stream().map(JsonElement::getAsInt).toList();
		} catch (IOException | NullPointerException e) {
			throw new IllegalStateException("mare.json", e);
		}
	}

	static boolean verificato() {
		leggi();
		return verificato;
	}

	static List<Integer> giorni() {
		leggi();
		return giorni;
	}

	static List<Meta> mete() {
		leggi();
		return mete;
	}

	/** Whether nothing keeps her out: another ship at the quay, the maestrale, a day the town keeps for something else. */
	private static boolean libera(long day) {
		return DailyEvents.of(day) != DailyEvents.Event.CROCIERA && CityWeather.of(day) != CityWeather.Wind.MAESTRALE && !CityCalendar.solemn(day) && !CityCalendar.quiet(day);
	}

	/** Whether she is in on a day: the first one that will do, from hers on. */
	public static boolean oggi(long day) {
		if (day < 0 || !Sistema.CERIMONIE.acceso() || !libera(day)) {
			return false;
		}
		for (int back = 0; back <= ASPETTA && back <= day; back++) {
			if (giorni().contains(CityCalendar.cycleDay(day - back))) {
				return true;
			}
			if (back < ASPETTA && day - back - 1 >= 0 && libera(day - back - 1)) {
				return false;
			}
		}
		return false;
	}

	/** Whether one may go aboard now. */
	public static boolean visite(long day, double hour) {
		if (!oggi(day)) {
			return false;
		}
		for (double[] w : visite) {
			if (hour >= w[0] && hour < w[1]) {
				return true;
			}
		}
		return false;
	}

	/** When the visits begin again today, or -1. */
	static double prossima(double hour) {
		leggi();
		for (double[] w : visite) {
			if (hour < w[0]) {
				return w[0];
			}
		}
		return -1;
	}

	/** The hours of the visits: {from, to} two by two. */
	static double[][] orari() {
		leggi();
		return visite;
	}
}
