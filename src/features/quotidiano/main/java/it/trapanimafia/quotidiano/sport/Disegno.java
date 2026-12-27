package it.trapanimafia.quotidiano.sport;

import java.util.ArrayList;
import java.util.List;

/**
 * What there is to see on a pitch (phase 32 [NC3-101]): the lines of each sport as the rules have them, and what stands there, in the measures of the pitch. The screens draw it from here; the server puts no block. Pure.
 */
public final class Disegno {
	/** A straight piece of a line, and how wide it is. */
	public record Riga(double u0, double v0, double u1, double v1, double larga) {
	}

	/** Something that stands there: which model, where its middle is, towards which way of the pitch it looks (in degrees from along it), how much larger than drawn, how high its foot is. */
	public record Pezzo(String cosa, double u, double v, double verso, double scala, double alto) {
	}

	/** From the end line to under the middle of the ring; how far the pole is behind it. */
	public static final double FONDO = 1.575;

	private Disegno() {
	}

	/** Half the length and half the width between the lines on a pitch of that size, or null when it is too small for the sport. */
	public static double[] misure(Sport s, double mezzo, double largo) {
		double u, v;
		switch (s) {
			case BASKET -> {
				u = Math.min(14, mezzo - 0.3);
				v = Math.min(7.5, largo - 0.3);
			}
			case TENNIS -> {
				u = Math.min(11.885, mezzo - 0.2);
				v = Math.min(5.485, largo - 0.2);
			}
			case PADEL -> {
				u = Math.min(10, mezzo);
				v = Math.min(5, largo);
			}
			case VOLLEY -> {
				u = Math.min(9, mezzo - 0.3);
				v = Math.min(4.5, largo - 0.3);
			}
			case BEACH -> {
				u = Math.min(8, mezzo);
				v = Math.min(4, largo);
			}
			case CALCIO -> {
				u = Math.min(20, mezzo - 1.2);
				v = Math.min(10.5, largo - 1);
			}
			default -> {
				u = Math.min(13, mezzo - 0.2);
				v = Math.min(2, largo - 0.1);
			}
		}
		return u < s.mezzo || v < s.largo ? null : new double[] {u, v};
	}

	/** A piece of a circle, from an angle to another in degrees, as short straight pieces. */
	private static void arco(List<Riga> out, double u, double v, double r, double from, double to, double wide) {
		int n = (int) Math.max(4, Math.ceil(Math.abs(to - from) / 360 * Math.PI * 2 * r / 0.7));
		for (int k = 0; k < n; k++) {
			double a = Math.toRadians(from + (to - from) * k / n), b = Math.toRadians(from + (to - from) * (k + 1) / n);
			out.add(new Riga(u + r * Math.cos(a), v + r * Math.sin(a), u + r * Math.cos(b), v + r * Math.sin(b), wide));
		}
	}

	private static void riquadro(List<Riga> out, double u0, double v0, double u1, double v1, double wide) {
		out.add(new Riga(u0, v0, u1, v0, wide));
		out.add(new Riga(u0, v1, u1, v1, wide));
		out.add(new Riga(u0, v0, u0, v1, wide));
		out.add(new Riga(u1, v0, u1, v1, wide));
	}

	/** The lines between {@code u} and {@code v}. */
	public static List<Riga> righe(Sport s, double u, double v) {
		List<Riga> out = new ArrayList<>();
		switch (s) {
			case BASKET -> {
				double w = 0.09, arc = Math.min(6.75, Math.min(v * 0.96, u - FONDO - 1.4));
				riquadro(out, -u, -v, u, v, w);
				out.add(new Riga(0, -v, 0, v, w));
				arco(out, 0, 0, 1.8, 0, 360, w);
				for (int side : new int[] {-1, 1}) {
					double ring = side * (u - FONDO), key = Math.min(2.45, v * 0.4), free = side * (u - 5.8);
					riquadro(out, side * u, -key, free, key, w);
					arco(out, free, 0, 1.8, side < 0 ? -90 : 90, side < 0 ? 90 : 270, w);
					arco(out, ring, 0, arc, side < 0 ? -78 : 102, side < 0 ? 78 : 258, w);
					for (int k : new int[] {-1, 1}) { // where the arc meets the end, straight
						double edge = arc * Math.sin(Math.toRadians(78)), from = ring - side * arc * Math.cos(Math.toRadians(78));
						out.add(new Riga(side * u, k * edge, from, k * edge, w));
					}
				}
			}
			case TENNIS -> {
				double w = 0.08, single = Math.min(4.115, v - 0.6), serve = Math.min(6.4, u * 0.54);
				riquadro(out, -u, -v, u, v, w);
				out.add(new Riga(-u, -single, u, -single, w));
				out.add(new Riga(-u, single, u, single, w));
				out.add(new Riga(-serve, -single, -serve, single, w));
				out.add(new Riga(serve, -single, serve, single, w));
				out.add(new Riga(-serve, 0, serve, 0, w));
				for (int side : new int[] {-1, 1}) {
					out.add(new Riga(side * u, 0, side * (u - 0.3), 0, w));
				}
			}
			case PADEL -> {
				double w = 0.07, serve = u * 0.695;
				out.add(new Riga(-serve, -v, -serve, v, w));
				out.add(new Riga(serve, -v, serve, v, w));
				out.add(new Riga(-serve, 0, serve, 0, w));
			}
			case VOLLEY, BEACH -> {
				double w = s == Sport.BEACH ? 0.06 : 0.07;
				riquadro(out, -u, -v, u, v, w);
				if (s == Sport.VOLLEY) {
					out.add(new Riga(0, -v, 0, v, w));
					for (int side : new int[] {-1, 1}) {
						out.add(new Riga(side * u / 3, -v, side * u / 3, v, w));
					}
				}
			}
			case CALCIO -> {
				double w = 0.1, area = Math.min(6, u * 0.3);
				riquadro(out, -u, -v, u, v, w);
				out.add(new Riga(0, -v, 0, v, w));
				arco(out, 0, 0, Math.min(3, v * 0.4), 0, 360, w);
				for (int side : new int[] {-1, 1}) {
					arco(out, side * u, 0, area, side < 0 ? -90 : 90, side < 0 ? 90 : 270, w);
				}
			}
			default -> {
				for (int side : new int[] {-1, 1}) {
					out.add(new Riga(side * (u - 4), -v, side * (u - 4), v, 0.05));
				}
			}
		}
		return out;
	}

	/** What stands on it. {@code reteGia}: the net is there already, as on the beach. */
	public static List<Pezzo> pezzi(Sport s, double u, double v, boolean reteGia) {
		List<Pezzo> out = new ArrayList<>();
		switch (s) {
			case BASKET -> {
				for (int side : new int[] {-1, 1}) {
					out.add(new Pezzo("gioco_canestro", side * (u - FONDO), 0, side < 0 ? 0 : 180, 2, 0));
				}
			}
			case TENNIS, PADEL -> {
				double wide = s == Sport.TENNIS ? v + 0.9 : v;
				rete(out, "gioco_rete_tennis", wide, 1);
				for (int side : new int[] {-1, 1}) {
					out.add(new Pezzo("gioco_palo_rete", 0, side * wide, side < 0 ? 180 : 0, 1, 0));
				}
				if (s == Sport.PADEL) {
					int across = (int) Math.round(v), along = (int) Math.round(u);
					for (int side : new int[] {-1, 1}) {
						for (int k = 0; k < across; k++) { // the two ends, all glass
							out.add(new Pezzo("gioco_vetro_padel", side * u, -v + (k + 0.5) * 2 * v / across, 0, 2 * (v / across), 0));
						}
						for (int end : new int[] {-1, 1}) { // and four metres of each side from the corners
							for (int k = 0; k < Math.min(2, along / 2); k++) {
								out.add(new Pezzo("gioco_vetro_padel", end * (u - 1 - 2 * k), side * v, 90, 2, 0));
							}
						}
					}
				}
			}
			case VOLLEY, BEACH -> {
				if (!reteGia) {
					rete(out, "gioco_rete_volley", v + 0.5, 2);
					for (int side : new int[] {-1, 1}) {
						out.add(new Pezzo("gioco_palo_volley", 0, side * (v + 0.55), 0, 2, 0));
					}
				}
			}
			case CALCIO -> {
				for (int side : new int[] {-1, 1}) {
					out.add(new Pezzo("gioco_porta", side * u, 0, side < 0 ? 0 : 180, 2, 0));
				}
			}
			default -> {
				int n = (int) Math.ceil(2 * u), m = (int) Math.max(1, Math.round(2 * v));
				for (int side : new int[] {-1, 1}) {
					for (int k = 0; k < n; k++) {
						out.add(new Pezzo("gioco_sponda_bocce", -u + (k + 0.5) * 2 * u / n, side * v, side < 0 ? 90 : 270, 2 * u / n, 0));
					}
					for (int k = 0; k < m; k++) {
						out.add(new Pezzo("gioco_sponda_bocce", side * u, -v + (k + 0.5) * 2 * v / m, side < 0 ? 0 : 180, 2 * v / m, 0));
					}
				}
			}
		}
		return out;
	}

	/** The net across the middle, a metre at a time. */
	private static void rete(List<Pezzo> out, String piece, double wide, double scale) {
		int n = (int) Math.ceil(2 * wide);
		for (int k = 0; k < n; k++) {
			out.add(new Pezzo(piece, 0, -wide + (k + 0.5) * 2 * wide / n, 0, scale, 0));
		}
	}
}
