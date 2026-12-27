package it.trapanimafia.quotidiano.sport;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

/**
 * The bowls (phase 32 [NC3-115]): the little one is thrown first, then two bowls each, and whoever is farther from it plays. One puts one's bowl near, or knocks away that of the other. As many points as one has bowls nearer than the best of
 * the other; to eleven. The ground slows a bowl down, more or less as it is beaten; the boards give a little back. When two are as far as each other to the eye, the string says. The same numbers on every machine. In the measures of the court:
 * {@code u} along it, one plays from its negative end. Pure.
 */
public final class Bocce {
	/** Half the size of a bowl and of the little one, in blocks; the points that win; how many bowls each. */
	public static final double R = 0.055, P = 0.02;
	public static final int A = 11, BOCCE = 2;
	/** From how far apart one can no longer tell which of two is nearer without measuring. */
	public static final double SPAGO = 0.06;
	private static final double PASSO = 1 / 60.0, FERMA = 0.02, SPONDA = 0.45, URTO = 0.9;
	/** The fastest one can throw, in blocks a second. */
	public static final double FORTE = 9;

	/** One that lies on the court: whose it is (-1 the little one). */
	public static final class Boccia {
		public final int di;
		public double u, v;
		double su, sv;

		Boccia(int di, double u, double v) {
			this.di = di;
			this.u = u;
			this.v = v;
		}

		double raggio() {
			return di < 0 ? P : R;
		}
	}

	/** What a throw has done: where everything goes, picture by picture ({@code strada[k]} is u, v of each at the tick k), what has been hit. */
	public record Lancio(double[][] strada, int urti, boolean pallino) {
	}

	public final List<Boccia> campo = new ArrayList<>();
	private final double mezzo, largo;
	private final SplittableRandom caso;
	/** How much the ground holds, here on the left and there on the right: beaten earth is never the same. */
	private final double terra, pende;
	public final int[] punti = {0, 0}, rimaste = {BOCCE, BOCCE};
	/** Whose turn it is; who throws the little one. */
	public int tocca, pallino;
	public int vince = -1;

	public Bocce(long seed, double mezzo, double largo) {
		this.mezzo = mezzo;
		this.largo = largo;
		caso = new SplittableRandom(seed);
		terra = 1.15 + caso.nextDouble() * 0.35;
		pende = (caso.nextDouble() - 0.5) * 0.05;
		pallino = caso.nextInt(2);
		mano();
	}

	/** A new hand: the little one goes somewhere beyond the middle. */
	private void mano() {
		campo.clear();
		campo.add(new Boccia(-1, mezzo * (0.1 + 0.6 * caso.nextDouble()), (caso.nextDouble() - 0.5) * largo * 1.1));
		rimaste[0] = rimaste[1] = BOCCE;
		tocca = pallino;
	}

	public Boccia pallino() {
		return campo.getFirst();
	}

	/** From where one throws. */
	public double partenza() {
		return -mezzo + 0.8;
	}

	/** How fast a bowl has to leave to stop at a distance on this ground. */
	public double forza(double far) {
		return Math.sqrt(2 * terra * Math.max(0.1, far));
	}

	/** How far from the little one a bowl is, from skin to skin. */
	public double lontana(Boccia b) {
		return Math.hypot(b.u - pallino().u, b.v - pallino().v) - R - P;
	}

	/** The nearest one of a side, or null. */
	public Boccia migliore(int side) {
		Boccia best = null;
		for (Boccia b : campo) {
			if (b.di == side && (best == null || lontana(b) < lontana(best))) {
				best = b;
			}
		}
		return best;
	}

	/** Whether the two best can only be told apart with the string. */
	public boolean daMisurare() {
		Boccia a = migliore(0), b = migliore(1);
		return a != null && b != null && Math.abs(lontana(a) - lontana(b)) < SPAGO;
	}

	/** One throws: the way in radians from straight ahead, the speed from 0 to 1. */
	public Lancio lancia(double v0, double angle, double power) {
		Boccia mine = new Boccia(tocca, partenza(), Math.clamp(v0, -largo + R, largo - R));
		double s = FORTE * Math.clamp(power, 0.02, 1);
		mine.su = Math.cos(angle) * s;
		mine.sv = Math.sin(angle) * s;
		campo.add(mine);
		rimaste[tocca]--;
		List<double[]> road = new ArrayList<>();
		int hits = 0;
		boolean moved = false;
		for (int n = 0; n < 60 * 14; n++) {
			if (n % 3 == 0) {
				double[] now = new double[campo.size() * 2];
				for (int k = 0; k < campo.size(); k++) {
					now[k * 2] = campo.get(k).u;
					now[k * 2 + 1] = campo.get(k).v;
				}
				road.add(now);
			}
			boolean still = true;
			for (Boccia b : campo) {
				double speed = Math.hypot(b.su, b.sv);
				if (speed < FERMA) {
					b.su = b.sv = 0;
					continue;
				}
				still = false;
				double slower = Math.max(0, speed - terra * (b.di < 0 ? 1.25 : 1) * PASSO) / speed;
				b.su *= slower;
				b.sv = b.sv * slower + pende * PASSO * Math.min(1, speed);
				b.u += b.su * PASSO;
				b.v += b.sv * PASSO;
				double r = b.raggio();
				if (Math.abs(b.u) > mezzo - r) {
					b.u = Math.signum(b.u) * (mezzo - r);
					b.su *= -SPONDA;
				}
				if (Math.abs(b.v) > largo - r) {
					b.v = Math.signum(b.v) * (largo - r);
					b.sv *= -SPONDA;
				}
			}
			if (still) {
				break;
			}
			for (int i = 0; i < campo.size(); i++) {
				for (int j = i + 1; j < campo.size(); j++) {
					Boccia a = campo.get(i), b = campo.get(j);
					double du = b.u - a.u, dv = b.v - a.v, d = Math.hypot(du, dv), touch = a.raggio() + b.raggio();
					if (d >= touch || d == 0) {
						continue;
					}
					double nu = du / d, nv = dv / d, over = touch - d, ma = a.di < 0 ? 0.12 : 1, mb = b.di < 0 ? 0.12 : 1, closing = (a.su - b.su) * nu + (a.sv - b.sv) * nv;
					a.u -= nu * over * mb / (ma + mb);
					a.v -= nv * over * mb / (ma + mb);
					b.u += nu * over * ma / (ma + mb);
					b.v += nv * over * ma / (ma + mb);
					if (closing > 0) {
						double push = closing * (1 + URTO) / (ma + mb);
						a.su -= push * mb * nu;
						a.sv -= push * mb * nv;
						b.su += push * ma * nu;
						b.sv += push * ma * nv;
						hits += closing > 0.15 ? 1 : 0;
						moved |= a.di < 0 || b.di < 0;
					}
				}
			}
		}
		turno();
		return new Lancio(road.toArray(new double[0][]), hits, moved);
	}

	/** Who plays now: whoever is farther, as long as they have any left. When nobody has, the hand is counted. */
	private void turno() {
		if (rimaste[0] == 0 && rimaste[1] == 0) {
			tocca = -1;
			return;
		}
		Boccia a = migliore(0), b = migliore(1);
		int next = a == null ? 0 : b == null ? 1 : lontana(a) < lontana(b) ? 1 : 0;
		tocca = rimaste[next] > 0 ? next : 1 - next;
	}

	/** The hand is over: {the side that takes the points, how many}. */
	public int[] conta() {
		double a = lontana(migliore(0)), b = lontana(migliore(1));
		int side = a <= b ? 0 : 1, n = 0;
		double best = Math.max(a, b);
		for (Boccia o : campo) {
			if (o.di == side && lontana(o) < best) {
				n++;
			}
		}
		punti[side] += n;
		if (punti[side] >= A) {
			vince = side;
		} else {
			pallino = side;
			mano();
		}
		return new int[] {side, n};
	}

	/** What somebody who is not a person throws: {from where across, the way, how hard}. The better, the nearer to what they meant; who is behind knocks, if they trust themselves. */
	public double[] pensa(double grade) {
		Boccia mine = migliore(tocca), theirs = migliore(1 - tocca);
		boolean knock = theirs != null && lontana(theirs) < 0.35 && (mine == null || lontana(mine) > lontana(theirs)) && caso.nextDouble() < 0.15 + 0.6 * grade;
		double v0 = (caso.nextDouble() - 0.5) * 0.5, tu = knock ? theirs.u : pallino().u, tv = knock ? theirs.v : pallino().v;
		if (!knock) { // to stop just before it, on the free side
			tu -= 0.12;
			tv += (caso.nextBoolean() ? 1 : -1) * 0.05;
		}
		double du = tu - partenza(), dv = tv - v0, far = Math.hypot(du, dv), speed = knock ? Math.min(FORTE, forza(far) * 1.75 + 1) : forza(far);
		double wrong = 1 - grade, a = Math.atan2(dv, du) + gauss() * (0.006 + 0.03 * wrong), s = speed * (1 + gauss() * (0.012 + 0.075 * wrong));
		return new double[] {v0, a, s / FORTE};
	}

	private double gauss() {
		return caso.nextDouble() + caso.nextDouble() + caso.nextDouble() - 1.5;
	}
}
