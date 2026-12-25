package it.trapanimafia.usi.calcetto;

import java.util.Random;

/**
 * The real table football (phase 23 [NC3-116]): eight rods, a ball that rolls, bounces and is kicked. Lengths in centimetres, times in ticks: the field is {@link #LUNGO} by {@link #LARGO}, the side
 * nought defends the goal at x = 0. Every side slides all its rods with one hand and kicks with all of them; no spinning. The whole table goes into one number. Pure.
 */
public final class Calcetto {
	public static final double LUNGO = 120, LARGO = 68, RAGGIO = 1.7, PORTA = 11;
	public static final int GOL = 6;
	/** Where the rods are, how many men on each, whose they are, and how far each slides either way. */
	static final double[] ASTE = {7.5, 22.5, 37.5, 52.5, 67.5, 82.5, 97.5, 112.5};
	static final int[] OMINI = {1, 2, 3, 5, 5, 3, 2, 1};
	static final int[] DI = {0, 0, 1, 0, 1, 0, 1, 1};
	static final double[] CORSA = {10, 11, 8.5, 5.4, 5.4, 8.5, 11, 10};
	private static final double[] PASSO = {0, 24, 18.5, 12, 12, 18.5, 24, 0};
	/** How long a kick lasts, how long before the next; how fast a hand goes, in parts of the whole slide in a tick. */
	static final int CALCIO = 4, RIPOSO = 9;
	private static final double MANO = 0.17, PIEDE = 2.5, FERMO = 1.45, FRENO = 0.985, SPONDA = 0.78, MASSIMA = 9;
	/** A ball slower than this for so long is pushed on towards the nearest rod: nobody waits. */
	private static final double LENTA = 0.25;
	private static final int FERMA = 14;

	public double x, y, vx, vy;
	/** Where the hands are, from -1 to 1, and where they want to go. */
	public final double[] mano = new double[2], verso = new double[2];
	/** When the last kick began; the goals. */
	final int[] calcio = {-100, -100};
	public final int[] gol = new int[2];
	public int tick;
	private int ferma;
	/** Since when the ball is waiting in the middle, before it is let in. */
	private int attesa;
	private final Random random;
	/** The side that has just scored, for the one who draws and for the sounds: -1 nobody. */
	public int segnato = -1;
	/** Whether something was hit in the last tick, and how hard. */
	public double colpo;

	public Calcetto(long seed) {
		random = new Random(seed);
		palla(random.nextInt(2));
	}

	/** Whose rod it is. */
	public static int di(int rod) {
		return DI[rod];
	}

	public static double asta(int rod) {
		return ASTE[rod];
	}

	public static int omini(int rod) {
		return OMINI[rod];
	}

	/** Where a man is across the table, with a hand at a place. */
	public static double omino(int rod, int man, double hand) {
		return LARGO / 2 + (man - (OMINI[rod] - 1) / 2.0) * PASSO[rod] + hand * CORSA[rod];
	}

	/** The ball let in by the hole at the side, towards who has conceded. */
	private void palla(int towards) {
		x = LUNGO / 2 + (towards == 0 ? -3 : 3);
		y = random.nextBoolean() ? RAGGIO + 0.4 : LARGO - RAGGIO - 0.4;
		vx = (towards == 0 ? -1 : 1) * (0.5 + random.nextDouble() * 0.5);
		vy = (y < LARGO / 2 ? 1 : -1) * (1.1 + random.nextDouble() * 0.6);
		attesa = 16;
		ferma = 0;
	}

	public boolean finita() {
		return gol[0] >= GOL || gol[1] >= GOL;
	}

	/** Whether a side is kicking now: how far the kick has gone, from 0 to 1, or -1. */
	public double calcia(int side) {
		int d = tick - calcio[side];
		return d < 0 || d >= CALCIO ? -1 : (d + 1) / (double) CALCIO;
	}

	public void tira(int side) {
		if (tick - calcio[side] >= RIPOSO && attesa == 0) {
			calcio[side] = tick;
		}
	}

	public void muovi(int side, double hand) {
		verso[side] = Double.isFinite(hand) ? Math.clamp(hand, -1, 1) : 0;
	}

	/** A tick of the game. */
	public void passo() {
		segnato = -1;
		colpo = 0;
		if (finita()) {
			return;
		}
		tick++;
		double[] before = mano.clone();
		for (int s = 0; s < 2; s++) {
			mano[s] += Math.clamp(verso[s] - mano[s], -MANO, MANO);
		}
		if (attesa > 0) {
			attesa--;
			return;
		}
		int parts = Math.max(1, (int) Math.ceil(Math.hypot(vx, vy) / 0.8));
		for (int k = 0; k < parts && segnato < 0; k++) {
			x += vx / parts;
			y += vy / parts;
			bordi();
			for (int r = 0; r < ASTE.length && segnato < 0; r++) {
				asta(r, (mano[DI[r]] - before[DI[r]]) * CORSA[r]);
			}
		}
		vx *= FRENO;
		vy *= FRENO;
		double fast = Math.hypot(vx, vy);
		if (fast > MASSIMA) {
			vx *= MASSIMA / fast;
			vy *= MASSIMA / fast;
		}
		ferma = fast < LENTA ? ferma + 1 : 0;
		if (ferma > FERMA) { // the table is never quite level
			int near = 0;
			for (int r = 1; r < ASTE.length; r++) {
				near = Math.abs(ASTE[r] - x) < Math.abs(ASTE[near] - x) ? r : near;
			}
			double way = Math.abs(ASTE[near] - x) < 1 ? (random.nextBoolean() ? 1 : -1) : Math.signum(ASTE[near] - x);
			vx = way * (0.7 + random.nextDouble() * 0.5);
			vy = (LARGO / 2 - y) * 0.02 + random.nextGaussian() * 0.4;
			ferma = 0;
		}
		if (segnato >= 0 && !finita()) {
			palla(1 - segnato);
		}
	}

	private void bordi() {
		if (y < RAGGIO || y > LARGO - RAGGIO) {
			y = Math.clamp(y, RAGGIO, LARGO - RAGGIO);
			colpo = Math.max(colpo, Math.abs(vy));
			vy = -vy * SPONDA;
			vx *= 0.96;
		}
		if (x < RAGGIO || x > LUNGO - RAGGIO) {
			if (Math.abs(y - LARGO / 2) < PORTA - RAGGIO * 0.6) {
				if (x < -RAGGIO || x > LUNGO + RAGGIO) {
					segnato = x < 0 ? 1 : 0;
					gol[segnato]++;
				}
				return;
			}
			x = Math.clamp(x, RAGGIO, LUNGO - RAGGIO);
			colpo = Math.max(colpo, Math.abs(vx));
			vx = -vx * SPONDA;
		}
	}

	/** What a rod does to the ball: a man who kicks sends it on, one who stands stops it a little. */
	private void asta(int rod, double slide) {
		int side = DI[rod], front = side == 0 ? 1 : -1;
		double d = (x - ASTE[rod]) * front, kick = calcia(side);
		if (kick < 0 ? Math.abs(d) > RAGGIO + 0.7 : d < -3.2 || d > 5.4) {
			return;
		}
		for (int m = 0; m < OMINI[rod]; m++) {
			double off = y - omino(rod, m, mano[side]);
			if (Math.abs(off) > (kick >= 0 ? PIEDE : FERMO)) { // who stands covers less than who kicks
				continue;
			}
			if (kick >= 0) {
				double strength = 6.4 + 2 * (1 - Math.abs(off) / PIEDE);
				vx = front * strength;
				vy = off / PIEDE * 2.9 + slide * 0.6;
				x = ASTE[rod] + front * Math.max(d, RAGGIO + 0.75);
				colpo = Math.max(colpo, strength);
			} else {
				double out = d >= 0 ? 1 : -1;
				if (vx * front * out < 0) { // it comes against the feet
					colpo = Math.max(colpo, Math.abs(vx) * 0.7);
					vx = -vx * 0.34;
					vy = vy * 0.7 + slide * 0.5 + off / PIEDE * 0.3;
				}
				x = ASTE[rod] + front * out * (RAGGIO + 0.72);
			}
			return;
		}
	}

	// ------------------------------------------------------------------ who plays against you

	/** Where the hand of a side wants to go, and whether it kicks: it follows the ball with the rod that has it before it. The better, the nearer and the sooner. */
	public void gioca(int side, double skill, Random r) {
		if (tick % (2 + (int) Math.round((1 - skill) * 6)) != 0) { // the eye is slower than the ball
			return;
		}
		int front = side == 0 ? 1 : -1, best = -1;
		double far = 1e9;
		for (int k = 0; k < ASTE.length; k++) {
			double ahead = (ASTE[k] - x) * front;
			if (DI[k] == side && ahead < 5.6 && -ahead < far) { // the first rod of theirs behind the ball
				far = -ahead;
				best = k;
			}
		}
		best = best < 0 ? side == 0 ? 0 : 7 : best;
		double t = Math.clamp(vx * front < -0.2 ? (ASTE[best] - x) / vx : 0, 0, 12), at = y + vy * t * skill;
		at = at < 0 ? -at : at > LARGO ? 2 * LARGO - at : at;
		double hand = 0, least = 1e9;
		for (int m = 0; m < OMINI[best]; m++) {
			double h = Math.clamp((at - omino(best, m, 0)) / CORSA[best], -1, 1), miss = Math.abs(omino(best, m, h) - at) + Math.abs(h - mano[side]) * 1.5;
			if (miss < least) {
				least = miss;
				hand = h;
			}
		}
		muovi(side, hand + r.nextGaussian() * (1.2 - skill) * 0.55);
		for (int k = 0; k < ASTE.length; k++) {
			double d = (x - ASTE[k]) * front;
			if (DI[k] != side || d < -2.4 || d > 5) {
				continue;
			}
			for (int m = 0; m < OMINI[k]; m++) {
				if (Math.abs(y - omino(k, m, mano[side])) < PIEDE && r.nextDouble() < 0.12 + 0.6 * skill) {
					tira(side);
				}
			}
		}
	}

	// ------------------------------------------------------------------ the table in one number

	private static long q(double v, double from, double to, int bits) {
		long top = (1L << bits) - 1;
		return Math.clamp(Math.round((v - from) / (to - from) * top), 0, top);
	}

	private static double u(long all, int at, int bits, double from, double to) {
		long top = (1L << bits) - 1;
		return from + (all >>> at & top) * (to - from) / top;
	}

	/** The ball, the hands, the kicks and the goals: sixty bits. */
	public long numero() {
		return q(x, -4, LUNGO + 4, 13) | q(y, 0, LARGO, 12) << 13 | q(mano[0], -1, 1, 10) << 25 | q(mano[1], -1, 1, 10) << 35 | q(Math.max(0, calcia(0)), 0, 1, 3) << 45
				| q(Math.max(0, calcia(1)), 0, 1, 3) << 48 | (long) gol[0] << 51 | (long) gol[1] << 54 | (attesa > 0 ? 1L << 57 : 0);
	}

	/** What the one who draws needs, as a side sees it: their own goal always on the left. */
	public record Vista(double x, double y, double mia, double sua, double mioCalcio, double suoCalcio, int mie, int sue, boolean attesa) {
	}

	public static Vista vista(long n, int side) {
		double x = u(n, 0, 13, -4, LUNGO + 4), y = u(n, 13, 12, 0, LARGO), a = u(n, 25, 10, -1, 1), b = u(n, 35, 10, -1, 1), ka = u(n, 45, 3, 0, 1), kb = u(n, 48, 3, 0, 1);
		int ga = (int) (n >>> 51 & 7), gb = (int) (n >>> 54 & 7);
		boolean wait = (n >>> 57 & 1) == 1;
		return side == 0 ? new Vista(x, y, a, b, ka, kb, ga, gb, wait) : new Vista(LUNGO - x, LARGO - y, -b, -a, kb, ka, gb, ga, wait);
	}
}
