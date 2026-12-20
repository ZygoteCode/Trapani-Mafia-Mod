package it.trapanimafia.events.porto;

import java.util.ArrayList;
import java.util.List;

/**
 * The lorries of the ro-ro ferry (phase 19 [UL-27]): the ferry of the islands of the invented «Traghetti del Maestrale» makes the night crossing, it takes
 * the lorries aboard in the evening and lands them in the morning. The queue on the quay begins an hour and a half before the departure, the boarding
 * forty minutes before, one lorry after the other; in the morning they come down one after the other after the arrival. How many: fewer on Sunday, more in
 * summer, never more than the hold takes. Where they wait: two lanes on the quay before the stern, each lorry fourteen metres. Times of the game, not the
 * timetable of a real company. Pure.
 */
public final class TrafficoPorto {
	/** The departure in the evening and the arrival in the morning, in hours; the hold, in lorries; how long a lorry takes up the ramp, in hours. */
	public static final double DEPARTS = 19, ARRIVES = 5, QUEUE_FROM = 17.5, BOARD_FROM = 18.3, LANDING_FOR = 1;
	public static final int HOLD = 12;
	/** A lorry and the gap after it, in blocks, and the two lanes off the middle of the stern. */
	static final double LENGTH = 16, LANE = 3.5;

	private TrafficoPorto() {
	}

	/** How many lorries take the ferry on a day: six on weekdays, three on Sunday, two more in summer; at most the hold. {@code weekday} 0 is Monday. */
	public static int lorries(int weekday, boolean summer) {
		int n = weekday == 6 ? 3 : 6;
		return Math.min(HOLD, n + (summer ? 2 : 0));
	}

	/** Where the k-th lorry of the queue waits, from the stern {sx, sz} going away along {dx, dz}: lane after lane, {x, z}. */
	public static double[] slot(int k, double sx, double sz, double dx, double dz) {
		int lane = k % 2, row = k / 2;
		double side = lane == 0 ? -LANE : LANE;
		double along = LENGTH * 0.6 + row * LENGTH;
		return new double[] {sx + dx * along - dz * side, sz + dz * along + dx * side};
	}

	/** When the k-th lorry of n goes up the ramp, in hours: one after the other from the boarding to the departure. */
	public static double boards(int k, int n) {
		return BOARD_FROM + (DEPARTS - 0.05 - BOARD_FROM) * k / Math.max(1, n);
	}

	/** When the k-th lorry of n comes down in the morning, in hours. */
	public static double lands(int k, int n) {
		return ARRIVES + LANDING_FOR * k / Math.max(1, n);
	}

	/** When the k-th lorry of n comes into the queue in the evening, in hours. */
	public static double queues(int k, int n) {
		return QUEUE_FROM + (BOARD_FROM - QUEUE_FROM) * k / Math.max(1, n);
	}

	/** The phase of the evening or of the morning at an hour: what the lorries are doing. */
	public enum Fase {
		NIENTE, SBARCO, CODA, IMBARCO
	}

	public static Fase fase(double hour) {
		if (hour >= ARRIVES && hour < ARRIVES + LANDING_FOR) {
			return Fase.SBARCO;
		}
		if (hour >= QUEUE_FROM && hour < BOARD_FROM) {
			return Fase.CODA;
		}
		if (hour >= BOARD_FROM && hour < DEPARTS) {
			return Fase.IMBARCO;
		}
		return Fase.NIENTE;
	}

	/** The order of the boarding: the head of each lane first, then the next ones. */
	public static List<Integer> order(int n) {
		List<Integer> out = new ArrayList<>();
		for (int k = 0; k < n; k++) {
			out.add(k);
		}
		return out;
	}
}
