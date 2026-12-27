package it.trapanimafia.quotidiano.sport;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

/**
 * A bout on the mat of the gym (phase 32 [NC3-110]): two who hold each other by the jacket, a mark that goes from side to side, and whoever pulls when it is in the middle takes the balance of the other; who pulls at the wrong moment loses
 * their own. Who has none left is thrown, and gets up. Two throws win. It says nothing of how a throw is done: it is a game of time. Pure.
 */
public final class Judo {
	/** How near the middle a pull is good, and half good; the throws that win; how long a bout may last. */
	public static final double BENE = 0.10, META = 0.24;
	public static final int VINCE = 2, DURA = 20 * 60 * 4;
	/** How many wins for each belt after the white one: yellow, orange, green, blue, brown. The black one is not given by a game. */
	public static final int[] CINTURE = {3, 8, 15, 25, 40};
	public static final String[] COLORI = {"bianca", "gialla", "arancione", "verde", "blu", "marrone"};

	public enum Cosa {
		BUONA, META, SBAGLIATA, PROIEZIONE, SALUTO
	}

	public record Fatto(Cosa cosa, int chi, int quanto) {
	}

	private final SplittableRandom caso;
	private final double grado;
	private final List<Fatto> fatti = new ArrayList<>();
	/** The balance of each, from a hundred down; the throws of each. */
	public final double[] equilibrio = {100, 100};
	public final int[] punti = {0, 0};
	/** Whether each of the two is a person. */
	public final boolean[] persona = {false, false};
	private final long[] prossima = {0, 0}, tirata = {-100, -100};
	/** When the mark started from the left end, and how long it takes to come back there. */
	public long da;
	public int giro = 56;
	private long fermi, inizio = -1;
	public int vince = -1;

	/** @param grade how good whoever is not a person is */
	public Judo(long seed, double grade, long now) {
		caso = new SplittableRandom(seed);
		grado = grade;
		riprende(now + 50);
	}

	private void riprende(long when) {
		fermi = when;
		da = when;
		equilibrio[0] = equilibrio[1] = 100;
		for (int k = 0; k < 2; k++) {
			prossima[k] = when + giro / 2 + caso.nextInt(giro);
		}
	}

	private void dice(Cosa what, int who, int much) {
		fatti.add(new Fatto(what, who, much));
	}

	public List<Fatto> fatti() {
		List<Fatto> out = List.copyOf(fatti);
		fatti.clear();
		return out;
	}

	/** Where the mark is, from -1 to 1. */
	public double segno(double now) {
		return -Math.cos(Math.PI * 2 * (now - da) / giro);
	}

	public boolean fermi(long now) {
		return now < fermi;
	}

	/** One pulls. */
	public void tira(int who, long now) {
		if (vince >= 0 || fermi(now) || now - tirata[who] < 14) {
			return;
		}
		tirata[who] = now;
		double off = Math.abs(segno(now)) / (persona[who] ? Tempismo.largo() : 1);
		int other = 1 - who;
		if (off <= BENE) {
			equilibrio[other] -= 34;
			dice(Cosa.BUONA, who, 0);
		} else if (off <= META) {
			equilibrio[other] -= 16;
			dice(Cosa.META, who, 0);
		} else {
			equilibrio[who] -= 18;
			dice(Cosa.SBAGLIATA, who, 0);
		}
		int down = equilibrio[other] <= 0 ? other : equilibrio[who] <= 0 ? who : -1;
		if (down >= 0) {
			punti[1 - down]++;
			dice(Cosa.PROIEZIONE, 1 - down, caso.nextInt(3));
			if (punti[1 - down] >= VINCE) {
				finisce(1 - down);
			} else { // up again, and a little quicker
				giro = Math.max(38, giro - 7);
				riprende(now + 70);
			}
		}
	}

	private void finisce(int who) {
		vince = who;
		dice(Cosa.SALUTO, who, 0);
	}

	public void tick(long now) {
		if (inizio < 0) {
			inizio = now;
		}
		if (vince >= 0 || fermi(now)) {
			return;
		}
		for (int k = 0; k < 2; k++) {
			equilibrio[k] = Math.min(100, equilibrio[k] + 0.025); // one finds one's feet again
			if (!persona[k] && now >= prossima[k]) {
				// they wait for the middle, and are as far from it as they are not good
				tira(k, now);
				prossima[k] = prossimo(now + 16);
			}
		}
		if (now - inizio > DURA) {
			finisce(punti[0] != punti[1] ? punti[0] > punti[1] ? 0 : 1 : equilibrio[0] >= equilibrio[1] ? 0 : 1);
		}
	}

	/** The next time the mark is in the middle after a tick, or a little before or after it, or the one after that. */
	private long prossimo(long after) {
		double half = giro / 2.0;
		long k = (long) Math.ceil((after - da - giro / 4.0) / half) + (caso.nextInt(3) == 0 ? 1 : 0);
		double wrong = (caso.nextDouble() + caso.nextDouble() - 1) * (5.6 - 4.4 * grado);
		return Math.max(after, Math.round(da + giro / 4.0 + k * half + wrong));
	}

	/** Which belt so many wins are worth. */
	public static int cintura(int wins) {
		int n = 0;
		while (n < CINTURE.length && wins >= CINTURE[n]) {
			n++;
		}
		return n;
	}
}
