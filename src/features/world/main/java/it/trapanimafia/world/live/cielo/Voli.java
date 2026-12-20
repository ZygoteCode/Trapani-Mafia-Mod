package it.trapanimafia.world.live.cielo;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.CityWeather;
import it.trapanimafia.core.DailyEvents;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.cielo.Volo.Aereo;
import it.trapanimafia.world.live.mare.Navigazione;

import java.util.ArrayList;
import java.util.List;

/**
 * What flies over Trapani (phase 9 [10]): the airport of Birgi is twelve kilometres to the south, and its flights pass over the sea before the town; some mornings a
 * pair of fighters of the base. The arrivals bring the visitors who come with a suitcase (residents/Visitors): the shuttle takes them to the terminal.
 */
public final class Voli {
	/** The runway of Birgi. */
	private static final double X = -2529, Z = 11740, GROUND = 70;
	/** In from the north over the gulf of Bonagia, past Torre di Ligny, and down over the sea of the Stagnone. */
	private static final double[][] LANDING = {{9000, 2700, -17000}, {3500, 1900, -9500}, {-2900, 1150, -2900}, {-7300, 760, 2300}, {-7400, 480, 7000}, {X - 1400, GROUND + 130, Z - 1200}, {X, GROUND, Z}};
	/** Off to the north-west, a wide turn to the right over the town, and away over Erice. */
	private static final double[][] TAKE_OFF = {{X, GROUND, Z}, {X - 1700, GROUND + 260, Z - 1450}, {-6300, 620, 6900}, {-5400, 980, 2300}, {-1500, 1350, -1300}, {4600, 2000, -5200}, {15500, 3500, -11000}};
	private static final double[][] PATROL = {{X, GROUND, Z}, {-5200, 420, 8900}, {-9200, 620, 3600}, {-5900, 560, -2100}, {1500, 720, -3600}, {9500, 1300, -8200}};
	/** When they land and when they leave, in hours; in summer there are more. */
	static final double[] ARRIVALS = {8.2, 12.6, 16.3, 21.1}, SUMMER_ARRIVALS = {8.2, 10.4, 12.6, 14.9, 16.3, 18.8, 21.1}, DEPARTURES = {7.1, 9.4, 13.7, 17.4}, SUMMER_DEPARTURES = {7.1, 9.4, 11.5, 13.7, 15.6, 17.4, 19.9};

	private Voli() {
	}

	/** The hours at which a flight lands on a day: with the maestrale none does. */
	public static double[] arrivals(long day) {
		return CityWeather.of(day) == CityWeather.Wind.MAESTRALE ? new double[0] : DailyEvents.summer(day) ? SUMMER_ARRIVALS : ARRIVALS;
	}

	/** The hours at which a flight leaves on a day: with the maestrale none does. */
	public static double[] departures(long day) {
		return CityWeather.of(day) == CityWeather.Wind.MAESTRALE ? new double[0] : DailyEvents.summer(day) ? SUMMER_DEPARTURES : DEPARTURES;
	}

	/** Whether the fighters fly: some working mornings, never on a feast nor on the day of memory. */
	static boolean patrol(long day) {
		return CityCalendar.weekday(day) < 5 && !CityCalendar.solemn(day) && !CityCalendar.holiday(day) && Math.floorMod(CityHash.mix(day * 7 + 37), 4L) == 0;
	}

	private static long madeFor = Long.MIN_VALUE;
	private static List<Volo> made = List.of();

	/** The flights of a day. */
	static synchronized List<Volo> of(long day) {
		if (day != madeFor) {
			List<Volo> out = new ArrayList<>();
			for (double hour : arrivals(day)) {
				// it is made once to know how long it takes: it lands at its hour
				Volo v = new Volo(Aereo.LINEA, LANDING, 0, 0, 0);
				out.add(new Volo(Aereo.LINEA, LANDING, Navigazione.clock(day, hour) - v.to, 0, 0));
			}
			for (double hour : departures(day)) {
				out.add(new Volo(Aereo.LINEA, TAKE_OFF, Navigazione.clock(day, hour), 0, 0));
			}
			if (patrol(day)) {
				double at = Navigazione.clock(day, 10.2 + Math.floorMod(CityHash.mix(day), 10L) * 0.12);
				out.add(new Volo(Aereo.CACCIA, PATROL, at, 0, 0));
				out.add(new Volo(Aereo.CACCIA, PATROL, at, 34, 46));
			}
			madeFor = day;
			made = List.copyOf(out);
		}
		return made;
	}

	/** Those that are in the sky at a moment. */
	public static List<Volo> at(double clock) {
		List<Volo> out = new ArrayList<>();
		for (Volo v : of((long) Math.floor((clock + 6000) / 24000))) {
			if (v.at(clock) != null) {
				out.add(v);
			}
		}
		return out;
	}
}
