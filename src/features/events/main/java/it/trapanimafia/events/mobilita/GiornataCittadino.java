package it.trapanimafia.events.mobilita;

import it.trapanimafia.world.signals.Linee;

import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleUnaryOperator;
import java.util.function.IntFunction;

/**
 * The day of a citizen told by where they go (phase 19 [UL-45]): from what they do hour by hour, the pieces of the day still at a place and those on the way,
 * how one goes there (on foot when it is near, by moped, by car, by the bus of a real line when it passes by both ends), how long it takes with the traffic
 * of that hour, how much of it is queue, which stops. The means follow the age and a stable choice for each person; speeds and shares are the game's own,
 * declared. Pure.
 */
public final class GiornataCittadino {
	public enum Mezzo {
		A_PIEDI, AUTOBUS, MOTORINO, AUTO, PASSAGGIO
	}

	/** What one does from a minute of the day, and where. */
	public record Momento(int from, String what, int x, int z) {
	}

	/** A piece of the day: at something ({@code mezzo} null) or on the way to it; the metres, the minutes of queue, for the bus its line, the stops, how many. */
	public record Pezzo(int from, int to, String what, Mezzo mezzo, int metres, int queue, String line, String up, String down, int stops) {
		public int minutes() {
			return to - from;
		}
	}

	/** The day in figures: minutes on the way, of them in a queue, metres, stops by bus. */
	public record Conto(int travel, int queue, int metres, int stops) {
	}

	/** How far a place is from another along the streets, in metres. */
	@FunctionalInterface
	public interface Strade {
		double metres(double ax, double az, double bx, double bz);
	}

	public static final int DAY = 1440;
	/** Metres in a minute: on foot, by moped, by car in the town. Under this many metres one always walks; over these one walks no more by choice. */
	static final double PIEDI = 75, MOTORINO = 420, AUTO = 330, VICINO = 700, LONTANO = 1_800;
	/** Beyond an hour on foot nobody walks: who has nothing to drive and no bus gets a lift, from a colleague or from home, and waits a little for it. */
	static final double TROPPO = 4_500, PASSA_A_PRENDERTI = 6;
	/** How far from the line one still takes the bus, how long one waits at most, in metres and minutes. */
	static final double ALLA_LINEA = 380;
	static final int ATTESA = 25;

	/** A way there. */
	record Viaggio(Mezzo mezzo, int minutes, int queue, String line, String up, String down, int stops) {
		static Viaggio of(Mezzo m, double minutes, double queue) {
			return new Viaggio(m, Math.max(1, (int) Math.round(minutes)), (int) Math.round(queue), "", "", "", 0);
		}
	}

	private GiornataCittadino() {
	}

	/** The moments of a day from what one does every so many minutes: a new one where the thing or the place changes. */
	public static List<Momento> moments(IntFunction<Momento> at, int step) {
		List<Momento> out = new ArrayList<>();
		for (int minute = 0; minute < DAY; minute += step) {
			Momento m = at.apply(minute);
			Momento last = out.isEmpty() ? null : out.getLast();
			if (last == null || !last.what().equals(m.what()) || last.x() != m.x() || last.z() != m.z()) {
				out.add(new Momento(minute, m.what(), m.x(), m.z()));
			}
		}
		return out;
	}

	/** Whether somebody has a moped, a car: always the same for the same person; a moped is of the young, a car of the grown. */
	static boolean moped(int age, long seed) {
		return age >= 15 && age <= 38 && Math.floorMod(seed >>> 3, 100L) < 42;
	}

	static boolean car(int age, long seed) {
		return age >= 20 && age <= 82 && Math.floorMod(seed >>> 17, 100L) < 64;
	}

	/** The bus from a place to another at a minute of a day, by the line that takes least with the walk and the wait; null when none passes near both. */
	static Viaggio bus(List<Linee.Linea> lines, long day, int minute, double ax, double az, double bx, double bz) {
		Viaggio best = null;
		for (Linee.Linea l : lines) {
			if (l.coach || l.stops.size() < 3) {
				continue;
			}
			Linee.Fermata up = null, down = null;
			double du = ALLA_LINEA, dd = ALLA_LINEA;
			for (Linee.Fermata f : l.stops) {
				double d = Math.hypot(f.x() - ax, f.z() - az);
				if (d < du) {
					du = d;
					up = f;
				}
			}
			if (up == null) {
				continue;
			}
			for (Linee.Fermata f : l.stops) {
				double d = Math.hypot(f.x() - bx, f.z() - bz);
				if (f.way() > up.way() && d < dd) {
					dd = d;
					down = f;
				}
			}
			if (down == null) {
				continue;
			}
			int there = (int) Math.ceil(du * 1.25 / PIEDI);
			double hour = (minute + there) / 60.0;
			int wait = l.next(day + (long) Math.floor(hour / 24), hour % 24, up.way());
			if (wait < 0 || wait > ATTESA) {
				continue;
			}
			int ride = Math.max(1, (int) Math.round(l.minutes * (down.way() - up.way()) / Math.max(1, l.length))), late = l.late(day, hour % 24, up.way());
			int all = there + wait + ride + (int) Math.ceil(dd * 1.25 / PIEDI), stops = 0;
			for (Linee.Fermata f : l.stops) {
				stops += f.way() > up.way() && f.way() <= down.way() ? 1 : 0;
			}
			if (best == null || all < best.minutes()) {
				best = new Viaggio(Mezzo.AUTOBUS, all, late, l.label, up.name(), down.name(), stops);
			}
		}
		return best;
	}

	/**
	 * How somebody goes so many metres at a minute of a day, and what it takes with the traffic of the hour.
	 *
	 * @param moped, car whether the moped, the car stand here now
	 * @param back       whether one goes home from where one left them: they are not left there
	 */
	static Viaggio trip(int age, boolean moped, boolean car, boolean back, long day, int minute, double ax, double az, double bx, double bz, double metres, List<Linee.Linea> lines,
						DoubleUnaryOperator traffic) {
		Viaggio foot = Viaggio.of(Mezzo.A_PIEDI, metres / PIEDI, 0);
		if (metres < VICINO && !(back && (moped || car))) {
			return foot;
		}
		double jam = Math.clamp(traffic.applyAsDouble(minute / 60.0), 0, 1);
		if (moped) {
			double free = metres / MOTORINO;
			return Viaggio.of(Mezzo.MOTORINO, free * (1 + 0.3 * jam) + 1, free * 0.3 * jam);
		}
		Viaggio bus = bus(lines, day, minute, ax, az, bx, bz);
		if (car && (back || metres > LONTANO || bus == null)) {
			double free = metres * 1.1 / AUTO, queue = free * 1.2 * jam, park = 2 + 4 * jam;
			return Viaggio.of(Mezzo.AUTO, free + queue + park, queue);
		}
		// the bus, when it is worth it: always for the old, for the others when it beats their legs
		if (bus != null && (age >= 70 || bus.minutes() < foot.minutes())) {
			return bus;
		}
		if (metres > TROPPO) {
			double free = metres * 1.1 / AUTO, queue = free * 1.2 * jam;
			return Viaggio.of(Mezzo.PASSAGGIO, PASSA_A_PRENDERTI + free + queue, queue);
		}
		return foot;
	}

	/**
	 * The pieces of a day, one after the other from midnight to midnight. The moped and the car sleep at home, go where they are driven and wait there.
	 *
	 * @param seed    what is always the same of the person
	 * @param traffic the share of the most traffic at an hour (ProfiloTraffico)
	 */
	public static List<Pezzo> build(List<Momento> moments, int age, long seed, long day, List<Linee.Linea> lines, Strade streets, DoubleUnaryOperator traffic) {
		List<Pezzo> out = new ArrayList<>();
		Momento home = moments.getFirst();
		int[] moped = moped(age, seed) ? new int[] {home.x(), home.z()} : null, car = car(age, seed) ? new int[] {home.x(), home.z()} : null;
		for (int k = 0; k < moments.size(); k++) {
			Momento m = moments.get(k);
			int from = m.from(), to = k + 1 < moments.size() ? moments.get(k + 1).from() : DAY;
			Momento before = k == 0 ? null : moments.get(k - 1);
			if (before != null && Math.hypot(m.x() - before.x(), m.z() - before.z()) > 40) {
				double metres = Math.max(Math.hypot(m.x() - before.x(), m.z() - before.z()), streets.metres(before.x() + 0.5, before.z() + 0.5, m.x() + 0.5, m.z() + 0.5));
				boolean mopedHere = here(moped, before), carHere = here(car, before), back = here(new int[] {home.x(), home.z()}, m) && !here(new int[] {home.x(), home.z()}, before);
				Viaggio v = trip(age, mopedHere, carHere, back, day, from, before.x(), before.z(), m.x(), m.z(), metres, lines, traffic);
				if (v.mezzo() == Mezzo.MOTORINO) {
					moped = new int[] {m.x(), m.z()};
				} else if (v.mezzo() == Mezzo.AUTO) {
					car = new int[] {m.x(), m.z()};
				}
				int arrives = Math.min(to, from + v.minutes());
				out.add(new Pezzo(from, arrives, m.what(), v.mezzo(), (int) Math.round(metres), Math.min(v.queue(), arrives - from), v.line(), v.up(), v.down(), v.stops()));
				from = arrives;
			}
			if (to > from) {
				out.add(new Pezzo(from, to, m.what(), null, 0, 0, "", "", "", 0));
			}
		}
		return out;
	}

	private static boolean here(int[] thing, Momento place) {
		return thing != null && Math.hypot(thing[0] - place.x(), thing[1] - place.z()) <= 40;
	}

	public static Conto count(List<Pezzo> day) {
		int travel = 0, queue = 0, metres = 0, stops = 0;
		for (Pezzo p : day) {
			if (p.mezzo() != null) {
				travel += p.minutes();
				queue += p.queue();
				metres += p.metres();
				stops += p.stops();
			}
		}
		return new Conto(travel, queue, metres, stops);
	}
}
