package it.trapanimafia.forze;

import it.trapanimafia.realestate.compra.Disegno;
import net.minecraft.network.chat.Component;

import java.util.List;

/** What one finds going round the fields with those of the co-operative (phase 28 [FA-48]): some of it the vehicles have done, some of it rabbits and magpies, some of it only the years. An honest count is worth more than a long one. Pure. */
final class QuesitiCampi {
	/** Who has done each of them: 0 the vehicles, 1 the animals, 2 the time. */
	static final int[] CHI = {0, 1, 2, 0, 1, 0};
	private static final int EARTH = 0x8A6A46, DARK = 0x5E4630, GREEN = 0x5E9A4A, LEAF = 0x2F6B3A, STONE = 0xB9B2A0, SKY = 0xDCE8EC;

	private QuesitiCampi() {
	}

	static Quesiti.Domanda di(long seed, int n) {
		int q = Quesiti.pesca(CHI.length, seed, n);
		return new Quesiti.Domanda(List.of(Quesiti.t("danni." + q)), disegno(q), List.<Component>of(Quesiti.t("danni.mezzi"), Quesiti.t("danni.animali"), Quesiti.t("danni.tempo")), Quesiti.una(CHI[q]));
	}

	private static void fava(Disegno d, int x, int y) {
		d.linea(LEAF, x, y, x, y - 14).pieno(x - 4, y - 12, x, y - 9, GREEN).pieno(x, y - 9, x + 4, y - 6, GREEN).pieno(x - 4, y - 6, x, y - 3, GREEN).pieno(x - 1, y - 16, x + 2, y - 13, 0xF4F1F4);
	}

	private static Disegno disegno(int q) {
		Disegno d = new Disegno(64);
		d.pieno(0, 0, 180, 64, q == 2 || q == 3 ? SKY : EARTH);
		switch (q) {
			case 0 -> { // two ruts across the rows, with the marks of the links
				for (int x = 10; x < 180; x += 18) {
					fava(d, x, 18);
					fava(d, x + 6, 62);
				}
				for (int y : new int[] {24, 40}) {
					d.pieno(0, y, 180, y + 8, DARK);
					for (int x = 4; x < 180; x += 10) {
						d.pieno(x, y + 1, x + 4, y + 7, 0x46331F);
					}
				}
			}
			case 1 -> { // a hole with a heap of fresh earth before it, and the little ones that say whose it is
				d.poligono(0xA5835A, 52, 58, 70, 40, 96, 36, 120, 44, 134, 58).poligono(0x24180E, 76, 40, 82, 26, 96, 24, 104, 32, 104, 42);
				for (int[] p : new int[][] {{30, 50}, {36, 54}, {28, 57}, {40, 50}, {146, 52}}) {
					d.pieno(p[0], p[1], p[0] + 3, p[1] + 3, 0x3A2A1A);
				}
				fava(d, 16, 40);
				fava(d, 164, 40);
			}
			case 2 -> { // a dry wall that has come down, with moss and a caper on it
				d.pieno(0, 52, 180, 64, EARTH);
				for (int k = 0; k < 9; k++) {
					int x = k * 20 - (k % 2) * 4;
					if (k < 3 || k > 5) {
						d.pieno(x, 40, x + 18, 52, STONE).cornice(x, 40, x + 18, 52, 0x8E8878).pieno(x + 4, 28, x + 20, 40, 0xA9A292).cornice(x + 4, 28, x + 20, 40, 0x8E8878);
					}
				}
				for (int[] p : new int[][] {{62, 48}, {78, 52}, {92, 46}, {108, 53}}) {
					d.pieno(p[0], p[1], p[0] + 14, p[1] + 9, STONE).cornice(p[0], p[1], p[0] + 14, p[1] + 9, 0x8E8878).pieno(p[0] + 1, p[1], p[0] + 10, p[1] + 2, 0x6F8A3C);
				}
				d.poligono(GREEN, 76, 46, 84, 34, 94, 38, 98, 48);
			}
			case 3 -> { // a branch broken high up, a strip of green tarpaulin in it
				d.pieno(0, 54, 180, 64, EARTH).pieno(80, 26, 92, 56, 0x7A6248).poligono(0x7F8F62, 50, 30, 60, 10, 90, 2, 122, 10, 130, 28, 104, 34, 70, 34).linea(0x7A6248, 92, 30, 118, 34).linea(0x7A6248, 118, 34, 124, 50).pieno(114, 32, 120, 36, 0xE2C79A).poligono(0x4C5437, 118, 34, 134, 36, 130, 46, 120, 42);
			}
			case 4 -> { // open pods and two feathers, black and white
				fava(d, 30, 36);
				fava(d, 60, 32);
				fava(d, 140, 36);
				for (int[] p : new int[][] {{76, 44}, {96, 50}, {112, 42}}) {
					d.poligono(GREEN, p[0], p[1], p[0] + 16, p[1] - 5, p[0] + 18, p[1] - 1, p[0] + 3, p[1] + 4).pieno(p[0] + 6, p[1] - 2, p[0] + 9, p[1] + 1, 0x24180E);
				}
				d.linea(0xF4F1F4, 42, 56, 58, 46).linea(0x1B1B1B, 44, 58, 60, 48).linea(0x1B1B1B, 124, 60, 136, 48).linea(0xF4F1F4, 122, 58, 134, 46);
			}
			default -> { // the hose of the water squashed flat, with the same marks on it
				d.pieno(0, 26, 70, 34, 0x1E2A33).pieno(70, 29, 112, 31, 0x1E2A33).pieno(112, 26, 180, 34, 0x1E2A33).pieno(76, 10, 88, 60, DARK).pieno(96, 10, 108, 60, DARK);
				for (int y = 12; y < 58; y += 10) {
					d.pieno(77, y, 87, y + 4, 0x46331F).pieno(97, y, 107, y + 4, 0x46331F);
				}
				d.poligono(0x8FC4DA, 66, 34, 74, 34, 84, 50, 70, 56, 58, 48);
			}
		}
		return d.cornice(0, 0, 180, 64, 0x6B6152);
	}
}
