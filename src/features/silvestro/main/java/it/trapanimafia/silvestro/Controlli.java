package it.trapanimafia.silvestro;

import it.trapanimafia.core.SanSilvestro;

/**
 * How the last nights of the year are looked after (phase 31 [CB-27]): how likely it is that somebody comes when one lets off what the ordinance forbids, and what happens then. The first time one is told and leaves what one has; the second it
 * is a ticket, the lowest the text has; then twice that. Pure.
 */
final class Controlli {
	enum Esito {
		/** Told, and what is forbidden stays with them. */
		AVVISO,
		/** A ticket, and what is forbidden stays with them. */
		MULTA
	}

	private Controlli() {
	}

	/** Up to how far from the middle of a town they walk about. */
	static final double CENTRO = 700;

	/**
	 * The chance that somebody comes after one of those has gone off.
	 *
	 * @param before how many of those one has let off before this one, tonight
	 * @param far    from the middle of the town, in blocks
	 * @param loud   from 0 to 5
	 */
	static double viene(int before, double far, int loud) {
		double near = Math.clamp(1 - far / (CENTRO * 2), 0.15, 1);
		return Math.min(0.9, near * (0.1 + 0.06 * loud + 0.12 * before));
	}

	/** How many pairs are about in Trapani: two on the last nights, four while the square is full. */
	static int pattuglie(long day, double hour) {
		double h = SanSilvestro.daMezzanotte(day, hour);
		return h >= -3 && h < 2.5 ? 4 : SanSilvestro.feste(day) && hour >= 18 && hour < 23 ? 2 : 0;
	}

	/** What they do. {@code argues} whether one has started a discussion. */
	static Esito fanno(Diario d, boolean argues) {
		return d.avvisi() == 0 && d.multe() == 0 && !argues ? Esito.AVVISO : Esito.MULTA;
	}

	/** Which ticket this would be: the first, the second... */
	static int volta(Diario d) {
		return d.multe() + 1;
	}
}
