package it.trapanimafia.silvestro;

import java.util.Locale;
import java.util.Map;

/**
 * What one takes to a supper on the last night of the year, and how it is received (phase 31 [CB-15]). A cake always; flowers for who has cooked; something that sparkles for the children, and never something that bangs, with a grandmother in the
 * house. Pure.
 */
enum Dono {
	/** What everybody hopes for. */
	DOLCE(6), PIATTO(5), BOLLICINE(4), FIORI(4), LUCI(5), QUALCOSA(2),
	/** That one stays outside the door. */
	BOTTI(-2);

	/** How much more they like one afterwards. */
	final int stima;

	Dono(int stima) {
		this.stima = stima;
	}

	private static final Map<String, Dono> COSE = Map.ofEntries(Map.entry("cassata", DOLCE), Map.entry("buccellato", DOLCE), Map.entry("guantiera", DOLCE), Map.entry("cannolo", DOLCE), Map.entry("cassatella", DOLCE), Map.entry("torrone", DOLCE),
			Map.entry("frutta_martorana", DOLCE), Map.entry("lenticchie", PIATTO), Map.entry("sfincione", PIATTO), Map.entry("involtini", PIATTO), Map.entry("arancina", PIATTO), Map.entry("cuscus_pesce", PIATTO), Map.entry("bollicine", BOLLICINE),
			Map.entry("mazzo_fiori", FIORI), Map.entry("arance", QUALCOSA), Map.entry("olive_condite", QUALCOSA), Map.entry("pecorino", QUALCOSA), Map.entry("olio_nuovo", QUALCOSA), Map.entry("mostarda", QUALCOSA));

	/** What a thing is on that evening, by the name of its item; null for what one does not take to a supper. */
	static Dono di(String item) {
		if (item.startsWith("botto_")) {
			Catalogo.Prodotto p = Catalogo.di(item.substring(6));
			return p == null ? null : p.vietato() ? BOTTI : LUCI;
		}
		return COSE.get(item);
	}

	String key() {
		return name().toLowerCase(Locale.ROOT);
	}
}
