package it.trapanimafia.ombre;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DailyEvents;
import it.trapanimafia.core.NameDays;

import java.util.ArrayList;
import java.util.List;

/**
 * Where and when somebody goes round to talk (phase 30 [DD-27…DD-33]): the van in two places of the town and, on Saturdays, in one of the other four towns that have a door of the service; three mornings a year in the yard of a school; the
 * Saturday nearest to the 26th of June; the posters, with a subject for each month; two evenings a week on foot; the course on Tuesdays. None of it speaks of any substance: only of how one says no, and of what one does for a friend. Kept in
 * {@code ombre/prevenzione.json}. Pure.
 */
final class Prevenzione {
	/** Where the van stands: its middle, which way it looks, from when to when; whether it is the day of the year on which everybody is there. */
	record Sosta(String id, double x, double z, float yaw, double dalle, double alle, boolean giornata) {
		boolean ora(double hour) {
			return hour >= dalle && hour < alle;
		}

		/** A point beside it: so far to its right, where its things are, so far ahead of its middle. */
		double[] accanto(double right, double ahead) {
			double a = Math.toRadians(yaw), fx = -Math.sin(a), fz = Math.cos(a);
			return new double[] {x - fz * right + fx * ahead, z + fx * right + fz * ahead};
		}

		/** Which way one looks who has it before them, or behind: 0 north, 1 east, 2 south, 3 west. */
		int verso(boolean towards) {
			double a = Math.toRadians(yaw), rx = -Math.cos(a), rz = -Math.sin(a);
			return it.trapanimafia.armi.Largo.verso(towards ? -rx : rx, towards ? -rz : rz);
		}

		String nome() {
			return "trapani_mafia.ombre.camper.posto." + id;
		}
	}

	/** The yard of a school: its corner towards the north and the west, how large the free ground is. */
	record Cortile(String id, int x, int z, int largo, int fondo) {
		String nome() {
			return "trapani_mafia.ombre.scuola.posto." + id;
		}
	}

	/** A walk of an evening: where one starts, then the four places at which there is somebody; {x, z, which way they look}. */
	record Giro(String id, List<int[]> posti) {
		int[] via() {
			return posti.getFirst();
		}

		String nome() {
			return "trapani_mafia.ombre.passo.posto." + id;
		}
	}

	private Prevenzione() {
	}

	private static JsonObject dati(String name) {
		return Dati.leggi("prevenzione").getAsJsonObject(name);
	}

	private static double n(JsonObject o, String name) {
		return o.get(name).getAsDouble();
	}

	private static Sosta sosta(JsonObject at, JsonObject when, boolean all) {
		return new Sosta(at.get("id").getAsString(), n(at, "x"), n(at, "z"), (float) n(at, "yaw"), n(when, "dalle"), n(when, "alle"), all);
	}

	/** Every place the van ever stands in. */
	static List<Sosta> soste() {
		List<Sosta> out = new ArrayList<>();
		for (JsonElement e : Dati.leggi("prevenzione").getAsJsonArray("camper")) {
			out.add(sosta(e.getAsJsonObject(), e.getAsJsonObject(), false));
		}
		JsonObject towns = dati("comuni");
		for (JsonElement e : towns.getAsJsonArray("posti")) {
			out.add(sosta(e.getAsJsonObject(), towns, false));
		}
		return out;
	}

	static boolean giornata(long day) {
		return CityCalendar.cycleDay(day) == dati("giornata").get("giorno_anno").getAsInt();
	}

	/** At what hour the message is read. */
	static double messaggio() {
		return n(dati("giornata"), "messaggio");
	}

	/** Where the van is on a day; null when it stays in its garage: on the days that have something of their own nothing else is put on them. */
	static Sosta camper(long day) {
		if (giornata(day)) {
			JsonObject d = dati("giornata");
			Sosta s = soste().stream().filter(o -> o.id.equals(d.get("posto").getAsString())).findFirst().orElseThrow();
			return new Sosta(s.id, s.x, s.z, s.yaw, n(d, "dalle"), n(d, "alle"), true);
		}
		if (CityCalendar.solemn(day) || CityCalendar.quiet(day) || CityCalendar.holiday(day)) {
			return null;
		}
		int w = CityCalendar.weekday(day);
		for (JsonElement e : Dati.leggi("prevenzione").getAsJsonArray("camper")) {
			if (e.getAsJsonObject().get("giorno").getAsInt() == w) {
				return sosta(e.getAsJsonObject(), e.getAsJsonObject(), false);
			}
		}
		JsonObject towns = dati("comuni");
		if (towns.get("giorno").getAsInt() != w) {
			return null;
		}
		JsonArray all = towns.getAsJsonArray("posti");
		return sosta(all.get((int) Math.floorMod(sabati(day), (long) all.size())).getAsJsonObject(), towns, false);
	}

	/** How many Saturdays with a town there have been before a day, from the first of all: so that each of them has its turn, whatever falls on the others. */
	private static long sabati(long day) {
		int each = 0, before = 0, of = (int) Math.floorMod(day, (long) CityCalendar.CYCLE);
		for (int d = 0; d < CityCalendar.CYCLE; d++) {
			if (CityCalendar.weekday(d) == dati("comuni").get("giorno").getAsInt() && !giornata(d) && !CityCalendar.solemn(d) && !CityCalendar.quiet(d) && !CityCalendar.holiday(d)) {
				each++;
				before += d < of ? 1 : 0;
			}
		}
		return Math.floorDiv(day, (long) CityCalendar.CYCLE) * each + before;
	}

	/** The next day on which the van is somewhere, from a day on. */
	static long prossimo(long from) {
		long d = from;
		while (camper(d) == null) {
			d++;
		}
		return d;
	}

	static List<Cortile> cortili() {
		List<Cortile> out = new ArrayList<>();
		for (JsonElement e : dati("scuole").getAsJsonArray("posti")) {
			JsonObject o = e.getAsJsonObject();
			out.add(new Cortile(o.get("id").getAsString(), o.get("x").getAsInt(), o.get("z").getAsInt(), o.get("largo").getAsInt(), o.get("fondo").getAsInt()));
		}
		return out;
	}

	/** Which school it is the turn of; null on the other days. */
	static Cortile scuola(long day) {
		JsonArray days = dati("scuole").getAsJsonArray("giorni_anno");
		int c = CityCalendar.cycleDay(day);
		if (CityCalendar.weekday(day) >= 5 || !DailyEvents.school(day) || CityCalendar.solemn(day)) {
			return null;
		}
		int before = 0;
		boolean today = false;
		for (JsonElement e : days) {
			before += e.getAsInt() < c ? 1 : 0;
			today |= e.getAsInt() == c;
		}
		List<Cortile> all = cortili();
		return today ? all.get((int) Math.floorMod(Math.floorDiv(day, (long) CityCalendar.CYCLE) * days.size() + before, (long) all.size())) : null;
	}

	static boolean aScuola(double hour) {
		return hour >= n(dati("scuole"), "dalle") && hour < n(dati("scuole"), "alle");
	}

	static double[] oreScuola() {
		return new double[] {n(dati("scuole"), "dalle"), n(dati("scuole"), "alle")};
	}

	/** The month of a day as a calendar on a wall would say it. */
	static int mese(long day) {
		return java.time.LocalDate.ofYearDay(2025, Math.clamp(NameDays.dayOfYear(CityCalendar.cycleDay(day)) + 1, 1, 365)).getMonthValue();
	}

	/** What the posters speak of on a day: 0 the evenings, 1 a friend who is unwell, 2 the open door, 3 the chairs. */
	static int tema(long day) {
		return dati("manifesti").getAsJsonArray("temi").get(mese(day) - 1).getAsInt();
	}

	/** Where they stand: x, z, which way. */
	static List<int[]> manifesti() {
		return terne(dati("manifesti").getAsJsonArray("posti"));
	}

	private static List<int[]> terne(JsonArray a) {
		List<int[]> out = new ArrayList<>();
		for (JsonElement e : a) {
			out.add(new int[] {e.getAsJsonArray().get(0).getAsInt(), e.getAsJsonArray().get(1).getAsInt(), e.getAsJsonArray().get(2).getAsInt()});
		}
		return out;
	}

	/** The walk of an evening, or null. */
	static Giro giro(long day) {
		if (CityCalendar.solemn(day) || CityCalendar.quiet(day)) {
			return null;
		}
		for (JsonElement e : dati("strada").getAsJsonArray("giri")) {
			JsonObject o = e.getAsJsonObject();
			if (o.get("giorno").getAsInt() == CityCalendar.weekday(day)) {
				return new Giro(o.get("id").getAsString(), terne(o.getAsJsonArray("posti")));
			}
		}
		return null;
	}

	static double[] oreStrada() {
		return new double[] {n(dati("strada"), "dalle"), n(dati("strada"), "alle")};
	}

	static boolean inStrada(double hour) {
		return hour >= oreStrada()[0] && hour < oreStrada()[1];
	}

	/** Whether there is the course this evening. */
	static boolean corso(long day) {
		return CityCalendar.weekday(day) == dati("corso").get("giorno").getAsInt() && !CityCalendar.solemn(day) && !CityCalendar.quiet(day) && !CityCalendar.holiday(day);
	}

	static double[] oreCorso() {
		return new double[] {n(dati("corso"), "dalle"), n(dati("corso"), "alle")};
	}

	static boolean corso(long day, double hour) {
		return corso(day) && hour >= oreCorso()[0] && hour < oreCorso()[1];
	}

	/** The next day, from one on, on which something is; {@code what} says whether a day is such a one. */
	static long quando(long from, java.util.function.LongPredicate what) {
		for (long d = from; d < from + 2 * CityCalendar.CYCLE; d++) {
			if (what.test(d)) {
				return d;
			}
		}
		return -1;
	}
}
