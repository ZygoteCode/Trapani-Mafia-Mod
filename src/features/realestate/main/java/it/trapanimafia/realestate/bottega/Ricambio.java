package it.trapanimafia.realestate.bottega;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.world.gen.CityHash;

import java.util.function.LongToDoubleFunction;

/**
 * The shops nobody has a name for, over the years (phase 22 [CO-49]): each year some pull their shutter down for good and some of the empty ones open again, a little more in the centre than outside;
 * where the traders and the town stand together fewer give up. Before shutting there is a sale of everything, before opening a sheet on the shutter. A year is a cycle of the calendar. The rates are
 * ours, about those of the reports on the shops of Italian towns. Pure.
 */
public final class Ricambio {
	public enum Stato {
		/** Open as always; selling everything off before it shuts; empty, to let; about to open; just opened. */
		APERTO, LIQUIDA, VUOTO, PROSSIMO, NUOVO;

		public boolean serrandaSu() {
			return this == APERTO || this == LIQUIDA || this == NUOVO;
		}
	}

	/** Of ten thousand open shops, how many shut in a year; of ten thousand empty ones, how many open. */
	static final int CHIUDE_CENTRO = 500, CHIUDE_FUORI = 350, APRE_CENTRO = 3_200, APRE_FUORI = 4_200;
	/** For how many days before and after one sees that something is changing. */
	static final int AVVISO = 6;
	/** How much fewer give up where everybody stands together. */
	static final double INSIEME = 0.45;

	private Ricambio() {
	}

	private static long tiro(long seed, long year, int salt, long of) {
		return Math.floorMod(CityHash.mix(seed ^ year * 0x9E3779B97F4A7C15L ^ salt * 0x51ED27L), of);
	}

	/** On which day of a year it changes, or -1 when nothing changes that year. */
	private static long cambia(long seed, boolean open, boolean centre, long year, LongToDoubleFunction together) {
		double chance = open ? (centre ? CHIUDE_CENTRO : CHIUDE_FUORI) * (1 - INSIEME * Math.clamp(together.applyAsDouble(year), 0, 1)) : centre ? APRE_CENTRO : APRE_FUORI;
		return tiro(seed, year, 1, 10_000) < chance ? year * CityCalendar.CYCLE + tiro(seed, year, 2, CityCalendar.CYCLE) : -1;
	}

	/**
	 * How a shop is on a day.
	 *
	 * @param born whether it was open when the town was built
	 * @param together from 0 to 1, how much the traders and the town have stood together in a year
	 */
	public static Stato di(long seed, boolean born, boolean centre, long day, LongToDoubleFunction together) {
		boolean open = born;
		long last = Long.MIN_VALUE / 2, next = Long.MAX_VALUE, now = Math.floorDiv(day, (long) CityCalendar.CYCLE);
		for (long y = 0; y <= now + 1 && next == Long.MAX_VALUE; y++) {
			long at = cambia(seed, open, centre, y, together);
			if (at < 0) {
				continue;
			}
			if (at <= day) {
				open = !open;
				last = at;
			} else {
				next = at;
			}
		}
		if (open) {
			return next - day <= AVVISO ? Stato.LIQUIDA : day - last < AVVISO ? Stato.NUOVO : Stato.APERTO;
		}
		return next - day <= AVVISO ? Stato.PROSSIMO : Stato.VUOTO;
	}
}
