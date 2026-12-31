package it.trapanimafia.residents.sim;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.guide.Bottega;
import it.trapanimafia.world.guide.Luoghi;

import java.util.Arrays;

/**
 * Who is behind the counter, and when (phase 33). The shops have had their own hours since phase 22; those who work there went on with the hours of their trade, and half of the time a supermarket was open with
 * nobody in it, and a baker's every afternoon. Now one works when the place is open, and where that is too long for one they relieve each other.
 */
public final class Turni {
	/** Beyond so many hours a day is too long for one person, if there is another. */
	private static final double LUNGA = 9.6;
	/** From so many hours on a place never shuts: a hotel, the pharmacy whose turn it is. */
	private static final double SEMPRE = 20;
	/** How long before the opening one is there: to put on the apron; in a kitchen, to cook. */
	private static final double PRIMA = 0.25, CUCINA = 0.9, ALL_ASTA = 5.5;
	/** When the clerks of an office are at lunch. */
	private static final double PRANZO = 13.5, TORNA = 15.5;

	private Turni() {
	}

	/** Whether somebody of a trade serves who comes in: they are there when the place is open, and not by the hours of an office. */
	private static boolean serve(Profession.Schedule trade) {
		return switch (trade) {
			case SHOP, SHOP_EARLY, RESTAURANT, BAKERY, MARKET -> true;
			default -> false;
		};
	}

	/** The hours of the place where somebody works, on a day; null when they work nowhere in particular, or in a place without hours. */
	private static double[] ore(Resident r, long day) {
		Poi place = r.work().poiRef() == 0 ? null : Luoghi.di(r.work().poiRef(), r.work().x(), r.work().z());
		return place == null ? null : Bottega.di(place.kind(), place.osmRef(), day).ore();
	}

	/** Whether the place somebody serves in says when they work: outside its hours they are not there, whatever others of the trade do. */
	public static boolean propri(Resident r, long day) {
		return serve(r.profession().schedule()) && ore(r, day) != null;
	}

	/** Whether who serves in a place with its own hours is there at an hour (0 to 24) of a day. */
	public static boolean alBanco(Resident r, long day, double hour) {
		Profession.Schedule trade = r.profession().schedule();
		if (!serve(trade)) {
			return false;
		}
		double[] today = ore(r, day), before = hour < 8 ? ore(r, day - 1) : null;
		return today != null && dentro(turno(trade, today, numero(r), quanti(r), day), hour) || before != null && dentro(turno(trade, before, numero(r), quanti(r), day - 1), hour + 24);
	}

	private static int numero(Resident r) {
		return r.turno >= 0 ? r.turno : (int) Math.floorMod(r.id().getMostSignificantBits(), 2L);
	}

	private static int quanti(Resident r) {
		return r.turno >= 0 ? r.colleghi : 2;
	}

	/**
	 * Of an office, a bank, a museum: whether it is open outside the hours of the clerks, at lunch or on a Saturday, and it is somebody's turn to be there. Where it is open day and night (a police station, a
	 * harbour) the shifts are others'.
	 */
	public static boolean guardia(Resident r, long day, double hour) {
		double[] open = ore(r, day);
		if (open == null || !dentro(open, hour) || aperto(open) >= SEMPRE) {
			return false;
		}
		return quanti(r) == 1 || Math.floorMod(numero(r) + day + (hour >= PRANZO && hour < TORNA ? 1 : 0), 2L) == 0;
	}

	private static double aperto(double[] open) {
		double all = 0;
		for (int k = 0; k + 1 < open.length; k += 2) {
			all += open[k + 1] - open[k];
		}
		return all;
	}

	private static boolean dentro(double[] hours, double hour) {
		for (int k = 0; k + 1 < hours.length; k += 2) {
			if (hour >= hours[k] && hour < hours[k + 1]) {
				return true;
			}
		}
		return false;
	}

	/**
	 * The hours of one of those who work in a place, out of those it is open: pairs from-to, the last may go into the night after. Who is alone is there as long as it is open, and eats behind the counter.
	 * Pure.
	 *
	 * @param rank which one they are, from 0
	 * @param staff how many they are
	 */
	static double[] turno(Profession.Schedule trade, double[] open, int rank, int staff, long day) {
		if (open.length < 2) {
			return new double[0];
		}
		double all = aperto(open);
		if (trade == Profession.Schedule.BAKERY && rank % 2 == 0) {
			return staff > 1 ? new double[] {3, 11} : prima(open, 3.5); // at the oven while the town sleeps; who is alone goes on at the counter
		}
		if (all >= SEMPRE) {
			return staff == 1 ? new double[] {8, 22} : staff == 2 ? rank == 0 ? new double[] {8, 20} : new double[] {20, 32} : new double[] {6 + rank % 3 * 8, 14 + rank % 3 * 8};
		}
		double[] mine = open;
		if (staff > 1 && all > LUNGA) {
			mine = parte(open, cambio(open), rank % 2 == 0);
		} else if (staff > 1 && (CityCalendar.weekday(day) == 6 || CityCalendar.holiday(day)) && Math.floorMod(Math.floorDiv(day, 7L) + rank, 2L) != 0) {
			return new double[0]; // a Sunday each
		}
		if (mine.length == 0) {
			return new double[0];
		}
		// who sells fruit and fish has been to the auction before
		return prima(mine, trade == Profession.Schedule.MARKET && mine[0] < 10 ? Math.min(ALL_ASTA, mine[0]) : mine[0] - (trade == Profession.Schedule.RESTAURANT ? CUCINA : PRIMA));
	}

	/** Where one relieves the other: after the long pause, or half way. */
	private static double cambio(double[] open) {
		double wide = 0, after = 0;
		for (int k = 2; k < open.length; k += 2) {
			if (open[k] - open[k - 1] > wide) {
				wide = open[k] - open[k - 1];
				after = open[k];
			}
		}
		return wide >= 1.5 ? after : (open[0] + open[open.length - 1]) / 2;
	}

	/** What is open before an hour, or from it on. */
	private static double[] parte(double[] open, double change, boolean before) {
		double[] out = new double[open.length];
		int n = 0;
		for (int k = 0; k + 1 < open.length; k += 2) {
			double a = before ? open[k] : Math.max(open[k], change), b = before ? Math.min(open[k + 1], change) : open[k + 1];
			if (b > a) {
				out[n++] = a;
				out[n++] = b;
			}
		}
		return Arrays.copyOf(out, n);
	}

	/** The same hours, but beginning at {@code from}; and back a little before each opening. */
	private static double[] prima(double[] hours, double from) {
		double[] out = hours.clone();
		for (int k = 2; k < out.length; k += 2) {
			out[k] = Math.max(out[k - 1], out[k] - PRIMA);
		}
		out[0] = from;
		return out;
	}

	/** Whether somebody has the night, in a place that never shuts: they sleep in the morning. */
	static boolean diNotte(Resident r, long day) {
		double[] open = propri(r, day) ? ore(r, day) : null;
		return open != null && aperto(open) >= SEMPRE && (quanti(r) == 2 && numero(r) == 1 || quanti(r) > 2 && numero(r) % 3 == 2);
	}
}
