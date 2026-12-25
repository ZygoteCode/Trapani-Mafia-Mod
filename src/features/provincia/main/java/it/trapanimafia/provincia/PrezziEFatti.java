package it.trapanimafia.provincia;

import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Comuni.Problema;
import it.trapanimafia.realestate.uso.Mercato;

/** What happens in a town moves the price of its homes a little (phase 21 [CI-48]): the taps that are dry, the closed roads, the streets left dirty, who comes back to live there. Pure but for the state of the province, read as it is seen. */
public final class PrezziEFatti {
	private PrezziEFatti() {
	}

	static void register() {
		Mercato.fatti = (x, z, day) -> {
			StatoProvincia s = ProvinciaServer.seen;
			Comuni.Profilo c = s == null || day != s.giorno ? null : Comuni.at(x, z);
			return c == null ? 0 : di(s.paesi.get(c.id()));
		};
	}

	/** By how much the prices of a town are higher or lower for how it is getting on: at most four hundredths. */
	static double di(StatoProvincia.Paese p) {
		double well = 0.4 * (p.indice(Problema.ACQUA) - 55) + 0.2 * (p.indice(Problema.STRADE) - 55) + 0.4 * (p.indice(Problema.SPOPOLAMENTO) - 55);
		return Math.clamp(well / 1_000, -Mercato.FATTI, Mercato.FATTI);
	}
}
