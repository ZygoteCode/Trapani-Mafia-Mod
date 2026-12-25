package it.trapanimafia.provincia.client.fuoco;

import it.trapanimafia.provincia.client.Termocamera;
import it.trapanimafia.provincia.fuoco.Incendio;
import it.trapanimafia.world.gen.CityHash;

import java.util.List;

/**
 * The picture of the camera of the drone (phase 26 [VF-48]), worked out pixel by pixel from {@link Rilievo}: the country, the flames, what is burnt, the smoke over it; or the same by its warmth, where the smoke is not seen. One walks from
 * the drone outwards, one direction at a time, and what comes out over what is before it is seen: then each pixel looks up its own direction. Pure, and quick enough to be made twenty times a second aside.
 */
final class VistaDrone {
	static final int W = 368, H = 207;
	/** Half the width of the picture, as a tangent; how far it sees, in blocks. */
	private static final double HALF = Math.tan(Math.toRadians(35)), FAR = 1_900;
	private static final int COLUMNS = 1_300, ROWS = 900, HAZE = 0xDDD8C8, GRANA = 3;

	/** How the ground burns: the states of {@link Incendio}, at a column. */
	@FunctionalInterface
	interface Fuoco {
		int di(int x, int z);
	}

	/** Something that stands there: the middle of its foot, how wide and how high it is, its colour, how warm it is, 0 to 1. */
	record Cosa(double x, double y, double z, double largo, double alto, int colore, double caldo) {
	}

	/** A puff of smoke: its middle, how large, how grey, how thick. */
	record Sbuffo(double x, double y, double z, double raggio, int grigio, double denso) {
	}

	final int[] px = new int[W * H];
	/** How far each pixel is, on the level: as the crow flies over the map, not along the eye. */
	private final float[] lontano = new float[W * H];
	private final short[] colonna = new short[W * H], riga = new short[W * H];
	private int[] colori = new int[0];
	private float[] raggi = new float[0];
	private final int[] pieno = new int[COLUMNS];
	private double inclinato = Double.NaN, largo, basso, passoA, passoE;
	private int na, ne;
	/** Where it was looked from, and the axes of the picture: forward, right, up. */
	private double ex, ey, ez;
	private final double[] f = new double[3], r = new double[3], u = new double[3];

	private static final int[] CALORE = new int[256];

	static {
		for (int k = 0; k < 256; k++) {
			CALORE[k] = Termocamera.colore(k / 255.0);
		}
	}

	/** An arc of tangent, near enough for a picture. */
	static double arco(double y, double x) {
		double a = Math.abs(x), b = Math.abs(y);
		if (a + b < 1e-12) {
			return 0;
		}
		double t = Math.min(a, b) / Math.max(a, b), q = t * t;
		double g = t * (0.99997726 + q * (-0.33262347 + q * (0.19354346 + q * (-0.11643287 + q * (0.05265332 - q * 0.01172120)))));
		g = b > a ? Math.PI / 2 - g : g;
		g = x < 0 ? Math.PI - g : g;
		return y < 0 ? -g : g;
	}

	/** Which direction each pixel looks in: it changes only when the camera tilts. */
	private void lente(double pitch) {
		if (Math.abs(pitch - inclinato) < 0.01) {
			return;
		}
		inclinato = pitch;
		double sp = Math.sin(Math.toRadians(pitch)), cp = Math.cos(Math.toRadians(pitch)), tall = HALF * H / W;
		double wide = 0, low = 9, high = -9;
		for (int n = 0; n < 2 * (W + H); n++) {
			int i = n < 2 * W ? n % W : n % 2 * (W - 1), j = n < 2 * W ? n / W * (H - 1) : (n - 2 * W) / 2;
			double h = ((i + 0.5) / W * 2 - 1) * HALF, v = (1 - (j + 0.5) / H * 2) * tall, ahead = cp + v * sp;
			wide = Math.max(wide, Math.abs(arco(h, ahead)));
			double e = arco(-sp + v * cp, Math.hypot(ahead, h));
			low = Math.min(low, e);
			high = Math.max(high, e);
		}
		if (sp > 0 && cp / sp <= tall) { // it looks straight down too: all round
			wide = Math.PI;
			low = -Math.PI / 2;
		}
		double pixel = 2 * HALF / W;
		largo = wide + pixel;
		basso = low - pixel;
		na = Math.clamp((int) Math.ceil(2 * largo / pixel), 8, COLUMNS);
		passoA = 2 * largo / na;
		ne = Math.clamp((int) Math.ceil((high + pixel - basso) / pixel), 8, ROWS);
		passoE = (high + pixel - basso) / ne;
		for (int j = 0, p = 0; j < H; j++) {
			double v = (1 - (j + 0.5) / H * 2) * tall, ahead = cp + v * sp, rise = -sp + v * cp;
			for (int i = 0; i < W; i++, p++) {
				double h = ((i + 0.5) / W * 2 - 1) * HALF;
				colonna[p] = (short) Math.clamp((int) ((arco(h, ahead) + largo) / passoA), 0, na - 1);
				riga[p] = (short) Math.clamp((int) ((arco(rise, Math.sqrt(ahead * ahead + h * h)) - basso) / passoE), 0, ne - 1);
			}
		}
		if (colori.length < na * ne) {
			colori = new int[na * ne];
			raggi = new float[na * ne];
		}
	}

	private static int mischia(int a, int b, double part) {
		int k = (int) (Math.clamp(part, 0, 1) * 256), rb = a & 0xFF00FF, g = a & 0xFF00;
		return 0xFF000000 | rb + (((b & 0xFF00FF) - rb) * k >> 8) & 0xFF00FF | g + (((b & 0xFF00) - g) * k >> 8) & 0xFF00;
	}

	private static int tinta(int rgb, double k) {
		int n = (int) (k * 256), red = Math.min(255, (rgb >> 16 & 255) * n >> 8), green = Math.min(255, (rgb >> 8 & 255) * n >> 8), blue = Math.min(255, (rgb & 255) * n >> 8);
		return 0xFF000000 | red << 16 | green << 8 | blue;
	}

	/** A tongue of fire, from the foot to the tip. */
	private static final int[] FIAMMA = {0xFFFFF4C8, 0xFFFFDC6E, 0xFFFFB02E, 0xFFFF8018, 0xFFE24E16, 0xFFB03412};
	/** Whether the flames keep still, for who asks for fewer effects. */
	boolean quieto;

	/**
	 * Makes the picture, in {@link #px}.
	 *
	 * @param yaw   where the camera looks, and how far down, in degrees as the game counts them
	 * @param term  whether by the warmth of things
	 * @param tempo the ticks, for what moves
	 */
	void guarda(double x, double y, double z, double yaw, double pitch, Rilievo.Finestra ground, Fuoco fire, List<Cosa> things, List<Sbuffo> smoke, boolean term, double tempo) {
		lente(pitch);
		ex = x;
		ey = y;
		ez = z;
		double sy = Math.sin(Math.toRadians(yaw)), cy = Math.cos(Math.toRadians(yaw)), sp = Math.sin(Math.toRadians(pitch)), cp = Math.cos(Math.toRadians(pitch));
		asse(f, -sy * cp, -sp, cy * cp);
		asse(r, -cy, 0, -sy);
		asse(u, -sy * sp, cp, cy * sp);
		for (int a = 0; a < na; a++) {
			raggio(a, sy, cy, ground, fire, term, tempo);
		}
		int sky = CALORE[9];
		for (int p = 0; p < px.length; p++) {
			int a = colonna[p], row = riga[p];
			if (row < pieno[a]) {
				px[p] = colori[a * ne + row];
				lontano[p] = raggi[a * ne + row];
			} else {
				double up = basso + row * passoE;
				px[p] = term ? sky : mischia(0xFFE6DEC8, 0xFF76AAD4, up * 1.9);
				lontano[p] = Float.MAX_VALUE;
			}
		}
		for (Cosa c : things) {
			cosa(c, term);
		}
		if (!term) {
			for (Sbuffo s : smoke) {
				sbuffo(s);
			}
		}
	}

	private static void asse(double[] out, double a, double b, double c) {
		out[0] = a;
		out[1] = b;
		out[2] = c;
	}

	/** One direction, from the drone out to where it sees no more. */
	private void raggio(int a, double sy, double cy, Rilievo.Finestra ground, Fuoco fire, boolean term, double tempo) {
		int beat = (int) (tempo / 9);
		double az = -largo + (a + 0.5) * passoA, s = Math.sin(az), c = Math.cos(az), dx = -sy * c - cy * s, dz = cy * c - sy * s;
		int full = 0, base = a * ne, lx = Integer.MIN_VALUE, lz = 0;
		double was = Double.NaN;
		for (double d = 0.4; d < FAR && full < ne; d += d < 120 ? 1 : d * 0.0085) {
			int bx = (int) Math.floor(ex + dx * d), bz = (int) Math.floor(ez + dz * d), k = ground.trova(bx, bz);
			if (k < 0) {
				continue;
			}
			Rilievo.Tessera t = ground.ora;
			double top = t.alto[k] / 10.0;
			byte what = t.cosa[k];
			int burns = what == Rilievo.CASA || what == Rilievo.STRADA || what == Rilievo.ACQUA ? Incendio.SANA : fire.di(bx, bz);
			int row = (int) ((arco(top - ey, d) - basso) / passoE);
			if (burns == Incendio.ACCESA) {
				double tongue = lingua(bx >> 1, bz >> 1, tempo);
				if (tongue > 0) {
					int tip = (int) ((arco(top + tongue - ey, d) - basso) / passoE), foot = Math.max(row, 0), shift = CityHash.at(bx >> 1, bz >> 1, 0x7E7) & 3;
					boolean over = bx >> 1 == lx && bz >> 1 == lz; // still the same tongue: one looks at it from above
					for (int last = Math.min(tip, ne - 1); full <= last; full++) {
						double up = (full - foot) / (double) Math.max(1, tip - foot);
						colori[base + full] = over ? term ? CALORE[250] : FIAMMA[1 + shift] : full < foot ? term ? CALORE[222] : 0xFF6A3218 : term ? CALORE[Math.clamp((int) (255 - 26 * up), 0, 255)] : FIAMMA[Math.clamp((int) (up * 5) + (shift & 1), 0, 5)];
						raggi[base + full] = (float) d;
					}
					lx = bx >> 1;
					lz = bz >> 1;
					was = top;
					continue;
				}
			}
			if (row < full) {
				was = top;
				continue;
			}
			boolean wall = top - was > 1.3;
			int colour = term ? CALORE[(int) (255 * caldo(what, burns, t.colore[k], bx, bz, beat, d))] : tinto(t.colore[k], burns, bx, bz, beat, wall ? what == Rilievo.VERDE ? 0.84 : 0.72 : 1, d);
			for (int last = Math.min(row, ne - 1); full <= last; full++) {
				colori[base + full] = colour;
				raggi[base + full] = (float) d;
			}
			was = top;
		}
		pieno[a] = full;
	}

	/** How high the tongue of a cell that burns is now, 0 for none: another one every couple of seconds, each at its own time. */
	private double lingua(int x, int z, double tempo) {
		int own = CityHash.at(x, z, 0x7E8), g = CityHash.at(x, z, (int) ((tempo + (own & 63)) / (quieto ? 160 : 46)));
		return (g & 7) < 3 ? 0 : (1.3 + (g >> 3 & 31) / 8.0) * (quieto ? 1 : 0.8 + 0.2 * Math.sin(tempo * 0.42 + (own >> 6 & 255)));
	}

	private static int tinto(int colour, int burns, int x, int z, int beat, double light, double d) {
		int out = colour;
		if (burns == Incendio.ACCESA) {
			out = mischia(colour, 0xFF52301C, 0.75);
		} else if (burns == Incendio.BRUCIATA) {
			int e = CityHash.at(x >> 1, z >> 1, 0x7E9);
			out = e % 100 < 4 && ((e >> 8) + beat / 3) % 3 != 0 ? 0xFFC8501E : mischia(colour, 0xFF231F1D, 0.86);
		} else if (burns == Incendio.BAGNATA) {
			out = mischia(colour, 0xFF4C463C, 0.5);
		}
		out = light == 1 ? out : tinta(out, light);
		return d < 60 ? out : mischia(out, HAZE, (1 - Math.exp(-(d - 60) / 2_300)) * 0.9);
	}

	/** How warm something is, 0 to 1, on an afternoon of August. */
	private static double caldo(byte what, int burns, int colour, int x, int z, int beat, double d) {
		double warm = switch (what) {
			case Rilievo.VERDE -> 0.17;
			case Rilievo.CASA -> 0.36;
			case Rilievo.STRADA -> 0.4;
			case Rilievo.ACQUA -> 0.06;
			default -> 0.28;
		};
		warm += ((colour >> 8 & 255) - 128) / 1_300.0;
		if (burns == Incendio.ACCESA) {
			warm = 0.8;
		} else if (burns == Incendio.BRUCIATA) {
			warm = 0.44 + (CityHash.at(x >> 1, z >> 1, 0x7E9) & 127) / 900.0;
		} else if (burns == Incendio.BAGNATA) {
			warm = 0.1;
		}
		return Math.clamp(warm + (CityHash.at(x, z, beat) & 15) / 1_100.0 - d * 0.00004, 0, 1);
	}

	/** Where a point of the world is in the last picture: {x, y, how far in front along the eye, how far on the level}; behind when the third is not positive. */
	double[] punto(double x, double y, double z) {
		double dx = x - ex, dy = y - ey, dz = z - ez, ahead = dx * f[0] + dy * f[1] + dz * f[2], near = Math.max(0.05, ahead);
		return new double[] {W / 2.0 + (dx * r[0] + dy * r[1] + dz * r[2]) / near / HALF * W / 2, H / 2.0 - (dx * u[0] + dy * u[1] + dz * u[2]) / near / HALF * W / 2, ahead, Math.sqrt(dx * dx + dz * dz)};
	}

	/** Whether nothing stands before a point of the last picture. */
	boolean visto(double[] p) {
		int i = (int) p[0], j = (int) p[1];
		return p[2] > 0 && i >= 0 && j >= 0 && i < W && j < H && lontano[j * W + i] > p[3] * 0.93 - 6;
	}

	private void cosa(Cosa c, boolean term) {
		double[] foot = punto(c.x, c.y, c.z);
		if (foot[2] < 1) {
			return;
		}
		double size = W / 2.0 / HALF / foot[2], wide = Math.max(1.2, c.largo * size), up = Math.max(1.2, Math.abs(foot[1] - punto(c.x, c.y + c.alto, c.z)[1]) + c.largo * size * 0.45 * Math.abs(f[1]));
		int colour = term ? CALORE[(int) (255 * Math.clamp(c.caldo, 0, 1))] : mischia(c.colore, HAZE, 1 - Math.exp(-foot[2] / 2_300));
		for (int j = (int) Math.max(0, foot[1] - up); j < Math.min(H, foot[1]); j++) {
			for (int i = (int) Math.max(0, foot[0] - wide / 2); i < Math.min(W, foot[0] + wide / 2); i++) {
				if (lontano[j * W + i] > foot[3] * 0.97 - 2.5) {
					px[j * W + i] = term || j < foot[1] - up * 0.45 ? colour : tinta(colour, 0.76);
				}
			}
		}
	}

	private void sbuffo(Sbuffo s) {
		double[] at = punto(s.x, s.y, s.z);
		// the nearer the more it thins out: within the smoke it is a veil, not a wall
		double denso = s.denso * Math.clamp((at[2] - s.raggio * 0.6) / s.raggio, 0, 1);
		if (at[2] < 2 || denso < 0.03) {
			return;
		}
		double size = s.raggio * W / 2 / HALF / at[2];
		if (size < 0.6 || at[0] + size < 0 || at[1] + size < 0 || at[0] - size > W || at[1] - size > H) {
			return;
		}
		// in little squares, like all the rest
		for (int j0 = Math.floorDiv((int) Math.max(0, at[1] - size), GRANA) * GRANA; j0 <= Math.min(H - 1, at[1] + size); j0 += GRANA) {
			double v = (j0 + GRANA / 2.0 - at[1]) / size;
			for (int i0 = Math.floorDiv((int) Math.max(0, at[0] - size), GRANA) * GRANA; i0 <= Math.min(W - 1, at[0] + size); i0 += GRANA) {
				double h = (i0 + GRANA / 2.0 - at[0]) / size, q = 1 - h * h - v * v;
				if (q <= 0.04) {
					continue;
				}
				int grey = Math.clamp((int) (s.grigio * (1.08 - 0.26 * v)), 0, 255), colour = grey << 16 | (int) (grey * 0.975) << 8 | (int) (grey * 0.93);
				double thick = denso * q * Math.sqrt(q) * (0.82 + (CityHash.at(i0 - (int) at[0], j0 - (int) at[1], s.grigio) & 63) / 170.0);
				if (thick < 0.02) {
					continue;
				}
				for (int j = j0; j < Math.min(H, j0 + GRANA); j++) {
					for (int i = i0; i < Math.min(W, i0 + GRANA); i++) {
						if (lontano[j * W + i] > at[3] - s.raggio * 0.6) {
							px[j * W + i] = mischia(px[j * W + i], colour, thick);
						}
					}
				}
			}
		}
	}
}
