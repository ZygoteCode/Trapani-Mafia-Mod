package it.trapanimafia.armi;

import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.gen.monument.CampoPiattelli;

import java.util.SplittableRandom;

/**
 * How a clay flies (phase 29 [AR-15]): out of one of the three machines of the trench, away from who shoots, to the left, straight or to the right, high or low; it slows down and it falls. The same for the same series and number, on the server
 * and on every screen. In the plan of the field ({@link CampoPiattelli}): u to the right, v ahead, heights over the level of the place; times in ticks. Pure.
 */
final class Volo {
	/** A series: five plates, five clays from each. */
	static final int PEDANE = 5, PER_PEDANA = 5, PIATTELLI = PEDANE * PER_PEDANA;
	/** How long one is about at most; how big it is for who aims, half of it. */
	static final int DURA = 90;
	static final double GRANDE = 0.34;
	private static final double PESO = 0.0175, ARIA = 0.991, BOCCA = 0.4;

	/** How one leaves: which machine, how far to the side it goes for each step ahead, how fast, how steep. */
	record Lancio(int macchina, double lato, double forza, double alto) {
	}

	private Volo() {
	}

	/** The n-th clay of a series. Never twice the same way in a row. */
	static Lancio lancio(long series, int n) {
		SplittableRandom rng = new SplittableRandom(CityHash.mix(series * 31 + n * 7919L));
		int way = (int) Math.floorMod(CityHash.mix(series + n / 3 * 104_729L) + n * (1 + series % 2 & 1) + n, 3L); // the three machines by turns
		return new Lancio(way, (rng.nextDouble() - 0.5) * 0.9 + (way - 1) * -0.18, 0.60 + rng.nextDouble() * 0.14, 0.27 + rng.nextDouble() * 0.15);
	}

	/** How many steps it has made after so many ticks, with the air against it; and how far it has dropped. */
	static double corsa(double ticks) {
		return (Math.pow(ARIA, ticks) - 1) / Math.log(ARIA);
	}

	static double cala(double ticks) {
		return PESO * ticks * ticks / 2;
	}

	/** Where it comes out: {u, height, v}; and how it goes for each step: the same three. */
	static double[] bocca(Lancio l) {
		return new double[] {CampoPiattelli.MACCHINE_U[l.macchina], BOCCA, CampoPiattelli.MACCHINE_V + 1.2};
	}

	static double[] passo(Lancio l) {
		double len = Math.hypot(1, l.lato);
		return new double[] {l.forza * l.lato / len, l.forza * l.alto * 1.9, l.forza / len};
	}

	/** Where it is after so many ticks: {u, height, v}. */
	static double[] punto(Lancio l, double ticks) {
		double[] from = bocca(l), step = passo(l);
		double run = corsa(ticks);
		return new double[] {from[0] + step[0] * run, from[1] + step[1] * run - cala(ticks), from[2] + step[2] * run};
	}

	/** How long until it is on the ground. */
	static int cade(Lancio l) {
		for (int k = 1; k < DURA; k++) {
			if (punto(l, k)[1] < 0.1) {
				return k;
			}
		}
		return DURA;
	}

	/** From which plate the n-th is shot at. */
	static int pedana(int n) {
		return Math.min(PEDANE - 1, n / PER_PEDANA);
	}

	/** How long after one is ready it leaves, in ticks: one never knows. */
	static int attesa(long series, int n) {
		return 7 + (int) Math.floorMod(CityHash.mix(series * 17 + n * 31L), 19L);
	}
}
