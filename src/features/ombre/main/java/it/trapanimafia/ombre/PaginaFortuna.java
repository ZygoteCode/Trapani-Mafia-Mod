package it.trapanimafia.ombre;

import it.trapanimafia.ombre.Fortuna.Passo;
import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.network.chat.Component;

/** The pages of the twenty euros (phase 30 [DD-44]). No machine is ever drawn: only a light that changes colour behind a shutter. Pure. */
final class PaginaFortuna {
	private PaginaFortuna() {
	}

	private static Component t(String key, Object... args) {
		return Component.translatable(Venti.T + key, args);
	}

	static Pagina di(Passo at, String name) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("titolo." + at.id(), name)).disegno(scena(at, -1)).testo(t("scena." + at.id(), name));
		for (int k = 0; k < 3; k++) {
			w.tasto(t("scena." + at.id() + ".r" + k), "fortuna:" + k);
		}
		return w.pagina("fortuna");
	}

	/** What comes of it; at the last, how it has gone. */
	static Pagina dopo(Passo at, int answer, String name, boolean friend) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("titolo." + at.id(), name)).disegno(scena(at, answer)).testo(t("scena." + at.id() + ".e" + answer, name));
		if (at == Passo.RESTO) {
			w.riga().buono(t(friend ? "fine.amico" : "fine", name)).piccolo(t("nota"));
		}
		return w.pagina("fortuna/dopo");
	}

	private static Disegno scena(Passo at, int answer) {
		int w = Disegno.LARGO;
		Disegno d = new Disegno(76);
		switch (at) {
			case VENTI -> { // a hand on a table, a note folded in four, the clock of the bar
				d.pieno(0, 0, w, 76, 0xE9DCC0).pieno(0, 46, w, 76, 0x9A6E46).pieno(0, 44, w, 47, 0x7A5434).pieno(16, 8, 46, 38, 0xF7F4EA).cornice(15, 7, 46, 38, 0x4A4A4E).linea(0x2A2A2E, 31, 23, 31, 12).linea(0x2A2A2E, 31, 23, 39, 27);
				PaginaPercorso.busto(d, 92, 26, 0x6A6E5A, 0xC98F6A, 0xBDB7AE, false);
				d.pieno(130, 40, 142, 50, 0xF4F1E6).pieno(131, 39, 141, 42, 0x4A2A14).pieno(128, 50, 144, 52, 0xE2DED0);
				d.poligono(answer == 0 ? 0x8FB4C8 : 0xD9B25A, 60, 56, 78, 53, 81, 61, 63, 64).linea(0xFFFFFF, 69, 55, 72, 62);
			}
			case SCONTRINI -> { // thirty little slips
				d.pieno(0, 0, w, 76, 0xC9A97E).pieno(0, 0, w, 4, 0xA98A60);
				for (int k = 0; k < 24; k++) {
					int x = 10 + 28 * (k % 6) + k * 7 % 9, y = 8 + 16 * (k / 6) + k * 5 % 7;
					d.poligono(k % 5 == 0 ? 0xF4EFD8 : 0xFFFDF4, x, y, x + 15, y - 2, x + 17, y + 10, x + 2, y + 12).linea(0x8A8E94, x + 4, y + 3, x + 12, y + 2).linea(0x8A8E94, x + 4, y + 6, x + 10, y + 5);
				}
			}
			case VETRINA -> { // a shutter that is down, a light behind it
				d.pieno(0, 0, w, 76, 0x1E2434).pieno(0, 60, w, 76, 0x3A3E4C).pieno(30, 8, 128, 60, 0x4A5060);
				for (int k = 0; k < 9; k++) {
					d.pieno(32, 12 + 5 * k, 126, 14 + 5 * k, k % 3 == 0 ? 0x8A5AA8 : k % 3 == 1 ? 0xC8A03A : 0x3A8AA8);
				}
				d.pieno(28, 4, 130, 9, 0x6A5038).pieno(26, 58, 132, 61, 0x2A2E3A);
				PaginaPercorso.busto(d, 150, 38, 0x6A6E5A, 0xC98F6A, 0xBDB7AE, false);
				d.pieno(138, 62, 163, 76, 0x3A3F34);
			}
			case SPORTELLO -> { // the house on the avenue, its door open
				d.pieno(0, 0, w, 76, 0xA9D3EA).pieno(24, 14, 156, 60, 0xF1E6C8).pieno(24, 10, 156, 15, 0x8FBF4A).pieno(0, 58, w, 76, 0xCFC4A8).pieno(76, 26, 104, 58, 0x5A6A70).pieno(78, 28, 102, 58, 0xFBE7B2).poligono(0x8E9AA0, 78, 28, 88, 31, 88, 60, 78, 58);
				d.pieno(36, 26, 62, 44, 0x8FB8C8).pieno(118, 26, 144, 44, 0x8FB8C8).pieno(70, 17, 110, 23, 0x2F6F78);
				PaginaPercorso.busto(d, 54, 46, 0x6A6E5A, 0xC98F6A, 0xBDB7AE, false);
			}
			case CARTE -> { // papers on a kitchen table; one of them has no letterhead
				d.pieno(0, 0, w, 76, 0xB98A56).linea(0xA87A48, 0, 20, w, 18).linea(0xA87A48, 0, 46, w, 48);
				int[][] sheet = {{14, 12, 0xFFFFFF, 0x2F5C9A}, {58, 20, 0xFFFFFF, 0xC2392E}, {100, 10, 0xFFFFFF, 0x3F7F4A}, {134, 30, 0xF0E2B8, 0}};
				for (int[] s : sheet) {
					d.poligono(s[2], s[0], s[1], s[0] + 32, s[1] - 3, s[0] + 36, s[1] + 38, s[0] + 4, s[1] + 41);
					if (s[3] != 0) {
						d.pieno(s[0] + 4, s[1] + 3, s[0] + 18, s[1] + 7, s[3]);
						for (int k = 0; k < 4; k++) {
							d.linea(0x8A8E94, s[0] + 5, s[1] + 13 + 6 * k, s[0] + 28 - 3 * (k % 2), s[1] + 12 + 6 * k);
						}
					} else {
						d.linea(0x3A3A3E, s[0] + 7, s[1] + 14, s[0] + 24, s[1] + 12).linea(0x3A3A3E, s[0] + 8, s[1] + 21, s[0] + 18, s[1] + 20);
					}
				}
			}
			default -> { // two coffees, some coins in a row
				d.pieno(0, 0, w, 76, 0xF1E6D0).pieno(0, 40, w, 76, 0x8A5A3A).pieno(0, 38, w, 41, 0x6A4228).pieno(120, 6, 164, 34, 0xBFE0EE).cornice(119, 5, 164, 34, 0x8A6A44).linea(0x8A6A44, 142, 6, 142, 34);
				for (int k = 0; k < 2; k++) {
					int x = 36 + 34 * k;
					d.pieno(x - 9, 52, x + 11, 55, 0xF4F1E6).pieno(x - 6, 43, x + 7, 53, 0xFFFFFF).pieno(x - 5, 43, x + 6, 45, 0x4A2A14).cornice(x + 7, 45, x + 10, 50, 0xF4F1E6);
				}
				for (int k = 0; k < 6; k++) {
					int x = 96 + 12 * k, r = k % 3 == 0 ? 4 : 3;
					d.poligono(k % 2 == 0 ? 0xE0B84A : 0xC9CED2, x - r, 60, x - r + 1, 60 - r, x + r - 1, 60 - r, x + r, 60, x + r - 1, 60 + r, x - r + 1, 60 + r);
				}
			}
		}
		return d;
	}
}
