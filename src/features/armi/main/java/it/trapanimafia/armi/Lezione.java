package it.trapanimafia.armi;

import it.trapanimafia.realestate.compra.Disegno;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.SplittableRandom;

/**
 * The course on safety (phase 29 [AR-16]): six things the range officer says with a drawing, three of which ask which of three figures is behaving; then three questions of the archive. How to behave, never how anything works. Pure.
 */
final class Lezione {
	/** The steps: those that ask have three figures, the first the right one before they are shuffled. */
	static final int PASSI = 6;
	private static final boolean[] CHIEDE = {false, true, false, true, false, true};
	private static final int PELLE = 0xD6A67E, MAGLIA = 0x34588A, ALTRO = 0xB23A30, PANTALONI = 0x3A3F46, FERRO = 0x23262A, LEGNO = 0x6B4428, GIALLO = 0xE2B32E, FONDO = 0xF3EEDF, TERRA = 0xB9AE92, VERDE = 0x3F8A4B, ROSSO = 0xC0392B;

	private Lezione() {
	}

	static boolean chiede(int step) {
		return CHIEDE[step];
	}

	/** Where the right figure of a step is, for a seed: 0, 1, 2. */
	static int giusta(int step, long seed) {
		return new SplittableRandom(seed * 31 + step).nextInt(3);
	}

	static Component testo(int step) {
		return Component.translatable("trapani_mafia.armi.corso.passo." + step);
	}

	/** Somebody seen from the side, their feet at (x, y), looking to the right or to the left; {@code arm} how the hand is held out: how far, and how high over the feet. */
	private static void omino(Disegno d, int x, int y, boolean right, int shirt, int armX, int armY) {
		int s = right ? 1 : -1;
		d.pieno(x - 3, y - 12, x - 1, y, PANTALONI).pieno(x + 1, y - 12, x + 3, y, PANTALONI).pieno(x - 4, y - 25, x + 4, y - 11, shirt).pieno(x - 3, y - 33, x + 4, y - 26, PELLE).pieno(x - 4, y - 35, x + 4, y - 32, LEGNO);
		d.pieno(right ? x + 2 : x - 2, y - 31, right ? x + 3 : x - 1, y - 30, FERRO);
		d.linea(shirt, x, y - 22, x + s * armX, y - armY).linea(shirt, x, y - 21, x + s * armX, y - armY + 1);
	}

	/** The long thing in their hand, from (x0, y0) to its mouth at (x1, y1): the wood behind, the steel before. */
	private static void canna(Disegno d, int x0, int y0, int x1, int y1) {
		int mx = x0 + (x1 - x0) / 3, my = y0 + (y1 - y0) / 3;
		d.linea(LEGNO, x0, y0, mx, my).linea(LEGNO, x0, y0 + 1, mx, my + 1).linea(FERRO, mx, my, x1, y1).linea(FERRO, mx, my + 1, x1, y1 + 1);
	}

	/** The same open in the middle: one sees that there is nothing in it. */
	private static void aperta(Disegno d, int x, int y, boolean right) {
		int s = right ? 1 : -1;
		d.linea(LEGNO, x - s * 7, y - 3, x, y).linea(LEGNO, x - s * 7, y - 2, x, y + 1).linea(FERRO, x, y, x + s * 7, y + 11).linea(FERRO, x + s, y, x + s * 8, y + 11).pieno(x - 1, y - 1, x + 2, y + 2, GIALLO);
	}

	private static void bersaglio(Disegno d, int x, int y) {
		d.pieno(x - 1, y - 30, x + 1, y, LEGNO).pieno(x - 6, y - 36, x + 6, y - 22, 0xFFFFFF).cornice(x - 6, y - 36, x + 6, y - 22, FERRO).pieno(x - 2, y - 31, x + 2, y - 27, ROSSO);
	}

	/** One of the figures of a step: {@code which} 0 the right one, 1 and 2 the others; in a box whose left side is at x. */
	private static void figura(Disegno d, int step, int which, int x) {
		int y = 58, cx = x + 28;
		d.pieno(x, 0, x + 56, 64, FONDO).pieno(x, y, x + 56, 64, TERRA).cornice(x, 0, x + 55, 63, FERRO);
		switch (step * 10 + which) {
			// where it looks: at the targets; at a companion; at one's own feet
			case 10 -> {
				omino(d, x + 12, y, true, MAGLIA, 7, 20);
				canna(d, x + 14, y - 20, x + 34, y - 24);
				bersaglio(d, x + 47, y);
			}
			case 11 -> {
				omino(d, x + 12, y, true, MAGLIA, 7, 20);
				canna(d, x + 14, y - 20, x + 32, y - 21);
				omino(d, x + 44, y, false, ALTRO, 3, 12);
			}
			case 12 -> {
				omino(d, x + 16, y, true, MAGLIA, 7, 17);
				canna(d, x + 18, y - 20, x + 24, y - 3);
				bersaglio(d, x + 47, y);
			}
			// how it is handed over: open; shut, its mouth towards the other; thrown
			case 30 -> {
				omino(d, x + 11, y, true, MAGLIA, 12, 19);
				aperta(d, cx, y - 20, true);
				omino(d, x + 45, y, false, ALTRO, 11, 17);
			}
			case 31 -> {
				omino(d, x + 11, y, true, MAGLIA, 8, 19);
				canna(d, x + 14, y - 19, x + 35, y - 20);
				omino(d, x + 46, y, false, ALTRO, 8, 17);
			}
			case 32 -> {
				omino(d, x + 11, y, true, MAGLIA, 7, 28);
				canna(d, x + 22, y - 40, x + 36, y - 33);
				d.linea(0x8A8F92, x + 18, y - 36, x + 22, y - 39).linea(0x8A8F92, x + 17, y - 32, x + 21, y - 35);
				omino(d, x + 46, y, false, ALTRO, 7, 27);
			}
			// the yellow line: nobody beyond it; somebody beyond it while another aims; somebody running to look
			case 50 -> {
				d.pieno(x + 27, y, x + 30, 64, GIALLO);
				omino(d, x + 8, y, true, ALTRO, 4, 12);
				omino(d, x + 20, y, true, MAGLIA, 4, 12);
				bersaglio(d, x + 47, y);
			}
			case 51 -> {
				d.pieno(x + 20, y, x + 23, 64, GIALLO);
				omino(d, x + 9, y, true, MAGLIA, 6, 20);
				canna(d, x + 11, y - 20, x + 25, y - 22);
				omino(d, x + 36, y, true, ALTRO, 4, 12);
				bersaglio(d, x + 48, y);
			}
			default -> {
				d.pieno(x + 20, y, x + 23, 64, GIALLO);
				omino(d, x + 32, y, true, MAGLIA, 7, 24);
				d.linea(0x8A8F92, x + 22, y - 8, x + 26, y - 8).linea(0x8A8F92, x + 21, y - 14, x + 25, y - 14).linea(0x8A8F92, x + 22, y - 20, x + 26, y - 20);
				bersaglio(d, x + 48, y);
			}
		}
	}

	/** The drawing of a step; the three figures can be touched: {@code <prefix>0}, {@code 1}, {@code 2}. {@code shown} which of them has been touched, or -1. */
	static Disegno disegno(int step, long seed, String prefix, int shown) {
		Disegno d = new Disegno(64);
		if (CHIEDE[step]) {
			int right = giusta(step, seed), other = 1;
			for (int k = 0; k < 3; k++) {
				int x = 2 + 60 * k;
				figura(d, step, k == right ? 0 : other++, x);
				if (shown == k || shown >= 0 && k == right) {
					int c = k == right ? VERDE : ROSSO;
					d.cornice(x, 0, x + 55, 63, c).cornice(x + 1, 1, x + 54, 62, c);
				}
				if (shown < 0) {
					d.tocca(x, 0, x + 56, 64, prefix + k);
				}
			}
			return d;
		}
		d.pieno(0, 0, 180, 64, FONDO).pieno(0, 58, 180, 64, TERRA).cornice(0, 0, 179, 63, FERRO);
		switch (step) {
			case 0 -> { // always as if it were loaded: on the bench, open, and nobody before it
				d.pieno(40, 36, 140, 40, LEGNO).pieno(46, 40, 50, 58, LEGNO).pieno(130, 40, 134, 58, LEGNO);
				canna(d, 62, 34, 116, 33);
				d.pieno(78, 8, 102, 28, GIALLO).poligono(FERRO, 90, 10, 81, 26, 99, 26).pieno(89, 15, 91, 21, GIALLO).pieno(89, 23, 91, 25, GIALLO);
				omino(d, 20, 58, true, MAGLIA, 4, 12);
			}
			case 2 -> { // the finger outside: a hand from close by
				d.pieno(24, 26, 74, 40, LEGNO).pieno(74, 26, 160, 33, FERRO).cornice(74, 34, 92, 46, FERRO).linea(FERRO, 83, 35, 81, 43);
				d.pieno(40, 34, 70, 48, PELLE).pieno(66, 28, 104, 33, PELLE).cornice(66, 28, 104, 33, 0xA87A56);
				d.linea(VERDE, 108, 12, 114, 18).linea(VERDE, 108, 13, 114, 19).linea(VERDE, 114, 18, 126, 6).linea(VERDE, 114, 19, 126, 7);
			}
			default -> { // the whistle: everybody still, a step back
				omino(d, 26, 58, true, ALTRO, 7, 28);
				d.pieno(34, 28, 40, 32, GIALLO).linea(FERRO, 44, 26, 50, 22).linea(FERRO, 44, 30, 52, 30).linea(FERRO, 44, 34, 50, 38);
				for (int k = 0; k < 3; k++) {
					omino(d, 82 + 26 * k, 58, true, MAGLIA, 4, 12);
					d.pieno(92 + 26 * k, 44, 102 + 26 * k, 46, LEGNO).pieno(96 + 26 * k, 46, 98 + 26 * k, 58, LEGNO);
				}
				d.pieno(164, 58, 167, 64, GIALLO);
			}
		}
		return d;
	}

	/** The three questions at the end, all on safety. */
	static List<Domande.Domanda> domande(long seed) {
		return Domande.pesca(Domande.Materia.SICUREZZA, (int) Dati.numero("corso.domande"), seed);
	}
}
