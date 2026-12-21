package it.trapanimafia.events.autisti;

import it.trapanimafia.world.signals.Linee;

import java.util.List;

/**
 * The shifts of a player at the wheel (phase 19 [UL-41]): a run of a line of the town (the bus or the small electric «pollicino») taken at the terminal a few
 * minutes before it leaves, with the minute it is due at each stop by the timetable; the points of punctuality at each stop, never for leaving early; the
 * pay of the run by them; and the taxi meter: the flag fall, the kilometres, the minutes of waiting, the supplement at night and on feasts. Figures of the
 * game. Pure.
 */
public final class TurnoAutista {
	/** Cents for a whole run of the bus and of the pollicino, all on time; half of it if never on time. */
	public static final long PAGA_BUS = 1800, PAGA_POLLICINO = 1200;
	/** How soon a run may be taken before it leaves, in minutes. */
	public static final int LEAD_MIN = 5, LEAD_MAX = 50;
	/** The taxi meter, in cents: flag fall, a kilometre, a minute of waiting, the supplement at night or on a feast. */
	public static final long BASE = 500, PER_KM = 120, PER_MINUTO = 40, NOTTE = 250;

	/** A run: the line and the minute it leaves the terminal. */
	public record Corsa(Linee.Linea line, int departure) {
	}

	private TurnoAutista() {
	}

	/** The next run to take at the terminal: of the buses or of the small ones, the first that leaves between five and fifty minutes from now. */
	public static Corsa next(List<Linee.Linea> lines, long day, int now, boolean small) {
		Corsa best = null;
		for (Linee.Linea l : lines) {
			if (l.coach || l.small != small) {
				continue;
			}
			int[] departures = l.departures(day);
			if (departures == null) {
				continue;
			}
			for (int d : departures) {
				if (d >= now + LEAD_MIN && d <= now + LEAD_MAX && (best == null || d < best.departure())) {
					best = new Corsa(l, d);
				}
			}
		}
		return best;
	}

	/** The minute a run is due at a stop, by the timetable: the round's minutes shared along its length. */
	public static int due(Corsa c, Linee.Fermata stop) {
		return c.departure() + (int) Math.round(c.line().minutes * stop.way() / Math.max(1, c.line().length));
	}

	/** The points of a stop by the minutes late: three within one, two within three, one within six; none when early, nor when later. */
	public static int points(int late) {
		if (late < -1) {
			return 0;
		}
		int a = Math.abs(late);
		return a <= 1 ? 3 : a <= 3 ? 2 : a <= 6 ? 1 : 0;
	}

	/** The pay of a run by its points: half the base never on time, all of it always. */
	public static long pay(boolean small, int points, int stops) {
		long base = small ? PAGA_POLLICINO : PAGA_BUS;
		double share = stops <= 0 ? 0 : Math.min(1, points / (3.0 * stops));
		return Math.round(base * (0.5 + 0.5 * share));
	}

	/** What the meter says: the blocks driven with the client on board, the minutes waited, at night or on a feast. */
	public static long tassametro(double blocks, int waited, boolean nightOrFeast) {
		return BASE + Math.round(blocks / 1000.0 * PER_KM) + Math.max(0, waited) * PER_MINUTO + (nightOrFeast ? NOTTE : 0);
	}

	public static boolean night(double hour) {
		return hour >= 22 || hour < 6;
	}
}
