package it.trapanimafia.forze;

/**
 * What the seven of the invented aerobatic team, the «Rondoni di Sale», do in the sky (phase 28 [FA-38]): eight figures over the sea, never over people, with the smoke that draws them. Where each of them is follows from the ticks since
 * the first one began, so that whoever looks sees the same. The places are those of who stands on the seafront and looks at the sea: u to the right along the coast, v out to sea, h up. Pure.
 */
public final class Acrobazia {
	public static final int AEREI = 7;
	public static final int BIANCO = 0xF6F6F2, TURCHESE = 0x4CCACA, CORALLO = 0xF2705C;
	/** How long between one figure and the next, in ticks: they turn round beyond the haze. */
	static final int PAUSA = 70;
	/** How near to who looks they ever come. */
	static final double PIU_VICINO = 190;

	public record Punto(double u, double h, double v) {
	}

	/** The figures, in their order, and how long each takes. */
	public enum Figura {
		/** All of them in a point, from the left to the right. */
		ARRIVO(340),
		/** Back in a lozenge, and round in a loop without losing their places. */
		ROMBO(470),
		/** Five that come in from the sea and open like the ribs of a fan. */
		VENTAGLIO(340),
		/** Two that cross before the middle. */
		INCROCIO(300),
		/** Two that draw a heart, and a third that goes through it. */
		CUORE(470),
		/** One that goes straight and two that wind about it. */
		SPIRALE(340),
		/** All of them up together, and down each on their side. */
		FONTANA(430),
		/** One behind the other, rocking their wings: goodbye. */
		SALUTO(400);

		public final int ticks;

		Figura(int ticks) {
			this.ticks = ticks;
		}

		/** When it begins, in ticks from the beginning of the first. */
		public int da() {
			int at = 0;
			for (Figura f : values()) {
				if (f == this) {
					return at;
				}
				at += f.ticks + PAUSA;
			}
			return at;
		}
	}

	private static final double[] DIETRO = {0, 15, 15, 30, 30, 30, 45}, LATO = {0, 12, -12, 24, -24, 0, 0};
	/** The heart: its half on the right, from the point below to the notch above, and how far along it each step is. */
	private static final int PASSI = 96;
	private static final double[][] CUORE = new double[PASSI + 1][];
	private static final double GRANDE = 8.5, MEZZO_CUORE;

	static {
		double gone = 0;
		for (int n = 0; n <= PASSI; n++) {
			double t = Math.PI * (1 - n / (double) PASSI), x = 16 * Math.pow(Math.sin(t), 3), y = 13 * Math.cos(t) - 5 * Math.cos(2 * t) - 2 * Math.cos(3 * t) - Math.cos(4 * t);
			gone += n == 0 ? 0 : Math.hypot(x * GRANDE - CUORE[n - 1][0], (y + 17) * GRANDE - CUORE[n - 1][1]);
			CUORE[n] = new double[] {x * GRANDE, (y + 17) * GRANDE, gone};
		}
		MEZZO_CUORE = gone;
	}

	private Acrobazia() {
	}

	/** How long all of it takes, in ticks. */
	public static int durata() {
		return Figura.SALUTO.da() + Figura.SALUTO.ticks;
	}

	/** The figure that is going on, or null. */
	public static Figura figura(double t) {
		for (Figura f : Figura.values()) {
			if (t >= f.da() && t < f.da() + f.ticks) {
				return f;
			}
		}
		return null;
	}

	/** Where the k-th is, or null when it is out of sight. */
	public static Punto punto(int k, double t) {
		Figura f = figura(t);
		return f == null ? null : punto(f, k, (t - f.da()) / f.ticks);
	}

	/** Beyond the ends of a figure too, for who asks which way they go. */
	static Punto punto(Figura f, int k, double p) {
		return switch (f) {
			case ARRIVO -> {
				int row = (k + 1) / 2, side = k == 0 ? 0 : k % 2 == 1 ? 1 : -1;
				double u = -1300 + 2600 * p - 15 * row;
				yield new Punto(u, 104 + 26 * Math.pow(u / 1300, 2) + 1.5 * row, 268 + 12 * row * side);
			}
			case ROMBO -> {
				double r = 125, before = 1250, s = p * (2 * before + 2 * Math.PI * r) - DIETRO[k], round = 2 * Math.PI * r, a = Math.clamp((s - before) / r, 0, 2 * Math.PI), u = s < before ? before - s : s < before + round ? -r * Math.sin(a) : before + round - s;
				yield new Punto(u, 86 + r * (1 - Math.cos(a)), 274 + LATO[k]);
			}
			case VENTAGLIO -> {
				if (k > 4) {
					yield null;
				}
				double in = 950, r = 140, a = Math.toRadians((k - 2) * 26), s = p * (in + r * Math.PI / 2 + 850), u0 = (k - 2) * 13, turn = Math.clamp((s - in) / r, 0, Math.PI / 2), after = Math.max(0, s - in - r * Math.PI / 2), away = r * (1 - Math.cos(turn)) + after;
				yield new Punto(u0 + Math.sin(a) * away, 95 + Math.cos(a) * away, s < in ? 350 + in - s : 350 - r * Math.sin(turn));
			}
			case INCROCIO -> k < 5 ? null : new Punto((k == 5 ? 1 : -1) * (-1300 + 2600 * p), k == 5 ? 78 : 93, k == 5 ? 254 : 268);
			case CUORE -> cuore(k, p);
			case SPIRALE -> {
				if (k > 2) {
					yield null;
				}
				double u = -1300 + 2600 * p, a = 2 * Math.PI * 5 * liscio((u + 700) / 1400) + (k == 1 ? 0 : Math.PI), r = k == 0 ? 0 : 21;
				yield new Punto(u, 128 + r * Math.cos(a), 276 + r * Math.sin(a));
			}
			case FONTANA -> {
				int j = k - 3, side = Integer.signum(j);
				double in = 850, r = 130, high = 170, bend = 95, open = Math.toRadians(40 * Math.abs(j)), s = p * 2050, up = Math.clamp((s - in) / r, 0, Math.PI / 2), climb = Math.clamp(s - in - r * Math.PI / 2, 0, high);
				double left = Math.max(0, s - in - r * Math.PI / 2 - high), turn = Math.min(open, left / bend), after = Math.max(0, left - bend * open);
				yield new Punto(j * 11 + side * bend * (1 - Math.cos(turn)) + side * Math.sin(open) * after, 90 + r * (1 - Math.cos(up)) + climb + (j == 0 ? left : bend * Math.sin(turn) + Math.cos(open) * after), s < in ? 400 + in - s : 400 - r * Math.sin(up));
			}
			case SALUTO -> new Punto(1200 + 27 * k - 2600 * p, 88 + 5 * Math.sin(p * 12 + k), 236);
		};
	}

	private static Punto cuore(int k, double p) {
		if (k == 2) { // the arrow, when the heart is there
			double u = -1150 + 2300 * (p - 0.58) / 0.42;
			return p < 0.58 ? null : new Punto(u, 204 + u * 0.12, 276);
		}
		if (k > 2 || p > 0.81) {
			return null;
		}
		double side = k == 0 ? 1 : -1, v = k == 0 ? 270 : 284, in = 1000, r = 60, down = 90, s = p / 0.8 * (in + MEZZO_CUORE + down + r * Math.PI / 2 + 900);
		if (s < in) {
			return new Punto(-side * (in - s), 88, v);
		}
		s -= in;
		if (s < MEZZO_CUORE) {
			int n = 1;
			while (n < PASSI && CUORE[n][2] < s) {
				n++;
			}
			double[] a = CUORE[n - 1], b = CUORE[n];
			double f = (s - a[2]) / Math.max(1e-6, b[2] - a[2]);
			return new Punto(side * (a[0] + (b[0] - a[0]) * f), 88 + a[1] + (b[1] - a[1]) * f, v);
		}
		s -= MEZZO_CUORE;
		double top = 88 + CUORE[PASSI][1];
		if (s < down) {
			return new Punto(0, top - s, v);
		}
		s -= down;
		double turn = Math.min(Math.PI / 2, s / r), after = Math.max(0, s - r * Math.PI / 2);
		return new Punto(-side * (r * (1 - Math.cos(turn)) + after), top - down - r * Math.sin(turn), v);
	}

	private static double liscio(double t) {
		double c = Math.clamp(t, 0, 1);
		return c * c * (3 - 2 * c);
	}

	/** The colour of the smoke the k-th leaves at a moment, or -1. */
	public static int fumo(int k, double t) {
		Figura f = figura(t);
		Punto q = f == null ? null : punto(f, k, (t - f.da()) / f.ticks);
		if (q == null) {
			return -1;
		}
		double p = (t - f.da()) / f.ticks;
		int three = k == 0 ? BIANCO : k % 2 == 1 ? TURCHESE : CORALLO;
		return switch (f) {
			case ARRIVO -> Math.abs(q.u) < 760 ? three : -1;
			case ROMBO -> Math.abs(q.u) < 380 ? LATO[k] > 0 ? TURCHESE : LATO[k] < 0 ? CORALLO : BIANCO : -1;
			case VENTAGLIO -> q.v < 400 ? new int[] {CORALLO, BIANCO, TURCHESE, BIANCO, CORALLO}[k] : -1;
			case INCROCIO -> Math.abs(q.u) < 560 ? k == 5 ? TURCHESE : CORALLO : -1;
			case CUORE -> k == 2 ? Math.abs(q.u) < 420 ? BIANCO : -1 : p / 0.8 * (1000 + MEZZO_CUORE + 90 + 60 * Math.PI / 2 + 900) - 1000 > 0 && p / 0.8 * (1000 + MEZZO_CUORE + 90 + 60 * Math.PI / 2 + 900) - 1000 < MEZZO_CUORE ? CORALLO : -1;
			case SPIRALE -> Math.abs(q.u) < 760 ? three : -1;
			case FONTANA -> q.v < 330 && p < 0.9 ? new int[] {CORALLO, TURCHESE, BIANCO, CORALLO, BIANCO, TURCHESE, CORALLO}[k] : -1;
			case SALUTO -> Math.abs(q.u) < 820 ? new int[] {TURCHESE, BIANCO, CORALLO, BIANCO, TURCHESE, BIANCO, CORALLO}[k] : -1;
		};
	}

	/** How much more it leans than its way asks for, in degrees: the two that cross roll over, the last ones rock their wings. */
	public static double rollio(int k, double t) {
		Figura f = figura(t);
		double p = f == null ? 0 : (t - f.da()) / f.ticks;
		return f == Figura.INCROCIO ? 360 * liscio((p - 0.52) / 0.16) * (k == 5 ? 1 : -1) : f == Figura.SALUTO ? 27 * Math.sin(t / 7 + k * 0.5) : 0;
	}

	/** How much of one of them is seen: they come out of the haze and go back into it. */
	public static double visibile(int k, double t) {
		Figura f = figura(t);
		if (f == null || punto(k, t) == null) {
			return 0;
		}
		double p = (t - f.da()) / f.ticks, from = f == Figura.CUORE && k == 2 ? 0.58 : 0, to = f == Figura.CUORE && k < 2 ? 0.8 : 1;
		return Math.clamp(Math.min(p - from, to - p) / 0.07, 0, 1);
	}

	/** Which way one of them goes and where its back looks, {forward, up}, in the same three directions: in a turn the back is towards its middle. */
	public static double[][] assetto(int k, double t) {
		Figura f = figura(t);
		if (f == null) {
			return null;
		}
		double p = (t - f.da()) / f.ticks, step = 3.0 / f.ticks;
		Punto a = punto(f, k, p - step), b = punto(f, k, p), c = punto(f, k, p + step);
		if (a == null) {
			a = b;
		}
		if (b == null || c == null) {
			return null;
		}
		double[] go = unita(c.u - a.u, c.h - a.h, c.v - a.v);
		// what holds it up is what bends its way, and the weight: a loop of a hundred metres at this speed leaves little of the second
		double bu = c.u - 2 * b.u + a.u, bh = c.h - 2 * b.h + a.h + 0.35, bv = c.v - 2 * b.v + a.v, along = bu * go[0] + bh * go[1] + bv * go[2];
		double[] up = unita(bu - go[0] * along, bh - go[1] * along, bv - go[2] * along);
		double roll = Math.toRadians(rollio(k, t));
		if (roll != 0) {
			double[] side = {go[1] * up[2] - go[2] * up[1], go[2] * up[0] - go[0] * up[2], go[0] * up[1] - go[1] * up[0]};
			for (int n = 0; n < 3; n++) {
				up[n] = up[n] * Math.cos(roll) + side[n] * Math.sin(roll);
			}
		}
		return new double[][] {go, up};
	}

	private static double[] unita(double x, double y, double z) {
		double l = Math.max(1e-9, Math.sqrt(x * x + y * y + z * z));
		return new double[] {x / l, y / l, z / l};
	}
}
