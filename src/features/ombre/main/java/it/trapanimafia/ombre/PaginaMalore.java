package it.trapanimafia.ombre;

import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.network.chat.Component;

/** What one reads when it goes wrong (phase 30 [DD-12, DD-13, DD-19]): the page that opens by itself with one thing to do, what one does for a friend, the morning on which one is let go. Pure. */
final class PaginaMalore {
	private static final String T = "trapani_mafia.ombre.malore.";

	private PaginaMalore() {
	}

	private static Component t(String key, Object... args) {
		return Component.translatable(T + key, args);
	}

	/** Now: a big button, and another one. {@code called} whether somebody is on their way. */
	static Pagina adesso(boolean called) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("adesso.titolo")).disegno(marciapiede(called)).testo(t(called ? "adesso.arrivano" : "adesso.testo"));
		if (!called) {
			w.tasto(t("adesso.118"), "aiuto:118").tasto(t("adesso.casa"), "aiuto:casa");
		}
		return w.riga().piccolo(t("adesso.nota")).pagina("aiuto/adesso");
	}

	/** A friend is not well: four things, and none of them is for a doctor. */
	static Pagina amico() {
		return amico(Corso.MAI);
	}

	static Pagina amico(Corso c) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("amico.titolo")).disegno(marciapiede(true)).testo(t("amico.testo"));
		for (int k = 0; k < 4; k++) {
			w.testo(Component.literal((k + 1) + ". ").append(t("amico.passo." + k)));
		}
		return w.riga().buono(t("amico.verita")).piccolo(t("amico.nota")).riga().testo(Component.translatable(SeraCorso.T + (c.fatto() ? "app.fatto" : c.sere() > 0 ? "app.meta" : "app.mai"))).pagina("aiuto/amico");
	}

	/** In the morning. {@code answer} -1 nothing yet, 1 yes, 0 not now. */
	static Pagina dimissione(String where, boolean grave, int answer) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("dimissione.titolo")).disegno(alba()).testo(t(grave ? "dimissione.grave" : "dimissione.testo", where));
		if (answer < 0) {
			w.testo(t("dimissione.chiede")).tasto(t("dimissione.si"), "dimissione:si").tasto(t("dimissione.no"), "dimissione:no");
		} else {
			w.riga().testo(t("dimissione.risposta." + answer));
		}
		return w.riga().piccolo(t("dimissione.serd")).tasto(t("dimissione.lettera"), "dimissione:lettera").pagina("dimissione");
	}

	/** A pavement at night: one sits against a wall, another has sat down beside them and holds a telephone; when it has been called, the light of an ambulance at the end of the street. */
	private static Disegno marciapiede(boolean called) {
		int w = Disegno.LARGO;
		Disegno d = new Disegno(76).pieno(0, 0, w, 76, 0x1A2130).pieno(0, 0, 124, 58, 0x4C4440);
		for (int k = 0; k < 4; k++) {
			d.linea(0x413A36, 0, 14 * k + 10, 124, 14 * k + 10);
			for (int j = 0; j < 5; j++) {
				d.linea(0x413A36, 28 * j + k % 2 * 14 + 6, 14 * k - 4, 28 * j + k % 2 * 14 + 6, 14 * k + 10);
			}
		}
		d.pieno(124, 0, w, 40, 0x141B2C).poligono(0x242C3C, 124, 14, 140, 20, 140, 46, 124, 58).poligono(0x2E3748, w, 8, 164, 16, 164, 46, w, 58).pieno(0, 58, w, 62, 0x6B675E).poligono(0x33363E, 0, 62, w, 62, w, 76, 0, 76).poligono(0x3C404A, 124, 58, 140, 46, 164, 46, w, 58);
		if (called) { // far away, and nearer than before
			d.poligono(0x35507C, 128, 76, 146, 45, 160, 45, w, 72, w, 76).pieno(146, 36, 160, 46, 0xF2F4F4).pieno(146, 41, 160, 43, 0xE0702E).pieno(148, 34, 158, 36, 0x4E9BE8).pieno(147, 45, 150, 47, 0x14161A).pieno(156, 45, 159, 47, 0x14161A).pieno(147, 43, 149, 45, 0xFFF2B8).pieno(157, 43, 159, 45, 0xFFF2B8);
		}
		d.poligono(0x7A6A50, 58, 0, 66, 0, 98, 62, 26, 62).pieno(56, 0, 68, 4, 0xFBE7A6); // a lamp over them
		seduto(d, 48, 60, 0x39465C, 0x2A1C14, true);
		seduto(d, 76, 60, 0xB0603C, 0x4A2E1A, false);
		return d.pieno(70, 38, 74, 44, 0xBFE4F4).pieno(69, 37, 70, 45, 0x14161A).poligono(0xB0603C, 58, 40, 70, 37, 70, 41, 58, 45); // the telephone, an arm round the other
	}

	/** Somebody who sits on the ground, their back to the wall; {@code bent} the head on the knees. */
	private static void seduto(Disegno d, int x, int ground, int shirt, int hair, boolean bent) {
		d.poligono(shirt, x - 7, ground, x - 6, ground - 20, x - 2, ground - 24, x + 4, ground - 23, x + 7, ground - 16, x + 6, ground).poligono(0x232A3A, x - 4, ground, x + 6, ground - 13, x + 13, ground - 12, x + 12, ground - 6, x + 14, ground, x + 8, ground, x + 7, ground - 5, x + 1, ground);
		int hx = bent ? x + 6 : x + 1, hy = bent ? ground - 24 : ground - 34;
		d.pieno(hx - 5, hy, hx + 5, hy + 11, 0xC98F6A).poligono(hair, hx - 6, hy + 7, hx - 6, hy - 1, hx - 3, hy - 3, hx + 4, hy - 3, hx + 6, hy, hx + 5, bent ? hy + 5 : hy + 2, hx - 3, hy + 3, hx - 4, hy + 8);
		d.pieno(x + 12, ground - 3, x + 18, ground, 0xE4E0D4);
	}

	/** A bed by a window, the first light, a chair somebody has sat in all night with a coat on its back. */
	private static Disegno alba() {
		int w = Disegno.LARGO;
		Disegno d = new Disegno(74).pieno(0, 0, w, 74, 0xC9D6D2).pieno(0, 34, w, 60, 0xA9C2BC).pieno(0, 58, w, 60, 0x8FA8A2).pieno(0, 60, w, 74, 0xD8D4C8);
		d.pieno(16, 6, 70, 40, 0xF6E3B8).pieno(16, 20, 70, 40, 0xF2B98A).pieno(16, 30, 70, 40, 0x7E8FA6).poligono(0x5E7088, 16, 34, 30, 28, 44, 32, 58, 27, 70, 33, 70, 40, 16, 40).pieno(40, 24, 48, 30, 0xFBE7A0).cornice(15, 5, 70, 40, 0xF4F2EA).linea(0xF4F2EA, 43, 6, 43, 40); // the window: roofs, a sun that comes up
		d.poligono(0xE8D3A8, 16, 41, 70, 41, 96, 74, 34, 74); // its light on the floor
		d.pieno(84, 40, 164, 52, 0xF7F6F0).pieno(84, 50, 164, 54, 0x9FB8C8).poligono(0xE9EEF0, 84, 40, 84, 35, 104, 33, 108, 40).poligono(0xCFE0E8, 108, 40, 112, 36, 150, 37, 164, 41, 164, 48, 108, 48).pieno(82, 26, 85, 66, 0x8A949A).pieno(163, 34, 166, 66, 0x8A949A).pieno(84, 54, 164, 56, 0x8A949A); // the bed
		d.pieno(90, 27, 100, 36, 0xC98F6A).poligono(0x3A2618, 88, 33, 88, 25, 94, 23, 101, 26, 101, 30, 95, 28).pieno(92, 31, 94, 32, 0x2A1A14).pieno(97, 31, 99, 32, 0x2A1A14); // whoever has slept here
		d.pieno(120, 6, 122, 40, 0xA8B0B4).pieno(116, 6, 126, 8, 0xA8B0B4).pieno(117, 8, 122, 18, 0xE6F2F6).cornice(117, 8, 121, 17, 0xB4C6CE).linea(0xC4D6DE, 119, 18, 119, 34, 112, 40); // a bag on its stand, as in every room like this
		return d.pieno(38, 44, 54, 47, 0x6E8E9A).pieno(38, 30, 41, 60, 0x54707C).pieno(52, 46, 54, 62, 0x54707C).pieno(38, 46, 40, 62, 0x54707C).poligono(0x7A2E3A, 36, 30, 44, 30, 46, 50, 35, 50); // the chair, a shawl on it
	}
}
