package it.trapanimafia.forze;

import it.trapanimafia.realestate.compra.Disegno;

/** The badges of the ranks on the pages of the phone (phase 28 [FA-21]): bars for who does, a little tower with its stars for who commands. The names of the ranks are those everybody knows, the drawings are ours and look like no real ones. Pure. */
final class Distintivi {
	private static final int PANNO = 0x55603E, ORO = 0xD9B44C, ROSSO = 0xB23A30, SCURO = 0x3B432B;

	private Distintivi() {
	}

	/** A shoulder with the badge of a rank, or all the ten in a row when {@code rank} is negative. */
	static Disegno di(int rank) {
		if (rank >= 0) {
			Disegno d = new Disegno(52);
			spallina(d, 90, 2, rank);
			return d;
		}
		Disegno d = new Disegno(104);
		for (int k = 0; k < Ferma.regole().gradi().size(); k++) {
			spallina(d, 18 + k % 5 * 36, 2 + k / 5 * 52, k);
		}
		return d;
	}

	private static void spallina(Disegno d, int cx, int y, int rank) {
		d.poligono(PANNO, cx - 13, y + 6, cx, y, cx + 13, y + 6, cx + 13, y + 46, cx - 13, y + 46).linea(SCURO, cx - 13, y + 6, cx, y, cx + 13, y + 6, cx + 13, y + 46, cx - 13, y + 46, cx - 13, y + 6);
		d.pieno(cx - 2, y + 5, cx + 2, y + 9, ORO);
		if (rank < 4) { // chevrons, one more at each step
			for (int k = 0; k <= rank; k++) {
				int at = y + 40 - k * 8;
				d.poligono(k == 3 ? ORO : ROSSO, cx - 9, at, cx, at - 5, cx + 9, at, cx + 9, at + 4, cx, at - 1, cx - 9, at + 4);
			}
		} else if (rank == 4) { // three bars edged in red
			for (int k = 0; k < 3; k++) {
				d.pieno(cx - 9, y + 17 + k * 9, cx + 9, y + 22 + k * 9, ROSSO).pieno(cx - 8, y + 18 + k * 9, cx + 8, y + 21 + k * 9, ORO);
			}
		} else {
			boolean tower = rank >= 8;
			if (tower) {
				d.pieno(cx - 8, y + 34, cx + 8, y + 42, ORO);
				for (int k = 0; k < 3; k++) {
					d.pieno(cx - 8 + k * 6, y + 30, cx - 4 + k * 6, y + 34, ORO);
				}
			}
			int stars = tower ? rank - 7 : rank - 4;
			for (int k = 0; k < stars; k++) {
				stella(d, cx, y + (tower ? 23 : 38) - k * 9);
			}
		}
	}

	private static void stella(Disegno d, int x, int y) {
		int[] p = new int[20];
		for (int k = 0; k < 10; k++) {
			double a = Math.PI * k / 5 - Math.PI / 2, r = k % 2 == 0 ? 5 : 2.2;
			p[2 * k] = x + (int) Math.round(Math.cos(a) * r);
			p[2 * k + 1] = y + (int) Math.round(Math.sin(a) * r);
		}
		d.poligono(ORO, p);
	}
}
