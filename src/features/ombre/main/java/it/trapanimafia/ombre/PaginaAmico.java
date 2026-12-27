package it.trapanimafia.ombre;

import it.trapanimafia.ombre.Amico.Passo;
import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.network.chat.Component;

/** The story of a friend, scene by scene (phase 30 [DD-21, DD-35]). Pure. */
final class PaginaAmico {
	static final String T = "trapani_mafia.ombre.amico.";

	private PaginaAmico() {
	}

	private static Component t(String key, Object... args) {
		return Component.translatable(T + key, args);
	}

	/** @param woman what the friend looks like */
	static Pagina di(Passo s, String name, boolean woman) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("titolo." + s.id(), name)).disegno(quadro(s, false, woman)).testo(t("testo." + s.id(), name));
		for (int k = 0; k < 3; k++) {
			w.tasto(t("dici." + s.id() + "." + k, name), "amico:" + k);
		}
		return w.pagina("amico");
	}

	/** What came of it. At the end one is told where one sits. */
	static Pagina dopo(Passo s, int answer, String name, boolean woman, boolean head) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("titolo." + s.id(), name)).disegno(quadro(s, true, woman)).testo(t("dopo." + s.id() + "." + answer, name));
		if (s == Passo.TAVOLA) {
			w.riga().buono(t(head ? "capotavola" : "finestra"));
		} else if (s == Passo.CORSIA || s == Passo.DOMANDA) {
			w.riga().piccolo(t("sportello"));
		}
		return w.pagina("amico/dopo");
	}

	// ------------------------------------------------------------------ the drawings

	private static final int LORO = 0xC8663A, PELLE = 0xC98F6A, CAPELLI = 0x3A2418;

	private static Disegno quadro(Passo s, boolean after, boolean woman) {
		return switch (s) {
			case PRESTITO, BUCO, DOMANDA -> telefono(s, after);
			case PANCHINA, INCIAMPO -> notte(s == Passo.INCIAMPO, after, woman);
			case CORSIA -> ospedale(after, woman);
			case PORTA -> porta(after, woman);
			case CANCELLO -> PaginaMaestrale.casa();
			case VISITA -> bottega(after, woman);
			default -> tavola(woman);
		};
	}

	/** A telephone on a table in the evening: what is written on it, and the three dots of somebody who is writing. */
	private static Disegno telefono(Passo s, boolean after) {
		int w = Disegno.LARGO;
		Disegno d = new Disegno(74).pieno(0, 0, w, 74, 0x4A3A2E);
		for (int k = 0; k < 7; k++) {
			d.linea(0x3E3026, 0, 11 * k, w, 11 * k);
		}
		d.poligono(0x6A5440, 0, 0, 70, 0, 20, 74, 0, 74).pieno(62, 3, 118, 71, 0x15171A).pieno(65, 8, 115, 66, 0xE6ECE8).pieno(65, 8, 115, 15, 0x3F7F86).pieno(68, 10, 73, 14, 0xD6A07A).pieno(76, 11, 96, 13, 0xF2F6F4);
		int lines = s == Passo.DOMANDA ? 1 : s == Passo.PRESTITO ? 2 : 3;
		d.pieno(68, 20, 102, 23 + 5 * lines, 0xFFFFFF);
		for (int k = 0; k < lines; k++) {
			d.pieno(71, 22 + 5 * k, 98 - 7 * (k % 2), 24 + 5 * k, 0x5A6A70);
		}
		if (after) {
			d.pieno(80, 42, 112, 50, 0xBFE6D2).pieno(83, 45, 104, 47, 0x3E6B58).pieno(68, 54, 84, 61, 0xFFFFFF);
			for (int k = 0; k < 3; k++) {
				d.pieno(71 + 4 * k, 57, 73 + 4 * k, 59, 0x9AA6A8);
			}
		} else {
			d.linea(0x8AA0A0, 68, 62, 68, 64).pieno(67, 59, 113, 65, 0xF6F8F6);
		}
		d.pieno(134, 40, 160, 60, 0xEDE8DA).pieno(136, 38, 158, 42, 0x4A2A14).pieno(160, 45, 166, 55, 0xEDE8DA).pieno(162, 47, 164, 53, 0x4A3A2E); // a cup of coffee that has gone cold
		return d.pieno(24, 48, 46, 50, 0xC9CED2).pieno(24, 44, 30, 54, 0xC9CED2).pieno(26, 46, 28, 52, 0x4A3A2E).pieno(40, 50, 42, 54, 0xC9CED2).pieno(44, 50, 46, 53, 0xC9CED2); // some keys
	}

	/** A bench by the sea, or a doorstep; one of them sits, then two. */
	private static Disegno notte(boolean step, boolean after, boolean woman) {
		int w = Disegno.LARGO;
		Disegno d = new Disegno(76).pieno(0, 0, w, 76, 0x18213A);
		for (int k = 0; k < 16; k++) {
			d.pieno((k * 47 + 9) % w, (k * 13 + 3) % 26, (k * 47 + 9) % w + 1, (k * 13 + 3) % 26 + 1, 0xDCE4F0);
		}
		if (step) {
			d.pieno(20, 0, 160, 58, 0x5A4A42).pieno(62, 8, 118, 58, 0x3A2A20).pieno(66, 12, 88, 56, 0x4A3222).pieno(92, 12, 114, 56, 0x4A3222).pieno(58, 4, 122, 9, 0x8A7A6A).pieno(128, 14, 146, 34, 0xE8C06A).cornice(127, 13, 146, 34, 0x8A7A6A).linea(0x8A7A6A, 137, 14, 137, 34);
			d.pieno(50, 58, 130, 65, 0x9A8E80).pieno(40, 65, 140, 72, 0x8A7E70).pieno(0, 72, w, 76, 0x4A4642);
		} else {
			d.pieno(20, 6, 30, 16, 0xF2EFD8).pieno(24, 5, 32, 13, 0x18213A).pieno(0, 34, w, 52, 0x24365A).poligono(0x16203A, 96, 34, 112, 26, 128, 24, 150, 30, 160, 34).pieno(0, 52, w, 76, 0x5A564E);
			for (int k = 0; k < 7; k++) {
				d.pieno(20 + 5 * k, 38 + 2 * k, 34 + 3 * k, 39 + 2 * k, 0xE8E2C8);
			}
			d.pieno(38, 54, 142, 58, 0x7A5638).pieno(38, 46, 142, 49, 0x7A5638).pieno(44, 58, 47, 68, 0x3A3A3E).pieno(133, 58, 136, 68, 0x3A3A3E).pieno(162, 6, 165, 70, 0x3A4046).poligono(0xF2D98A, 156, 8, 171, 8, 168, 13, 159, 13);
		}
		int x = after ? 74 : 90, y = step ? 34 : 30;
		PaginaPercorso.busto(d, x, y, LORO, PELLE, CAPELLI, woman);
		d.pieno(x - 11, y + 23, x + 12, y + 31, 0x3A4A6A);
		if (after) {
			PaginaPercorso.busto(d, 104, y, 0x3F7F86, 0xD6A07A, 0x5A3320, true);
			d.pieno(93, y + 23, 116, y + 31, 0x2E3A50);
		}
		return d;
	}

	/** The entrance of a hospital in the morning: a bench, a paper bracelet, two cups. */
	private static Disegno ospedale(boolean after, boolean woman) {
		int w = Disegno.LARGO;
		Disegno d = new Disegno(74).pieno(0, 0, w, 74, 0xCFE4EE).pieno(16, 6, 164, 54, 0xE6E2D6);
		for (int k = 0; k < 14; k++) {
			d.pieno(22 + 20 * (k % 7), 11 + 14 * (k / 7), 34 + 20 * (k % 7), 20 + 14 * (k / 7), 0x9FBFCC);
		}
		d.pieno(72, 37, 108, 54, 0x7FA0AE).linea(0xE6E2D6, 90, 37, 90, 54).pieno(66, 33, 114, 38, 0xC2392E).pieno(87, 31, 93, 40, 0xFFFFFF).pieno(84, 34, 96, 37, 0xFFFFFF).pieno(0, 54, w, 74, 0xBDB6A6).pieno(20, 62, 100, 65, 0x7A5638).pieno(26, 65, 28, 72, 0x3A3A3E).pieno(92, 65, 94, 72, 0x3A3A3E);
		PaginaPercorso.busto(d, after ? 44 : 58, 39, LORO, PELLE, CAPELLI, woman);
		d.pieno(after ? 54 : 68, 58, after ? 60 : 74, 61, 0xFFFFFF);
		if (after) {
			PaginaPercorso.busto(d, 76, 39, 0x3F7F86, 0xD6A07A, 0x5A3320, true);
		}
		return d.pieno(120, 58, 126, 66, 0xF6F2E6).pieno(130, 58, 136, 66, 0xF6F2E6).linea(0xFFFFFF, 122, 55, 124, 51).linea(0xFFFFFF, 132, 55, 134, 51);
	}

	/** A door on an avenue. */
	private static Disegno porta(boolean after, boolean woman) {
		int w = Disegno.LARGO;
		Disegno d = new Disegno(74).pieno(0, 0, w, 74, 0xBFDDE8).pieno(10, 10, 170, 56, 0xE6D8B4).pieno(10, 6, 170, 12, 0x6F8A3E).pieno(0, 56, w, 74, 0xCFC7B4).pieno(22, 22, 52, 40, 0x8FB2BE).pieno(128, 22, 158, 40, 0x8FB2BE).pieno(74, 18, 106, 56, 0x7A5638);
		if (after) {
			d.pieno(77, 21, 103, 56, 0xF6EFD8).poligono(0x9A744A, 77, 21, 66, 25, 66, 62, 77, 56);
		} else {
			d.pieno(77, 21, 89, 54, 0xA9C2CC).pieno(91, 21, 103, 54, 0xA9C2CC);
		}
		d.pieno(112, 16, 126, 22, 0xF6F2E6).pieno(114, 18, 124, 19, 0x6F8A3E);
		PaginaPercorso.busto(d, after ? 118 : 62, 42, LORO, PELLE, CAPELLI, woman);
		if (after) {
			d.pieno(126, 56, 134, 62, 0xFFFFFF).linea(0xB8B2A4, 130, 56, 130, 62);
		}
		PaginaPercorso.busto(d, after ? 146 : 34, 42, 0x3F7F86, 0xD6A07A, 0x5A3320, true);
		return d;
	}

	/** Under a roof, straw everywhere: a chair that holds. */
	private static Disegno bottega(boolean after, boolean woman) {
		int w = Disegno.LARGO;
		Disegno d = new Disegno(76).pieno(0, 0, w, 76, 0xE9E0CC).poligono(0xB8603A, 0, 0, w, 0, w, 8, 0, 14).pieno(0, 56, w, 76, 0xC6C0B2).pieno(8, 14, 14, 60, 0x7A5638).pieno(166, 10, 172, 60, 0x7A5638).pieno(120, 26, 146, 44, 0x9FC4D2).cornice(119, 25, 146, 44, 0x8A6A44);
		PaginaPercorso.busto(d, 58, 34, LORO, PELLE, CAPELLI, woman);
		d.linea(0xE2C87A, 53, 20, 50, 16).linea(0xE2C87A, 61, 19, 65, 15);
		int x = 104;
		d.pieno(x, 24, x + 3, 70, 0x6B4A30).pieno(x + 24, 46, x + 27, 70, 0x6B4A30).pieno(x, 46, x + 27, 49, 0xC9A565).pieno(x - 14, 52, x - 11, 73, 0x6B4A30).pieno(x + 10, 52, x + 13, 73, 0x6B4A30).poligono(0xD9B878, x - 14, 52, x, 46, x + 27, 46, x + 13, 52).pieno(x, 28, x + 3, 31, 0x7A5638);
		d.poligono(0x6B4A30, x - 14, 30, x + 3, 24, x + 3, 28, x - 14, 34).poligono(0x6B4A30, x - 14, 38, x + 3, 32, x + 3, 36, x - 14, 42).pieno(x - 15, 28, x - 12, 54, 0x6B4A30);
		if (after) {
			PaginaPercorso.busto(d, x + 6, 28, 0x3F7F86, 0xD6A07A, 0x5A3320, true);
		}
		for (int k = 0; k < 14; k++) {
			d.linea(0xD9B878, 20 + (k * 37) % 140, 66 + (k * 5) % 8, 26 + (k * 37) % 140, 67 + (k * 7) % 7);
		}
		return d;
	}

	/** A table laid at home, a chair one has not seen before. */
	private static Disegno tavola(boolean woman) {
		int w = Disegno.LARGO;
		Disegno d = new Disegno(78).pieno(0, 0, w, 78, 0xF1E2C4).pieno(0, 54, w, 78, 0xB8814E).pieno(12, 8, 46, 34, 0x2C3A5A).cornice(11, 7, 46, 34, 0x8A6A44).linea(0x8A6A44, 28, 8, 28, 34).pieno(18, 13, 20, 15, 0xF6F0D8).linea(0x8A6A44, 96, 0, 96, 10).poligono(0xF2C96A, 86, 10, 106, 10, 112, 18, 80, 18);
		PaginaPercorso.busto(d, 60, 28, 0x8A8E90, 0xE0B08C, 0xD8D4CC, true);
		PaginaPercorso.busto(d, 96, 28, LORO, PELLE, CAPELLI, woman);
		PaginaPercorso.busto(d, 132, 28, 0x5E7F4A, 0xB87A54, 0x14100E, false);
		d.poligono(0xF6F2E6, 30, 52, 162, 52, 174, 66, 18, 66).pieno(18, 66, 174, 69, 0xDCD4C0);
		for (int k = 0; k < 4; k++) {
			d.poligono(0xFFFFFF, 40 + 34 * k, 57, 46 + 34 * k, 54, 56 + 34 * k, 54, 62 + 34 * k, 57, 56 + 34 * k, 60, 46 + 34 * k, 60).pieno(47 + 34 * k, 55, 55 + 34 * k, 58, 0xC8742E);
		}
		return d.pieno(88, 40, 104, 52, 0xC9A050).pieno(86, 38, 106, 41, 0xE2C87A).pieno(86, 66, 89, 78, 0x6B4A30).pieno(104, 66, 107, 78, 0x6B4A30).pieno(84, 64, 109, 68, 0xC9A565).pieno(105, 76, 110, 78, 0xF6F2E6); // the chair, and the piece of card under its fourth leg
	}
}
