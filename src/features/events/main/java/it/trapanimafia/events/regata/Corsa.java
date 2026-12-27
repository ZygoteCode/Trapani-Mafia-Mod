package it.trapanimafia.events.regata;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.residents.gen.Quartiere;
import it.trapanimafia.world.city.LandMask;
import it.trapanimafia.world.gen.CityHash;

import java.util.ArrayList;
import java.util.List;

/**
 * The race of the regatta (phase 16 [NC-93]), as a pure function of the day and of the clock: the course out at sea before the quay of the
 * Lungomare, four lanes, the crews of four quarters, and how far each boat is at every tick, with its strength and its spurts, so that they pass
 * one another and the one that crosses the line first is the same for whoever looks. The boats line up at a quarter to six, go at six, and row
 * three metres a second, as the gozzi do: about a minute and a half of our time for the course.
 */
public final class Corsa {
	/** The hours: the boats at the start, the start, when everything is put away. */
	public static final double LINE_UP = 17.75, START = 18.0, END = 19.5;
	public static final int LANES = 4;
	/** Blocks between two lanes, and the length of the course. */
	public static final double LANE = 7, LENGTH = 200;
	/** How far the boats glide on after the line. */
	public static final double RUN_OUT = 14;
	/** Blocks a tick of a crew of middling strength: three metres a second. */
	static final double PACE = 0.16;
	/** The pace of a middling crew, in blocks a tick: for who sits at an oar (phase 32 [NC3-111]). */
	public static double passo() {
		return PACE;
	}

	/** The colours of the boats, lane by lane (the textures of the model). */
	public static final String[] COLOURS = {"azzurro", "rosso", "verde", "giallo"};

	/** What the crew is doing. */
	public enum Atto {
		FERMO, VOGA, FESTA
	}

	/**
	 * The course: where the middle lane starts, the way it goes (a unit step), its length. The lanes lie side by side, the first nearest to the quay.
	 */
	public record Percorso(double x, double z, double dx, double dz, double length) {
		/** A point of a lane, {@code along} blocks from the start. */
		public double[] at(double along, int lane) {
			double side = (lane - (LANES - 1) / 2.0) * LANE;
			return new double[] {x + dx * along - dz * side, z + dz * along + dx * side};
		}

		/** The yaw of the game for a boat going along the course: 0 south, 90 west. */
		public float yaw() {
			return (float) Math.toDegrees(Math.atan2(-dx, dz));
		}

		public double[] middle() {
			return at(length / 2, 0);
		}
	}

	private Corsa() {
	}

	/**
	 * The course before a quay: from its middle the nearest open sea, a straight line along the coast, as near as it can be: further out, turned
	 * a little with the coast, moved along it, until every lane, with the room of the oars, is water. Null where there is no such sea. Pure.
	 */
	public static Percorso percorso(LandMask land, int qx, int qz) {
		int[][] ways = {{0, -1}, {0, 1}, {1, 0}, {-1, 0}};
		int best = Integer.MAX_VALUE;
		int[] way = null;
		for (int[] w : ways) {
			int first = -1;
			for (int k = 1; k <= 80 && first < 0; k++) {
				if (!land.isLand(qx + w[0] * k, qz + w[1] * k)) {
					first = k;
				}
			}
			if (first < 0) {
				continue;
			}
			boolean open = true;
			for (int k = first; k < first + 40 && open; k++) {
				open = !land.isLand(qx + w[0] * k, qz + w[1] * k);
			}
			if (open && first < best) {
				best = first;
				way = w;
			}
		}
		if (way == null) {
			return null;
		}
		double alongX = -way[1], alongZ = way[0]; // along the coast
		for (int out = best + 16; out <= best + 110; out += 6) {
			double cx0 = qx + way[0] * (out + LANE * (LANES - 1) / 2.0), cz0 = qz + way[1] * (out + LANE * (LANES - 1) / 2.0);
			for (int turn = 0; turn <= 40; turn += 10) {
				for (int sign : turn == 0 ? new int[] {1} : new int[] {1, -1}) {
					double a = Math.toRadians(turn * sign), ux = alongX * Math.cos(a) - alongZ * Math.sin(a), uz = alongX * Math.sin(a) + alongZ * Math.cos(a);
					for (int shift = 0; shift <= 160; shift += 10) {
						for (int side : shift == 0 ? new int[] {1} : new int[] {1, -1}) {
							double cx = cx0 + alongX * shift * side, cz = cz0 + alongZ * shift * side;
							Percorso p = new Percorso(cx - ux * LENGTH / 2, cz - uz * LENGTH / 2, ux, uz, LENGTH);
							// the first lane nearest to the quay
							double[] first = p.at(LENGTH / 2, 0), last = p.at(LENGTH / 2, LANES - 1);
							if (Math.hypot(first[0] - qx, first[1] - qz) > Math.hypot(last[0] - qx, last[1] - qz)) {
								p = new Percorso(cx + ux * LENGTH / 2, cz + uz * LENGTH / 2, -ux, -uz, LENGTH);
							}
							if (water(land, p)) {
								return p;
							}
						}
					}
				}
			}
		}
		return null;
	}

	/** Whether every lane is water from the start to beyond the line, with three blocks to the sides for the oars. */
	static boolean water(LandMask land, Percorso p) {
		for (double along = -6; along <= p.length + RUN_OUT + 6; along += 3) {
			for (double side = -LANE * (LANES - 1) / 2.0 - 3; side <= LANE * (LANES - 1) / 2.0 + 3; side += 1.5) {
				double x = p.x + p.dx * along - p.dz * side, z = p.z + p.dz * along + p.dx * side;
				if (land.isLand((int) Math.floor(x), (int) Math.floor(z))) {
					return false;
				}
			}
		}
		return true;
	}

	/** The quarters that race on a day, lane by lane: four, always the same for that day. Pure. */
	public static List<Quartiere> crews(long day) {
		List<Quartiere> pool = new ArrayList<>(List.of(Quartiere.values()));
		long h = CityHash.mix(day / CityCalendar.CYCLE * 0x6E6A7AL + 3);
		List<Quartiere> out = new ArrayList<>();
		while (out.size() < LANES) {
			out.add(pool.remove((int) Math.floorMod(h, (long) pool.size())));
			h = CityHash.mix(h);
		}
		return out;
	}

	/** How strong a crew is on a day: its pace, between 0.94 and 1.06 of the middling one. */
	static double strength(long day, int lane) {
		long h = CityHash.mix(day * 0x52E6A7AL + lane * 0x9E37L);
		return 0.94 + 0.12 * (Math.floorMod(h, 10_000L) / 10_000.0);
	}

	/**
	 * How far a boat is along the course a number of ticks after the start: the pace of its crew and its spurts, never going back, still
	 * before the start, gliding to a stop beyond the line. Pure.
	 */
	public static double along(long day, int lane, double ticks) {
		return along(day, lane, ticks, 0);
	}

	/** The same with so many blocks more, or less, that whoever sits at one of its oars has given it (phase 32 [NC3-111]). Pure. */
	public static double along(long day, int lane, double ticks, double more) {
		if (ticks <= 0) {
			return 0;
		}
		long h = CityHash.mix(day * 0x3A7L + lane * 0x51EDL);
		double pace = PACE * strength(day, lane), period = 80 + Math.floorMod(h, 40L), phase = Math.floorMod(h >>> 12, 628L) / 100.0, spurt = 2.4;
		double d = pace * ticks + spurt * (Math.sin(ticks / period + phase) - Math.sin(phase)) + more;
		if (d <= LENGTH) {
			return Math.max(0, d);
		}
		// beyond the line the boat glides on, slower and slower, and stops
		double past = d - LENGTH;
		return LENGTH + RUN_OUT * (1 - Math.exp(-past / RUN_OUT));
	}

	/** When a boat crosses the line, in ticks after the start. Pure. */
	public static double finish(long day, int lane) {
		double lo = 0, hi = LENGTH / (PACE * 0.9) + 400;
		for (int k = 0; k < 60; k++) {
			double mid = (lo + hi) / 2;
			if (along(day, lane, mid) >= LENGTH) {
				hi = mid;
			} else {
				lo = mid;
			}
		}
		return hi;
	}

	/** The lane of the boat that crosses the line first. Pure. */
	public static int winner(long day) {
		int best = 0;
		for (int lane = 1; lane < LANES; lane++) {
			if (finish(day, lane) < finish(day, best)) {
				best = lane;
			}
		}
		return best;
	}

	/** What a crew does at a tick after the start: still before it, rowing to the line, then the winners raise the oars. Pure. */
	public static Atto act(long day, int lane, double ticks) {
		if (ticks < 0) {
			return Atto.FERMO;
		}
		if (ticks < finish(day, lane)) {
			return Atto.VOGA;
		}
		return lane == winner(day) ? Atto.FESTA : Atto.FERMO;
	}
}
