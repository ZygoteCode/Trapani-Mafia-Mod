package it.trapanimafia.quotidiano.sport;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

/**
 * Five against five (phase 32 [NC3-108]): two halves of two minutes inside a fence, so that the ball never goes out. Whoever has it runs, passes, shoots; who has not gets free, presses, puts the foot in; the keeper reads a shot with a delay
 * and an error, and dives. A person does what they want with two keys, all the others decide with a little sense. Side 0 attacks towards {@code u > 0}. In the measures of the pitch. Pure.
 */
public final class Cinque {
	/** How long a half lasts, how many play, half the width of the goal and its height. */
	public static final int TEMPO = 2_400, POSTI = 10;
	public static final double PORTA = 1.5, ALTA = 2;
	private static final double ATTRITO = 0.975, G = 0.03;

	public enum Cosa {
		PASSAGGIO, TIRO, GOL, PARATA, CONTRASTO, PALO, CHIAMATA, FISCHIO, INTERVALLO
	}

	public record Fatto(Cosa cosa, int chi, int quanto) {
	}

	public static final class Atleta {
		/** Which side, and which of its five: 0 keeps the goal, 1 and 2 stay behind, 3 is in the middle, 4 ahead. */
		public final int parte, ruolo;
		public double u, v, pu, pv;
		public boolean persona;
		public double grado = 0.5;
		/** Not on their feet until then; when they kicked and when they dived last. */
		public long fermo = -1, calcia = -100, para = -100;
		public double paraV;
		long pensa;
		double toU, toV;

		Atleta(int parte, int ruolo) {
			this.parte = parte;
			this.ruolo = ruolo;
		}

		int verso() {
			return parte == 0 ? 1 : -1;
		}
	}

	public final List<Atleta> atleti = new ArrayList<>();
	private final double mezzo, largo;
	private final SplittableRandom caso;
	private final List<Fatto> fatti = new ArrayList<>();
	/** The ball: where it is, how fast it goes, who has it (-1: nobody), who touched it last. */
	public double bu, bv, bh, vu, vv, vh;
	public int palla = -1;
	private int ultimo = -1, chiamato = -1;
	private long legge = -1, chiamataFino = -1, inizio = -1, fermi = 0;
	private double letto;
	public final int[] gol = {0, 0}, tiri = {0, 0};
	/** 0 the first half, 1 the second, 2 whoever scores wins. */
	public int tempo;
	public int vince = -1;

	public Cinque(long seed, double mezzo, double largo) {
		this.mezzo = mezzo;
		this.largo = largo;
		caso = new SplittableRandom(seed);
		for (int side = 0; side < 2; side++) {
			for (int k = 0; k < 5; k++) {
				atleti.add(new Atleta(side, k));
			}
		}
		centro(caso.nextInt(2), 0);
	}

	private void dice(Cosa what, int who, int much) {
		fatti.add(new Fatto(what, who, much));
	}

	public List<Fatto> fatti() {
		List<Fatto> out = List.copyOf(fatti);
		fatti.clear();
		return out;
	}

	private double base(Atleta a, boolean along) {
		double[][] at = {{-0.965, 0}, {-0.55, -0.38}, {-0.55, 0.38}, {-0.12, 0}, {0.3, 0.12}};
		return along ? at[a.ruolo][0] * mezzo * a.verso() : at[a.ruolo][1] * largo * a.verso();
	}

	/** Where one stands when nothing happens. */
	public double[] casa(int who) {
		Atleta a = atleti.get(who);
		return new double[] {a.ruolo == 4 ? -0.06 * mezzo * a.verso() : base(a, true), base(a, false)};
	}

	/** The ball in the middle, to a side. */
	private void centro(int side, long now) {
		fermi = now + 40;
		for (int k = 0; k < atleti.size(); k++) {
			Atleta a = atleti.get(k);
			if (!a.persona) {
				double[] at = casa(k);
				a.u = at[0];
				a.v = at[1];
			}
			a.fermo = -1;
			a.pensa = now + 40;
		}
		palla = side * 5 + 4;
		Atleta first = atleti.get(palla);
		if (first.persona) {
			palla = side * 5 + 3;
			first = atleti.get(palla);
		}
		if (!first.persona) {
			first.u = -0.3 * first.verso();
			first.v = 0;
		}
		ultimo = palla;
		bu = bv = bh = vu = vv = vh = 0;
		legge = -1;
	}

	public boolean fermi(long now) {
		return now < fermi;
	}

	/** How many seconds are left of this half. */
	public int secondi(long now) {
		return inizio < 0 ? TEMPO / 20 : (int) Math.max(0, (TEMPO - (now - inizio)) / 20);
	}

	// ------------------------------------------------------------------ what one does

	public void sta(int who, double u, double v) {
		Atleta a = atleti.get(who);
		a.persona = true;
		a.u = u;
		a.v = v;
	}

	/** To whichever companion is nearest to where one looks; without the ball, one asks for it. */
	public void passa(int who, double lu, double lv, long now) {
		Atleta a = atleti.get(who);
		if (fermi(now) && palla != who || now < a.fermo) {
			return;
		}
		if (palla != who) {
			if (palla >= 0 && atleti.get(palla).parte == a.parte) {
				chiamato = who;
				chiamataFino = now + 40;
				dice(Cosa.CHIAMATA, who, 0);
			}
			return;
		}
		int best = -1;
		double least = 9;
		for (int k = 0; k < atleti.size(); k++) {
			Atleta o = atleti.get(k);
			if (k == who || o.parte != a.parte) {
				continue;
			}
			double du = o.u - a.u, dv = o.v - a.v, off = Math.abs(angolo(Math.atan2(dv, du) - Math.atan2(lv - a.v, lu - a.u))) + (o.ruolo == 0 ? 0.6 : 0);
			if (off < least) {
				least = off;
				best = k;
			}
		}
		if (best >= 0) {
			manda(who, best, now);
		}
	}

	private static double angolo(double a) {
		return Math.atan2(Math.sin(a), Math.cos(a));
	}

	private void manda(int from, int to, long now) {
		Atleta a = atleti.get(from), b = atleti.get(to);
		double far = Math.hypot(b.u - a.u, b.v - a.v), lead = far / 0.42, tu = b.u + Math.clamp((b.u - b.pu) * lead * 0.6, -3, 3), tv = b.v + Math.clamp((b.v - b.pv) * lead * 0.6, -3, 3);
		double du = tu - a.u, dv = tv - a.v, d = Math.max(0.5, Math.hypot(du, dv)), wild = (1 - a.grado) * 0.1 * (a.persona ? 0.5 : 1), turn = (caso.nextDouble() * 2 - 1) * wild, power = 0.2 + d * (1 - ATTRITO);
		double cu = (du * Math.cos(turn) - dv * Math.sin(turn)) / d, cv = (du * Math.sin(turn) + dv * Math.cos(turn)) / d;
		calcia(from, cu * power, cv * power, 0, now);
		dice(Cosa.PASSAGGIO, from, to);
	}

	/** Towards the goal, where one looks: from far and with somebody near it goes where it likes. */
	public void tira(int who, double lu, double lv, long now) {
		Atleta a = atleti.get(who);
		if (now < a.fermo || fermi(now)) {
			return;
		}
		if (palla != who) {
			contrasta(who, now);
			return;
		}
		double goal = mezzo * a.verso(), du = goal - a.u, look = (lu - a.u) * a.verso() > 0.3 ? a.v + (lv - a.v) / (lu - a.u) * du : 0;
		verso(who, Math.clamp(look, -PORTA - 0.6, PORTA + 0.6), now);
	}

	private void verso(int who, double tv, long now) {
		Atleta a = atleti.get(who);
		double goal = mezzo * a.verso(), far = Math.hypot(goal - a.u, tv - a.v), press = Math.clamp(1 - (vicino(a) - 0.8) / 1.6, 0, 1), wild = 0.02 + 0.012 * far + 0.09 * press + 0.1 * (1 - (a.persona ? 0.75 : a.grado));
		double angle = Math.atan2(tv - a.v, goal - a.u) + (caso.nextDouble() + caso.nextDouble() - 1) * wild * 1.5, power = 0.72 + 0.16 * a.grado;
		calcia(who, Math.cos(angle) * power, Math.sin(angle) * power, 0.02 + caso.nextDouble() * (0.12 + 0.012 * far), now);
		tiri[a.parte]++;
		legge = -1;
		dice(Cosa.TIRO, who, (int) Math.round(far));
	}

	private void calcia(int who, double su, double sv, double sh, long now) {
		Atleta a = atleti.get(who);
		a.calcia = now;
		a.fermo = Math.max(a.fermo, now + 5);
		palla = -1;
		ultimo = who;
		bh = 0.1;
		vu = su;
		vv = sv;
		vh = sh;
		bu = a.u + Math.signum(su) * 0.3;
		bv = a.v;
	}

	/** The foot in: the ball is taken, or one is left behind. */
	private void contrasta(int who, long now) {
		Atleta a = atleti.get(who);
		if (palla < 0 || atleti.get(palla).parte == a.parte) {
			return;
		}
		Atleta b = atleti.get(palla);
		double far = Math.hypot(a.u - b.u, a.v - b.v);
		if (far > 1.9) {
			return;
		}
		if (b.ruolo != 0 && caso.nextDouble() < 0.62 - 0.12 * far) {
			prende(who, now);
			b.fermo = now + 14;
			dice(Cosa.CONTRASTO, who, 0);
		} else {
			a.fermo = now + 16;
		}
	}

	private void prende(int who, long now) {
		palla = who;
		ultimo = who;
		Atleta a = atleti.get(who);
		a.pensa = now + 5 + caso.nextInt(8);
		bh = vu = vv = vh = 0;
		legge = -1;
		chiamato = -1;
	}

	/** How far the nearest of the others is. */
	private double vicino(Atleta a) {
		double least = 99;
		for (Atleta o : atleti) {
			if (o.parte != a.parte) {
				least = Math.min(least, Math.hypot(o.u - a.u, o.v - a.v));
			}
		}
		return least;
	}

	// ------------------------------------------------------------------ a tick of it

	public void tick(long now) {
		if (vince >= 0) {
			return;
		}
		if (inizio < 0) {
			inizio = now;
		}
		if (now - inizio >= TEMPO) {
			if (tempo == 0) {
				tempo = 1;
				inizio = now;
				dice(Cosa.INTERVALLO, 0, 0);
				centro(1, now);
			} else if (gol[0] != gol[1] || tempo == 2) {
				vince = gol[0] != gol[1] ? gol[0] > gol[1] ? 0 : 1 : tiri[0] >= tiri[1] ? 0 : 1;
				dice(Cosa.FISCHIO, vince, 0);
				return;
			} else { // nobody ahead: whoever scores now has won
				tempo = 2;
				inizio = now;
			}
		}
		if (!fermi(now)) {
			for (int k = 0; k < atleti.size(); k++) {
				if (!atleti.get(k).persona && now >= atleti.get(k).fermo) {
					pensa(k, now);
				}
			}
			if (palla < 0) {
				rotola(now);
			}
		}
		if (palla >= 0) {
			Atleta a = atleti.get(palla);
			double du = a.u - a.pu, dv = a.v - a.pv, d = Math.hypot(du, dv);
			bu = a.u + (d > 0.02 ? du / d * 0.55 : 0.55 * a.verso());
			bv = a.v + (d > 0.02 ? dv / d * 0.55 : 0);
			bh = 0;
			if (a.persona && (Math.abs(a.u) > mezzo + 1.5 || Math.abs(a.v) > largo + 1.5)) { // nobody takes the ball home
				palla = -1;
				bu = Math.clamp(a.u, -mezzo + 1, mezzo - 1);
				bv = Math.clamp(a.v, -largo + 1, largo - 1);
			}
		}
		for (Atleta a : atleti) {
			a.pu = a.u;
			a.pv = a.v;
		}
	}

	private void rotola(long now) {
		double u0 = bu;
		bu += vu;
		bv += vv;
		bh = Math.max(0, bh + vh);
		vh = bh > 0 ? vh - G : 0;
		if (bh <= 0.02) {
			vu *= ATTRITO;
			vv *= ATTRITO;
		}
		if (Math.abs(bv) > largo) { // the fence
			bv = Math.signum(bv) * largo;
			vv *= -0.55;
			vu *= 0.8;
		}
		if (Math.abs(bu) >= mezzo) {
			double at = bv - vv * Math.clamp((Math.abs(bu) - mezzo) / Math.max(0.01, Math.abs(bu - u0)), 0, 1);
			int side = bu > 0 ? 0 : 1; // the one that attacks there
			if (Math.abs(at) < PORTA && bh < ALTA) {
				Atleta keeper = atleti.get((1 - side) * 5);
				if (!keeper.persona && Math.abs(at - keeper.v) < 0.95 + 0.25 * keeper.grado && Math.abs(Math.abs(keeper.u) - mezzo) < 2.5 && now >= keeper.fermo) {
					dice(Cosa.PARATA, (1 - side) * 5, 0);
					bu = Math.signum(bu) * (mezzo - 0.7);
					if (caso.nextDouble() < 0.55) {
						prende((1 - side) * 5, now);
						keeper.pensa = now + 14;
					} else {
						vu *= -0.4;
						vv = (caso.nextDouble() - 0.5) * 0.5;
						vh = 0.05;
						ultimo = (1 - side) * 5;
						legge = -1;
					}
					return;
				}
				gol[side]++;
				dice(Cosa.GOL, ultimo, side);
				if (tempo == 2) {
					vince = side;
					dice(Cosa.FISCHIO, side, 0);
					return;
				}
				centro(1 - side, now);
				return;
			}
			if (Math.abs(at) < PORTA + 0.14 && bh < ALTA) {
				dice(Cosa.PALO, ultimo, 0);
			}
			bu = Math.signum(bu) * (mezzo - 0.02);
			vu *= -0.5;
		}
		double speed = Math.hypot(vu, vv);
		int best = -1;
		double near = 9;
		for (int k = 0; k < atleti.size(); k++) {
			Atleta a = atleti.get(k);
			double far = Math.hypot(a.u - bu, a.v - bv), reach = a.persona ? 1.15 : 0.85;
			boolean mine = ultimo >= 0 && atleti.get(ultimo).parte == a.parte;
			if (k == ultimo && now - a.calcia < 9 || far > reach || bh > 1.2 || now < a.fermo || far >= near) {
				continue;
			}
			// a ball that flies past is stopped by who expects it, less often by who puts a leg there
			if (speed > 0.5 && caso.nextDouble() > (mine ? 0.3 : 0.16)) {
				continue;
			}
			if (speed > 0.24 && !mine && caso.nextDouble() > 0.3 + 0.25 * a.grado) {
				continue;
			}
			near = far;
			best = k;
		}
		if (best >= 0) {
			prende(best, now);
		}
	}

	// ------------------------------------------------------------------ who is not a person

	private void va(Atleta a, double tu, double tv, double speed) {
		double du = Math.clamp(tu, -mezzo + 0.3, mezzo - 0.3) - a.u, dv = Math.clamp(tv, -largo + 0.3, largo - 0.3) - a.v, far = Math.hypot(du, dv);
		if (far > 0.06) {
			double s = Math.min(far, speed);
			a.u += du / far * s;
			a.v += dv / far * s;
		}
	}

	private void pensa(int who, long now) {
		Atleta a = atleti.get(who);
		double run = 0.185 + 0.05 * a.grado;
		if (a.ruolo == 0) {
			porta(who, a, now, run);
			return;
		}
		if (palla == who) {
			conLaPalla(who, a, now, run);
			return;
		}
		boolean ours = palla >= 0 && atleti.get(palla).parte == a.parte;
		if (palla < 0) { // the two nearest of each side go for it
			double tu = bu + vu * 9, tv = bv + vv * 9;
			int before = 0;
			for (Atleta o : atleti) {
				if (o != a && o.parte == a.parte && o.ruolo != 0 && Math.hypot(o.u - tu, o.v - tv) < Math.hypot(a.u - tu, a.v - tv)) {
					before++;
				}
			}
			if (before < 1 || before < 2 && Math.hypot(a.u - tu, a.v - tv) < 5) {
				va(a, tu, tv, run * 1.12);
				return;
			}
		}
		if (ours) { // to be free: ahead of the ball, on the other side of it
			double way = a.verso(), tu = Math.clamp(base(a, true) + 0.62 * bu + way * mezzo * (a.ruolo == 4 ? 0.3 : a.ruolo == 3 ? 0.2 : 0.05), -mezzo * 0.9, mezzo * 0.88);
			double tv = a.ruolo == 4 ? -Math.signum(bv == 0 ? 1 : bv) * largo * 0.42 : a.ruolo == 3 ? Math.signum(bv == 0 ? 1 : bv) * largo * 0.35 : base(a, false) * 1.2;
			va(a, tu + 1.6 * Math.sin(now / 23.0 + who), tv + 1.4 * Math.cos(now / 19.0 + who * 2), run * 0.9);
			return;
		}
		if (palla >= 0) {
			Atleta b = atleti.get(palla);
			int before = 0;
			for (Atleta o : atleti) {
				if (o != a && o.parte == a.parte && o.ruolo != 0 && Math.hypot(o.u - b.u, o.v - b.v) < Math.hypot(a.u - b.u, a.v - b.v)) {
					before++;
				}
			}
			if (before == 0) { // the nearest goes to them, from the side of the goal
				double far = Math.hypot(a.u - b.u, a.v - b.v);
				va(a, b.u - 0.6 * a.verso(), b.v, run * 1.05);
				if (b.ruolo != 0 && far < 1.25 && caso.nextDouble() < (0.014 + 0.03 * a.grado) * (b.persona ? 0.7 : 1)) {
					contrasta(who, now);
				}
				return;
			}
		}
		// the others between their goal and whoever is nearest to it
		Atleta mark = null;
		double least = 99;
		for (Atleta o : atleti) {
			if (o.parte != a.parte && o.ruolo != 0) {
				double d = Math.hypot(o.u - base(a, true), o.v - base(a, false)) + (o.ruolo == 5 - a.ruolo ? -2 : 0);
				if (d < least) {
					least = d;
					mark = o;
				}
			}
		}
		double tu = 0.6 * (base(a, true) + 0.45 * bu) + 0.4 * (mark == null ? 0 : mark.u - 1.2 * a.verso()), tv = 0.4 * base(a, false) + 0.6 * (mark == null ? 0 : mark.v * 0.85);
		va(a, tu, tv, run * 0.95);
	}

	private void porta(int who, Atleta a, long now, double run) {
		double line = -mezzo * a.verso();
		if (palla == who) {
			if (now >= a.pensa) {
				manda(who, libero(who), now);
			}
			return;
		}
		boolean shot = palla < 0 && vu * a.verso() < -0.35 && Math.abs(bu - line) < 13;
		if (shot) {
			if (legge < 0) { // they see it late, and not quite where it goes
				legge = now + 3 + (long) (7 * (1 - a.grado)) + caso.nextInt(3);
				double t = (line - bu) / vu;
				letto = Math.clamp(bv + vv * t + (caso.nextDouble() * 2 - 1) * (1.35 - 0.95 * a.grado), -PORTA - 0.2, PORTA + 0.2);
			}
			if (now >= legge) {
				if (now == legge) {
					a.para = now;
					a.paraV = letto;
				}
				double d = letto - a.v, s = Math.min(Math.abs(d), 0.2 + 0.08 * a.grado);
				a.v += Math.signum(d) * s;
			}
			return;
		}
		legge = -1;
		double out = palla < 0 && Math.hypot(bu - line, bv) < 4 && Math.hypot(vu, vv) < 0.3 ? 1 : 0;
		if (out > 0) {
			va(a, bu, bv, run * 1.1);
		} else {
			va(a, line + a.verso() * 0.6, Math.clamp(bv * 0.2, -1.1, 1.1), run * 0.7);
		}
	}

	/** The companion who is best placed: free, and ahead. */
	private int libero(int who) {
		Atleta a = atleti.get(who);
		int best = -1;
		double most = -99;
		for (int k = 0; k < atleti.size(); k++) {
			Atleta o = atleti.get(k);
			if (k == who || o.parte != a.parte || o.ruolo == 0) {
				continue;
			}
			double cut = 9;
			for (Atleta e : atleti) { // whoever stands on the way
				if (e.parte != a.parte) {
					double du = o.u - a.u, dv = o.v - a.v, len = Math.max(0.1, Math.hypot(du, dv)), t = Math.clamp(((e.u - a.u) * du + (e.v - a.v) * dv) / (len * len), 0, 1);
					cut = Math.min(cut, Math.hypot(a.u + du * t - e.u, a.v + dv * t - e.v));
				}
			}
			double far = Math.hypot(o.u - a.u, o.v - a.v), score = Math.min(cut, 3) * 1.3 + (o.u - a.u) * a.verso() * 0.16 - Math.abs(far - 7) * 0.09 + (o.persona ? 0.5 : 0) + (k == chiamato ? 2.5 : 0) + caso.nextDouble() * 0.8;
			if (score > most) {
				most = score;
				best = k;
			}
		}
		return best;
	}

	private void conLaPalla(int who, Atleta a, long now, double run) {
		double goal = mezzo * a.verso(), far = Math.hypot(goal - a.u, a.v), near = vicino(a);
		if (chiamato >= 0 && now < chiamataFino && atleti.get(chiamato).parte == a.parte && caso.nextDouble() < 0.2) {
			manda(who, chiamato, now);
			return;
		}
		if (now >= a.pensa) {
			a.pensa = now + 7 + caso.nextInt(9);
			double wants = far < 12.5 ? Math.clamp(1.2 - far / 12.5, 0, 1) * (Math.abs(a.v) < largo * 0.6 ? 1 : 0.4) : 0;
			if (caso.nextDouble() < wants) {
				verso(who, (caso.nextBoolean() ? 1 : -1) * PORTA * (0.45 + 0.4 * caso.nextDouble()), now);
				return;
			}
			if (caso.nextDouble() < (near < 2.2 ? 0.62 : 0.24)) {
				int to = libero(who);
				if (to >= 0) {
					manda(who, to, now);
					return;
				}
			}
			a.toU = goal;
			a.toV = a.v * 0.5 + (caso.nextDouble() - 0.5) * largo;
		}
		// towards the goal, round whoever is in the way
		double du = a.toU - a.u, dv = a.toV - a.v, d = Math.max(0.1, Math.hypot(du, dv));
		du /= d;
		dv /= d;
		for (Atleta o : atleti) {
			if (o.parte != a.parte) {
				double ou = a.u - o.u, ov = a.v - o.v, od = Math.hypot(ou, ov);
				if (od < 2.6 && od > 0.01) {
					du += ou / od * (2.6 - od) * 0.55;
					dv += ov / od * (2.6 - od) * 0.75;
				}
			}
		}
		va(a, a.u + du * 2, a.v + dv * 2, run * 0.9);
	}
}
