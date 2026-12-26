package it.trapanimafia.sanita;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Who gets off a vehicle, by which door, and who stays aboard (phase 27 [NC2-18]): chosen by the steps one has to walk from each door to where one is needed, round the walls and what is in the way. The stretcher comes out of the doors
 * behind; when these give on nothing one can walk on, by the side; and when no door will do, there is always a way out all the same: from the nearest place one can stand on. Pure.
 */
public final class Discesa {
	/** The doors, by where one sets foot: so many blocks to the right of the middle, so many ahead. */
	public enum Porta {
		GUIDA(-1.75, 2.2), COMPAGNO(1.75, 2.2), LATO(1.85, 1.2), DIETRO(0, -3.3);

		final double right, ahead;

		Porta(double right, double ahead) {
			this.right = right;
			this.ahead = ahead;
		}
	}

	/** Somebody of the crew: 0 the one who drives, 1 who sits beside, 2 who sits behind. */
	public record Uscita(int chi, Porta porta, int x, int z, int passi) {
	}

	/**
	 * How they get off.
	 *
	 * @param resta    who stays aboard
	 * @param cammino  the way of the stretcher, cell by cell, from its door to beside who is waited for
	 * @param ripiego  whether no door would do, and it starts from the nearest free place
	 */
	public record Piano(List<Uscita> scende, List<Integer> resta, List<int[]> cammino, Porta barella, boolean ripiego) {
		/** How many blocks the stretcher goes. */
		public double passi() {
			double far = 0;
			for (int k = 1; k < cammino.size(); k++) {
				far += Math.hypot(cammino.get(k)[0] - cammino.get(k - 1)[0], cammino.get(k)[1] - cammino.get(k - 1)[1]);
			}
			return far;
		}
	}

	/** Where one can walk. */
	@FunctionalInterface
	public interface Suolo {
		boolean libero(int x, int z);
	}

	/** How far round the way is looked for, in blocks. */
	static final int LARGO = 48;
	private static final int[][] INTORNO = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}};
	/** By which doors each of them may get off, the first the best when the steps are the same. */
	private static final Porta[][] LORO = {{Porta.GUIDA, Porta.LATO}, {Porta.COMPAGNO, Porta.LATO, Porta.GUIDA}, {Porta.LATO, Porta.DIETRO}};

	private Discesa() {
	}

	/** Where one sets foot by a door of a vehicle: {x, z}. */
	public static double[] piede(double vx, double vz, double yaw, Porta p) {
		double a = Math.toRadians(yaw), fx = -Math.sin(a), fz = Math.cos(a);
		return new double[] {vx - fz * p.right + fx * p.ahead, vz + fx * p.right + fz * p.ahead};
	}

	/** Whether a cell is under the vehicle, two blocks wide and six long. */
	static boolean sotto(double vx, double vz, double yaw, int x, int z) {
		double a = Math.toRadians(yaw), fx = -Math.sin(a), fz = Math.cos(a), dx = x + 0.5 - vx, dz = z + 0.5 - vz;
		return Math.abs(dx * fx + dz * fz) < 2.75 && Math.abs(-dx * fz + dz * fx) < 1.0;
	}

	/**
	 * @param quanti  how many are on board, two or three
	 * @param tx, tz  who is waited for
	 * @param stretto whether the vehicle leaves no room for others to pass: then, if there are enough of them, who drives stays at the wheel
	 */
	public static Piano scegli(double vx, double vz, double yaw, int quanti, int tx, int tz, boolean stretto, Suolo suolo) {
		int side = 2 * LARGO + 1, ox = tx - LARGO, oz = tz - LARGO;
		byte[] known = new byte[side * side]; // the ground is asked about once for each column: 1 one can stand there, 2 one cannot
		Suolo free = (x, z) -> {
			int i = x - ox, j = z - oz;
			if (i < 0 || j < 0 || i >= side || j >= side) {
				return false;
			}
			if (known[i + j * side] == 0) {
				known[i + j * side] = (byte) (!sotto(vx, vz, yaw, x, z) && suolo.libero(x, z) ? 1 : 2);
			}
			return known[i + j * side] == 1;
		};
		int[] steps = new int[side * side];
		Arrays.fill(steps, -1);
		// from who is waited for outwards; if one cannot stand there, from the nearest place one can
		int[] goal = free.libero(tx, tz) ? new int[] {tx, tz} : presso(free, tx, tz, 6);
		if (goal == null) {
			goal = new int[] {tx, tz};
		}
		ArrayDeque<int[]> open = new ArrayDeque<>();
		steps[(goal[0] - ox) + (goal[1] - oz) * side] = 0;
		open.add(goal);
		double[] behind = piede(vx, vz, yaw, Porta.DIETRO);
		int enough = Integer.MAX_VALUE; // once the doors behind have been reached, a few steps more for the others
		while (!open.isEmpty()) {
			int[] c = open.poll();
			int d = steps[(c[0] - ox) + (c[1] - oz) * side];
			if (d > enough) {
				break;
			}
			if (enough == Integer.MAX_VALUE && Math.hypot(c[0] + 0.5 - behind[0], c[1] + 0.5 - behind[1]) < 0.8) {
				enough = d + 9;
			}
			for (int[] n : INTORNO) {
				int nx = c[0] + n[0], nz = c[1] + n[1], i = nx - ox, j = nz - oz;
				if (i < 0 || j < 0 || i >= side || j >= side || steps[i + j * side] >= 0 || !free.libero(nx, nz)) {
					continue;
				}
				if (n[0] != 0 && n[1] != 0 && (!free.libero(c[0] + n[0], c[1]) || !free.libero(c[0], c[1] + n[1]))) {
					continue; // not across the corner of a wall
				}
				steps[i + j * side] = d + 1;
				open.add(new int[] {nx, nz});
			}
		}
		Porta stretcher = null;
		int[] from = null;
		for (Porta p : new Porta[] {Porta.DIETRO, Porta.LATO}) {
			int[] at = posa(vx, vz, yaw, p, steps, ox, oz, side);
			if (at != null) {
				stretcher = p;
				from = at;
				break;
			}
		}
		boolean fallback = from == null;
		if (fallback) {
			stretcher = Porta.DIETRO;
			from = vicina(vx, vz, steps, ox, oz, side);
			if (from == null) {
				from = goal; // shut in on all sides: they are there
			}
		}
		List<Uscita> off = new ArrayList<>();
		List<Integer> stays = new ArrayList<>();
		for (int who = 0; who < quanti; who++) {
			if (who == 0 && quanti > 2 && stretto) {
				stays.add(0);
				continue;
			}
			Uscita best = null;
			for (Porta p : LORO[who]) {
				int[] at = posa(vx, vz, yaw, p, steps, ox, oz, side);
				if (at != null && (best == null || at[2] < best.passi)) {
					best = new Uscita(who, p, at[0], at[1], at[2]);
				}
			}
			off.add(best != null ? best : new Uscita(who, stretcher, from[0], from[1], from.length > 2 ? from[2] : 0));
		}
		return new Piano(List.copyOf(off), List.copyOf(stays), cammino(from, steps, ox, oz, side), stretcher, fallback);
	}

	/** The cell one sets foot on by a door, with its steps to the goal; null where the door gives on a wall. */
	private static int[] posa(double vx, double vz, double yaw, Porta p, int[] steps, int ox, int oz, int side) {
		double[] at = piede(vx, vz, yaw, p);
		int[] best = null;
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				int x = (int) Math.floor(at[0]) + dx, z = (int) Math.floor(at[1]) + dz, i = x - ox, j = z - oz;
				if (i < 0 || j < 0 || i >= side || j >= side || steps[i + j * side] < 0 || Math.hypot(x + 0.5 - at[0], z + 0.5 - at[1]) > 1.2) {
					continue;
				}
				if (best == null || steps[i + j * side] < best[2]) {
					best = new int[] {x, z, steps[i + j * side]};
				}
			}
		}
		return best;
	}

	/** The nearest cell to a vehicle one can get to the goal from. */
	private static int[] vicina(double vx, double vz, int[] steps, int ox, int oz, int side) {
		int[] best = null;
		double least = Double.MAX_VALUE;
		for (int k = 0; k < steps.length; k++) {
			if (steps[k] >= 0) {
				int x = ox + k % side, z = oz + k / side;
				double d = Math.hypot(x + 0.5 - vx, z + 0.5 - vz);
				if (d < least) {
					least = d;
					best = new int[] {x, z, steps[k]};
				}
			}
		}
		return best;
	}

	private static int[] presso(Suolo free, int x, int z, int within) {
		int[] best = null;
		for (int dx = -within; dx <= within; dx++) {
			for (int dz = -within; dz <= within; dz++) {
				if (free.libero(x + dx, z + dz) && (best == null || dx * dx + dz * dz < best[2])) {
					best = new int[] {x + dx, z + dz, dx * dx + dz * dz};
				}
			}
		}
		return best == null ? null : new int[] {best[0], best[1]};
	}

	/** Down the steps from a cell to the goal; it stops one short of it. */
	private static List<int[]> cammino(int[] from, int[] steps, int ox, int oz, int side) {
		List<int[]> out = new ArrayList<>();
		int x = from[0], z = from[1];
		out.add(new int[] {x, z});
		int d = steps[(x - ox) + (z - oz) * side];
		while (d > 1) {
			int bx = 0, bz = 0;
			boolean found = false;
			for (int[] n : INTORNO) {
				int i = x + n[0] - ox, j = z + n[1] - oz;
				if (i >= 0 && j >= 0 && i < side && j < side && steps[i + j * side] == d - 1
						&& (n[0] == 0 || n[1] == 0 || steps[x + n[0] - ox + (z - oz) * side] >= 0 && steps[x - ox + j * side] >= 0)) {
					bx = n[0];
					bz = n[1];
					found = true;
					break;
				}
			}
			if (!found) {
				break;
			}
			x += bx;
			z += bz;
			d--;
			out.add(new int[] {x, z});
		}
		return Collections.unmodifiableList(out);
	}
}
