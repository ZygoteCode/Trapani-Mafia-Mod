package it.trapanimafia.provincia.vendita;

import it.trapanimafia.core.CityCalendar;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** What a farm has brought and what it has cost in a year, item by item (phase 25 [IT-43]): in and out, this year and the last. Saved as its fields; money in cents. Pure. */
public final class Conto {
	/** What brings money, and what takes it, in the order in which they are shown. */
	public static final List<String> ENTRATE = List.of("raccolto", "olio", "cantina", "mercato", "banchetto", "cooperativa", "agriturismo", "fiera", "estero"), USCITE = List.of("lavori", "squadra", "acqua", "affitto", "attrezzi", "cantina", "olio", "agriturismo", "banchetto", "altro");
	private static final Map<String, String> VOCI = Map.ofEntries(Map.entry("podere_raccolto", "raccolto"), Map.entry("frantoio", "olio"), Map.entry("cantina", "cantina"), Map.entry("banco_mercato", "mercato"), Map.entry("banco_posto", "mercato"),
			Map.entry("banchetto", "banchetto"), Map.entry("cooperativa", "cooperativa"), Map.entry("agriturismo", "agriturismo"), Map.entry("azienda_estero", "estero"), Map.entry("podere_lavori", "lavori"), Map.entry("podere_squadra", "squadra"),
			Map.entry("podere_acqua", "acqua"), Map.entry("podere_affitto", "affitto"), Map.entry("orto", "affitto"), Map.entry("attrezzi", "attrezzi"), Map.entry("azienda", "altro"), Map.entry("fiera", "fiera"),
			Map.entry("fiera_posto", "altro"));

	public long anno = Long.MIN_VALUE;
	public Map<String, Long> entrate = new TreeMap<>(), uscite = new TreeMap<>();
	public long scorsoEntrate, scorsoUscite;

	/** The item a line of the wallet belongs to, from its key; null when it has nothing to do with the land. */
	public static String voce(String ledger) {
		return VOCI.get(ledger.substring(ledger.lastIndexOf('.') + 1));
	}

	public void giorno(long day) {
		long year = Math.floorDiv(day, (long) CityCalendar.CYCLE);
		if (anno != year) {
			boolean next = anno == year - 1;
			scorsoEntrate = next ? somma(entrate) : 0;
			scorsoUscite = next ? somma(uscite) : 0;
			entrate.clear();
			uscite.clear();
			anno = year;
		}
	}

	public static long somma(Map<String, Long> all) {
		return all.values().stream().mapToLong(Long::longValue).sum();
	}

	public void entra(String item, long cents, long day) {
		giorno(day);
		if (cents > 0) {
			entrate.merge(item, cents, Long::sum);
		}
	}

	public void esce(String item, long cents, long day) {
		giorno(day);
		if (cents > 0) {
			uscite.merge(USCITE.contains(item) ? item : "altro", cents, Long::sum);
		}
	}

	public long risultato() {
		return somma(entrate) - somma(uscite);
	}
}
