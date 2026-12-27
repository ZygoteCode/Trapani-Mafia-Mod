package it.trapanimafia.world.signals;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.CityWeather;
import it.trapanimafia.core.HolyWeek;
import it.trapanimafia.core.NameDays;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * The lines of the town's buses as they are: the streets they go along, their stops, the times at which they leave, in winter and in summer, on working days and on
 * Sundays (data/trapani_mafia/autobus/linee.json, made by importBus from what the company publishes; docs/CITY_DATA_SOURCES.md). Each line is a round: out from the
 * terminal and back to it. Pure, the same on both sides.
 */
public final class Linee {
	/** The lines the town pays for on a day (the pollicino of the traffic plan, phase 19 [UL-46]): none by itself. */
	public static volatile java.util.function.BiPredicate<Linea, Long> free = (line, day) -> false;

	/** The lines that do not run any more on a day: the coaches that stand in for the trains, when the railway is open again (phase 20 [PV-8]). */
	public static volatile java.util.function.BiPredicate<Linea, Long> suspended = (line, day) -> false;

	/** A stop: how far along the round it is, where, and its name. */
	public record Fermata(double way, int x, int z, String name) {
	}

	/** One line. */
	public static final class Linea {
		public final String label;
		/** The terminal, and where it turns back. */
		public final String from, to;
		/** One of the small electric buses that go through the old town; a coach, as the shuttle of the airport. */
		public final boolean small, coach;
		private final boolean summerOnly, winterOnly;
		/** The round, point after point, in blocks. */
		public final List<double[]> route;
		public final List<Fermata> stops;
		public final double length;
		/** The departures from the terminal, in minutes from midnight: winter, summer, Sundays and feasts; null when it does not run. */
		private final int[] winter, summer, sunday;
		/** How many minutes a round takes. */
		public final int minutes;

		private Linea(JsonObject o) {
			label = o.get("linea").getAsString();
			from = o.getAsJsonArray("capolinea").get(0).getAsString();
			to = o.getAsJsonArray("capolinea").get(1).getAsString();
			small = o.get("mezzo").getAsString().equals("minibus");
			coach = o.get("mezzo").getAsString().equals("pullman");
			summerOnly = o.get("solo_estate").getAsBoolean();
			winterOnly = o.get("solo_inverno").getAsBoolean();
			JsonArray via = o.getAsJsonArray("via");
			List<double[]> points = new ArrayList<>();
			double far = 0;
			for (int i = 0; i + 1 < via.size(); i += 2) {
				double[] p = {via.get(i).getAsInt() / 10.0, via.get(i + 1).getAsInt() / 10.0};
				if (!points.isEmpty()) {
					far += Math.hypot(p[0] - points.getLast()[0], p[1] - points.getLast()[1]);
				}
				points.add(p);
			}
			route = List.copyOf(points);
			length = far;
			List<Fermata> at = new ArrayList<>();
			for (JsonElement e : o.getAsJsonArray("fermate")) {
				JsonArray f = e.getAsJsonArray();
				at.add(new Fermata(f.get(0).getAsDouble(), f.get(1).getAsInt(), f.get(2).getAsInt(), f.get(3).getAsString()));
			}
			stops = List.copyOf(at);
			JsonObject times = o.getAsJsonObject("orari");
			winter = times(times, "feriale_inverno", "andata");
			summer = times(times, "feriale_estate", "andata");
			sunday = times(times, "festivo", "andata");
			// from the terminal to the other end as the two tables say; where there is only one, at the pace of a town bus
			int[] out = winter != null ? winter : sunday, back = times(times, winter != null ? "feriale_inverno" : "festivo", "ritorno");
			int half = 0;
			if (back != null && out != null) {
				int n = 0;
				for (int t : back) {
					int before = -1;
					for (int d : out) {
						before = d < t ? d : before;
					}
					if (before >= 0 && t - before < 90) {
						half += t - before;
						n++;
					}
				}
				half = n == 0 ? 0 : half / n;
			}
			minutes = half > 6 ? half * 2 : (int) Math.max(15, Math.round(length / 1000 / 18 * 60));
		}

		private static int[] times(JsonObject all, String kind, String way) {
			JsonArray a = all.has(kind) ? all.getAsJsonObject(kind).getAsJsonArray(way) : null;
			if (a == null || a.isEmpty()) {
				return null;
			}
			int[] t = new int[a.size()];
			for (int i = 0; i < t.length; i++) {
				t[i] = a.get(i).getAsInt();
			}
			return t;
		}

		/**
		 * The departures of a day as they really go (phase 16 [NC-66]): those of the timetable, each a few minutes late as it happens (most on time, some
		 * late, more with the scirocco), and on a strike day only those of the guaranteed hours. Buses and stops read these, so they agree.
		 */
		public int[] departures(long day) {
			int[] plan = scheduled(day);
			int[] out = new int[plan.length];
			int n = 0;
			boolean strike = sciopero(day);
			for (int t : plan) {
				if ((!strike || garantita(t)) && !salta(day, t)) {
					out[n++] = t + ritardo(day, t);
				}
			}
			int[] real = java.util.Arrays.copyOf(out, n);
			java.util.Arrays.sort(real);
			return real;
		}

		/** How late a run is, in minutes: most on time, three in ten one to three minutes late, one in ten four to nine; two more with the scirocco. Pure. */
		public int ritardo(long day, int departure) {
			long h = it.trapanimafia.world.gen.CityHash.mix(day * 0x4A7EL + departure * 31L + label.hashCode() * 0x9E37L);
			int roll = (int) Math.floorMod(h, 100L);
			if (instead()) { // the coach that stands in for the train: on time four times in ten, a quarter of an hour late often, half an hour now and then
				return roll < 40 ? 0 : roll < 75 ? 5 + (int) Math.floorMod(h >>> 8, 11L) : 18 + (int) Math.floorMod(h >>> 12, 20L);
			}
			int late = roll < 60 ? 0 : roll < 90 ? 1 + (int) Math.floorMod(h >>> 8, 3L) : 4 + (int) Math.floorMod(h >>> 12, 6L);
			return late > 0 && CityWeather.of(day) == CityWeather.Wind.SCIROCCO ? late + 2 : late;
		}

		/** Whether it stands in for the trains of a line that is shut. */
		public boolean instead() {
			return label.startsWith("S");
		}

		/** Whether a run is left out without a word: one in twelve of those that stand in for the trains. Pure. */
		public boolean salta(long day, int departure) {
			return instead() && Math.floorMod(it.trapanimafia.world.gen.CityHash.mix(day * 0x5A17AL + departure * 53L), 12L) == 0;
		}

		/** How late the next bus of the line at a point of the round is, in minutes; 0 when on time or when none comes. Pure. */
		public int late(long day, double hour, double way) {
			int next = next(day, hour, way);
			if (next < 0) {
				return 0;
			}
			int now = (int) Math.floor(hour * 60), ride = (int) Math.round(way / length * minutes), real = now + next - ride;
			for (int before = 0; before <= 1; before++) {
				for (int t : scheduled(day - before)) {
					if (t + ritardo(day - before, t) - before * DAY == real && (!sciopero(day - before) || garantita(t))) {
						return ritardo(day - before, t);
					}
				}
			}
			return 0;
		}

		/** The departures of the timetable of a day, as printed, or an empty list. */
		public int[] scheduled(long day) {
			boolean feast = CityCalendar.weekday(day) == 6 || CityCalendar.holiday(day), hot = summer(day);
			if (summerOnly && !hot || winterOnly && hot || suspended.test(this, day)) {
				return new int[0];
			}
			int[] t = feast ? sunday : hot && summer != null ? summer : winter != null ? winter : sunday;
			if (t == null || !feast && winter == null && !winterOnly) { // a line of the Sundays
				return new int[0];
			}
			if ((misteri(day, 20) || silvestro(day)) && t[t.length - 1] < LATE) { // on the night of the Misteri, and on the last of the year, the two of the old town go on until a quarter to three
				int last = t[t.length - 1], more = (LATE - last) / EVERY;
				int[] night = java.util.Arrays.copyOf(t, t.length + more);
				for (int k = 1; k <= more; k++) {
					night[t.length + k - 1] = last + EVERY * k;
				}
				return night;
			}
			return t;
		}

		/** Whether one rides for nothing: the night of the Misteri, on the two lines of the old town, until a quarter to three. */
		public boolean gratis(long day, double hour) {
			return misteri(day, hour) || free.test(this, day);
		}

		/** The last evening of the year: nobody drives home who has lifted a glass (phase 31 [CB-43]). */
		private boolean silvestro(long day) {
			return (label.equals("2") || label.equals("10")) && it.trapanimafia.core.SanSilvestro.vigilia(day);
		}

		private boolean misteri(long day, double hour) {
			boolean mine = label.equals("2") || label.equals("10");
			return mine && (HolyWeek.of(day) == HolyWeek.Phase.GOOD_FRIDAY && hour >= 14 || HolyWeek.of(day - 1) == HolyWeek.Phase.GOOD_FRIDAY && hour < 2.75);
		}

		/** In how many minutes the next buses of the timetable are at a point of the round, the first to come first: those of the next three hours, not more than some. */
		public List<Integer> waits(long day, double hour, double way, int most) {
			int now = (int) Math.floor(hour * 60), ride = (int) Math.round(way / length * minutes);
			List<Integer> out = new ArrayList<>();
			for (int before = 1; before >= 0; before--) { // after midnight those of the evening before are still about
				for (int t : departures(day - before)) {
					int wait = t + ride - now - before * DAY;
					if (wait >= 0 && wait <= SOON) {
						out.add(wait);
					}
				}
			}
			out.sort(null);
			return out.subList(0, Math.min(most, out.size()));
		}

		/** In how many minutes the next bus of the timetable is at a point of the round, or -1 when there is none in the next three hours. */
		public int next(long day, double hour, double way) {
			List<Integer> waits = waits(day, hour, way, 1);
			return waits.isEmpty() ? -1 : waits.getFirst();
		}

		/** Where a bus that is at a point of the round is going. */
		public String towards(double way) {
			return way < length * 0.5 ? to : from;
		}

		/** How far along the round the point nearest to a place is, at least so far on, and how far it is from it: {way, distance}. */
		public double[] nearest(double x, double z, double after) {
			double best = Double.MAX_VALUE, at = 0, walked = 0;
			for (int i = 1; i < route.size(); i++) {
				double[] a = route.get(i - 1), b = route.get(i);
				double dx = b[0] - a[0], dz = b[1] - a[1], l = Math.hypot(dx, dz), t = l == 0 ? 0 : Math.clamp(((x - a[0]) * dx + (z - a[1]) * dz) / (l * l), 0, 1);
				double w = walked + l * t, d = Math.hypot(a[0] + dx * t - x, a[1] + dz * t - z);
				if (w >= after && d < best) {
					best = d;
					at = w;
				}
				walked += l;
			}
			return new double[] {at, best};
		}
	}

	/** Where the buses stand before they leave, beside the bus station: the place of the board with all the departures. */
	public static final int TERMINAL_X = 1232, TERMINAL_Z = 430;
	public static final String TERMINAL_NAME = "Terminal";
	/** The bays of the terminal, where the buses stand with their nose to the north, one beside the other: the middle of each. */
	public static final double[][] BAYS = {{1211.5, 437.6}, {1217, 437}, {1222.5, 436.4}, {1228, 435.8}};
	private static final int DAY = 24 * 60, SOON = 180;
	/** Until when there are buses on the night of the Misteri, and every how many minutes, after the last of the timetable. */
	private static final int LATE = 26 * 60 + 45, EVERY = 20;
	private static volatile List<Linea> all;

	private Linee() {
	}

	/** Every line, in the order of their numbers. */
	public static List<Linea> all() {
		List<Linea> found = all;
		if (found == null) {
			synchronized (Linee.class) {
				if (all == null) {
					List<Linea> read = new ArrayList<>();
					try (InputStream in = Linee.class.getResourceAsStream("/data/trapani_mafia/autobus/linee.json")) {
						for (JsonElement e : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonArray("linee")) {
							read.add(new Linea(e.getAsJsonObject()));
						}
					} catch (IOException | NullPointerException e) {
						throw new IllegalStateException("linee.json", e);
					}
					all = List.copyOf(read);
				}
				found = all;
			}
		}
		return found;
	}

	public static Linea of(String label) {
		for (Linea l : all()) {
			if (l.label.equals(label)) {
				return l;
			}
		}
		return null;
	}

	/** Whether the summer timetable is in force: from the fifteenth of June to the twelfth of September. */
	/** Whether the buses are on strike: the strike of the day of the town ({@link it.trapanimafia.core.DailyEvents}), on weekdays. */
	public static boolean sciopero(long day) {
		return it.trapanimafia.core.DailyEvents.of(day) == it.trapanimafia.core.DailyEvents.Event.SCIOPERO;
	}

	/** Whether a departure is in the hours a strike leaves running, those of the day of the town: to work and back. */
	public static boolean garantita(int minute) {
		return it.trapanimafia.core.DailyEvents.guaranteed(minute / 60.0);
	}

	public static boolean summer(long day) {
		int doy = NameDays.dayOfYear(CityCalendar.cycleDay(day));
		return doy >= 165 && doy < 255;
	}

	/** The line of the shuttle to the airport of Birgi: its road and its hours are ours. */
	public static final String SHUTTLE = "BIRGI";

	/** Which timetable is in force: "festivo", "estate" or "inverno". */
	public static String table(long day) {
		return CityCalendar.weekday(day) == 6 || CityCalendar.holiday(day) ? "festivo" : summer(day) ? "estate" : "inverno";
	}

	/** Whether a place is the terminal. */
	public static boolean terminal(int x, int z) {
		return Math.hypot(x - TERMINAL_X, z - TERMINAL_Z) < 12;
	}

	/** The next bus of a line at a stop: how far along the round the stop is, in how many minutes, where it is going. */
	public record Passa(Linea line, double way, int minutes, String towards) {
	}

	/** How far along their round the lines pass by a place: the stop of each that is nearest, and the one over the street when it is as near. */
	private static double[] ways(Linea l, int x, int z, double within) {
		if (terminal(x, z)) {
			return new double[] {0};
		}
		double least = within;
		for (Fermata f : l.stops) {
			least = Math.min(least, Math.hypot(f.x - x, f.z - z));
		}
		double most = least >= within ? -1 : least + 6;
		return l.stops.stream().filter(f -> Math.hypot(f.x - x, f.z - z) <= most).mapToDouble(Fermata::way).toArray();
	}

	/** What the timetable promises at a stop, the first to come first. */
	public static List<Passa> at(int x, int z, double within, long day, double hour) {
		List<Passa> out = new ArrayList<>();
		for (Linea l : all()) {
			Passa best = null;
			for (double way : ways(l, x, z, within)) {
				int wait = l.next(day, hour, way);
				if (wait >= 0 && (best == null || wait < best.minutes)) {
					best = new Passa(l, way, wait, l.towards(way));
				}
			}
			if (best != null) {
				out.add(best);
			}
		}
		out.sort(java.util.Comparator.comparingInt(Passa::minutes));
		return out;
	}

	/** When the next bus of any line passes by a stop, today or tomorrow, in minutes from the midnight of its day; -1 when nothing stops there. */
	public static int first(int x, int z, double within, long day, double hour) {
		int now = (int) Math.floor(hour * 60), best = Integer.MAX_VALUE;
		for (Linea l : all()) {
			for (double way : ways(l, x, z, within)) {
				int ride = (int) Math.round(way / l.length * l.minutes);
				for (int after = 0; after < 2; after++) {
					for (int t : l.departures(day + after)) {
						best = t + ride + after * DAY >= now ? Math.min(best, t + ride + after * DAY) : best;
					}
				}
			}
		}
		return best == Integer.MAX_VALUE ? -1 : best % DAY;
	}
}
