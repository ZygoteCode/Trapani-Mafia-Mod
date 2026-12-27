package it.trapanimafia.quotidiano.sport;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

/**
 * One against one at the basket of the street (phase 32 [NC3-106]): to eleven, a point from inside the arc and two from outside; who takes the ball away has to go out of the arc before shooting. One shoots by holding and letting go at the
 * top of the jump; who only pretends may make the other jump. Two who may each be a person or not: a person says where they are and what they press, for the others there is {@link #pensa}. Everything is in the measures of the half
 * court: the ring is at nought, {@code u} goes away from it, {@code v} to the side. Pure.
 */
public final class Uno {
	/** The ring over the ground, how wide, how far the board is behind it. */
	public static final double ANELLO = 3.05, RAGGIO = 0.23, TABELLONE = -0.38, ARCO = 6.75, PALLA = 0.12;
	/** Points one plays to; the longest a match lasts, in ticks. */
	public static final int A = 11, DURA = 20 * 60 * 5;
	/** The best tick of a shot from when one begins to hold it; what is only a pretence; until when it is a shot at all. */
	public static final int MEGLIO = 9, FINTA = 3, TARDI = 16;
	static final double TEMPO = 6;

	public enum Cosa {
		PALLEGGIO, TIRO, FERRO, TABELLONE, CANESTRO, FINTA_, RUBATA, STOPPATA, RIMBALZO, FUORI, PULITA, FISCHIO
	}

	/** Something that has happened, to whom, and with which number: the points, the quality of a shot in hundredths. */
	public record Fatto(Cosa cosa, int chi, int quanto) {
	}

	/** One of the two. */
	public static final class Atleta {
		public double u, v, pu, pv;
		/** Since when they hold a shot, are in the air, are off their balance; -1 for not. */
		public long mira = -1, salto = -1, storto = -1;
		public int punti;
		/** Whether a person moves them. */
		public boolean persona;
		public double grado = 0.5;
		// what they have in mind, when it is not a person
		long pensa, cambio;
		double versoU, versoV;
		int rilascio = -1;

		double velocita() {
			return Math.hypot(u - pu, v - pv);
		}

		boolean inAria(long now) {
			return salto >= 0 && now - salto < 13;
		}

		/** How high the feet are. */
		public double alto(long now) {
			double t = salto < 0 ? 99 : now - salto;
			return t >= 13 ? 0 : 0.55 * (1 - Math.pow((t - 6.5) / 6.5, 2));
		}
	}

	public final Atleta[] due = {new Atleta(), new Atleta()};
	private final SplittableRandom caso;
	private final double lungo, largo;
	private final List<Fatto> fatti = new ArrayList<>();
	/** Who has the ball, or -1; who had it last; whether they have gone out of the arc with it. */
	public int palla = 0;
	private int ultimo;
	public boolean pulita = true;
	public Volo volo;
	private double entra = -1;
	private int vale;
	private boolean dentro, toccato;
	/** Who has the better place under the ring for the ball that comes off it: of two who get there together it is theirs. */
	private int posto;
	private long fermi = -1, inizio = -1;
	public int vince = -1;

	/** @param lungo how far one may go from the ring, {@code largo} how far to the side */
	public Uno(long seed, double lungo, double largo) {
		caso = new SplittableRandom(seed);
		this.lungo = lungo;
		this.largo = largo;
		rimetti(caso.nextInt(2), 0);
	}

	/** How far the arc is: that of the rules, or as far as the court allows. */
	public double arco() {
		return Math.min(ARCO, Math.min(largo * 0.96, lungo - 1.4));
	}

	/** One has the ball beyond the arc, the other before them. */
	private void rimetti(int who, long now) {
		Atleta a = due[who], d = due[1 - who];
		palla = who;
		ultimo = who;
		pulita = !a.persona || Math.hypot(a.u, a.v) > arco(); // a person is wherever they are: under the ring they have to go out with it
		volo = null;
		entra = -1;
		if (!a.persona) {
			a.u = arco() + 0.7;
			a.v = 0;
		}
		if (!d.persona) {
			d.u = arco() - 1.1;
			d.v = 0;
		}
		for (Atleta x : due) {
			x.mira = x.salto = x.storto = -1;
			x.rilascio = -1;
			x.cambio = now;
		}
		fermi = now + 24;
	}

	/** Whether nobody may do anything yet: the ball is being given back. */
	public boolean fermi(long now) {
		return now < fermi;
	}

	private void dice(Cosa what, int who, int much) {
		fatti.add(new Fatto(what, who, much));
	}

	/** What has happened since one last asked. */
	public List<Fatto> fatti() {
		List<Fatto> out = List.copyOf(fatti);
		fatti.clear();
		return out;
	}

	// ------------------------------------------------------------------ what one does

	/** A person is here now. */
	public void sta(int who, double u, double v) {
		due[who].persona = true;
		due[who].u = u;
		due[who].v = v;
	}

	/** One begins to hold: with the ball it is a shot, without it a jump, against the shot of the other or for a ball in the air. */
	public void preme(int who, long now) {
		Atleta a = due[who];
		if (fermi(now) || vince >= 0 || a.mira >= 0 || a.inAria(now) || a.storto >= 0 && now - a.storto < 14) {
			return;
		}
		if (palla == who) {
			a.mira = now;
			a.salto = now;
		} else {
			a.salto = now;
			stoppa(who, now);
		}
	}

	/** One lets go. */
	public void lascia(int who, long now) {
		Atleta a = due[who];
		if (a.mira < 0 || palla != who) {
			a.mira = -1;
			return;
		}
		long held = now - a.mira;
		a.mira = -1;
		if (held <= FINTA) { // only pretended
			a.salto = -1;
			dice(Cosa.FINTA_, who, 0);
			Atleta d = due[1 - who];
			if (!d.persona && !d.inAria(now) && caso.nextDouble() < 0.62 - 0.5 * d.grado) {
				d.salto = now;
				d.storto = now + 6;
			}
			return;
		}
		tira(who, held, now);
	}

	/** One reaches for the ball of the other. */
	public void ruba(int who, long now) {
		Atleta a = due[who], b = due[1 - who];
		if (palla != 1 - who || fermi(now) || a.storto >= 0 && now - a.storto < 16 || a.inAria(now)) {
			return;
		}
		double far = Math.hypot(a.u - b.u, a.v - b.v);
		// the ball is there to be taken when it is down, and more so from who stands still
		double low = b.mira >= 0 ? 0 : 0.5 + 0.5 * Math.cos(now / 9.0 * Math.PI * 2);
		double chance = far > 1.7 ? 0 : (0.16 + 0.3 * low) * (b.velocita() < 0.05 ? 1.35 : 1) * (a.persona ? 1 : 0.35 + 0.8 * a.grado);
		if (caso.nextDouble() < chance) {
			palla = who;
			ultimo = who;
			pulita = false;
			b.storto = now;
			dice(Cosa.RUBATA, who, 0);
		} else {
			a.storto = now;
		}
	}

	/** How good a shot is that has been held for so long, from there, with the other so near: the chance it goes in. */
	double qualita(int who, long held, long now) {
		Atleta a = due[who], d = due[1 - who];
		double far = Math.hypot(a.u, a.v), near = Math.hypot(a.u - d.u, a.v - d.v);
		boolean layup = far < 2.5 && a.velocita() > 0.09 && Math.hypot(a.u, a.v) < Math.hypot(a.pu, a.pv);
		double time = Tempismo.di(held - MEGLIO, layup ? TEMPO * 1.7 : TEMPO);
		double range = far < 2 ? 1 : far < 4.5 ? 1 - 0.05 * (far - 2) : far < 7.6 ? 0.875 - 0.075 * (far - 4.5) : Math.max(0.12, 0.64 - 0.13 * (far - 7.6));
		double before = Math.clamp(1 - (near - 0.7) / 1.5, 0, 1) * (between(a, d) ? 1 : 0.35) * (d.inAria(now) ? 0.62 : 0.34) * (layup ? 0.6 : 1) * (1 - 0.4 * time * time); // who has the right moment minds the hand before them less
		return Math.clamp(0.03 + 0.93 * time * range * (1 - before), 0.02, 0.96);
	}

	/** Whether the other is more or less between one and the ring. */
	private static boolean between(Atleta a, Atleta d) {
		double far = Math.hypot(a.u, a.v), along = (d.u - a.u) * -a.u + (d.v - a.v) * -a.v;
		return far < 0.5 || along > 0;
	}

	private void tira(int who, long held, long now) {
		Atleta a = due[who];
		double far = Math.hypot(a.u, a.v), chance = qualita(who, held, now);
		vale = far > arco() ? 2 : 1;
		if (!pulita) {
			vale = 0; // one has not gone out with it: it counts for nothing, and the ball is of the other
		}
		dentro = caso.nextDouble() < chance;
		toccato = false;
		posto = caso.nextDouble() < Math.clamp(0.4 + 0.35 * (due[1 - who].grado - a.grado), 0.15, 0.75) ? who : 1 - who; // more often who was not shooting
		dice(Cosa.TIRO, who, (int) Math.round(chance * 100));
		double y = 2.25 + a.alto(now), tu, tv, side = caso.nextDouble() * Math.PI * 2;
		if (dentro) {
			double off = caso.nextDouble() * 0.05;
			tu = off * Math.cos(side);
			tv = off * Math.sin(side);
		} else { // on the ring, or, when it was really bad, beyond it
			double off = chance < 0.12 && caso.nextInt(3) == 0 ? 0.42 + caso.nextDouble() * 0.3 : RAGGIO * (0.85 + 0.35 * caso.nextDouble());
			tu = off * Math.cos(side);
			tv = off * Math.sin(side);
		}
		volo = Volo.arco(a.u, y, a.v, tu, ANELLO, tv, 0.5 + 0.11 * far, Volo.G, now);
		entra = volo.scende(ANELLO);
		palla = -1;
		ultimo = who;
	}

	/** One jumps before who is shooting: the hand gets there or does not. */
	private void stoppa(int who, long now) {
		Atleta a = due[who], b = due[1 - who];
		double far = Math.hypot(a.u - b.u, a.v - b.v);
		boolean rising = volo != null && ultimo == 1 - who && now - volo.da() < 4;
		if (far > 1.75 || b.mira < 0 && !rising) {
			return;
		}
		double when = b.mira >= 0 ? 1 - Math.abs(now - b.mira - 6) / 8.0 : 0.8, chance = Math.max(0, when) * (between(b, a) ? 0.55 : 0.14) * Math.clamp((1.9 - far) / 0.9, 0.08, 1) * (a.persona ? 1 : 0.3 + 0.7 * a.grado); // from arm's length one only bothers
		if (caso.nextDouble() < chance) {
			dice(Cosa.STOPPATA, who, 0);
			b.mira = -1;
			palla = -1;
			ultimo = who;
			entra = -1;
			volo = Volo.arco(b.u, 2.3, b.v, b.u + (caso.nextDouble() * 2 - 0.4) * 1.6, PALLA, b.v + (caso.nextDouble() * 2 - 1) * 2.2, 0.3, Volo.G, now);
		}
	}

	// ------------------------------------------------------------------ a tick of it

	public void tick(long now) {
		if (inizio < 0) {
			inizio = now;
		}
		if (vince >= 0) {
			return;
		}
		for (int k = 0; k < 2; k++) {
			if (!due[k].persona && !fermi(now)) {
				pensa(k, now);
			}
		}
		if (volo != null) {
			vola(now);
		} else if (palla >= 0) {
			Atleta a = due[palla];
			if (now % 9 == 0 && a.mira < 0 && !fermi(now)) {
				dice(Cosa.PALLEGGIO, palla, 0);
			}
			if (!pulita && Math.hypot(a.u, a.v) > arco()) {
				pulita = true;
				dice(Cosa.PULITA, palla, 0);
			}
			if (!fermi(now) && (a.u > lungo + 0.8 || a.u < TABELLONE - 1.6 || Math.abs(a.v) > largo + 0.8)) {
				dice(Cosa.FUORI, palla, 0);
				rimetti(1 - palla, now);
			} else if (a.mira >= 0 && now - a.mira >= TARDI) { // held too long: it goes, badly
				lascia(palla, now);
			}
		}
		for (Atleta a : due) {
			a.pu = a.u;
			a.pv = a.v;
		}
		if (due[0].punti >= A || due[1].punti >= A || now - inizio > DURA && due[0].punti != due[1].punti) {
			vince = due[0].punti > due[1].punti ? 0 : 1;
			dice(Cosa.FISCHIO, vince, due[vince].punti);
		}
	}

	private void vola(long now) {
		if (entra > 0 && now >= entra) {
			long at = (long) entra;
			double[] p = volo.a(entra);
			double out = Math.hypot(p[0], p[2]);
			entra = -1;
			if (dentro) {
				int who = ultimo;
				dice(Cosa.CANESTRO, who, vale);
				due[who].punti += vale;
				volo = new Volo(p[0] * 0.3, ANELLO - 0.1, p[2] * 0.3, 0, -0.04, 0, Volo.G, now);
				if (vale > 0 && due[who].punti >= A) {
					return;
				}
				rimettiDopo = now + 26;
				rimettiChi = 1 - who;
				return;
			}
			if (out > RAGGIO * 1.5 && p[0] > TABELLONE) { // nothing at all: it goes on
				toccato = true;
				return;
			}
			toccato = true;
			dice(caso.nextInt(3) == 0 && p[0] < 0 ? Cosa.TABELLONE : Cosa.FERRO, ultimo, 0);
			double a = Math.atan2(p[2], Math.max(0.05, p[0] + 0.12)) + (caso.nextDouble() - 0.5) * 1.3, far = 1.1 + caso.nextDouble() * 2.7;
			volo = Volo.arco(p[0], ANELLO + 0.12, p[2], Math.max(0.2, Math.cos(a) * far), PALLA, Math.sin(a) * far, 0.25 + caso.nextDouble() * 0.7, Volo.G, now);
			return;
		}
		double[] p = volo.a(now);
		if (rimettiDopo > 0) {
			if (now >= rimettiDopo) {
				rimettiDopo = -1;
				rimetti(rimettiChi, now);
			} else if (p[1] <= PALLA) {
				volo = volo.rimbalza(now, 0.6, 0.6);
			}
			return;
		}
		if (p[1] <= PALLA && volo.velocita(now)[1] < 0) {
			volo = new Volo(p[0], PALLA, p[2], volo.vx() * 0.72, Math.abs(volo.velocita(now)[1]) * 0.66, volo.vz() * 0.72, Volo.G, now);
			toccato = true;
			dice(Cosa.PALLEGGIO, -1, 0);
		}
		if (p[0] > lungo + 1 || p[0] < TABELLONE - 2 || Math.abs(p[2]) > largo + 1) {
			dice(Cosa.FUORI, ultimo, 0);
			rimetti(1 - ultimo, now);
			return;
		}
		if (entra > 0 && !toccato) {
			return; // it is still going up to the ring
		}
		int best = -1;
		double near = 1.05;
		for (int k = 0; k < 2; k++) {
			Atleta a = due[k];
			double far = Math.hypot(a.u - p[0], a.v - p[2]), reach = 2.15 + a.alto(now);
			far -= k == posto ? 0.3 : 0;
			if (p[1] < reach && far < near && (a.storto < 0 || now - a.storto > 14)) {
				near = far;
				best = k;
			}
		}
		if (best >= 0) {
			boolean mine = best == ultimo;
			palla = best;
			volo = null;
			entra = -1;
			pulita = mine && pulita;
			ultimo = best;
			dice(Cosa.RIMBALZO, best, 0);
		}
	}

	private long rimettiDopo = -1;
	private int rimettiChi;

	// ------------------------------------------------------------------ who is not a person

	private void va(Atleta a, double tu, double tv, double speed) {
		double du = tu - a.u, dv = tv - a.v, far = Math.hypot(du, dv);
		if (far > 0.05) {
			double s = Math.min(far, speed);
			a.u += du / far * s;
			a.v += dv / far * s;
		}
	}

	private double errore(double grado) {
		double sum = 0;
		for (int k = 0; k < 6; k++) {
			sum += caso.nextDouble();
		}
		return (sum - 3) * (6.2 - 4.6 * grado);
	}

	private void pensa(int who, long now) {
		Atleta a = due[who], b = due[1 - who];
		boolean dizzy = a.storto >= 0 && now - a.storto < 14;
		double run = dizzy ? 0.05 : 0.165 + 0.05 * a.grado;
		if (palla == who) {
			attacca(a, b, who, now, run);
		} else if (palla == 1 - who) {
			// between them and the ring, an arm away; nearer when they come in
			double far = Math.hypot(b.u, b.v), stay = far > arco() + 0.5 ? 1.7 : 1.05, k = Math.max(0, far - stay) / Math.max(0.1, far);
			va(a, b.u * k, b.v * k, run * 1.12);
			if (b.mira >= 0 && now - b.mira == 4 + (long) (4 * (1 - a.grado)) && Math.hypot(a.u - b.u, a.v - b.v) < 1.8) {
				preme(who, now);
			} else if (now % 20 == 7 && Math.hypot(a.u - b.u, a.v - b.v) < 1.5 && caso.nextDouble() < 0.1 + 0.14 * a.grado) {
				ruba(who, now);
			}
		} else if (volo != null && rimettiDopo < 0) {
			double when = volo.scende(PALLA + 1.6);
			double[] p = volo.a(when < now ? now : when);
			va(a, p[0], p[2], run * 1.15);
		}
	}

	private void attacca(Atleta a, Atleta b, int who, long now, double run) {
		if (a.mira >= 0) {
			if (now - a.mira >= a.rilascio) {
				lascia(who, now);
			}
			return;
		}
		double far = Math.hypot(a.u, a.v), near = Math.hypot(a.u - b.u, a.v - b.v);
		if (!pulita) { // out of the arc first, by the shortest way
			double k = (arco() + 0.7) / Math.max(0.3, far);
			va(a, Math.max(0.6, a.u * k), Math.clamp(a.v * k, -largo, largo), run);
			a.cambio = now + 14;
			return;
		}
		if (now >= a.cambio) {
			a.cambio = now + 16 + caso.nextInt(26);
			double roll = caso.nextDouble();
			if (roll < 0.42) { // straight in
				a.versoU = 0.7;
				a.versoV = a.v * 0.1 + (caso.nextBoolean() ? 0.8 : -0.8);
			} else { // to the side, to be alone for a moment
				double angle = (caso.nextDouble() - 0.5) * 2.2, dist = 3.2 + caso.nextDouble() * (arco() - 2.2);
				a.versoU = Math.max(0.8, Math.cos(angle) * dist);
				a.versoV = Math.clamp(Math.sin(angle) * dist, -largo + 0.5, largo - 0.5);
			}
		}
		va(a, a.versoU, a.versoV, run);
		boolean alone = near > 1.55 || !between(a, b), close = far < 1.9;
		double wants = close ? 0.5 : alone && far < arco() + 0.9 ? 0.09 + 0.05 * a.grado : 0.006;
		if (now - fermi > 14 && caso.nextDouble() < wants) {
			a.rilascio = (int) Math.clamp(Math.round(MEGLIO + errore(a.grado)), FINTA + 1, TARDI);
			if (near < 1.4 && caso.nextDouble() < 0.18) {
				a.rilascio = 2;
			}
			preme(who, now);
		}
	}
}
