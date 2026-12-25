package it.trapanimafia.world.live.treno;

import java.util.ArrayList;
import java.util.List;
import java.util.function.LongPredicate;

/**
 * The trains by Milo and Segesta, when the line has opened again (phase 20 [PV-8]): three a day each way between Trapani and Palermo. The clock of the town runs seventy-two times faster than its
 * trains, that would take a day to get to Alcamo: so a train is where the timetable says at the stations and round them, and the haze takes it between one and the next. Pure, but for whether
 * the line is open.
 */
public final class TreniMilo {
	/** A place where one sees it go by. */
	private record Luogo(String id, double s, int minuti, boolean ferma) {
	}

	/** Whether the line is open on a day: the province knows (on the screens the server says so, CalendarSync). */
	public static volatile LongPredicate aperta = day -> false;

	/** From the station of Trapani, in minutes. */
	private static final List<Luogo> LUOGHI = List.of(new Luogo("trapani", 44, 0, true), luogo("milo", 8, false), luogo("fulgatore", 19, false), luogo("bruca", 28, false), luogo("segesta", 32, true),
			luogo("calatafimi", 37, true), luogo("alcamo", 52, true));
	/** When they leave Trapani, and when they come in, in hours. */
	private static final double[] PARTE = {5.5, 11.5, 17.5}, ARRIVA = {9.4, 15.4, 21.4};
	/** How far from a station one still sees a train, in blocks; how long it stands there, how long the haze takes, in ticks. */
	private static final double VISTA = 1_100, SOSTA = 300, FOSCHIA = 260;

	private TreniMilo() {
	}

	private static Luogo luogo(String id, int minutes, boolean stops) {
		return new Luogo(id, LineaMilo.stazione(id).s(), minutes, stops);
	}

	private static double ora(long day, double hour) {
		return day * 24000.0 - 6000 + hour * 1000;
	}

	public static List<Double> departures(long day) {
		return orari(day, PARTE);
	}

	public static List<Double> arrivals(long day) {
		return orari(day, ARRIVA);
	}

	private static List<Double> orari(long day, double[] hours) {
		List<Double> out = new ArrayList<>();
		for (double h : hours) {
			if (aperta.test(day)) {
				out.add(ora(day, h));
			}
		}
		return out;
	}

	/** A train at a moment: the middle of it along the line, which way it goes, how fast, how much of it one sees. */
	public record Treno(long run, boolean out, double middle, double speed, float fade) implements Convoglio {
		@Override
		public double[] car(int k) {
			double sign = out ? 1 : -1, half = Treni.CAR / 2, s = middle + sign * (half - k * Treni.CAR);
			double[] a = LineaMilo.at(s - sign * (half - 2)), b = LineaMilo.at(s + sign * (half - 2));
			double ya = rotaia(s - sign * (half - 2)), yb = rotaia(s + sign * (half - 2)), dx = b[0] - a[0], dz = b[1] - a[1];
			return new double[] {(a[0] + b[0]) / 2, (ya + yb) / 2, (a[1] + b[1]) / 2, Math.toDegrees(Math.atan2(-dx, dz)), Math.toDegrees(Math.atan2(yb - ya, Math.hypot(dx, dz)))};
		}
	}

	/** How high the rails are over the block of the bed. */
	public static final double ROTAIA = 1.3;

	/** The top of the rails so far along the line. */
	public static double rotaia(double s) {
		return LineaMilo.quota(s) + ROTAIA;
	}

	/** Every train one may see somewhere along the line at a moment. */
	public static List<Treno> at(double clock) {
		List<Treno> out = new ArrayList<>(4);
		long today = (long) Math.floor((clock + 6000) / 24000);
		for (long day = today - 1; day <= today; day++) {
			if (!aperta.test(day)) {
				continue;
			}
			for (int k = 0; k < PARTE.length; k++) {
				for (Luogo l : LUOGHI) {
					passa(out, day, k, l, true, clock);
					passa(out, day, k, l, false, clock);
				}
			}
		}
		return out;
	}

	private static void passa(List<Treno> all, long day, int k, Luogo l, boolean out, double clock) {
		double when = out ? ora(day, PARTE[k]) + l.minuti * 1000 / 60.0 : ora(day, ARRIVA[k]) - l.minuti * 1000 / 60.0, t = clock - when, sign = out ? 1 : -1;
		long run = 100_000 + (day * 8 + k) * 16 + LUOGHI.indexOf(l) * 2L + (out ? 0 : 1);
		if (!l.ferma) {
			double far = Treni.TOP * t;
			if (Math.abs(far) < VISTA) {
				all.add(new Treno(run, out, l.s + sign * far, Treni.TOP, foschia(VISTA / Treni.TOP - Math.abs(t))));
			}
			return;
		}
		boolean end = l.minuti == 0; // at Trapani it begins, or ends: it stands at the platform between one run and the next
		double run_ = Treni.travel(VISTA);
		if (end && out && t < 0) {
			double before = k == 0 ? -1_400 : ora(day, ARRIVA[k - 1]) - when;
			if (t >= before && k == 0) {
				all.add(new Treno(run, true, l.s, 0, foschia(t - before)));
			}
			return;
		}
		if (end && !out && t >= 0) {
			double until = k + 1 < PARTE.length ? ora(day, PARTE[k + 1]) - when : ora(day, 23.9) - when;
			if (t < until) {
				all.add(new Treno(run, true, l.s, 0, k + 1 < PARTE.length ? 1 : foschia(until - t)));
			}
			return;
		}
		double in = end ? 0 : SOSTA / 2, go = t - in, come = t + in;
		if (come < 0) {
			if (come > -run_) {
				double gone = Treni.gone(come + run_, VISTA);
				all.add(new Treno(run, out, l.s - sign * (VISTA - gone), speed(come + run_), foschia(come + run_)));
			}
		} else if (go < 0) {
			all.add(new Treno(run, out, l.s, 0, 1));
		} else if (go < run_) {
			all.add(new Treno(run, out, l.s + sign * Treni.gone(go, VISTA), speed(go), foschia(run_ - go)));
		}
	}

	private static double speed(double t) {
		return Math.min(Treni.TOP, Math.min(Treni.PUSH * t, Treni.PUSH * (Treni.travel(VISTA) - t)));
	}

	private static float foschia(double left) {
		return (float) Math.clamp(left / FOSCHIA, 0, 1);
	}
}
