package it.trapanimafia.provincia;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Comuni.Problema;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.realestate.RealEstateService;

import java.util.Map;

/**
 * What a home costs in the towns (phase 20 [PV-35]), one being as in the city: six bands of the game, in the order the asking prices of the comuni have on the private observatories at the
 * end of 2026 (docs/PROVINCIA.md says which), from the hills of the Belice to San Vito and Favignana. By the sea the rent goes up with the season. Pure, but for the last method.
 */
public final class Listino {
	private static final double[] FASCE = {0.62, 0.78, 1, 1.45, 2.1, 3.1};
	private static final Map<String, Integer> COMUNI = Map.ofEntries(Map.entry("partanna", 0), Map.entry("calatafimi_segesta", 0), Map.entry("castelvetrano", 1), Map.entry("salemi", 0), Map.entry("vita", 0), Map.entry("gibellina", 0),
			Map.entry("santa_ninfa", 0), Map.entry("poggioreale", 0), Map.entry("salaparuta", 0), Map.entry("misiliscemi", 1), Map.entry("paceco", 1), Map.entry("mazara_del_vallo", 2), Map.entry("valderice", 1), Map.entry("petrosino", 2),
			Map.entry("campobello_di_mazara", 2), Map.entry("erice", 2), Map.entry("alcamo", 3), Map.entry("trapani", 2), Map.entry("marsala", 2), Map.entry("custonaci", 2), Map.entry("buseto_palizzolo", 2), Map.entry("castellammare_del_golfo", 3),
			Map.entry("pantelleria", 4), Map.entry("san_vito_lo_capo", 5), Map.entry("favignana", 5));

	private Listino() {
	}

	/** How much dearer than in the city it is to buy in a comune. */
	public static double prezzo(String comune) {
		return FASCE[COMUNI.getOrDefault(comune, 2)];
	}

	/** How much dearer than in the city it is to rent there on a day: less than to buy, but by the sea in July and August as much again. */
	public static double canone(Comuni.Profilo c, long day) {
		int m = Tempo.mese(day), sea = c.costa() ? c.problema(Problema.TURISMO) : 0;
		double season = m == 7 || m == 8 ? 1 + 0.3 * sea : m == 6 || m == 9 ? 1 + 0.12 * sea : 1 - 0.04 * sea;
		return Math.pow(prezzo(c.id()), 0.6) * season;
	}

	static void register() {
		RealEstateService.listino = (x, z) -> {
			String town = AcquaInPaese.paese(x, z);
			return town == null || town.equals("trapani") ? it.trapanimafia.realestate.compra.Quotazioni.prezzo(x, z) : prezzo(town);
		};
		it.trapanimafia.realestate.compra.PaginaAcquisto.dove = (x, z) -> {
			Comuni.Profilo c = Comuni.at(x, z);
			return c == null ? null : c.id();
		};
		RealEstateService.canoni = (x, z) -> {
			String town = AcquaInPaese.paese(x, z);
			StatoProvincia s = ProvinciaServer.seen;
			return town == null ? 1 : canone(Comuni.of(town), s == null ? CityCalendar.CYCLE : s.giorno);
		};
	}
}
