package it.trapanimafia.armi;

import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.world.gen.monument.SezioneTiro;

import java.util.List;

/**
 * The sheet at the end of a lane and what a shot at it is worth (phase 29 [AR-13, AR-14]): the rings are those drawn on it (tools/gen_poligono.py). There is no flight and no measure of anything real: a line from the eye to the paper. In the
 * plan of the section ({@link SezioneTiro}): u to the right, v ahead, heights over the floor. Pure.
 */
final class FoglioTiro {
	/** The outer circle, in blocks, and how many rings are in it; half the sheet, how far it goes over and under its middle; how high its middle is; how far from the near side of its block it hangs. */
	static final double RAGGIO = 5.984 / 16, MEZZO = 6.8 / 16, SOPRA = 0.43, SOTTO = 0.49, ALTEZZA = 21.84 / 16, FOGLIO = 0.43;
	static final int ANELLI = 8, SERIE = 10;

	/** Where one went on a sheet: which lane, to the right of the middle and over it in blocks, what it is worth. */
	record Colpo(int corsia, double x, double y, int punti) {
		boolean sulFoglio() {
			return punti > 0;
		}
	}

	private FoglioTiro() {
	}

	/** The middle of the sheet of a lane: {u, v}. */
	static double[] centro(int lane) {
		return new double[] {SezioneTiro.CORSIA_U + SezioneTiro.CORSIA_PASSO * lane, SezioneTiro.SAGOMA_V - 0.5 + FOGLIO};
	}

	/** What a distance from the middle is worth: ten in the smallest ring, three in the outer one, one on the bare paper. */
	static int vale(double x, double y) {
		int ring = (int) (Math.hypot(x, y) / RAGGIO * ANELLI);
		return ring < ANELLI ? 10 - ring : Math.abs(x) <= MEZZO && y <= SOPRA && y >= -SOTTO ? 1 : 0;
	}

	/**
	 * A shot from (u, v), with the eye so high over the floor, looking along (du, dv, dy).
	 *
	 * @return where it meets the row of the sheets, on the nearest of them; null when it never gets there
	 */
	static Colpo colpo(double u, double v, double eye, double du, double dv, double dy) {
		double plane = centro(0)[1];
		if (dv <= 1e-3 || v >= plane) {
			return null;
		}
		double t = (plane - v) / dv, x = u + du * t, y = eye + dy * t - ALTEZZA;
		int lane = Math.clamp(Math.round((x - SezioneTiro.CORSIA_U) / SezioneTiro.CORSIA_PASSO), 0, SezioneTiro.CORSIE - 1);
		double off = x - centro(lane)[0];
		return new Colpo(lane, off, y, vale(off, y));
	}

	static int punti(List<Colpo> all) {
		return all.stream().mapToInt(Colpo::punti).sum();
	}

	/** The sheet as it comes back, its holes numbered by their colour: the last one is the brightest. */
	static Disegno disegno(List<Colpo> all) {
		Disegno d = new Disegno(112);
		int cx = 90, cy = 52;
		double r0 = 44;
		d.pieno(cx - 52, 0, cx + 52, 112, 0xF3EFE2).cornice(cx - 52, 0, cx + 51, 111, 0xB8B09A);
		for (int k = 0; k < ANELLI; k++) {
			cerchio(d, cx, cy, r0 * (ANELLI - k) / ANELLI, k >= 4 ? 0x1E2124 : 0xF3EFE2, k >= 4 ? 0xF3EFE2 : 0x6A6A66);
		}
		for (int k = 0; k < all.size(); k++) {
			Colpo c = all.get(k);
			int x = cx + (int) Math.round(Math.clamp(c.x / RAGGIO * r0, -49, 49)), y = cy - (int) Math.round(Math.clamp(c.y / RAGGIO * r0, -57, 50));
			d.pieno(x - 3, y - 3, x + 3, y + 3, c.punti > 0 ? k == all.size() - 1 ? 0xE8762C : 0xC2392E : 0x8C8C88).pieno(x - 1, y - 1, x + 1, y + 1, 0xFFFFFF);
		}
		return d;
	}

	static void cerchio(Disegno d, int cx, int cy, double r, int fill, int line) {
		int n = 24;
		int[] pts = new int[n * 2 + 2];
		for (int k = 0; k <= n; k++) {
			double a = 2 * Math.PI * k / n;
			pts[2 * k] = cx + (int) Math.round(Math.cos(a) * r);
			pts[2 * k + 1] = cy + (int) Math.round(Math.sin(a) * r);
		}
		d.poligono(fill, java.util.Arrays.copyOf(pts, n * 2)).linea(line, pts);
	}
}
