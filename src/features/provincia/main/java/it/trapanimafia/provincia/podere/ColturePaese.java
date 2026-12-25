package it.trapanimafia.provincia.podere;

import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Mappa;
import it.trapanimafia.provincia.Filiera;
import it.trapanimafia.realestate.compra.Disegno;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** What each town of the province lives on in its fields (phase 25 [IT-55]): the map of the crops, each with its colour, and the catalogue of a town with the prices of the day. Pure. */
public final class ColturePaese {
	/** The chains of the land, with their colours; the salt, the fish and the marble are not sown. */
	static final Map<String, Integer> COLORI = new java.util.LinkedHashMap<>();

	static {
		COLORI.put("vino", 0x7E2F52);
		COLORI.put("olio", 0x7C8B3A);
		COLORI.put("grano", 0xE0B53A);
		COLORI.put("melone", 0xF0D25A);
		COLORI.put("aglio", 0xB98AB0);
		COLORI.put("capperi", 0x3F7F5A);
		COLORI.put("ortaggi", 0xC8452E);
		COLORI.put("agrumi", 0xE8862A);
		COLORI.put("formaggio", 0xF2EBD0);
		COLORI.put("sale", 0xBFD6DE);
		COLORI.put("pesce", 0x3D6B8C);
		COLORI.put("marmo", 0xB7AE9C);
	}

	/** The chains that are not of the fields: they count only where there is nothing else. */
	private static final List<String> ALTRO = List.of("formaggio", "sale", "pesce", "marmo");

	private ColturePaese() {
	}

	/** What a town grows, the most important first; never empty. */
	public static List<Filiera> del(String town) {
		return Filiera.del(town).stream().sorted(Comparator.comparing((Filiera f) -> ALTRO.contains(f.id())).thenComparing(f -> -f.comuni().get(town))).toList();
	}

	static int colore(String town) {
		List<Filiera> all = del(town);
		return all.isEmpty() ? 0xD9D2BE : COLORI.getOrDefault(all.getFirst().id(), 0xD9D2BE);
	}

	/** The province, each town in the colour of what it grows most; Pantelleria in its own box, that is far. */
	static Disegno mappa(String action) {
		int high = 150;
		Disegno d = new Disegno(high).pieno(0, 0, Disegno.LARGO, high, 0xCFE3EA);
		Mappa m = Mappa.get();
		int minX = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, minZ = Integer.MAX_VALUE, maxZ = Integer.MIN_VALUE;
		String far = Comuni.of("pantelleria").istat();
		for (Mappa.Confini c : m.confini) {
			for (int[] r : c.istat().equals(far) ? List.<int[]>of() : c.anelli()) {
				for (int i = 0; i < r.length; i += 2) {
					minX = Math.min(minX, r[i]);
					maxX = Math.max(maxX, r[i]);
					minZ = Math.min(minZ, r[i + 1]);
					maxZ = Math.max(maxZ, r[i + 1]);
				}
			}
		}
		double k = Math.min((Disegno.LARGO - 8) / (double) (maxX - minX), (high - 8) / (double) (maxZ - minZ)), x0 = (minX + maxX) / 2.0 - Disegno.LARGO / 2.0 / k, z0 = (minZ + maxZ) / 2.0 - high / 2.0 / k;
		for (int pass = 0; pass < 2; pass++) { // the colours first, then the borders over them
			for (Mappa.Confini c : m.confini) {
				Comuni.Profilo town = Comuni.byIstat(c.istat());
				if (town == null) {
					continue;
				}
				boolean apart = c.istat().equals(far);
				double cx = x0, cz = z0;
				if (apart) { // in the corner at the bottom left, where there is only sea
					cx = c.x() - 22 / k;
					cz = c.z() - (high - 34) / k;
				}
				for (int[] r : c.anelli()) {
					int[] pts = Mappale.in(r, cx, cz, k);
					if (pts.length >= 6) {
						if (pass == 0) {
							d.poligono(colore(town.id()), pts);
						} else {
							int[] shut = java.util.Arrays.copyOf(pts, pts.length + 2);
							shut[pts.length] = pts[0];
							shut[pts.length + 1] = pts[1];
							d.linea(0x5A5240, shut);
						}
					}
				}
				if (pass == 1) {
					int px = (int) ((c.x() - cx) * k), pz = (int) ((c.z() - cz) * k);
					d.pieno(px - 1, pz - 1, px + 1, pz + 1, 0x2A241A).tocca(px - 8, pz - 7, px + 8, pz + 7, action + town.id());
				}
			}
		}
		return d.cornice(1, high - 58, 46, high - 2, 0x8D9AA0);
	}
}
