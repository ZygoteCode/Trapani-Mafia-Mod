package it.trapanimafia.provincia.podere;

import it.trapanimafia.provincia.Tabella;

/**
 * A small mill of one's own beside one's own olives (phase 25 [IT-43]): no load to take anywhere, a pressing at a time, cold or not; it wants to be clean, or the oil says so. Saved as its fields. Pure.
 */
public final class Frantoio {
	public int pulizia = 100, moliture;

	/** What a pressing gives: litres in all, how many tins stay at home, what the rest brings, in cents, the current paid. */
	public record Molitura(int chili, int litri, int latte, long ricavo) {
	}

	/** Whether there is enough for a pressing. */
	public static boolean basta(int kilos) {
		return kilos >= Tabella.intero("frantoio.lotto") / 2;
	}

	/** What a pressing of what stands in the crates would give. @param quality of the olives, as at the weighbridge */
	public Molitura prova(int crates, double quality, boolean cold, double label) {
		int kilos = Math.min(crates, Tabella.intero("frantoio.lotto"));
		double yield = Coltura.numero("resa_olio_percento") / 100 * (0.7 + 0.3 * Math.clamp(quality / 15.4, 0, 1.2)) * (cold ? Tabella.numero("frantoio.freddo_resa") : 1);
		int litres = (int) Math.round(kilos * yield), home = Math.min(litres, Tabella.intero("frantoio.latte"));
		double price = PaginaTerre.cents("olio_euro_litro") * Tabella.numero("frantoio.ingrosso") * (cold ? Tabella.numero("frantoio.freddo_prezzo") : 1) * (pulizia >= 60 ? 1 : pulizia >= 30 ? 0.88 : 0.7) * label;
		return new Molitura(kilos, litres, home, Math.max(0, Math.round((litres - home) * price) - Tabella.cents("frantoio.corrente")));
	}

	/** Presses. */
	public Molitura molisce(int crates, double quality, boolean cold, double label) {
		Molitura m = prova(crates, quality, cold, label);
		pulizia = Math.max(0, pulizia - 22);
		moliture++;
		return m;
	}

	/** How good the oil is, of a hundred: the olives first, then the cold, then how clean the stones are. */
	public static double voto(double quality, int clean, boolean cold) {
		return Math.clamp(38 + 30 * Math.clamp(quality / 15.4, 0, 1.2) + (cold ? 14 : 4) + 14 * clean / 100.0, 0, 99);
	}
}
