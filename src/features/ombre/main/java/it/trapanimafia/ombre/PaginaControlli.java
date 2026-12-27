package it.trapanimafia.ombre;

import it.trapanimafia.ombre.Casse.Dentro;
import it.trapanimafia.ombre.Fiuto.Dove;
import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.network.chat.Component;

/** What one reads when a dog sits down, at the window of a car, before a crate (phase 30 [DD-14, DD-16, DD-40]). Pure. */
final class PaginaControlli {
	private static final String T = "trapani_mafia.ombre.controllo.";

	private PaginaControlli() {
	}

	private static Component t(String key, Object... args) {
		return Component.translatable(T + key, args);
	}

	/** {@code answer} -1 nothing yet, 0 given up at once, 1 one knew nothing, 2 the same with too many. */
	static Pagina seduta(Dove where, int answer, boolean many) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("cane.titolo", Fiuto.NOME)).disegno(cane(where));
		if (answer < 0) {
			return w.testo(t("cane.testo." + where.id(), Fiuto.NOME)).tasto(t("cane.si"), "controllo:si").tasto(t("cane.no"), "controllo:no").riga().piccolo(t(many ? "cane.nota.troppi" : "cane.nota")).pagina("controllo");
		}
		return w.testo(t("cane.dopo." + answer, Fiuto.NOME)).riga().piccolo(t("lettera")).pagina("controllo/dopo");
	}

	static Pagina alVolante(int answer) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("volante.titolo")).disegno(finestrino());
		if (answer < 0) {
			return w.testo(t("volante.testo")).tasto(t("volante.si"), "controllo:si").tasto(t("volante.no"), "controllo:no").pagina("controllo");
		}
		return w.testo(t("volante.dopo." + answer)).riga().avviso(t("volante.patente", answer == 0 ? Procedimento.SOSPENSIONE : Procedimento.ASSENTE)).piccolo(t("volante.nota")).pagina("controllo/dopo");
	}

	/** One of the crates: what is written on it, what she has made of it. {@code seen} null when she has not been there yet; {@code said} whether one has already spoken today. */
	static Pagina cassa(int crate, int word, Dentro seen, boolean said) {
		String b = Banchina.T;
		Pagina.Penna w = new Pagina.Penna().titolo(Component.translatable(b + "cassa", crate + 1)).disegno(casse(crate, seen)).testo(Component.translatable(b + "scritta." + word))
				.testo(Component.translatable(b + (seen == null ? "non_ancora" : "visto." + seen.id()), Fiuto.NOME));
		if (said) {
			w.riga().piccolo(Component.translatable(b + "gia"));
		} else {
			w.tasto(Component.translatable(b + "questa"), "banchina:questa");
		}
		return w.pagina("banchina");
	}

	/** It has been opened. {@code none} whether there was nothing anywhere that morning. */
	static Pagina aperta(int crate, Dentro in, boolean none) {
		String b = Banchina.T;
		Pagina.Penna w = new Pagina.Penna().titolo(Component.translatable(b + "cassa", crate + 1)).disegno(casse(crate, in)).testo(Component.translatable(b + "dentro." + in.id(), Fiuto.NOME));
		if (in == Dentro.TROVATA) {
			w.riga().buono(Component.translatable(b + "grazie"));
		} else if (none) {
			w.riga().piccolo(Component.translatable(b + "nessuna"));
		}
		return w.pagina("banchina/aperta");
	}

	// ------------------------------------------------------------------ the drawings

	/** She sits and looks up; two shoes, the lead that goes up out of the picture. What is behind her says where one is. */
	private static Disegno cane(Dove where) {
		int w = Disegno.LARGO;
		Disegno d = new Disegno(82);
		switch (where) {
			case PORTO, BANCHINA -> d.pieno(0, 0, w, 82, 0xBFD8E4).pieno(0, 26, w, 50, 0x4F87A4).pieno(0, 50, w, 82, 0xB9B09A).pieno(0, 48, w, 51, 0x8D8674).poligono(0xF4F4F0, 96, 34, 172, 34, 164, 47, 104, 47).pieno(116, 22, 156, 34, 0xE8EAEA).pieno(136, 12, 144, 22, 0xC8483A).pieno(100, 38, 168, 40, 0x2F5C9A);
			case AUTOSTAZIONE -> d.pieno(0, 0, w, 82, 0xD6DEE0).pieno(0, 50, w, 82, 0x9A9C9E).pieno(84, 8, 176, 48, 0x3E7C94).pieno(88, 13, 172, 28, 0xBFD9E2).pieno(92, 48, 104, 54, 0x2A2C30).pieno(154, 48, 166, 54, 0x2A2C30).linea(0x3E7C94, 130, 13, 130, 28);
			case STRADA -> { // the shop windows, lit, late in the afternoon
				d.pieno(0, 0, w, 82, 0x5A4A58).pieno(0, 50, w, 82, 0x8E867C).pieno(0, 49, w, 51, 0x5E564E);
				for (int k = 0; k < 3; k++) {
					int x = 4 + 60 * k;
					d.pieno(x, 12, x + 52, 50, 0x3A2E2A).pieno(x + 3, 18, x + 32, 47, 0xF6D98A).pieno(x + 35, 18, x + 49, 50, 0xD9B060).poligono(new int[] {0x9C3B34, 0x3E6E5A, 0x3B5A86}[k], x - 2, 18, x + 3, 10, x + 49, 10, x + 54, 18);
					d.pieno(x + 7, 34, x + 13, 47, 0x8A5A4A).pieno(x + 17, 30, x + 22, 47, 0x5A6A8A).pieno(x + 25, 37, x + 30, 47, 0x6A7A4A);
				}
			}
			default -> d.pieno(0, 0, w, 82, 0x1C2438).pieno(0, 50, w, 82, 0x34363E).pieno(96, 20, 170, 48, 0x2A3A5C).pieno(104, 12, 150, 22, 0x33466C).pieno(112, 14, 142, 21, 0x7FA0B8).pieno(120, 9, 132, 12, 0x4E9BE8).pieno(100, 32, 168, 35, 0xE8ECEF).pieno(168, 38, 174, 42, 0xFFF0B0);
		}
		// her: haunches, chest, forelegs, the harness, the head turned up, two ears
		d.poligono(0x2A221E, 34, 74, 30, 60, 38, 44, 52, 36, 60, 44, 60, 62, 54, 74).poligono(0xA9743C, 34, 74, 33, 64, 42, 58, 52, 62, 54, 74).poligono(0xC08A4C, 54, 74, 52, 48, 60, 40, 68, 46, 66, 74).pieno(54, 72, 70, 76, 0xC9995E).pieno(34, 73, 52, 77, 0xB8824A);
		d.poligono(0x2C3440, 48, 40, 54, 37, 68, 56, 64, 61).poligono(0xE8A33A, 51, 41, 54, 40, 66, 56, 64, 58).linea(0x2C3440, 50, 38, 54, 33, 58, 36);
		d.poligono(0xA9743C, 54, 40, 54, 26, 62, 20, 72, 22, 74, 30, 66, 40).poligono(0x231D1B, 68, 22, 82, 19, 84, 24, 74, 31, 68, 30).pieno(81, 18, 85, 22, 0x0E0D0F).poligono(0x231D1B, 54, 26, 52, 10, 60, 20).poligono(0x231D1B, 61, 21, 62, 7, 68, 20).pieno(66, 24, 69, 26, 0x0E0D0F).pieno(67, 24, 68, 25, 0xE8D8B0);
		d.poligono(0x231D1B, 30, 74, 14, 78, 8, 74, 16, 72, 30, 66); // her tail on the ground
		d.linea(0x7A4A26, 54, 34, 40, 18, 30, 0); // the lead
		return d.poligono(0x2E4A6E, 100, 0, 116, 0, 116, 66, 102, 66).poligono(0x2E4A6E, 124, 0, 140, 0, 140, 66, 126, 66).poligono(0xF0EEE6, 98, 66, 118, 66, 118, 74, 92, 74).poligono(0xF0EEE6, 124, 66, 142, 66, 142, 74, 118, 74).pieno(92, 72, 118, 75, 0xC8433A).pieno(118, 72, 142, 75, 0xC8433A); // one's own legs
	}

	/** From the driver's seat at night: a torch, a hand that holds a pen up, the blue light on the wet road. */
	private static Disegno finestrino() {
		int w = Disegno.LARGO;
		Disegno d = new Disegno(76).pieno(0, 0, w, 76, 0x10141E).poligono(0x1C2740, 24, 6, 156, 6, 168, 54, 14, 54).poligono(0x2A3448, 14, 40, 168, 40, 170, 54, 12, 54);
		d.poligono(0x35507C, 30, 40, 70, 40, 96, 54, 22, 54).pieno(38, 26, 62, 38, 0x22304E).pieno(44, 20, 58, 27, 0x2C3E62).pieno(48, 17, 54, 20, 0x5FB0F4).pieno(38, 36, 41, 39, 0xFFF0B0).pieno(59, 36, 62, 39, 0xFFF0B0); // their car
		d.poligono(0x1A2338, 100, 54, 98, 28, 106, 20, 126, 20, 136, 28, 138, 54).pieno(108, 4, 124, 20, 0xC98F6A).pieno(105, 0, 127, 6, 0x182034).pieno(103, 5, 129, 7, 0x0E1422).pieno(111, 10, 113, 11, 0x1E1410).pieno(119, 10, 121, 11, 0x1E1410).pieno(113, 15, 119, 16, 0x8A4A3E); // who has stopped one
		d.poligono(0x1A2338, 98, 34, 84, 30, 82, 35, 98, 42).pieno(78, 28, 85, 35, 0xC98F6A).pieno(80, 14, 82, 29, 0xF2F2EC).pieno(80, 12, 82, 15, 0xC8433A); // a pen
		d.poligono(0x5C5636, 146, 34, 96, 76, 176, 76).pieno(140, 30, 150, 35, 0x2A2C30).pieno(138, 31, 141, 34, 0xFFF6CC); // a torch, kept low
		d.poligono(0x0A0C12, 0, 54, w, 54, w, 76, 0, 76).poligono(0x20242E, 38, 76, 46, 60, 66, 53, 88, 53, 108, 60, 116, 76, 106, 76, 100, 65, 84, 59, 70, 59, 54, 65, 48, 76); // the wheel
		return d.pieno(50, 58, 58, 66, 0xC98F6A).pieno(96, 58, 104, 66, 0xC98F6A).pieno(8, 60, 30, 63, 0x3E7A4E).pieno(140, 62, 168, 65, 0xB0702E); // one's own hands, that shake
	}

	/** The row of the crates with the quay behind, the one before one a little larger, and her in front of it as she was. */
	private static Disegno casse(int crate, Dentro seen) {
		int w = Disegno.LARGO;
		Disegno d = new Disegno(70).pieno(0, 0, w, 70, 0xBFD8E4).pieno(0, 22, w, 36, 0x4F87A4).pieno(0, 34, w, 70, 0xA8A284).pieno(6, 8, 46, 36, 0xA8452F).pieno(48, 14, 88, 36, 0x3E6E8C).pieno(132, 6, 172, 36, 0x4E7A4A);
		for (int k = 0; k < 6; k++) {
			d.linea(0x86341F, 12 + 6 * k, 8, 12 + 6 * k, 36).linea(0x2F5870, 54 + 6 * k, 14, 54 + 6 * k, 36).linea(0x3A5E38, 138 + 6 * k, 6, 138 + 6 * k, 36);
		}
		for (int k = 0; k < Casse.QUANTE; k++) {
			boolean on = k == crate;
			int x = 14 + 28 * k, h = on ? 22 : 17, y = 54;
			d.pieno(x - h / 2 - 1, y - h, x + h / 2 + 1, y, 0xB88D55).cornice(x - h / 2 - 1, y - h, x + h / 2, y - 1, 0x7E5C34).linea(0x8E6A3C, x - h / 2, y - h / 2, x + h / 2, y - h / 2).scritta(x - 2, y - h + 4, Integer.toString(k + 1), on ? 0x8A3A1E : 0x5A4630);
		}
		if (seen != null) {
			int x = 14 + 28 * crate, y = 68;
			boolean sits = seen != Dentro.NIENTE;
			d.poligono(0x2A221E, x - 9, y, x - 9, y - 9, x - 2, y - (sits ? 14 : 10), x + 4, y - (sits ? 15 : 9), x + 5, y).pieno(x + 1, y - 7, x + 4, y, 0xC08A4C).pieno(x - 8, y - 4, x - 5, y, 0xA9743C).poligono(0xE8A33A, x - 3, y - (sits ? 13 : 10), x, y - (sits ? 14 : 10), x + 2, y - 4, x - 1, y - 4);
			int hy = sits ? y - 21 : y - 9;
			d.pieno(x + 1, hy, x + 8, hy + 6, 0xA9743C).pieno(x + 6, hy + 2, x + 11, hy + 5, 0x231D1B).poligono(0x231D1B, x + 1, hy + 1, x + 1, hy - 5, x + 4, hy).poligono(0x231D1B, x + 5, hy + 1, x + 6, hy - 5, x + 8, hy);
			if (seen == Dentro.FORMAGGIO) { // what she is thinking of
				int bx = Math.min(x + 12, w - 36);
				d.pieno(x + 9, hy - 7, x + 11, hy - 5, 0xFBF9F2).pieno(x + 11, hy - 12, x + 14, hy - 9, 0xFBF9F2).pieno(bx + 1, 5, bx + 33, 29, 0xFBF9F2).pieno(bx, 7, bx + 34, 27, 0xFBF9F2).cornice(bx, 6, bx + 33, 27, 0x9A9484);
				d.poligono(0xF2C95A, bx + 5, 17, bx + 28, 9, bx + 28, 17).pieno(bx + 5, 17, bx + 29, 24, 0xE8B640).pieno(bx + 5, 16, bx + 29, 18, 0xC98F2A).pieno(bx + 9, 19, bx + 12, 22, 0xB8801F).pieno(bx + 18, 20, bx + 20, 22, 0xB8801F).pieno(bx + 23, 18, bx + 26, 21, 0xB8801F);
			}
		}
		return d;
	}
}
