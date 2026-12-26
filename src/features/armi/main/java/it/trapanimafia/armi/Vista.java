package it.trapanimafia.armi;

import it.trapanimafia.realestate.compra.Disegno;

import java.util.SplittableRandom;

/** What the doctor asks before the certificate (phase 29 [AR-9]): the forks on the board, row after row, each looking its own way; on which side a sound comes; four plain questions. Nobody is ever sent away for it: who sees badly gets glasses. Pure. */
final class Vista {
	/** Rows of the board, forks in each, the row that is asked for. */
	static final int RIGHE = 5, CHIESTA = 4, SUONI = 3, DOMANDE = 4;
	private static final int[] LATO = {22, 16, 11, 8, 5};
	private static final int[] QUANTE = {2, 3, 4, 5, 5};
	private static final String[] FRECCE = {"→", "↓", "←", "↑"};

	private Vista() {
	}

	/** Which way each fork of a row looks: 0 right, 1 down, 2 left, 3 up. */
	static int[] riga(long seed, int row) {
		SplittableRandom rng = new SplittableRandom(seed * 131 + row);
		int[] out = new int[QUANTE[row]];
		for (int k = 0; k < out.length; k++) {
			out[k] = rng.nextInt(4);
		}
		return out;
	}

	private static void forca(Disegno d, int x, int y, int side, int way, int ink) {
		int w = Math.max(1, side / 5);
		for (int k = 0; k < 4; k++) { // the back and the three prongs, turned
			int a0, b0, a1, b1;
			if (k == 3) {
				a0 = 0;
				b0 = 0;
				a1 = w;
				b1 = side;
			} else {
				a0 = 0;
				b0 = k * (side - w) / 2;
				a1 = side;
				b1 = b0 + w;
			}
			int[] p = switch (way) {
				case 0 -> new int[] {a0, b0, a1, b1};
				case 2 -> new int[] {side - a1, b0, side - a0, b1};
				case 1 -> new int[] {b0, a0, b1, a1};
				default -> new int[] {b0, side - a1, b1, side - a0};
			};
			d.pieno(x + p[0], y + p[1], x + p[2], y + p[3], ink);
		}
	}

	/** The board with its rows, the one that is asked for between two red lines. */
	static Disegno tabella(long seed) {
		Disegno d = new Disegno(108);
		d.pieno(24, 0, 156, 108, 0xFBFAF4).cornice(24, 0, 155, 107, 0x5A5F64);
		int y = 5;
		for (int row = 0; row < RIGHE; row++) {
			int side = LATO[row], gap = side + Math.max(6, side / 2), n = QUANTE[row], x = 90 - (n * side + (n - 1) * (gap - side)) / 2;
			if (row == CHIESTA) {
				d.linea(0xC0392B, 40, y - 4, 140, y - 4).linea(0xC0392B, 40, y + side + 3, 140, y + side + 3);
			}
			int[] ways = riga(seed, row);
			for (int k = 0; k < n; k++) {
				forca(d, x + k * gap, y, side, ways[k], 0x1C1E20);
			}
			d.parola(28, y + side / 2, String.valueOf(row + 1), 0x9AA0A4);
			y += side + 9;
		}
		return d;
	}

	private static String frecce(int[] ways) {
		StringBuilder b = new StringBuilder();
		for (int w : ways) {
			b.append(b.isEmpty() ? "" : " ").append(FRECCE[w]);
		}
		return b.toString();
	}

	/** Three ways to read the row that is asked for; {@link #giusta} is the right one. */
	static String[] letture(long seed) {
		int[] right = riga(seed, CHIESTA), a = right.clone(), b = right.clone();
		SplittableRandom rng = new SplittableRandom(seed * 7 + 5);
		int one = rng.nextInt(right.length), two = (one + 1 + rng.nextInt(right.length - 1)) % right.length;
		a[one] = (a[one] + 1 + rng.nextInt(3)) % 4;
		b[two] = (b[two] + 1 + rng.nextInt(3)) % 4;
		String[] out = new String[3];
		int at = giusta(seed);
		out[at] = frecce(right);
		out[(at + 1) % 3] = frecce(a);
		out[(at + 2) % 3] = frecce(b);
		return out;
	}

	static int giusta(long seed) {
		return new SplittableRandom(seed * 3 + 1).nextInt(3);
	}

	/** Where a sound comes from: -1 left, 1 right, 0 when there has been none. */
	static int suono(long seed, int n) {
		int[] order = {-1, 1, 0};
		int turn = new SplittableRandom(seed * 17 + 3).nextInt(3);
		return order[(n + turn) % 3];
	}
}
