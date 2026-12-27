package it.trapanimafia.ombre;

import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.network.chat.Component;

/** The call with the Linea Ascolto Drepano, as one reads it (phase 30 [DD-20]). Pure. */
final class PaginaLinea {
	static final String T = "trapani_mafia.ombre.linea.";

	private PaginaLinea() {
	}

	private static Component t(String key, Object... args) {
		return Component.translatable(T + key, args);
	}

	/** @param bad whether one is not well right now: then before anything else there is a button for the 118 */
	static Pagina di(Linea l, boolean bad) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("titolo")).disegno(voce(l.domanda()));
		if (l.risposta() >= 0) {
			w.piccolo(t("eco." + (l.domanda() - 1) + (l.domanda() == 2 && l.altro() ? ".altro" : "") + "." + l.risposta()));
		}
		if (l.domanda() < Linea.FINE) {
			w.testo(t("dice." + l.chiave()));
			if (bad && l.domanda() == 0) {
				w.avviso(t("adesso")).tasto(Component.translatable("trapani_mafia.ombre.malore.adesso.118"), "aiuto:118");
			}
			for (int k = 0; k < Linea.RISPOSTE; k++) {
				w.tasto(t("tu." + l.chiave() + "." + k), "linea_ascolto:" + k);
			}
			return w.pagina("linea_ascolto");
		}
		w.testo(t("fine." + l.passo())).riga().buono(t(l.altro() ? "serd.altro" : "serd"));
		return w.piccolo(t("veri")).tasto(t("numeri"), "linea_ascolto:numeri").pagina("linea_ascolto/fine");
	}

	/** Nobody answers at this hour: a recorded voice says who does. */
	static Pagina chiusa() {
		return new Pagina.Penna().titolo(t("titolo")).disegno(voce(-1)).testo(t("chiusa")).piccolo(t("veri")).tasto(t("numeri"), "linea_ascolto:numeri").pagina("linea_ascolto/fine");
	}

	/** Somebody with a headset by a lamp, the window with the lights of the town; the voice comes along the wire, a little farther at every question. {@code far} -1: the chair is empty. */
	private static Disegno voce(int far) {
		int w = Disegno.LARGO;
		Disegno d = new Disegno(72).pieno(0, 0, w, 72, 0x2C3646).pieno(0, 50, w, 72, 0x232B38);
		d.pieno(8, 6, 60, 40, 0x111827).cornice(7, 5, 60, 40, 0x6A7486).linea(0x6A7486, 34, 6, 34, 40);
		for (int k = 0; k < 22; k++) { // the town, by its windows
			int x = 10 + (k * k * 7 + k * 5) % 48, y = 21 + (k * k * 3 + k * 11) % 18;
			d.pieno(x, y, x + 2, y + 1, k % 4 == 0 ? 0x7FA8C8 : 0xF2C96A);
		}
		d.poligono(0x5A5038, 142, 22, 108, 58, 176, 58).pieno(141, 22, 144, 52, 0x8A6A3C).poligono(0x3F7F86, 132, 12, 154, 12, 160, 24, 126, 24).pieno(134, 23, 152, 25, 0xFFF0B8); // a lamp
		d.pieno(66, 56, w, 60, 0x7A5638).pieno(66, 60, w, 62, 0x5A3E28).pieno(156, 48, 168, 56, 0xEDE8DA).pieno(157, 46, 167, 48, 0x4A2A14).pieno(168, 50, 171, 54, 0xEDE8DA).poligono(0xF4F1E6, 128, 53, 150, 52, 152, 56, 126, 56).linea(0x8A9AB0, 131, 54, 146, 53); // the desk, a cup, a sheet
		if (far >= 0) {
			d.poligono(0x6E5A7A, 78, 56, 80, 40, 88, 35, 102, 35, 110, 40, 112, 56).pieno(88, 17, 102, 34, 0xC98F6A).poligono(0x3A2418, 86, 28, 86, 16, 91, 12, 100, 12, 104, 16, 104, 28, 101, 20, 90, 19);
			d.linea(0x14181E, 87, 21, 89, 13, 95, 10, 101, 13, 103, 21).pieno(84, 20, 88, 28, 0x14181E).pieno(102, 20, 106, 28, 0x14181E).linea(0x14181E, 86, 28, 90, 32, 94, 32).pieno(92, 25, 94, 26, 0x2A1A14).pieno(98, 25, 100, 26, 0x2A1A14).linea(0x9A5A4A, 94, 30, 98, 30); // headset, a face that listens
		} else {
			d.pieno(82, 30, 108, 56, 0x3E4A5C).pieno(80, 28, 110, 32, 0x4C5A70).linea(0x14181E, 122, 55, 118, 50, 124, 46, 130, 50); // the chair, the headset on the desk
		}
		for (int k = 0; k < 4; k++) { // the voice
			int x = 4 + 18 * k, on = k <= far ? 0xF2C96A : 0x4A566A;
			d.linea(on, x, 64, x + 4, 60, x + 8, 67, x + 12, 62, x + 16, 64);
		}
		return d;
	}
}
