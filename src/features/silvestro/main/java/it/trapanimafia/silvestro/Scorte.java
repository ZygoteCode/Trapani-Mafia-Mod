package it.trapanimafia.silvestro;

import it.trapanimafia.core.SanSilvestro;
import it.trapanimafia.core.SanSilvestro.Fase;
import it.trapanimafia.silvestro.Catalogo.Prodotto;
import it.trapanimafia.world.gen.CityHash;

/**
 * What is left on the shelves of a party shop (phase 31 [CB-6]): a licence is for so much and no more, so every morning there are so many packs of each thing, and on the last day of the year the town buys them. Pure.
 */
final class Scorte {
	private Scorte() {
	}

	/** How many packs of a thing a shop has in the morning: few of what stands behind the glass. */
	static int mattina(int shop, Prodotto p, long day) {
		int own = (int) Math.floorMod(CityHash.mix(shop * 31L + p.id().hashCode() * 7919L + day * 104_729L), 100L);
		return !p.inVendita() ? 1 : p.vietato() ? 6 + own * 14 / 100 : 24 + own * 30 / 100;
	}

	/** What part of them the town has bought by an hour: half in a day of the season, nearly all on the last one. */
	static double venduto(long day, double hour) {
		Fase f = SanSilvestro.di(day);
		double q = Math.clamp((hour - 8.5) / 10.5, 0, 1);
		return f == Fase.SILVESTRO ? Math.min(1, 1.12 * q * q * (3 - 2 * q)) : f == Fase.STAGIONE ? 0.5 * q : 0;
	}

	/** How many packs are there now, after those {@code taken} by who plays. */
	static int restano(int shop, Prodotto p, long day, double hour, int taken) {
		int all = mattina(shop, p, day);
		double own = Math.floorMod(CityHash.mix(shop * 7L + p.id().hashCode()), 100L) / 100.0;
		return p.inVendita() ? Math.max(0, all - (int) Math.floor(all * venduto(day, hour) * (0.75 + 0.4 * own)) - taken) : all;
	}
}
