package it.trapanimafia.forze;

import it.trapanimafia.forze.Tavolo.Esito;
import it.trapanimafia.forze.Tavolo.Punto;
import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.network.chat.Component;

/** The sheet of the table at the Prefettura (phase 28 [FA-48]): how pleased each side was with the last proposal, the three things and the three ways of each, the proposal. Pure. */
final class PaginaTavolo {
	static final String K = "trapani_mafia.forze.vento.tavolo.";

	private PaginaTavolo() {
	}

	static Component t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	/** Two bars with the mark of what is enough. */
	static Disegno barre(Esito last) {
		Disegno d = new Disegno(46);
		int[] have = {last == null ? 0 : last.campi(), last == null ? 0 : last.reggimento()}, ink = {0x5E9A4A, 0x5E6B46};
		for (int k = 0; k < 2; k++) {
			int y = 4 + 22 * k;
			d.pieno(4, y, 176, y + 14, 0xE2DCCB);
			if (have[k] > 0) {
				d.pieno(4, y, 4 + 172 * have[k] / 9, y + 14, have[k] >= Tavolo.BASTA ? ink[k] : 0xC98A4A);
			}
			int mark = 4 + 172 * Tavolo.BASTA / 9;
			d.pieno(mark - 1, y - 2, mark + 1, y + 16, 0x2C3033).cornice(4, y, 176, y + 14, 0x8E8878);
		}
		return d;
	}

	/**
	 * @param ways    the way chosen for each of the three
	 * @param last    how the last proposal went down, or null
	 * @param tries   how many have been made
	 * @param counted how the count of the damages went
	 */
	static Pagina pagina(int[] ways, Esito last, int tries, int counted) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("titolo"));
		if (last != null && last.firmato()) {
			return w.disegno(barre(last)).piccolo(t("barre")).buono(t(Tavolo.corta(ways) ? "firmato.corta" : "firmato")).tasto(t("saluta"), "tavolo:saluta").pagina("tavolo");
		}
		if (tries >= Tavolo.PROVE) {
			return w.disegno(barre(last)).piccolo(t("barre")).avviso(t("finito")).tasto(t("saluta"), "tavolo:saluta").pagina("tavolo");
		}
		w.testo(t(tries == 0 ? "testo" : "no." + (last == null ? 0 : last.scontento()))).disegno(barre(last)).piccolo(t("barre"));
		if (counted > 0) {
			w.piccolo(t("conta"));
		}
		for (Punto p : Punto.values()) {
			w.riga().testo(t(p.id()));
			for (int k = 0; k < 3; k++) {
				Component way = t(p.id() + "." + k);
				if (ways[p.ordinal()] == k) {
					w.buono(way);
				} else {
					w.tasto(way, "tavolo:" + p.ordinal() + k);
				}
			}
		}
		return w.riga().tasto(t("propongo", tries + 1, Tavolo.PROVE), "tavolo:propongo").pagina("tavolo");
	}
}
