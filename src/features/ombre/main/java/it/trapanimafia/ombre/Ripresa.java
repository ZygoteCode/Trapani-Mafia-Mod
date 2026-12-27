package it.trapanimafia.ombre;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import it.trapanimafia.realestate.compra.Disegno.Forma;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * The shot of a film (phase 30 [DD-6]): somebody sits down in a corner, as a dark shape; the head bows, a hand goes up before the face or out of the frame; then it is black. That is all there is of it: no thing in a hand, nothing one could
 * do again. The poses have names, and {@link #POSE} is all the names there are. Where the shapes stand comes from {@code modulo/riprese.json}. Pure.
 */
final class Ripresa {
	/** All that somebody may be seen to do. */
	static final Set<String> POSE = Set.of("seduto", "china_il_capo", "mano_sul_viso", "si_volta", "si_stringe", "fuori_campo");
	/** The frame, in tenths of the measure one thinks in: a hundred and eighty by a hundred and one. */
	static final int LARGO = 1_800, ALTO = 1_010;
	/** How long it is, in ticks, cut and all: at the level of a film, at that of a longer one. */
	static final int CORTA = 40, LUNGA = 80;

	/**
	 * A moment of it: at which part of the shot, what one is doing, how far the back leans and the head bows, in degrees; where the hand is from the shoulder, in the measure of the frame; how near the camera is.
	 */
	record Posa(double t, String nome, double busto, double capo, double mx, double my, double vicino) {
	}

	record Scena(String id, String luogo, double x, double y, double grande, boolean spalle, double taglio, List<Posa> pose) {
		/** How it is at a part of the shot, between one moment and the next. */
		Posa a(double t) {
			Posa before = pose.getFirst();
			for (Posa p : pose) {
				if (p.t >= t) {
					double k = p.t == before.t ? 1 : Effetto.liscio((t - before.t) / (p.t - before.t));
					return new Posa(t, k < 0.5 ? before.nome : p.nome, mezzo(before.busto, p.busto, k), mezzo(before.capo, p.capo, k), mezzo(before.mx, p.mx, k), mezzo(before.my, p.my, k), mezzo(before.vicino, p.vicino, k));
				}
				before = p;
			}
			return before;
		}

		/** How black it is at a part of the shot: nothing, then all of it at once, and it opens slowly at the end. */
		double nero(double t) {
			return t < taglio ? Effetto.liscio((0.08 - t) / 0.08) : t < 0.9 ? 1 : 1 - Effetto.liscio((t - 0.9) / 0.1);
		}
	}

	private static double mezzo(double a, double b, double k) {
		return a + (b - a) * k;
	}

	private static List<Scena> tutte;

	private Ripresa() {
	}

	static synchronized List<Scena> tutte() {
		if (tutte == null) {
			JsonObject file = Dati.cerca("modulo/riprese");
			tutte = file == null ? List.of() : leggi(file);
		}
		return tutte;
	}

	static List<Scena> leggi(JsonObject file) {
		List<Scena> out = new ArrayList<>();
		for (JsonElement e : file.getAsJsonArray("riprese")) {
			JsonObject o = e.getAsJsonObject();
			List<Posa> moments = new ArrayList<>();
			for (JsonElement m : o.getAsJsonArray("pose")) {
				JsonObject p = m.getAsJsonObject();
				String name = p.get("posa").getAsString();
				if (!POSE.contains(name)) {
					throw new IllegalArgumentException("nobody is seen to do this: " + name);
				}
				moments.add(new Posa(p.get("t").getAsDouble(), name, p.get("busto").getAsDouble(), p.get("capo").getAsDouble(), p.get("mano").getAsJsonArray().get(0).getAsDouble(), p.get("mano").getAsJsonArray().get(1).getAsDouble(),
						p.get("vicino").getAsDouble()));
			}
			out.add(new Scena(o.get("id").getAsString(), o.get("luogo").getAsString(), o.get("x").getAsDouble(), o.get("y").getAsDouble(), o.get("grande").getAsDouble(), o.get("spalle").getAsBoolean(), o.get("taglio").getAsDouble(), List.copyOf(moments)));
		}
		return List.copyOf(out);
	}

	// ------------------------------------------------------------------ drawing it

	private static final int BUIO = 0xFF07090D;

	/** Where the light of a place comes from, and its colour. */
	private record Luce(double x, double y, int colore) {
	}

	/** Puts shapes in the frame as the camera sees them: nearer, and always about the one who sits there. */
	private static final class Penna {
		final List<Forma> out = new ArrayList<>();
		final double near, cx, cy;

		Penna(double near, double cx, double cy) {
			this.near = near;
			this.cx = cx;
			this.cy = cy;
		}

		Penna forma(int argb, double... xy) {
			int[] p = new int[xy.length];
			for (int k = 0; k < xy.length; k += 2) {
				p[k] = (int) Math.round(((xy[k] - cx) * near + cx) * 10);
				p[k + 1] = (int) Math.round(((xy[k + 1] - cy) * near + cy) * 10);
			}
			out.add(new Forma('P', argb, p, ""));
			return this;
		}

		Penna riquadro(int argb, double x0, double y0, double x1, double y1) {
			return forma(argb, x0, y0, x1, y0, x1, y1, x0, y1);
		}

		/** A round thing, turned by some degrees. */
		Penna tondo(int argb, double x, double y, double rx, double ry, double turn) {
			double[] p = new double[32];
			double c = Math.cos(Math.toRadians(turn)), s = Math.sin(Math.toRadians(turn));
			for (int k = 0; k < 16; k++) {
				double a = Math.PI * k / 8, u = Math.cos(a) * rx, v = Math.sin(a) * ry;
				p[2 * k] = x + u * c - v * s;
				p[2 * k + 1] = y + u * s + v * c;
			}
			return forma(argb, p);
		}

		/** A shape that goes softly through some points, all round. */
		Penna curva(int argb, double... xy) {
			int n = xy.length / 2, steps = 5;
			double[] p = new double[n * steps * 2];
			for (int k = 0; k < n; k++) {
				for (int c = 0; c < 2; c++) {
					double a = xy[2 * ((k + n - 1) % n) + c], b = xy[2 * k + c], d = xy[2 * ((k + 1) % n) + c], e = xy[2 * ((k + 2) % n) + c];
					for (int j = 0; j < steps; j++) {
						double t = j / (double) steps;
						p[2 * (k * steps + j) + c] = 0.5 * (2 * b + (d - a) * t + (2 * a - 5 * b + 4 * d - e) * t * t + (3 * b - a - 3 * d + e) * t * t * t);
					}
				}
			}
			return forma(argb, p);
		}

		/** The same shape twice: the light on its edge, from where the light comes, and the dark over it. */
		Penna ombra(Luce l, double g, double... xy) {
			double[] lit = xy.clone();
			for (int k = 0; k < xy.length; k += 2) {
				lit[k] += l.x * g;
				lit[k + 1] += l.y * g;
			}
			return curva(l.colore, lit).curva(BUIO, xy);
		}

		/** A limb from a point to another, thicker at one end than at the other. */
		Penna arto(int argb, double ax, double ay, double bx, double by, double wa, double wb) {
			double dx = bx - ax, dy = by - ay, n = Math.max(1e-6, Math.hypot(dx, dy)), ux = -dy / n, uy = dx / n;
			forma(argb, ax + ux * wa, ay + uy * wa, bx + ux * wb, by + uy * wb, bx - ux * wb, by - uy * wb, ax - ux * wa, ay - uy * wa);
			return tondo(argb, ax, ay, wa, wa, 0).tondo(argb, bx, by, wb, wb, 0);
		}
	}

	/** The frame at a part of the shot. */
	static List<Forma> quadro(Scena s, double t) {
		Posa q = s.a(Math.min(t, s.taglio));
		Penna p = new Penna(q.vicino, s.x, s.y - 22 * s.grande);
		Luce l = switch (s.luogo) {
			case "scala" -> new Luce(-0.9, -0.5, 0xFF6F8AA4);
			case "panchina" -> new Luce(-0.8, -0.6, 0xFF6C82A6);
			default -> new Luce(0.8, -0.7, 0xFF8F6A42);
		};
		luogo(p, s.luogo, t);
		if (s.spalle) {
			diSpalle(p, s, q, l);
		} else {
			diLato(p, s, q, l);
		}
		davanti(p, s.luogo);
		return p.out;
	}

	private static void luogo(Penna p, String where, double t) {
		boolean rings = t * 7 % 2 < 1.25; // a telephone on the ground, that somebody is calling: its light comes and goes slowly
		switch (where) {
			case "scala" -> {
				p.riquadro(0xFF141A24, -40, -40, 220, 140).riquadro(0xFF1C2532, -40, -40, 220, 62);
				for (int k = 0; k < 7; k++) { // courses of the wall
					p.riquadro(0xFF192130, -40, 4 + 9 * k, 220, 4.7 + 9 * k);
				}
				p.forma(0xFF2B3A4E, 14, 5, 40, 5, 40, 37, 14, 37).forma(0xFF7D95AC, 16, 7, 26, 7, 26, 20, 16, 20).forma(0xFF7D95AC, 28, 7, 38, 7, 38, 20, 28, 20).forma(0xFF6F879E, 16, 22, 26, 22, 26, 35, 16, 35).forma(0xFF6F879E, 28, 22, 38, 22, 38, 35, 28, 35);
				p.forma(0x26A9C0D6, 16, 7, 38, 7, 146, 101, 84, 101).forma(0x1CA9C0D6, 26, 7, 28, 7, 116, 101, 108, 101); // the light it throws
				p.riquadro(0xFF10161F, 134, 20, 164, 38); // the letter boxes of the house, one of them open
				for (int k = 0; k < 6; k++) {
					p.riquadro(k == 4 ? 0xFF0B0F15 : 0xFF2A3546, 135.5 + 9.5 * (k % 3), 21.5 + 8.5 * (k / 3), 143.5 + 9.5 * (k % 3), 28.5 + 8.5 * (k / 3)).riquadro(0xFF141B26, 137 + 9.5 * (k % 3), 23 + 8.5 * (k / 3), 142 + 9.5 * (k % 3), 23.8 + 8.5 * (k / 3));
				}
				p.riquadro(0xFF1A222E, -40, 84, 240, 150).riquadro(0xFF2B3647, -40, 84, 240, 85);
				for (int k = 1; k < 6; k++) { // the flight, that goes up to the left
					double x = 134 - 26 * k, y = 84 - 7.2 * k;
					p.riquadro(k % 2 == 0 ? 0xFF222C3A : 0xFF263142, -60, y, x, 84).riquadro(0xFF43536A, -60, y, x + 1, y + 1.2).riquadro(0xFF161D28, -60, y + 1.2, x + 1, y + 2);
				}
				telefono(p, 134, 83.4, rings);
			}
			case "panchina" -> {
				int[] sky = {0xFF0E1526, 0xFF111A2E, 0xFF152036, 0xFF1A2740, 0xFF20304A, 0xFF263854};
				for (int k = 0; k < sky.length; k++) {
					p.riquadro(sky[k], -40, k == 0 ? -40 : 9 * k, 220, 9 * (k + 1) + 5);
				}
				for (int k = 0; k < 15; k++) { // stars
					double x = (k * 47 + 13) % 176, y = 12 + k * 31 % 30;
					p.riquadro(k % 4 == 0 ? 0xFFA9B6CC : 0xFF5E6C86, x, y, x + 0.7, y + 0.7);
				}
				p.tondo(0xFFE9E4CC, 40, 24, 5.6, 5.6, 0).tondo(0xFF152036, 42.6, 22.6, 4.9, 4.9, 0);
				p.curva(0xFF0F1828, -30, 60, -8, 56, 4, 50.4, 16, 47.8, 24, 51, 34, 54.6, 48, 55.4, 56, 60).curva(0xFF101A2A, 108, 60, 118, 54, 128, 50, 137, 45.6, 146, 49, 158, 53.6, 176, 55, 196, 60); // the islands, across the water
				p.riquadro(0xFF16243A, -40, 57, 220, 82);
				for (int k = 0; k < 9; k++) { // the light on the water
					double w = 5 + k * 0.9, off = k % 3 * 1.6 - 1.6;
					p.riquadro(k % 2 == 0 ? 0xFF7E8EA2 : 0xFF54657E, 40 - w + off, 58 + 2.4 * k, 40 + w + off, 58.7 + 2.4 * k);
				}
				for (int k = 0; k < 14; k++) {
					double x = (k * 61 + 20) % 190 - 8, y = 60 + k * 7 % 20;
					p.riquadro(0xFF1E2E47, x, y, x + 11, y + 0.7);
				}
				p.riquadro(0xFFC23A34, 160, 55.4, 161, 57).riquadro(0xFF0D1420, 159.6, 57, 161.4, 60); // a light at the mouth of the port
				p.riquadro(0xFF20262E, -40, 80, 220, 150).riquadro(0xFF343D49, -40, 80, 220, 82).riquadro(0xFF191E25, -40, 82, 220, 83);
				p.riquadro(0xFF0C1016, 168, 8, 169.6, 84).riquadro(0xFF0C1016, 156, 8, 169.6, 9.2).forma(0xFF0C1016, 152, 11.4, 160, 11.4, 158, 8.6, 154, 8.6); // a street lamp that does not work
			}
			default -> {
				p.riquadro(0xFF1B1A22, -40, -40, 220, 140).riquadro(0xFF242231, -40, -40, 220, 66).riquadro(0xFF1F1D2A, -40, 66, 220, 70);
				for (int k = 0; k < 7; k++) { // the light of the street through a shutter
					p.forma(0x40E0A860, 104 + 3 * k, 8 + 6.4 * k, 158 + 3 * k, 4 + 6.4 * k, 158 + 3 * k, 6.8 + 6.4 * k, 104 + 3 * k, 10.8 + 6.4 * k);
				}
				p.riquadro(0xFF2F2C3E, 30, 14, 52, 42).riquadro(0xFF3E3A50, 31.4, 15.4, 50.6, 40.6).tondo(0xFF2F2C3E, 41, 25, 5.4, 5.4, 0).forma(0xFF2F2C3E, 33, 40.6, 37, 33, 45, 33, 49, 40.6); // a poster on the wall
				p.riquadro(0xFF14131A, -40, 84, 220, 150).riquadro(0xFF2E2A38, -40, 84, 220, 85.2);
				p.riquadro(0xFF211F2B, 14, 58, 150, 84).riquadro(0xFF302D3E, 14, 58, 150, 62).curva(0xFF3D394E, 14, 60, 16, 54, 60, 52.6, 110, 54, 148, 53, 151, 60, 110, 63, 50, 62).curva(0xFF4B4660, 18, 55, 22, 50, 34, 48.6, 46, 50.4, 47, 55, 32, 57); // the bed one leans on, unmade
				p.curva(0xFF343044, 112, 56, 124, 54, 138, 55, 143, 64, 139, 76, 131, 71, 122, 75, 116, 66); // a sheet that hangs down
				p.riquadro(0xFF191722, 156, 60, 176, 84).riquadro(0xFF26232F, 155, 58.6, 177, 60.4).riquadro(0xFF100F15, 164.6, 70, 167.4, 71).forma(0xFF26232F, 161, 48, 171, 48, 173.4, 55, 158.6, 55).riquadro(0xFF26232F, 165.4, 55, 166.6, 58.6); // a table with a lamp that is off
				telefono(p, 121, 84.6, rings);
			}
		}
	}

	private static void telefono(Penna p, double x, double y, boolean rings) {
		if (rings) {
			p.forma(0x14BFE4FF, x - 1, y, x + 9, y, x + 20, y - 26, x - 12, y - 26).forma(0x1CBFE4FF, x, y, x + 8, y, x + 13, y - 13, x - 5, y - 13);
		}
		p.forma(0xFF0B0D12, x - 0.6, y + 1.3, x + 8.6, y + 1.3, x + 8, y - 0.3, x, y - 0.3).forma(rings ? 0xFFCFEBFF : 0xFF2B3340, x + 0.4, y + 0.6, x + 7.8, y + 0.6, x + 7.4, y - 0.1, x + 0.7, y - 0.1);
	}

	/** What stands between the camera and whoever sits there. */
	private static void davanti(Penna p, String where) {
		if (where.equals("scala")) {
			for (int k = 0; k < 6; k++) { // the railing, along the flight
				double x = 72 - 20 * k, y = 47 - 5.6 * k;
				p.riquadro(0xFF0A0E14, x, y, x + 1.6, 150);
			}
			p.forma(0xFF0A0E14, 78, 44.6, 78, 48.4, -44, 14.2, -44, 10.4).tondo(0xFF0A0E14, 78, 46.4, 2.8, 2.8, 0).riquadro(0xFF0A0E14, 76.6, 46, 79.4, 150);
		} else if (where.equals("panchina")) {
			p.riquadro(0xFF3E4C62, 50, 69.2, 150, 70).riquadro(0xFF0C1016, 50, 70, 150, 73.4).riquadro(0xFF2C384A, 50, 76.2, 150, 77).riquadro(0xFF0C1016, 50, 77, 150, 80.4).riquadro(0xFF0C1016, 57, 70, 60, 101).riquadro(0xFF0C1016, 140, 70, 143, 101).riquadro(0xFF0C1016, 52, 88, 148, 90);
		}
	}

	/** From behind: a hood that goes down between two shoulders. */
	private static void diSpalle(Penna p, Scena s, Posa q, Luce l) {
		double g = s.grande, tilt = q.busto * 0.22 * g, bow = q.capo * 0.13 * g, x = s.x, y = s.y - 24 * g;
		double sh = Math.min(3, q.capo * 0.06) * g; // the shoulders come up as the head goes down
		p.ombra(l, g, x - 14 * g, y + 34 * g, x - 16.4 * g, y + 20 * g, x - 15.6 * g + tilt, y + 9 * g - sh, x - 11 * g + tilt, y + 2.6 * g - sh, x - 4 * g + tilt, y - 0.4 * g - sh * 0.4, x + 4 * g + tilt, y - 0.4 * g - sh * 0.4, x + 11 * g + tilt, y + 2.6 * g - sh * 1.3, x + 15.8 * g + tilt, y + 9 * g - sh * 1.3,
				x + (16.8 + q.mx * 0.12) * g, y + 20 * g, x + 14 * g, y + 34 * g);
		double hx = x + tilt * 1.3, hy = y - 8 * g + bow;
		p.ombra(l, g, hx - 7.4 * g, hy + 9 * g, hx - 8.4 * g, hy + 2 * g, hx - 7 * g, hy - 5.4 * g, hx - 2.4 * g, hy - 9.2 * g, hx + 2.4 * g, hy - 9.2 * g, hx + 7 * g, hy - 5.4 * g, hx + 8.4 * g, hy + 2 * g, hx + 7.4 * g, hy + 9 * g, hx, hy + 12 * g);
		p.curva(0xFF141B26, hx - 0.5 * g, hy - 8 * g, hx + 0.5 * g, hy - 8 * g, hx + 0.7 * g, hy + 2 * g, hx + 0.2 * g, hy + 9 * g, hx - 0.4 * g, hy + 2 * g); // the seam of the hood, the folds of the cloth
		p.curva(0xFF131A25, x - 11 * g + tilt, y + 9 * g, x - 9.8 * g + tilt, y + 9.6 * g, x - 10.8 * g, y + 22 * g, x - 12 * g, y + 30 * g, x - 12 * g, y + 20 * g).curva(0xFF131A25, x + 11 * g + tilt, y + 9 * g, x + 9.8 * g + tilt, y + 9.6 * g, x + 10.8 * g, y + 22 * g, x + 12 * g, y + 30 * g, x + 12 * g, y + 20 * g);
	}

	/** From the side: a back that bends, a hood, the knees drawn up; the arm. */
	private static void diLato(Penna p, Scena s, Posa q, Luce l) {
		double g = s.grande, hx = s.x, hy = s.y, lean = Math.toRadians(q.busto), bow = lean + Math.toRadians(q.capo), bend = 1 + q.busto / 24.0;
		double ux = Math.sin(lean) * g, uy = -Math.cos(lean) * g, fx = Math.cos(lean) * g, fy = Math.sin(lean) * g; // up along the back, and forward
		double nx = hx + ux * 26 + fx * 0.5, ny = hy + uy * 26 + fy * 0.5, wx = Math.sin(bow) * g, wy = -Math.cos(bow) * g, vx = Math.cos(bow) * g, vy = Math.sin(bow) * g; // the neck; up and forward for the head
		double kx = hx + 18 * g, ky = hy - 12 * g;
		// the leg that is farther, a little ahead of the other and lighter
		p.curva(0xFF10151E, hx + 2 * g, hy - 3 * g, kx + 1 * g, ky - 6 * g, kx + 9 * g, ky - 3.6 * g, kx + 8 * g, ky + 8 * g, kx + 8.6 * g, hy + 9 * g, kx + 3 * g, hy + 9 * g, kx + 1 * g, ky + 10 * g, hx + 6 * g, hy + 5 * g).curva(0xFF10151E, kx + 3 * g, hy + 8 * g, kx + 9 * g, hy + 7.6 * g, kx + 16 * g, hy + 10.6 * g, kx + 16 * g, hy + 12.6 * g, kx + 3 * g, hy + 12.6 * g);
		// the back and the hood, in one
		p.ombra(l, g, hx - 7.6 * g, hy + 6 * g, hx + ux * 3 - fx * 9.6, hy + uy * 3 - fy * 9.6, hx + ux * 13 - fx * (8.4 + 1.8 * bend), hy + uy * 13 - fy * (8.4 + 1.8 * bend), hx + ux * 21 - fx * 7.6, hy + uy * 21 - fy * 7.6, nx - fx * 4.6, ny - fy * 4.6,
				hx + ux * 24 + fx * 5, hy + uy * 24 + fy * 5, hx + ux * 17 + fx * 7.4, hy + uy * 17 + fy * 7.4, hx + ux * 7 + fx * 8, hy + uy * 7 + fy * 8, hx + 7 * g, hy + 5 * g);
		p.ombra(l, g, nx - vx * 5 - wx * 2, ny - vy * 5 - wy * 2, nx + wx * 5 - vx * 7.6, ny + wy * 5 - vy * 7.6, nx + wx * 12 - vx * 7, ny + wy * 12 - vy * 7, nx + wx * 17 - vx * 2.6, ny + wy * 17 - vy * 2.6, nx + wx * 16.6 + vx * 3, ny + wy * 16.6 + vy * 3, nx + wx * 12 + vx * 6.6, ny + wy * 12 + vy * 6.6,
				nx + wx * 4 + vx * 6, ny + wy * 4 + vy * 6, nx - wx * 1 + vx * 4.4, ny - wy * 1 + vy * 4.4);
		p.forma(BUIO, nx + wx * 11 + vx * 5, ny + wy * 11 + vy * 5, nx + wx * 8.2 + vx * 8.6, ny + wy * 8.2 + vy * 8.6, nx + wx * 7 + vx * 7.4, ny + wy * 7 + vy * 7.4, nx + wx * 3 + vx * 7.4, ny + wy * 3 + vy * 7.4, nx + wx * 2.4 + vx * 4, ny + wy * 2.4 + vy * 4); // a nose and a chin out of the hood
		p.curva(0xFF141B26, nx + wx * 15 + vx * 2, ny + wy * 15 + vy * 2, nx + wx * 14.6 + vx * 3, ny + wy * 14.6 + vy * 3, nx + wx * 6 + vx * 3.4, ny + wy * 6 + vy * 3.4, nx + wx * 1 + vx * 1.6, ny + wy * 1 + vy * 1.6, nx + wx * 6 + vx * 2.4, ny + wy * 6 + vy * 2.4); // the edge of the hood
		// the leg that is nearer, its shoe
		p.ombra(l, g * 0.8, hx - 6 * g, hy + 7 * g, hx - 6.6 * g, hy + 1 * g, hx + 4 * g, hy - 7 * g, kx - 5 * g, ky - 4.4 * g, kx + 0.6 * g, ky - 3.4 * g, kx + 2.6 * g, ky + 3 * g, kx + 1.4 * g, ky + 14 * g, kx + 1.4 * g, hy + 9.6 * g, kx - 5 * g, hy + 9.6 * g, kx - 6 * g, ky + 13 * g, kx - 5.4 * g, ky + 7 * g, hx + 4 * g, hy + 7 * g);
		p.curva(BUIO, kx - 5.4 * g, hy + 8.4 * g, kx + 1.4 * g, hy + 8 * g, kx + 9 * g, hy + 10.6 * g, kx + 9.4 * g, hy + 12.6 * g, kx - 5.4 * g, hy + 12.6 * g).forma(0xFF2A3340, kx - 5.4 * g, hy + 12.2 * g, kx + 9.4 * g, hy + 12.2 * g, kx + 9.4 * g, hy + 13 * g, kx - 5.4 * g, hy + 13 * g);
		braccio(p, hx + ux * 20 + fx * 0.6, hy + uy * 20 + fy * 0.6, hx + ux * 20 + q.mx * g, hy + uy * 20 + q.my * g, 13.4 * g, g, l);
	}

	/** An arm of two pieces of the same length from a shoulder to where the hand is; the hand is shut and has nothing in it. */
	private static void braccio(Penna p, double sx, double sy, double hx, double hy, double piece, double g, Luce l) {
		double dx = hx - sx, dy = hy - sy, far = Math.max(1e-6, Math.hypot(dx, dy)), d = Math.min(far, piece * 1.96), ux = dx / far, uy = dy / far, out = Math.sqrt(Math.max(0, piece * piece - d * d / 4));
		double ex = sx + ux * d / 2 - uy * out, ey = sy + uy * d / 2 + ux * out, wx = sx + ux * d, wy = sy + uy * d;
		p.arto(l.colore, sx + l.x * 0.7 * g, sy + l.y * 0.7 * g, ex + l.x * 0.7 * g, ey + l.y * 0.7 * g, 4 * g, 3.5 * g).arto(l.colore, ex + l.x * 0.7 * g, ey + l.y * 0.7 * g, wx + l.x * 0.7 * g, wy + l.y * 0.7 * g, 3.5 * g, 2.7 * g);
		p.arto(BUIO, sx, sy, ex, ey, 4.2 * g, 3.6 * g).arto(BUIO, ex, ey, wx, wy, 3.6 * g, 2.7 * g);
		double tx = (wx - ex) / piece, ty = (wy - ey) / piece;
		p.tondo(BUIO, wx + tx * 2.6 * g, wy + ty * 2.6 * g, 3 * g, 2.3 * g, Math.toDegrees(Math.atan2(ty, tx)));
	}
}
