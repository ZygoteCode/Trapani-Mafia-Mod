package it.trapanimafia.ombre;

import it.trapanimafia.ombre.Comunita.Momento;
import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.network.chat.Component;

/** What one reads at Casa Maestrale (phase 30 [DD-21]): for how long, whose turn it is, what a morning has been like, whose mug it is. Pure. */
final class PaginaMaestrale {
	static final String T = "trapani_mafia.ombre.maestrale.";
	/** How many things may happen at each of the works, at the table, under the carob. */
	static final int OPERE = 3, TAVOLE = 5, GIRI = 4;

	private PaginaMaestrale() {
	}

	private static Component t(String key, Object... args) {
		return Component.translatable(T + key, args);
	}

	static Pagina scelta() {
		Pagina.Penna w = new Pagina.Penna().titolo(Component.literal(Maestrale.NOME)).disegno(casa()).testo(t("scelta.testo"));
		for (int k = 0; k < Comunita.DURATE.length; k++) {
			w.tasto(t("scelta." + k, Comunita.DURATE[k]), "maestrale:resta/" + k);
		}
		return w.riga().piccolo(t("scelta.nota", Comunita.PASSO)).tasto(t("portami"), "maestrale:portami").pagina("maestrale");
	}

	/** The board in the hall. {@code job} which of the three one is at, or -1. */
	static Pagina oggi(Comunita c, double hour, int job) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("oggi.titolo"));
		if (!c.dentro()) {
			return w.disegno(casa()).testo(t("oggi.ospite")).pagina("maestrale");
		}
		w.disegno(lavagna(c)).dato(t("oggi.giorni"), Component.literal(c.giorni() + "/" + c.scelta()));
		Momento now = Momento.ora(hour);
		if (now == Momento.LAVORO && !c.fatto(now)) {
			w.testo(t(job < 0 ? "oggi.scegli" : "oggi.adesso." + job));
			for (int k = 0; k < Maestrale.LAVORI.length; k++) {
				if (k != job) {
					w.tasto(t("lavoro." + k), "maestrale:fa/" + k);
				}
			}
		} else {
			w.testo(t(now != null && !c.fatto(now) ? "oggi." + now.id() : prossimo(hour)));
		}
		return w.riga().tasto(t("oggi.via"), "maestrale:via").piccolo(t("oggi.nota")).pagina("maestrale");
	}

	private static String prossimo(double hour) {
		return "dopo." + (hour < Momento.LAVORO.da || hour >= Momento.TAVOLA.a ? "mattina" : hour < Momento.CERCHIO.da ? "pomeriggio" : hour < Momento.TAVOLA.da ? "sera" : "notte");
	}

	static Pagina via() {
		return new Pagina.Penna().titolo(t("via.titolo")).disegno(casa()).testo(t("via.testo")).tasto(t("via.resto"), "maestrale:resto").tasto(t("via.vado"), "maestrale:vado").pagina("maestrale/via");
	}

	/** Under the carob: somebody has said something, it is one's turn. */
	static Pagina cerchio(int turn, int said) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("cerchio.titolo")).disegno(carrubo()).testo(t("cerchio." + turn % GIRI)).riga();
		for (int k = 0; k <= Gruppo.TACE; k++) {
			w.tasto(Component.translatable(PaginaPercorso.C + "dice." + k), "maestrale:dice/" + k);
		}
		return w.pagina("maestrale/cerchio");
	}

	/** Something that has just been: "arrivo", "lavoro/<which>/<n>", "eco/<said>/<turn>", "tavola/<n>", "fine". */
	static Pagina scena(String what) {
		String[] s = what.split("/");
		Pagina.Penna w = new Pagina.Penna();
		switch (s[0]) {
			case "arrivo" -> w.titolo(t("arrivo.titolo")).disegno(casa()).testo(t("arrivo.testo")).riga().piccolo(t("arrivo.nota", Comunita.PASSO));
			case "lavoro" -> w.titolo(t("lavoro." + s[1])).disegno(opera(Integer.parseInt(s[1]))).testo(t("scena." + s[1] + "." + s[2]));
			case "eco" -> w.titolo(t("cerchio.titolo")).disegno(carrubo()).testo(Component.translatable(PaginaPercorso.C + "eco." + s[1]));
			case "tavola" -> w.titolo(t("tavola.titolo")).disegno(tavola()).testo(t("tavola." + s[1]));
			default -> w.titolo(t("fine.titolo")).disegno(tazze()).testo(t("fine.testo")).riga().buono(t("fine.nota"));
		}
		return w.pagina("maestrale/scena");
	}

	// ------------------------------------------------------------------ the drawings

	/** A gate with no leaf, a white house, a bell. */
	static Disegno casa() {
		int w = Disegno.LARGO;
		Disegno d = new Disegno(78).pieno(0, 0, w, 78, 0xA9D3EA).pieno(116, 7, 146, 10, 0xEEF5F8).pieno(108, 10, 152, 13, 0xEEF5F8).pieno(0, 46, w, 78, 0x86A85C).poligono(0xD8CFB4, 76, 78, 84, 48, 100, 48, 116, 78);
		d.poligono(0xB8603A, 34, 30, 42, 20, 140, 20, 148, 30).pieno(38, 30, 144, 48, 0xF3EEE0).pieno(38, 44, 144, 48, 0xD9C08A).pieno(86, 35, 98, 48, 0x2F5A46).linea(0x1E3A2E, 92, 35, 92, 48);
		for (int x : new int[] {48, 66, 110, 128}) {
			d.pieno(x, 34, x + 8, 41, 0x7FA8B8).pieno(x - 3, 34, x, 41, 0x3E6B4E).pieno(x + 8, 34, x + 11, 41, 0x3E6B4E);
		}
		for (int[] o : new int[][] {{18, 40}, {162, 38}}) { // two olives
			d.pieno(o[0] - 1, o[1], o[0] + 2, o[1] + 14, 0x6B5238).poligono(0x8FA57A, o[0] - 14, o[1], o[0] - 11, o[1] - 10, o[0] - 2, o[1] - 14, o[0] + 8, o[1] - 12, o[0] + 14, o[1] - 3, o[0] + 11, o[1] + 4, o[0] - 9, o[1] + 5);
		}
		d.pieno(0, 60, 66, 68, 0xC9BE9E).pieno(126, 60, w, 68, 0xC9BE9E);
		for (int k = 0; k < 9; k++) {
			d.linea(0xA59A7A, 8 * k, 60 + k % 3, 8 * k, 67).linea(0xA59A7A, 130 + 6 * k, 60 + k % 3, 130 + 6 * k, 67);
		}
		d.pieno(62, 50, 72, 70, 0xD9C08A).pieno(61, 48, 73, 51, 0xF1E3C2).pieno(120, 50, 130, 70, 0xD9C08A).pieno(119, 48, 131, 51, 0xF1E3C2);
		return d.pieno(150, 44, 153, 62, 0x6B4A30).pieno(144, 44, 153, 46, 0x6B4A30).poligono(0xC07A3E, 142, 53, 143, 48, 148, 48, 149, 53).pieno(141, 53, 150, 54, 0xA8642E); // the bell
	}

	/** Three things, ticked in chalk as they are done, and the days as a row of small chairs. */
	private static Disegno lavagna(Comunita c) {
		int w = Disegno.LARGO;
		Disegno d = new Disegno(64).pieno(0, 0, w, 64, 0x9A744A).pieno(4, 4, w - 4, 60, 0x25362F);
		for (int k = 0; k < Momento.values().length; k++) {
			int x = 14 + 54 * k;
			boolean done = c.fatto(Momento.values()[k]);
			d.cornice(x, 10, x + 43, 40, 0x5C7268);
			switch (k) {
				case 0 -> d.poligono(0x7FB86A, x + 14, 26, x + 21, 16, x + 28, 26).pieno(x + 20, 24, x + 23, 34, 0xC9A565).pieno(x + 10, 34, x + 33, 36, 0x8A6A44);
				case 1 -> d.pieno(x + 15, 16, x + 17, 34, 0xC9A565).pieno(x + 15, 26, x + 28, 28, 0xC9A565).pieno(x + 26, 26, x + 28, 35, 0xC9A565).pieno(x + 15, 19, x + 18, 20, 0xE8D8A8);
				default -> d.pieno(x + 8, 27, x + 36, 29, 0xF2EFE2).pieno(x + 10, 29, x + 12, 36, 0xF2EFE2).pieno(x + 32, 29, x + 34, 36, 0xF2EFE2).pieno(x + 14, 22, x + 20, 27, 0xE76F51).pieno(x + 24, 23, x + 30, 27, 0x6FB3C8);
			}
			if (done) {
				d.linea(0xF2C96A, x + 6, 26, x + 16, 36, x + 38, 13).linea(0xF2C96A, x + 6, 27, x + 16, 37, x + 38, 14);
			}
		}
		int lit = c.scelta() == 0 ? 0 : 20 * c.giorni() / c.scelta();
		for (int k = 0; k < 20; k++) {
			int x = 12 + 8 * k, on = k < lit ? 0xE9C46A : 0x4A5E55;
			d.pieno(x, 46, x + 1, 56, on).pieno(x, 51, x + 5, 52, on).pieno(x + 4, 51, x + 5, 56, on);
		}
		return d;
	}

	private static Disegno opera(int which) {
		int w = Disegno.LARGO;
		Disegno d = new Disegno(74);
		if (which == 0) { // rows, a hand on a hoe, tomatoes
			d.pieno(0, 0, w, 74, 0xBFE0EC).pieno(0, 20, w, 74, 0x8A5A3C);
			for (int r = 0; r < 4; r++) {
				int y = 26 + 12 * r;
				d.pieno(0, y, w, y + 5, 0x6E4630);
				for (int k = 0; k < 14; k++) {
					int x = 4 + 13 * k + 4 * (r % 2);
					d.poligono(0x4F8A46, x, y + 2, x + 3, y - 6 - r, x + 7, y + 2).pieno(x + 3, y - 1, x + 5, y + 1, (k + r) % 3 == 0 ? 0xC8412F : 0x6FAE5A);
				}
			}
			return d.linea(0xC9A565, 150, 0, 118, 52).linea(0xC9A565, 151, 0, 119, 52).poligono(0x6A7278, 108, 50, 122, 50, 120, 58, 106, 56).poligono(0xC08A3A, 170, 0, 180, 0, 180, 26, 152, 20).pieno(140, 12, 154, 22, 0xD6A07A);
		}
		if (which == 1) { // a pan larger than one's arms
			d.pieno(0, 0, w, 74, 0xF3EEE0).pieno(0, 0, w, 26, 0xDCE4E6);
			for (int k = 0; k < 12; k++) {
				d.linea(0xBFCACE, 15 * k, 0, 15 * k, 26);
			}
			d.linea(0xBFCACE, 0, 13, w, 13).pieno(0, 48, w, 74, 0xE8E3D2).pieno(0, 46, w, 49, 0xB8AE98);
			d.poligono(0x8E969B, 42, 30, 138, 30, 130, 50, 50, 50).pieno(38, 27, 142, 31, 0xB4BABE).pieno(28, 31, 42, 34, 0x6A7278).pieno(138, 31, 152, 34, 0x6A7278).poligono(0xC8412F, 44, 30, 60, 26, 90, 28, 120, 25, 136, 30);
			for (int k = 0; k < 9; k++) {
				d.pieno(52 + 9 * k, 26 + k % 3, 56 + 9 * k, 28 + k % 3, 0xE2B85C);
			}
			return d.linea(0x8A6A44, 100, 28, 128, 2).linea(0x8A6A44, 101, 28, 129, 2).pieno(122, 0, 136, 8, 0xD6A07A).poligono(0xF2F0E8, 74, 20, 70, 12, 76, 6, 72, 0, 76, 0, 80, 7, 74, 13, 78, 20).pieno(14, 52, 34, 66, 0xC9A565).pieno(150, 54, 168, 64, 0x7FB86A);
		}
		// the seat of a chair, half of it woven, two hands
		d.pieno(0, 0, w, 74, 0x9A8468).pieno(0, 56, w, 74, 0x7A6448);
		d.poligono(0x6B4A30, 40, 8, 140, 8, 150, 60, 30, 60).poligono(0x3E2E20, 50, 14, 130, 14, 138, 54, 42, 54);
		for (int k = 0; k < 13; k++) {
			d.linea(k % 2 == 0 ? 0xD9B878 : 0xBE9852, 50 - k * 8 / 13, 14 + 2 * k, 130 + k * 8 / 13, 14 + 2 * k).linea(0xC9A565, 50 - k * 8 / 13, 15 + 2 * k, 130 + k * 8 / 13, 15 + 2 * k);
		}
		for (int k = 0; k < 5; k++) {
			d.linea(0xD9B878, 58 + 15 * k, 40, 56 + 16 * k, 50 + 2 * (k % 3));
		}
		return d.poligono(0x4A6A8A, 0, 74, 0, 52, 34, 42, 40, 54, 16, 74).pieno(32, 38, 50, 50, 0xD6A07A).pieno(48, 40, 58, 43, 0xD6A07A).pieno(48, 45, 56, 48, 0xD6A07A).poligono(0x4A6A8A, w, 74, w, 50, 150, 40, 142, 52, 164, 74).pieno(130, 36, 148, 48, 0xD6A07A).pieno(121, 38, 132, 41, 0xD6A07A)
				.pieno(123, 43, 132, 46, 0xD6A07A);
	}

	/** Eight chairs in the shade, seen from one of them. */
	private static Disegno carrubo() {
		int w = Disegno.LARGO;
		Disegno d = new Disegno(80).pieno(0, 0, w, 80, 0xBFE0EC).pieno(0, 34, w, 80, 0x9DB070).pieno(0, 32, w, 35, 0x7E9458).poligono(0xD8CFB4, 20, 80, 44, 50, 136, 50, 160, 80);
		d.pieno(84, 8, 98, 46, 0x6B5238).poligono(0x3E5E34, 0, 0, w, 0, w, 14, 160, 22, 138, 16, 112, 24, 90, 18, 66, 25, 42, 17, 20, 23, 0, 15).poligono(0x4F7240, 0, 0, w, 0, w, 6, 150, 13, 120, 7, 94, 13, 60, 7, 30, 13, 0, 6);
		int[][] seat = {{22, 46}, {48, 40}, {74, 37}, {110, 37}, {136, 40}, {160, 46}};
		int[] cloth = {0xC08A3A, 0x4A6A8A, 0x8A4A5A, 0x3F7F86, 0xA8543E, 0x5E7F4A}, skin = {0xD6A07A, 0xB87A54, 0xE0B08C, 0xC98F6A, 0xD6A07A, 0xB87A54}, hair = {0x2A1C14, 0x4A4A4A, 0x8A6A44, 0x14100E, 0x6E3A20, 0x3A2418};
		for (int k = 0; k < seat.length; k++) {
			int x = seat[k][0], y = seat[k][1];
			d.pieno(x - 9, y + 2, x + 10, y + 24, 0x6B4A30);
			PaginaPercorso.busto(d, x, y, cloth[k], skin[k], hair[k], k % 2 == 1);
			d.pieno(x - 9, y + 23, x + 10, y + 27, 0xC9A565);
		}
		return d.poligono(0xE8DFC0, 70, 66, 84, 60, 92, 64, 78, 70); // a patch of sun
	}

	/** The long table: a red check, a lamp, a carafe of water, one plate that is one's own. */
	private static Disegno tavola() {
		int w = Disegno.LARGO;
		Disegno d = new Disegno(76).pieno(0, 0, w, 76, 0x2C3A52).pieno(0, 0, w, 10, 0x3E5E34);
		for (int k = 0; k < 12; k++) {
			d.poligono(k % 3 == 0 ? 0x5B3A6E : 0x4F7240, 6 + 15 * k, 10, 12 + 15 * k, 10, 9 + 15 * k, 17 + k % 4);
		}
		d.linea(0x8A6A44, 90, 0, 90, 14).poligono(0xF2C96A, 84, 14, 96, 14, 99, 22, 81, 22).poligono(0x4A4E52, 80, 22, 100, 22, 170, 48, 10, 48);
		int[] cloth = {0xC08A3A, 0x4A6A8A, 0x8A4A5A, 0x3F7F86}, skin = {0xD6A07A, 0xB87A54, 0xE0B08C, 0xC98F6A}, hair = {0x2A1C14, 0x4A4A4A, 0x8A6A44, 0x14100E};
		for (int k = 0; k < 4; k++) {
			PaginaPercorso.busto(d, 30 + 40 * k, 30, cloth[k], skin[k], hair[k], k % 2 == 1);
		}
		d.poligono(0xF1E8D8, 4, 76, 14, 48, 166, 48, 176, 76);
		for (int k = 0; k < 14; k++) {
			for (int r = 0; r < 4; r++) {
				if ((k + r) % 2 == 0) {
					int y = 49 + 7 * r, x = 14 - 2 * r + k * (152 + 5 * r) / 14;
					d.pieno(x, y, x + 11, y + 6, 0xD7463A);
				}
			}
		}
		for (int k = 0; k < 4; k++) {
			d.poligono(0xF6F2E6, 20 + 40 * k, 53, 26 + 40 * k, 50, 36 + 40 * k, 50, 42 + 40 * k, 53, 36 + 40 * k, 56, 26 + 40 * k, 56).pieno(27 + 40 * k, 51, 35 + 40 * k, 54, 0xC8742E);
		}
		return d.poligono(0xF6F2E6, 70, 68, 78, 62, 102, 62, 110, 68, 102, 74, 78, 74).poligono(0xE2B85C, 80, 68, 84, 64, 96, 64, 100, 68, 96, 71, 84, 71).pieno(52, 54, 60, 66, 0xBFD8E4).pieno(54, 51, 58, 54, 0xBFD8E4).pieno(118, 60, 134, 65, 0xC98F4A);
	}

	/** Nine hooks, nine mugs; the ninth is new. */
	private static Disegno tazze() {
		int w = Disegno.LARGO;
		Disegno d = new Disegno(62).pieno(0, 0, w, 62, 0xEFE6D2).pieno(6, 18, 174, 23, 0x9A744A).pieno(6, 23, 174, 26, 0x7A5A38);
		int[] hue = {0xC2392E, 0x3C5A78, 0xF0C93A, 0x2E8B4F, 0xF1F0EA, 0xE07B2C, 0x3A6FB4, 0x8A3F3A, 0x3FA79A};
		for (int k = 0; k < 9; k++) {
			int x = 10 + 18 * k;
			d.pieno(x + 1, 20, x + 13, 24, 0xFFFDF4).pieno(x + 3, 21, x + 8 + k % 3, 22, 0x3A4A5A).pieno(x + 13, 26, x + 14, 35, 0x8E969B).pieno(x + 1, 34, x + 11, 47, hue[k]).pieno(x + 1, 34, x + 11, 36, 0xFFFFFF).cornice(x + 11, 35, x + 14, 42, hue[k]);
		}
		int x = 10 + 18 * 8;
		return d.cornice(x - 2, 31, x + 17, 49, 0xF2C96A).linea(0xF2C96A, x - 4, 38, x - 8, 36).linea(0xF2C96A, x - 4, 50, x - 8, 54).linea(0xF2C96A, x + 6, 52, x + 6, 57).pieno(22, 6, 34, 18, 0xC9CED2).pieno(40, 9, 50, 18, 0xB5713C).pieno(120, 12, 146, 15, 0x256B3E).pieno(122, 15, 144, 18, 0x8A3F3A);
	}
}
