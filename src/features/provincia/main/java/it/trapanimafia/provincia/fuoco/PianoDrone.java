package it.trapanimafia.provincia.fuoco;

import java.util.ArrayList;
import java.util.List;

/**
 * How the drone of the command post flies when somebody pilots it (phase 26 [VF-48]): it goes where the sticks say, keeps off the ground, the trees and the roofs by itself, does not leave the reach of its radio, and turns back alone while
 * the battery is still enough: straight over what is in between, or along the way it came where that is shorter. Pure: for the screen of who pilots, for the server, that believes only what can be, and for the test.
 */
public final class PianoDrone {
	/** What it is doing. */
	public enum Fase {
		DECOLLA, LIBERO, TORNA, ATTERRA, A_TERRA
	}

	/** How high the top of what stands at a column is. */
	@FunctionalInterface
	public interface Suolo {
		double y(double x, double z);
	}

	/** For how many ticks there is battery; how far the radio reaches; how high over the ground it may go, how near to it, in blocks. */
	public static final int BATTERIA = 170 * 20;
	public static final double RAGGIO = 1_620, ALTO = 95, BASSO = 7;
	/** Blocks a tick, across and up or down; how quickly it takes its pace; how high it goes before one has the sticks. */
	public static final double VELOCE = 1.3, SALE = 0.5, PRONTO = 0.1, SU = 14;
	/** Every how many ticks it takes note of where it is; what is kept apart for who lands with care. */
	private static final int NOTA = 10, RISERVA = 90;

	public final double x0, y0, z0;
	private final Suolo suolo;
	public double x, y, z, vx, vy, vz;
	public int batteria = BATTERIA;
	public Fase fase = Fase.DECOLLA;
	/** Whether something was in the way in the last tick; whether it is as far as it goes. */
	public boolean ostacolo, limite;
	/** Where it has been, one place every few ticks: the way back. */
	private final List<double[]> strada = new ArrayList<>();
	private double cima;
	private boolean ripercorre;
	private int serve = RISERVA;

	/** On its pad. */
	public PianoDrone(double x, double y, double z, Suolo suolo) {
		x0 = this.x = x;
		y0 = this.y = y;
		z0 = this.z = z;
		this.suolo = suolo;
	}

	public double lontano() {
		return Math.hypot(x - x0, z - z0);
	}

	/** How high it is over what is under it. */
	public double quota() {
		return y - suolo.y(x, z);
	}

	/** How many ticks of battery it takes to be on the pad again from here. */
	public int serve() {
		return serve;
	}

	/** Somebody wants it back, or nobody looks after it any more. */
	public void torna() {
		if (fase == Fase.LIBERO || fase == Fase.DECOLLA) {
			calcola();
			fase = Fase.TORNA;
		}
	}

	/** The way home: the straight one over all there is, or the one it came by. */
	private void calcola() {
		double far = lontano(), top = y0 + SU;
		for (double s = 0; s <= far; s += 6) {
			double k = far < 1 ? 0 : s / far;
			top = Math.max(top, suolo.y(x + (x0 - x) * k, z + (z0 - z) * k) + BASSO + 2);
		}
		double up = Math.max(0, top - y), down = Math.max(y, top) - y0;
		int straight = (int) Math.ceil(up / SALE + far / VELOCE + down / SALE), back = strada.size() * NOTA + (int) Math.ceil((SU + 2) / SALE);
		cima = top;
		ripercorre = back < straight;
		serve = Math.min(straight, back) + RISERVA;
	}

	/**
	 * A tick.
	 *
	 * @param avanti   the sticks, -1 to 1: forward, to the right, up; {@code yaw} where one looks, in degrees as the game counts them
	 */
	public void passo(double avanti, double destra, double su, double yaw) {
		if (fase == Fase.A_TERRA) {
			return;
		}
		batteria--;
		ostacolo = limite = false;
		switch (fase) {
			case DECOLLA -> {
				vy += (SALE - vy) * PRONTO * 2;
				y += vy;
				if (y >= y0 + SU) {
					fase = Fase.LIBERO;
				}
			}
			case LIBERO -> {
				if (batteria % NOTA == 0) {
					strada.add(new double[] {x, y, z});
				}
				double a = Math.toRadians(yaw), n = Math.max(1, Math.hypot(avanti, destra));
				double tx = (-Math.sin(a) * avanti - Math.cos(a) * destra) / n * VELOCE, tz = (Math.cos(a) * avanti - Math.sin(a) * destra) / n * VELOCE;
				vx += (tx - vx) * PRONTO;
				vz += (tz - vz) * PRONTO;
				vy += (Math.clamp(su, -1, 1) * SALE - vy) * PRONTO * 1.6;
				va();
				if (batteria % 5 == 0) {
					calcola();
				}
				if (batteria <= serve) {
					torna();
				}
			}
			case TORNA -> rientra();
			case ATTERRA -> {
				vx = vz = 0;
				x += Math.clamp(x0 - x, -0.2, 0.2);
				z += Math.clamp(z0 - z, -0.2, 0.2);
				vy = -Math.min(SALE, Math.max(0.12, (y - y0) * 0.12));
				y = Math.max(y0, y + vy);
				if (y <= y0 + 0.02) {
					y = y0;
					fase = Fase.A_TERRA;
				}
			}
			default -> {
			}
		}
	}

	/** Goes on by its speed, as far as the ground, the trees and the radio allow. */
	private void va() {
		double nx = x + vx, nz = z + vz, floor = suolo.y(nx, nz) + BASSO, roof = suolo.y(x, z) + ALTO;
		if (Math.hypot(nx - x0, nz - z0) > RAGGIO && Math.hypot(nx - x0, nz - z0) > lontano()) {
			limite = true;
			vx = vz = 0;
			nx = x;
			nz = z;
			floor = suolo.y(x, z) + BASSO;
		}
		double ny = y + Math.clamp(vy, -SALE, SALE);
		if (floor > y + SALE) { // too steep to climb over it at this pace: first up, then on
			ostacolo = true;
			vx *= 0.5;
			vz *= 0.5;
			nx = x;
			nz = z;
			ny = y + SALE;
			vy = SALE;
		} else if (ny < floor) {
			ny = floor;
			vy = Math.max(vy, 0);
		} else if (ny > roof) { // where the ground falls away it comes down with it, no faster than it can
			ny = Math.max(roof, Math.min(ny, y - SALE));
			vy = Math.min(vy, 0);
		}
		x = nx;
		y = ny;
		z = nz;
	}

	/** Home, by itself. */
	private void rientra() {
		if (ripercorre && !strada.isEmpty()) {
			double[] to = strada.getLast();
			double dx = to[0] - x, dy = to[1] - y, dz = to[2] - z, d = Math.hypot(dx, dz);
			x += d <= VELOCE ? dx : dx / d * VELOCE;
			z += d <= VELOCE ? dz : dz / d * VELOCE;
			y += Math.clamp(dy, -SALE, SALE);
			vx = d <= VELOCE ? dx : dx / d * VELOCE;
			vz = d <= VELOCE ? dz : dz / d * VELOCE;
			if (d <= VELOCE && Math.abs(dy) <= SALE) {
				strada.removeLast();
			}
			if (strada.isEmpty()) {
				fase = Fase.ATTERRA;
			}
			return;
		}
		double far = lontano();
		if (y < cima - 0.01 && far > 1) {
			vx = vz = 0;
			vy = Math.min(SALE, cima - y);
			y += vy;
			return;
		}
		vy = 0;
		if (far <= VELOCE) {
			x = x0;
			z = z0;
			fase = Fase.ATTERRA;
			return;
		}
		vx = (x0 - x) / far * VELOCE;
		vz = (z0 - z) / far * VELOCE;
		x += vx;
		z += vz;
	}

	/** Whether somebody who says they have been at a place since the take-off can have been there: for the server. */
	public static boolean possibile(double far, double up, long ticks) {
		return far <= Math.min(RAGGIO + 4, ticks * VELOCE + 8) && Math.abs(up) <= ticks * SALE + 8;
	}

	/** Whether the camera, turned that way, has a point in the middle of its picture and near enough to tell what it is. {@code pitch} down is positive, as in the game. */
	public static boolean inquadra(double x, double y, double z, double yaw, double pitch, double tx, double ty, double tz) {
		double dx = tx - x, dy = ty - y, dz = tz - z, d = Math.sqrt(dx * dx + dy * dy + dz * dz);
		if (d > VEDE || d < 0.5) {
			return false;
		}
		double a = Math.toRadians(yaw), p = Math.toRadians(pitch), fx = -Math.sin(a) * Math.cos(p), fy = -Math.sin(p), fz = Math.cos(a) * Math.cos(p);
		return (dx * fx + dy * fy + dz * fz) / d > MIRA;
	}

	/** How far it can tell what it sees; how near to the middle of the picture, as a cosine; for how many ticks one has to keep it there. */
	public static final double VEDE = 170, MIRA = Math.cos(Math.toRadians(8.5));
	public static final int FERMO = 28;
}
