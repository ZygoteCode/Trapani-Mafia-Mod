package it.trapanimafia.ombre;

import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.network.chat.Component;

/** Two pages of the town (phase 30 [DD-36, DD-42]): a minute in front of a church; a kitchen in which somebody is worried. Pure. */
final class PaginaCitta {
	private PaginaCitta() {
	}

	/** {@code done} what one has done, or -1: a minute, a line in the book, nothing but standing there. */
	static Pagina silenzio(int done) {
		String s = Silenzio.T;
		Pagina.Penna w = new Pagina.Penna().titolo(Component.translatable(s + "titolo")).disegno(sagrato(done));
		if (done < 0) {
			w.testo(Component.translatable(s + "testo"));
			for (int k = 0; k < 3; k++) {
				w.tasto(Component.translatable(s + "fai." + k), "silenzio:" + k);
			}
			return w.pagina("silenzio");
		}
		return w.testo(Component.translatable(s + "fatto." + done)).riga().piccolo(Component.translatable(s + "nota")).pagina("silenzio/dopo");
	}

	/** {@code teacher} whether it is a teacher who tells, {@code said} what one has answered, or -1. */
	static Pagina ragazzo(boolean teacher, int said) {
		String s = Ragazzi.T;
		Pagina.Penna w = new Pagina.Penna().titolo(Component.translatable(s + "titolo")).disegno(cucina(teacher, said)).testo(Component.translatable(s + (teacher ? "scuola" : "casa")));
		if (said < 0) {
			for (int k = 0; k <= Ragazzo.NIENTE; k++) {
				w.tasto(Component.translatable(s + "dico." + k), "ragazzo:" + k);
			}
			return w.riga().piccolo(Component.translatable(s + "nota")).pagina("ragazzo");
		}
		return w.riga().testo(Component.translatable(s + "dopo." + said)).pagina("ragazzo/dopo");
	}

	// ------------------------------------------------------------------ the drawings

	/** The steps of a church seen from behind those who stand there: no sign on it, only a door, a wreath, a stand. */
	private static Disegno sagrato(int done) {
		int w = Disegno.LARGO;
		Disegno d = new Disegno(80).pieno(0, 0, w, 80, 0xC9D3DA).pieno(30, 8, 150, 58, 0xD8CDB6).pieno(26, 5, 154, 10, 0xB9AC92).pieno(72, 18, 108, 58, 0x3A2A20).pieno(76, 22, 89, 58, 0x4E392B).pieno(91, 22, 104, 58, 0x4E392B).pieno(68, 14, 112, 18, 0xB9AC92);
		d.pieno(44, 20, 58, 40, 0x8FA0A8).pieno(122, 20, 136, 40, 0x8FA0A8).pieno(20, 58, 160, 62, 0xBDB29A).pieno(14, 62, 166, 66, 0xAEA38B).pieno(0, 66, w, 80, 0x9C947F);
		int[] green = {0x4E7A4E, 0x5E8A58};
		for (int k = 0; k < 10; k++) { // a wreath by the door
			double a = Math.PI * 2 * k / 10;
			int x = (int) Math.round(62 + 7 * Math.cos(a)), y = (int) Math.round(48 + 7 * Math.sin(a));
			d.pieno(x - 2, y - 2, x + 2, y + 2, k % 3 == 0 ? 0xF4F0E4 : green[k % 2]);
		}
		d.pieno(116, 50, 130, 53, 0x5A4030).pieno(122, 53, 124, 62, 0x5A4030).poligono(0xF6F2E4, 116, 49, 123, 47, 130, 49, 130, 51, 123, 49, 116, 51); // the book
		int[] coat = {0x2A2E38, 0x3A3A42, 0x4A5260, 0x33302E, 0x5A5A5E, 0x2E3440}, hair = {0x2A1C14, 0xBDB7AE, 0x5A3A22, 0x1A1412, 0x8A8480, 0x3A2418};
		for (int k = 0; k < 6; k++) { // some backs
			int x = 12 + 30 * k + (k > 2 ? 4 : 0), y = 58 + k % 2 * 3;
			d.poligono(coat[k], x - 11, 80, x - 9, y + 6, x - 4, y + 2, x + 5, y + 2, x + 10, y + 6, x + 12, 80).pieno(x - 5, y - 10, x + 6, y + 3, hair[k]);
		}
		if (done == 1) {
			d.linea(0x2A3E66, 118, 49, 122, 48).linea(0x2A3E66, 124, 48, 127, 49).linea(0x2A2A2E, 126, 47, 132, 40);
		} else if (done == 0) {
			d.poligono(0xF2E3B0, 73, 58, 107, 58, 118, 80, 62, 80); // the door is ajar
		}
		return d;
	}

	/** A table, a grown-up, an empty chair, and on the table a telephone that nobody has bought. */
	private static Disegno cucina(boolean teacher, int said) {
		int w = Disegno.LARGO;
		Disegno d = new Disegno(78).pieno(0, 0, w, 78, teacher ? 0xD9E4DE : 0xEFE0C4).pieno(0, 50, w, 78, teacher ? 0xB9B2A2 : 0xC9A97E).pieno(0, 48, w, 51, 0x8E7A58);
		if (teacher) { // a classroom, after the bell
			d.pieno(12, 6, 82, 34, 0x8A6A44).pieno(15, 9, 79, 31, 0x25362F).linea(0xDDE6DC, 20, 15, 52, 15).linea(0xDDE6DC, 20, 20, 64, 20).linea(0xDDE6DC, 20, 25, 44, 25);
		} else {
			d.pieno(12, 8, 40, 32, 0xBFD8E4).cornice(11, 7, 40, 32, 0x8A6A44).linea(0x8A6A44, 26, 8, 26, 32).pieno(56, 14, 84, 16, 0x8A6A44).pieno(60, 6, 66, 14, 0xC2543A).pieno(70, 8, 78, 14, 0xF0C93A);
		}
		PaginaPercorso.busto(d, 52, 34, teacher ? 0x6E5A8A : 0x3F7F86, 0xD6A07A, teacher ? 0x8A8480 : 0x5A3320, true);
		d.pieno(20, 54, 160, 60, 0xB98A56).pieno(26, 60, 30, 78, 0x8A6440).pieno(150, 60, 154, 78, 0x8A6440);
		d.pieno(126, 26, 130, 66, 0x9A744A).pieno(144, 26, 148, 66, 0x9A744A).pieno(126, 30, 148, 34, 0xC9A565).pieno(126, 38, 148, 42, 0xC9A565).pieno(124, 50, 150, 54, 0xC9A565); // the empty chair
		d.pieno(86, 48, 100, 55, 0x14161E).pieno(87, 49, 99, 54, 0x7FD0E4).linea(0xF2C96A, 84, 46, 81, 43).linea(0xF2C96A, 102, 46, 105, 43); // it shakes
		if (said == Ragazzo.CLUB) {
			d.pieno(152, 6, 174, 28, 0xE27A4A).linea(0x3A2418, 163, 6, 163, 28).linea(0x3A2418, 152, 17, 174, 17); // a ball on a poster
		} else if (said == Ragazzo.CARABINIERI) {
			d.pieno(154, 6, 174, 30, 0xF6F2E6).scritta(164, 17, "112", 0x2F5C9A);
		}
		return d;
	}
}
