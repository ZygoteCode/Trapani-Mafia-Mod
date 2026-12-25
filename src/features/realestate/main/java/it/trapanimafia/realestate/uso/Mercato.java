package it.trapanimafia.realestate.uso;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.world.gen.CityHash;

/**
 * The prices of the homes go up and down with the years (phase 21 [CI-48]): a slow wave of the whole province and one of each quarter, never more than so much, never at a jump. Pure, the same for
 * everybody in the same world of days.
 */
public final class Mercato {
	/** How far from one it can go, all together. */
	public static final double PIU = 0.14;
	private static final int LATO = 700;

	private Mercato() {
	}

	/** What happens in the city and in the towns, and by how much it moves the prices of a place today, in a fraction: the taps that are dry, a square put in order. */
	@FunctionalInterface
	public interface Fatti {
		double di(int x, int z, long day);
	}

	/** Said by who knows it, later: nothing until then; never more than so much. */
	public static volatile Fatti fatti = (x, z, day) -> 0;
	public static final double FATTI = 0.04;

	private static double nodo(long cell, long cycle) {
		return Math.floorMod(CityHash.mix(cell * 0x9E3779B97F4A7C15L ^ cycle * 7_919L), 2_001L) / 1_000.0 - 1;
	}

	private static double onda(long cell, long day) {
		long c = Math.floorDiv(day, (long) CityCalendar.CYCLE);
		double t = Math.floorMod(day, (long) CityCalendar.CYCLE) / (double) CityCalendar.CYCLE;
		t = t * t * (3 - 2 * t);
		return nodo(cell, c) * (1 - t) + nodo(cell, c + 1) * t;
	}

	/** What a home costs at a place on a day, one being the price of the list. */
	public static double indice(int x, int z, long day) {
		long cell = (long) Math.floorDiv(x, LATO) << 32 | Math.floorDiv(z, LATO) & 0xFFFFFFFFL;
		return 1 + PIU * (0.55 * onda(cell, day) + 0.45 * onda(0x7A9L, day)) + Math.clamp(fatti.di(x, z, day), -FATTI, FATTI);
	}

	/**
	 * What a home sells for: what was paid for it, moved with the market, and what the works have made of it, which is more than they cost where there was much to do; never more than a home in good
	 * order is worth there. So nobody gains by buying and selling, and somebody does by mending.
	 *
	 * @param list  what the list says for a home in good order; {@code paid} nothing for the homes had before one went to the notary; {@code moved} the market now against that day; {@code works} what
	 *              the works count for
	 */
	public static long valore(double list, long paid, double moved, long works) {
		double worth = paid <= 0 ? list * 0.9 + works : Math.min(Math.max(list, paid * moved), paid * moved * 0.96 + works * 1.8);
		return Math.max(1, Math.round(worth / 1_000)) * 1_000;
	}

	/** How much the prices of a place have moved in a cycle, in hundredths. */
	public static int tendenza(int x, int z, long day) {
		return (int) Math.round((indice(x, z, day) / indice(x, z, day - CityCalendar.CYCLE) - 1) * 100);
	}
}
