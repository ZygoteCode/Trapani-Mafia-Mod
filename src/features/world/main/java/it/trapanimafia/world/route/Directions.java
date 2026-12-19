package it.trapanimafia.world.route;

import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums.RoadKind;
import it.trapanimafia.world.city.CityFeatures.Road;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.IntBinaryOperator;

/**
 * A walk told as one would tell it: along which street, for how long, where to turn and into what (NC-12). Made from the path on
 * the real streets ({@link StreetGraph}): the same street is one stretch however many pieces OpenStreetMap cuts it into, a few
 * metres without a name between two streets are part of the crossing, a bend is not a turn. Pure, tested in DirectionsTest.
 */
public final class Directions {
	/** What to do at the beginning of a stretch. */
	public enum Turn {
		/** The first stretch: set off. */
		START,
		STRAIGHT, SLIGHT_LEFT, LEFT, SHARP_LEFT, SLIGHT_RIGHT, RIGHT, SHARP_RIGHT,
		/** Up and down a flight of steps, whatever the side. */
		UP, DOWN,
		/** There: on this side of the street, or in front. */
		ARRIVE, ARRIVE_LEFT, ARRIVE_RIGHT;

		public String key() {
			return name().toLowerCase(Locale.ROOT);
		}

		public boolean arrival() {
			return this == ARRIVE || this == ARRIVE_LEFT || this == ARRIVE_RIGHT;
		}
	}

	/** What one walks along: its name, or null with what kind of way it is. */
	public record Way(String name, Kind kind) {
	}

	/** The ways without a name, as people call them. */
	public enum Kind {
		STREET, LANE, STEPS, PATH, TRACK, PIER, SQUARE, OPEN,
		/** A roundabout: part of the crossing, however long one goes round it. */
		ROUND;

		static Kind of(RoadKind kind) {
			return switch (kind) {
				case STEPS -> STEPS;
				case PEDESTRIAN, FOOTWAY, LIVING_STREET -> LANE;
				case PATH, CYCLEWAY -> PATH;
				case TRACK -> TRACK;
				case PIER, BREAKWATER -> PIER;
				default -> STREET;
			};
		}
	}

	/**
	 * One thing to do.
	 *
	 * @param at     how far along the path it is to be done
	 * @param metres how long one goes on before the next one
	 * @param point  the point of the path where it is
	 * @param ring   whether one gets there round a roundabout
	 */
	public record Step(Turn turn, Way way, double at, double metres, int point, double x, double z, boolean ring) {
	}

	/** A few metres without a name between two streets are the crossing, not a street. */
	private static final double CONNECTOR = 16, CRUMB = 7;
	/** How far before and after a crossing one looks to tell which way it turns. */
	private static final double LOOK = 9;

	private static final class Run {
		final Way way;
		/** From which leg to which (excluded) it goes, the crossing before it included; its own legs. */
		int start, end, body, bodyEnd;
		/** Whether there is a roundabout before it. */
		boolean ring;

		Run(Way way, int start, int end) {
			this.way = way;
			this.start = this.body = start;
			this.end = this.bodyEnd = end;
		}
	}

	private Directions() {
	}

	/** Where each point of a path is, in metres from its beginning. */
	public static double[] along(StreetGraph.Path path) {
		double[] s = new double[path.size()];
		for (int i = 1; i < s.length; i++) {
			s[i] = s[i - 1] + Math.hypot(path.x()[i] - path.x()[i - 1], path.z()[i] - path.z()[i - 1]);
		}
		return s;
	}

	/** The way a leg of a path goes along. */
	public static Way way(CityData data, int way) {
		int square = StreetGraph.Path.square(way);
		if (square >= 0) {
			return new Way(data.string(data.areas().get(square).name()), Kind.SQUARE);
		}
		if (way < 0) {
			return new Way(null, Kind.OPEN);
		}
		Road road = data.roads().get(way);
		int n = road.line().size() - 1;
		if (n > 2 && road.hasFlag(it.trapanimafia.world.city.CityEnums.FLAG_ONEWAY) && road.kind().carriesCars() && road.line().x(0) == road.line().x(n)
				&& road.line().z(0) == road.line().z(n)) {
			return new Way(null, Kind.ROUND);
		}
		return new Way(data.string(road.name()), Kind.of(road.kind()));
	}

	/**
	 * The things to do along a path.
	 *
	 * @param ground the height of the street at a place, to tell going up the steps from going down; null for a flat world
	 */
	public static List<Step> of(StreetGraph.Path path, CityData data, IntBinaryOperator ground) {
		List<Step> out = new ArrayList<>();
		int legs = path.size() - 1;
		if (legs < 1) {
			return out;
		}
		double[] s = along(path);
		List<Run> runs = new ArrayList<>();
		for (int i = 0; i < legs; i++) {
			Way w = way(data, path.way()[i]);
			Run before = runs.isEmpty() ? null : runs.getLast();
			if (before != null && same(before.way, w)) {
				before.end = before.bodyEnd = i + 1;
			} else {
				runs.add(new Run(w, i, i + 1));
			}
		}
		absorb(runs, s);
		pass(runs, path, s);
		for (int k = 0; k < runs.size(); k++) {
			Run run = runs.get(k);
			Turn turn = k == 0 ? Turn.START : turn(path, s, runs.get(k - 1).bodyEnd, run.body);
			if (run.way.kind == Kind.STEPS && ground != null) {
				int rise = height(path, ground, run.bodyEnd) - height(path, ground, run.body);
				if (Math.abs(rise) >= 2) {
					turn = rise > 0 ? Turn.UP : Turn.DOWN;
				}
			}
			out.add(step(path, s, turn, run.way, k == 0 ? 0 : run.start, run.ring));
			// a sharp turn where streets meet is worth telling even if the street keeps its name
			for (int i = run.body + 1; i < run.bodyEnd; i++) {
				if (path.meet()[i] && s[i] - s[out.getLast().point] > CRUMB && s[run.bodyEnd] - s[i] > CRUMB) {
					Turn bend = turn(path, s, i, i);
					if (bend != Turn.STRAIGHT && bend != Turn.SLIGHT_LEFT && bend != Turn.SLIGHT_RIGHT) {
						out.add(step(path, s, bend, run.way, i, false));
					}
				}
			}
		}
		// how long each one lasts, and the arrival
		double end = s[legs];
		for (int k = 0; k < out.size(); k++) {
			Step a = out.get(k);
			double next = k + 1 < out.size() ? out.get(k + 1).at : end;
			out.set(k, new Step(a.turn, a.way, a.at, next - a.at, a.point, a.x, a.z, a.ring));
		}
		out.add(new Step(arrival(path), out.getLast().way, end, 0, legs, path.x()[legs], path.z()[legs], false));
		return out;
	}

	private static Step step(StreetGraph.Path path, double[] s, Turn turn, Way way, int point, boolean ring) {
		return new Step(turn, way, s[point], 0, point, path.x()[point], path.z()[point], ring);
	}

	private static int height(StreetGraph.Path path, IntBinaryOperator ground, int point) {
		return ground.applyAsInt((int) Math.floor(path.x()[point]), (int) Math.floor(path.z()[point]));
	}

	private static boolean same(Way a, Way b) {
		return a.name != null ? a.name.equals(b.name) : b.name == null && a.kind == b.kind;
	}

	/** The short stretches go into the crossing before the next one, or into the last street. */
	private static void absorb(List<Run> runs, double[] s) {
		while (runs.size() > 1) {
			int worst = -1;
			double shortest = Double.MAX_VALUE;
			for (int k = 0; k < runs.size(); k++) {
				Run r = runs.get(k);
				double len = s[r.bodyEnd] - s[r.body];
				boolean crumb = r.way.kind == Kind.ROUND || r.way.kind == Kind.OPEN ? len < (r.way.kind == Kind.ROUND ? 400 : 40) : r.way.kind == Kind.STEPS ? len < 4 : len < (r.way.name == null ? CONNECTOR : CRUMB);
				if (crumb && len < shortest) {
					shortest = len;
					worst = k;
				}
			}
			if (worst < 0) {
				return;
			}
			Run gone = runs.remove(worst);
			if (worst == runs.size()) {
				runs.getLast().end = gone.end; // the last metres, to the door
			} else {
				runs.get(worst).start = gone.start;
				runs.get(worst).ring |= gone.ring || gone.way.kind == Kind.ROUND;
			}
			if (worst > 0 && worst < runs.size() && same(runs.get(worst - 1).way, runs.get(worst).way)) {
				Run b = runs.remove(worst), a = runs.get(worst - 1);
				a.end = b.end;
				a.bodyEnd = b.bodyEnd;
			}
		}
	}

	/** A square crossed straight by a street that goes on beyond it with the same name is part of that street. */
	private static void pass(List<Run> runs, StreetGraph.Path path, double[] s) {
		for (int k = 1; k + 1 < runs.size(); k++) {
			Run a = runs.get(k - 1), b = runs.get(k), c = runs.get(k + 1);
			if (a.way.name != null && same(a.way, c.way) && s[b.bodyEnd] - s[b.body] < 60 && b.way.kind != Kind.STEPS
					&& turn(path, s, a.bodyEnd, b.body) == Turn.STRAIGHT && turn(path, s, b.bodyEnd, c.body) == Turn.STRAIGHT) {
				a.end = c.end;
				a.bodyEnd = c.bodyEnd;
				runs.remove(k + 1);
				runs.remove(k);
				k--;
			}
		}
	}

	/** Which way one turns between the end of a stretch and the beginning of the next one. */
	private static Turn turn(StreetGraph.Path path, double[] s, int in, int out) {
		double[] a = at(path, s, Math.max(0, s[in] - LOOK)), b = at(path, s, Math.min(s[s.length - 1], s[out] + LOOK));
		double ix = path.x()[in] - a[0], iz = path.z()[in] - a[1], ox = b[0] - path.x()[out], oz = b[1] - path.z()[out];
		if (Math.hypot(ix, iz) < 0.5 || Math.hypot(ox, oz) < 0.5) {
			return Turn.STRAIGHT;
		}
		// east is x, south is z: turning to the right the angle grows
		double turn = Math.toDegrees(Math.atan2(oz, ox) - Math.atan2(iz, ix));
		turn = ((turn % 360) + 540) % 360 - 180;
		double size = Math.abs(turn);
		if (size < 25) {
			return Turn.STRAIGHT;
		}
		boolean right = turn > 0;
		if (size < 52) {
			return right ? Turn.SLIGHT_RIGHT : Turn.SLIGHT_LEFT;
		}
		return size < 130 ? right ? Turn.RIGHT : Turn.LEFT : right ? Turn.SHARP_RIGHT : Turn.SHARP_LEFT;
	}

	/** On which side of the last street the place is. */
	private static Turn arrival(StreetGraph.Path path) {
		int n = path.size() - 1;
		if (n < 2 || path.way()[n - 1] != StreetGraph.OFF) {
			return Turn.ARRIVE;
		}
		double dx = path.x()[n] - path.x()[n - 1], dz = path.z()[n] - path.z()[n - 1];
		double ix = path.x()[n - 1] - path.x()[n - 2], iz = path.z()[n - 1] - path.z()[n - 2];
		double side = ix * dz - iz * dx, ahead = ix * dx + iz * dz;
		if (Math.hypot(dx, dz) < 1.5 || Math.abs(side) < Math.abs(ahead) * 0.6) {
			return Turn.ARRIVE;
		}
		return side > 0 ? Turn.ARRIVE_RIGHT : Turn.ARRIVE_LEFT;
	}

	/** The point of a path that many metres from its beginning. */
	public static double[] at(StreetGraph.Path path, double[] s, double metres) {
		int lo = 0, hi = s.length - 1;
		while (lo + 1 < hi) {
			int mid = (lo + hi) >>> 1;
			if (s[mid] <= metres) {
				lo = mid;
			} else {
				hi = mid;
			}
		}
		if (hi == lo) {
			return new double[] {path.x()[lo], path.z()[lo]};
		}
		double len = s[hi] - s[lo], t = len == 0 ? 0 : Math.clamp((metres - s[lo]) / len, 0, 1);
		return new double[] {path.x()[lo] + (path.x()[hi] - path.x()[lo]) * t, path.z()[lo] + (path.z()[hi] - path.z()[lo]) * t};
	}

	/** Where on a path somebody is, and how far from it. */
	public record Progress(double at, double off) {
	}

	/**
	 * The nearest point of a path, not far from where one was a moment ago: where a walk passes twice by the same corner one does not
	 * jump ahead.
	 *
	 * @param from how far along one was, or a negative number to look at the whole path
	 */
	public static Progress progress(StreetGraph.Path path, double[] s, double x, double z, double from) {
		double bestAt = 0, bestOff = Double.MAX_VALUE;
		for (int i = 1; i < s.length; i++) {
			if (from >= 0 && (s[i] < from - 25 || s[i - 1] > from + 70)) {
				continue;
			}
			double ax = path.x()[i - 1], az = path.z()[i - 1], dx = path.x()[i] - ax, dz = path.z()[i] - az, len2 = dx * dx + dz * dz;
			double t = len2 == 0 ? 0 : Math.clamp(((x - ax) * dx + (z - az) * dz) / len2, 0, 1);
			double off = Math.hypot(ax + t * dx - x, az + t * dz - z);
			if (off < bestOff - 1e-9) {
				bestOff = off;
				bestAt = s[i - 1] + t * Math.sqrt(len2);
			}
		}
		return new Progress(bestAt, bestOff);
	}

	/** The next thing to do for who is that far along: the index in the list, at least 1 (the first one is setting off). */
	public static int next(List<Step> steps, double at) {
		for (int k = 1; k < steps.size(); k++) {
			if (steps.get(k).at > at + 2) {
				return k;
			}
		}
		return steps.size() - 1;
	}

	/**
	 * What to show to who is that far along: the next turn, or the next street one goes straight into when it is near. "Straight on" a
	 * long way ahead is no help, the turn after it is.
	 */
	public static int shown(List<Step> steps, double at) {
		int k = next(steps, at);
		if (steps.get(k).turn == Turn.STRAIGHT && steps.get(k).at - at > 45) {
			while (k + 1 < steps.size() && steps.get(k).turn == Turn.STRAIGHT) {
				k++;
			}
		}
		return k;
	}

	/** Metres as one says them: by fives when near, by tens, then by hundreds. */
	public static int round(double metres) {
		return (int) (metres < 10 ? Math.max(0, Math.round(metres)) : metres < 100 ? Math.round(metres / 5) * 5 : metres < 1000 ? Math.round(metres / 10) * 10
				: Math.round(metres / 100) * 100);
	}

	/** How long one walks, in minutes of the player's clock: a Minecraft citizen goes 4.3 blocks a second. */
	public static int minutes(double metres) {
		return (int) Math.max(1, Math.round(metres / 4.3 / 60));
	}
}
