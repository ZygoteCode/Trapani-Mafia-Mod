package it.trapanimafia.provincia.podere;

import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Mappa;
import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityEnums.AreaKind;
import it.trapanimafia.world.city.CityFeatures.Area;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.city.Polygon2;
import it.trapanimafia.world.gen.CityHash;

import java.util.List;
import java.util.Map;

/**
 * The sheets of the land register on the phone (phase 25 [IT-9]): a piece of land with its edges, its neighbours, the roads and the houses round it; and where the pieces of a town are. The edges are those
 * of the map, the numbers are invented. Pure.
 */
public final class Mappale {
	private static final int CARTA = 0xF4ECD4, SEGNO = 0x8D8262, STRADA = 0xFFFFFF, CASA = 0xC99B7E, MURO = 0x7A5541, ROSSO = 0xB3271E, SCURO = 0x3A3428, MARE = 0xCFE3EA;
	/** The colours of what one can do with a piece of land: buy it, rent it, ask for it, nothing, work it. */
	static final int VENDE = 0xD8543C, AFFITTA = 0x3D6B8C, BANDO = 0x5E8C4A, PRESA = 0x9A948A, MIA = 0xE0A526;

	private Mappale() {
	}

	private static int tinta(AreaKind k) {
		return switch (k) {
			case VINEYARD -> 0xDCE2B8;
			case OLIVE_GROVE -> 0xD5DEC4;
			case ORCHARD, CITRUS_GROVE -> 0xE9DCB0;
			case FARMLAND -> 0xF0E3BE;
			case MEADOW, GRASS, GARDEN, PARK -> 0xDDE7C6;
			case SCRUB, FOREST -> 0xCFDCB9;
			case WATER, SALT_POND, WETLAND -> MARE;
			default -> 0;
		};
	}

	/** Its edges on a drawing: every point once, in the measure of the drawing. */
	private static int[] punti(Polygon2 p, double x0, double z0, double k) {
		int[] xs = p.ringX(0), zs = p.ringZ(0);
		java.util.List<Integer> out = new java.util.ArrayList<>();
		int lx = Integer.MIN_VALUE, lz = 0;
		for (int i = 0; i < xs.length; i++) {
			int x = Math.clamp(Math.round((xs[i] / 10.0 - x0) * k), -400, 800), z = Math.clamp(Math.round((zs[i] / 10.0 - z0) * k), -400, 800);
			if (x != lx || z != lz) {
				out.add(x);
				out.add(z);
			}
			lx = x;
			lz = z;
		}
		return out.stream().mapToInt(i -> i).toArray();
	}

	private static int[] chiuso(int[] points) {
		int[] out = java.util.Arrays.copyOf(points, points.length + 2);
		out[points.length] = points[0];
		out[points.length + 1] = points[1];
		return out;
	}

	private static int numero(int area, Particella near) {
		return 100 + (int) Math.floorMod(CityHash.mix(area * 41L + near.foglio()), 800L);
	}

	/** The extract of a piece of land: north is up. */
	static Disegno estratto(CityRepository.Loaded data, Particella q, boolean mine) {
		int high = 122;
		Disegno d = new Disegno(high).pieno(0, 0, Disegno.LARGO, high, CARTA);
		Polygon2 own = q.bordi(data);
		double half = 90;
		int cx = q.x(), cz = q.z();
		if (own != null) {
			cx = (own.minX + own.maxX) / 20;
			cz = (own.minZ + own.maxZ) / 20;
			half = Math.clamp(Math.max((own.maxX - own.minX) / 20.0 * 1.5, (own.maxZ - own.minZ) / 20.0 * 1.5 * Disegno.LARGO / high), 60, 260);
		}
		double k = Disegno.LARGO / 2.0 / half, x0 = cx - half, z0 = cz - high / 2.0 / k;
		int x1 = (int) (cx + half), z1 = (int) (cz + high / 2.0 / k);
		int[] near = data.index().areas((int) x0, (int) z0, x1, z1);
		for (int i : near) {
			Area a = data.data().areas().get(i);
			int tint = tinta(a.kind());
			if (tint != 0 && a.shape() != own && a.shape().areaSquareMetres() * k * k > 12) {
				int[] edge = punti(a.shape(), x0, z0, k);
				if (edge.length >= 6) {
					d.poligono(tint, edge).linea(SEGNO, chiuso(edge));
				}
			}
		}
		for (int i : data.index().roads((int) x0, (int) z0, x1, z1)) {
			Road r = data.data().roads().get(i);
			double wide = Math.max(1.2, r.widthDm() / 20.0 * k);
			for (int j = 1; j < r.line().size(); j++) {
				double ax = (r.line().x(j - 1) / 10.0 - x0) * k, az = (r.line().z(j - 1) / 10.0 - z0) * k, bx = (r.line().x(j) / 10.0 - x0) * k, bz = (r.line().z(j) / 10.0 - z0) * k, far = Math.hypot(bx - ax, bz - az);
				if (far < 0.5 || Math.max(ax, bx) < -60 || Math.min(ax, bx) > 240 || Math.max(az, bz) < -60 || Math.min(az, bz) > 180) {
					continue;
				}
				double nx = -(bz - az) / far * wide, nz = (bx - ax) / far * wide;
				int[] quad = {(int) Math.round(ax + nx), (int) Math.round(az + nz), (int) Math.round(bx + nx), (int) Math.round(bz + nz), (int) Math.round(bx - nx), (int) Math.round(bz - nz), (int) Math.round(ax - nx), (int) Math.round(az - nz)};
				d.poligono(STRADA, quad).linea(SEGNO, quad[0], quad[1], quad[2], quad[3]).linea(SEGNO, quad[4], quad[5], quad[6], quad[7]);
			}
		}
		for (int i : data.index().buildings((int) x0, (int) z0, x1, z1)) {
			Building b = data.data().buildings().get(i);
			int[] edge = punti(b.shape(), x0, z0, k);
			if (edge.length >= 6) {
				d.poligono(CASA, edge).linea(MURO, chiuso(edge));
			}
		}
		if (own != null) {
			int[] edge = punti(own, x0, z0, k);
			d.poligono(mine ? MIA : 0xF2D67A, edge).linea(ROSSO, chiuso(edge));
			d.scritta((int) ((q.x() - x0) * k), (int) ((q.z() - z0) * k), String.valueOf(q.mappale()), SCURO);
		}
		List<int[]> shown = new java.util.ArrayList<>(List.of(new int[] {(int) ((q.x() - x0) * k), (int) ((q.z() - z0) * k)}));
		for (int i : near) { // the numbers of the larger neighbours, never one on the other
			Area a = data.data().areas().get(i);
			double[] c = a.shape().centroid();
			int px = (int) ((c[0] / 10 - x0) * k), pz = (int) ((c[1] / 10 - z0) * k);
			if (tinta(a.kind()) != 0 && a.shape() != own && a.shape().areaSquareMetres() * k * k > 700 && px > 12 && px < Disegno.LARGO - 12 && pz > 8 && pz < high - 18 && shown.size() < 7
					&& (own == null || !own.contains(c[0], c[1])) && shown.stream().allMatch(s -> Math.abs(s[0] - px) > 26 || Math.abs(s[1] - pz) > 12)) {
				shown.add(new int[] {px, pz});
				d.scritta(px, pz, String.valueOf(numero(i, q)), 0x9A8E6C);
			}
		}
		int gx = (int) ((q.cx() - x0) * k), gz = (int) ((q.cz() - z0) * k);
		d.pieno(gx - 2, gz - 2, gx + 2, gz + 2, ROSSO); // the gate
		int step = half > 150 ? 100 : 50;
		d.pieno(6, high - 7, 6 + (int) Math.round(step * k), high - 5, SCURO).scritta(6 + (int) Math.round(step * k) / 2, high - 13, step + " m", SCURO);
		d.scritta(Disegno.LARGO - 8, 8, "N", SCURO).linea(SCURO, Disegno.LARGO - 8, 24, Disegno.LARGO - 8, 14).linea(SCURO, Disegno.LARGO - 11, 17, Disegno.LARGO - 8, 14, Disegno.LARGO - 5, 17);
		return d.cornice(0, 0, Disegno.LARGO - 1, high - 1, SEGNO);
	}

	/** What can be done with a piece of land, as a colour. */
	static int colore(Particella q, Podere o, String who) {
		return o != null ? o.chi.equals(who) ? MIA : PRESA : switch (q.come()) {
			case VENDITA -> VENDE;
			case AFFITTO -> AFFITTA;
			case BANDO -> BANDO;
		};
	}

	/** Where the pieces of land of a town are: its border, the main roads, the houses in the middle; each can be touched. */
	static Disegno paese(Comuni.Profilo c, List<Particella> all, Map<String, Podere> taken, String who, String action) {
		int high = 140;
		Disegno d = new Disegno(high).pieno(0, 0, Disegno.LARGO, high, MARE);
		Mappa m = Mappa.get();
		Mappa.Confini edge = m.confini(c.istat());
		int[] ring = edge.anelli().getFirst();
		int minX = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, minZ = Integer.MAX_VALUE, maxZ = Integer.MIN_VALUE;
		for (int i = 0; i < ring.length; i += 2) {
			minX = Math.min(minX, ring[i]);
			maxX = Math.max(maxX, ring[i]);
			minZ = Math.min(minZ, ring[i + 1]);
			maxZ = Math.max(maxZ, ring[i + 1]);
		}
		double k = Math.min((Disegno.LARGO - 12) / (double) (maxX - minX), (high - 12) / (double) (maxZ - minZ));
		double x0 = (minX + maxX) / 2.0 - Disegno.LARGO / 2.0 / k, z0 = (minZ + maxZ) / 2.0 - high / 2.0 / k;
		for (Mappa.Confini other : m.confini) { // the towns beside it, lighter
			for (int[] r : other.anelli()) {
				int[] pts = in(r, x0, z0, k);
				if (pts.length >= 6 && tocca(pts, high)) {
					d.poligono(other == edge ? CARTA : 0xE6E1D2, pts);
				}
			}
		}
		for (int[] r : edge.anelli()) {
			int[] pts = in(r, x0, z0, k);
			if (pts.length >= 6) {
				d.linea(SEGNO, chiuso(pts));
			}
		}
		for (Mappa.Strada s : m.strade) {
			if (s.tipo().equals("tertiary") && s.metri() * k < 14) { // on a map this small the short ones are only noise
				continue;
			}
			int[] line = in(m.linea(s), x0, z0, k);
			if (line.length >= 4 && tocca(line, high)) {
				d.linea(s.tipo().equals("motorway") || s.tipo().equals("trunk") ? 0xC98A4A : 0xB9AE92, line);
			}
		}
		int hx = (int) ((edge.x() - x0) * k), hz = (int) ((edge.z() - z0) * k);
		d.pieno(hx - 2, hz - 2, hx + 3, hz + 3, MURO).scritta(hx, hz - 8, c.nome(), SCURO);
		for (Particella q : all) {
			int px = (int) ((q.x() - x0) * k), pz = (int) ((q.z() - z0) * k);
			d.pieno(px - 4, pz - 4, px + 5, pz + 5, SCURO).pieno(px - 3, pz - 3, px + 4, pz + 4, colore(q, taken.get(q.id()), who)).tocca(px - 7, pz - 7, px + 8, pz + 8, action + q.id());
		}
		return d.cornice(0, 0, Disegno.LARGO - 1, high - 1, SEGNO);
	}

	/** The points of a ring or of a road in the measure of a drawing, none nearer than two pixels to the one before. */
	static int[] in(int[] ring, double x0, double z0, double k) {
		java.util.List<Integer> out = new java.util.ArrayList<>();
		int lx = Integer.MIN_VALUE, lz = 0;
		for (int i = 0; i < ring.length; i += 2) {
			int x = Math.clamp(Math.round((ring[i] - x0) * k), -40, 220), z = Math.clamp(Math.round((ring[i + 1] - z0) * k), -40, 190); // what is far outside is gathered at the edge
			if (lx == Integer.MIN_VALUE || Math.max(Math.abs(x - lx), Math.abs(z - lz)) >= 2 || i == ring.length - 2 && (x != lx || z != lz)) {
				out.add(x);
				out.add(z);
				lx = x;
				lz = z;
			}
		}
		return out.stream().mapToInt(i -> i).toArray();
	}

	static boolean tocca(int[] pts, int high) {
		int a = Integer.MAX_VALUE, b = Integer.MIN_VALUE, c = Integer.MAX_VALUE, e = Integer.MIN_VALUE;
		for (int i = 0; i < pts.length; i += 2) {
			a = Math.min(a, pts[i]);
			b = Math.max(b, pts[i]);
			c = Math.min(c, pts[i + 1]);
			e = Math.max(e, pts[i + 1]);
		}
		return a < Disegno.LARGO && b > 0 && c < high && e > 0;
	}

	/** The price of a kind of land in the last years: a hundred is what the data say. */
	static Disegno andamento(double[] years, int colour) {
		int high = 58, bottom = high - 12;
		Disegno d = new Disegno(high).pieno(0, 0, Disegno.LARGO, high, 0xFBF7EA);
		for (int v = 80; v <= 120; v += 20) {
			int y = bottom - (v - 74) * (bottom - 6) / 60;
			d.linea(0xDDD6C2, 22, y, Disegno.LARGO - 4, y).scritta(10, y, String.valueOf(v), 0x8D8262);
		}
		int[] line = new int[years.length * 2];
		for (int i = 0; i < years.length; i++) {
			line[2 * i] = 28 + i * (Disegno.LARGO - 38) / Math.max(1, years.length - 1);
			line[2 * i + 1] = bottom - (int) Math.round((years[i] * 100 - 74) * (bottom - 6) / 60);
			d.pieno(line[2 * i] - 1, line[2 * i + 1] - 1, line[2 * i] + 2, line[2 * i + 1] + 2, colour);
			int ago = years.length - 1 - i;
			if (ago % 2 == 0) {
				d.scritta(line[2 * i], high - 5, ago == 0 ? "0" : "-" + ago, 0x8D8262);
			}
		}
		return d.linea(colour, line);
	}
}
