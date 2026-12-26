package it.trapanimafia.forze;

import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.world.gen.monument.CampoManovra;

import java.util.List;

/**
 * Ten shots at a sheet of paper (phase 28 [FA-23]): five at the near one, five at the far one, each where one was looking when one let go. The rings are those of the drawing on the sheet (tools/gen_poligono.py). There is no flight, no
 * wind and no measure of anything real: a line from the eye to the paper. Pure.
 */
final class Tiro {
	static final int COLPI = 10, VICINI = 5;
	/** The outer circle of the sheet, in blocks, and how many rings there are in it; half the sheet; how high its middle is over the ground; how far from the near side of its block the paper hangs. */
	static final double RAGGIO = 5.984 / 16, MEZZO = 6.8 / 16, ALTEZZA = 21.84 / 16, FOGLIO = 0.43;
	static final int ANELLI = 8;
	/** How far aside one may turn while one aims, in degrees; how far down and up. */
	static final float APERTURA = 32, GIU = 14, SU = 10;

	/** Where one went, on its sheet: to the right of the middle and over it, in blocks, and what it is worth. */
	record Colpo(double x, double y, int punti) {
	}

	private Tiro() {
	}

	/** The middle of the sheet of a lane: {u, v, over the ground}. */
	static double[] centro(int lane, boolean far) {
		return new double[] {CampoManovra.CORSIA_U + CampoManovra.CORSIA_PASSO * lane + (far ? 1 : 0), (far ? CampoManovra.LONTANI_V : CampoManovra.VICINI_V) - 0.5 + FOGLIO, ALTEZZA};
	}

	/** Where one stands to aim in a lane: {u, v}. */
	static double[] posto(int lane) {
		return new double[] {CampoManovra.CORSIA_U + CampoManovra.CORSIA_PASSO * lane, CampoManovra.LINEA_V - 1.4};
	}

	/** What a distance from the middle is worth: ten in the smallest ring, three in the outer one, one on the bare paper. */
	static int vale(double x, double y) {
		int ring = (int) (Math.hypot(x, y) / RAGGIO * ANELLI);
		return ring < ANELLI ? 10 - ring : Math.abs(x) <= MEZZO && y <= 0.43 && y >= -0.49 ? 1 : 0;
	}

	/**
	 * A shot.
	 *
	 * @param u, v, eye where the eye is, in the plan, and how high over the ground
	 * @param du, dv, dy which way it looks
	 */
	static Colpo colpo(double u, double v, double eye, double du, double dv, double dy, int lane, boolean far) {
		double[] c = centro(lane, far);
		if (dv <= 1e-3) {
			return new Colpo(99, 99, 0);
		}
		double t = (c[1] - v) / dv, x = u + du * t - c[0], y = eye + dy * t - c[2];
		return new Colpo(x, y, vale(x, y));
	}

	/** Whether somebody at the line looks down the lanes, and not at who is beside them. Yaw and pitch as the game has them. */
	static boolean sicuro(float yaw, float pitch) {
		float off = (yaw - Terrequiete.yaw(0, 1)) % 360;
		off = off > 180 ? off - 360 : off < -180 ? off + 360 : off;
		return Math.abs(off) <= APERTURA && pitch <= GIU && pitch >= -SU;
	}

	static int punti(List<Colpo> all) {
		return all.stream().mapToInt(Colpo::punti).sum();
	}

	/** How it went, by the points out of a hundred. */
	static int voto(int points) {
		return points >= 70 ? 2 : points >= 40 ? 1 : 0;
	}

	/** Which way a shot went, for who tells: 0 in the middle, then up, up right, right... round to up left. */
	static int verso(Colpo c) {
		if (Math.hypot(c.x, c.y) < RAGGIO * 0.25) {
			return 0;
		}
		double a = Math.toDegrees(Math.atan2(c.x, c.y));
		return 1 + (int) Math.floorMod(Math.round(a / 45), 8L);
	}

	/** The two sheets as they come back: the circles, the holes. */
	static Disegno fogli(List<Colpo> all) {
		Disegno d = new Disegno(100);
		for (int s = 0; s < 2; s++) {
			int cx = 45 + 90 * s, cy = 48;
			d.pieno(cx - 42, 2, cx + 42, 98, 0xF3EFE2).cornice(cx - 42, 2, cx + 42, 98, 0xB8B09A);
			for (int k = 0; k < ANELLI; k++) {
				double r = 37.0 * (ANELLI - k) / ANELLI;
				cerchio(d, cx, cy, r, k >= 4 ? 0x1E2124 : 0xF3EFE2, k >= 4 ? 0xF3EFE2 : 0x6A6A66);
			}
			for (int k = s * VICINI; k < Math.min(all.size(), (s + 1) * VICINI); k++) {
				Colpo c = all.get(k);
				int x = cx + (int) Math.round(Math.clamp(c.x / RAGGIO * 37, -40, 40)), y = cy - (int) Math.round(Math.clamp(c.y / RAGGIO * 37, -48, 44));
				d.pieno(x - 2, y - 2, x + 2, y + 2, c.punti > 0 ? 0xC2392E : 0x8C8C88).pieno(x - 1, y - 1, x + 1, y + 1, 0xFFFFFF);
			}
		}
		return d;
	}

	private static void cerchio(Disegno d, int cx, int cy, double r, int fill, int line) {
		int n = 20;
		int[] pts = new int[n * 2 + 2];
		for (int k = 0; k <= n; k++) {
			double a = 2 * Math.PI * k / n;
			pts[2 * k] = cx + (int) Math.round(Math.cos(a) * r);
			pts[2 * k + 1] = cy + (int) Math.round(Math.sin(a) * r);
		}
		d.poligono(fill, java.util.Arrays.copyOf(pts, n * 2)).linea(line, pts);
	}
}
