package it.trapanimafia.provincia.podere;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.provincia.Filiera;
import it.trapanimafia.provincia.Tabella;
import it.trapanimafia.world.gen.CityHash;

/**
 * What the land is worth as the years go by (phase 25 [IT-9]): it goes up and down a little every year, by the crop all over the province and by the town, and a poor harvest makes the next year cheaper.
 * Never far from what it was: nobody gets rich by waiting. The same year has always the same number. Pure.
 */
public final class PrezzoTerra {
	/** How much of a year stays in the next one, how many years one looks back. */
	private static final double RESTA = 0.72;
	private static final int MEMORIA = 14;

	private PrezzoTerra() {
	}

	private static double tiro(long seed) {
		return Math.floorMod(CityHash.mix(seed), 2_001L) / 1_000.0 - 1;
	}

	private static double anno(Coltura c, String town, long year) {
		double at = 0;
		for (long y = year - MEMORIA; y <= year; y++) {
			double harvest = Filiera.di(c.filiera).annata((y - 1) * CityCalendar.CYCLE + CityCalendar.CYCLE - 2) - 1;
			at = at * RESTA + tiro(y * 7_919 + c.ordinal() * 131L) * 0.075 + tiro(y * 104_729 + town.hashCode()) * 0.05 + harvest * 0.12;
		}
		return Math.clamp(1 + at, Tabella.numero("terra.minimo"), Tabella.numero("terra.massimo"));
	}

	/** One is what the data say. */
	public static double indice(Coltura c, String town, long day) {
		return anno(c, town, Math.floorDiv(day, (long) CityCalendar.CYCLE));
	}

	/** The last years, the oldest first; the last is this one. */
	public static double[] anni(Coltura c, String town, long day, int many) {
		double[] out = new double[many];
		long now = Math.floorDiv(day, (long) CityCalendar.CYCLE);
		for (int k = 0; k < many; k++) {
			out[k] = anno(c, town, now - many + 1 + k);
		}
		return out;
	}
}
