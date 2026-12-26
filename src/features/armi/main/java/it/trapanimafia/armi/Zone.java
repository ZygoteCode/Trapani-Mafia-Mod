package it.trapanimafia.armi;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import it.trapanimafia.armi.Calendario.Ambito;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityEnums.AreaKind;
import it.trapanimafia.world.city.CityEnums.RoadKind;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.city.Polygon2;
import it.trapanimafia.world.gen.Abitato;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Where one may hunt and where not (phase 29 [AR-24, AR-45]): the nature reserves with the borders the map has, the towns, what is nearer than a hundred blocks to a house or fifty to a road, the water; the district is that of the town. All of it
 * from the map, nothing written by hand but the names. Pure.
 */
final class Zone {
	enum Che {
		LIBERA, RISERVA, ABITATO, CASE, STRADE, ACQUA, AMBITO;

		boolean libera() {
			return this == LIBERA;
		}

		String key() {
			return "trapani_mafia.armi.zona." + name().toLowerCase(Locale.ROOT);
		}
	}

	/** A place: what it is, the name of the reserve when it is one, whose district it is. */
	record Dove(Che che, String nome, Ambito ambito) {
		boolean libera() {
			return che.libera();
		}
	}

	/** One of the reserves: its name, how large, its rings as x, z, x, z... */
	record Riserva(String nome, int ettari, boolean aMano, List<int[]> anelli, int x0, int z0, int x1, int z1) {
		boolean contiene(double x, double z) {
			if (x < x0 || x > x1 || z < z0 || z > z1) {
				return false;
			}
			boolean in = false;
			for (int[] ring : anelli) {
				for (int i = 0, j = ring.length - 2; i < ring.length; j = i, i += 2) {
					if (ring[i + 1] > z != ring[j + 1] > z && x < (double) (ring[j] - ring[i]) * (z - ring[i + 1]) / (ring[j + 1] - ring[i + 1]) + ring[i]) {
						in = !in;
					}
				}
			}
			return in;
		}
	}

	private static final List<Riserva> RISERVE = new ArrayList<>();
	/** Ways that are no road for the law: those of the fields, those for who walks. */
	private static final Set<RoadKind> CAMPO = EnumSet.of(RoadKind.TRACK, RoadKind.PATH, RoadKind.FOOTWAY, RoadKind.STEPS, RoadKind.CYCLEWAY, RoadKind.PIER, RoadKind.BREAKWATER, RoadKind.OTHER);
	/** What is no open country: where people live, work, play or rest. */
	private static final Set<AreaKind> CHIUSE = EnumSet.of(AreaKind.RESIDENTIAL, AreaKind.COMMERCIAL, AreaKind.RETAIL, AreaKind.INDUSTRIAL, AreaKind.RAILWAY, AreaKind.MILITARY, AreaKind.CONSTRUCTION, AreaKind.QUARRY, AreaKind.SOLAR, AreaKind.BEACH, AreaKind.CEMETERY, AreaKind.PARK,
			AreaKind.GARDEN, AreaKind.PLAYGROUND, AreaKind.PITCH, AreaKind.PARKING, AreaKind.HARBOUR, AreaKind.PEDESTRIAN, AreaKind.SALT_POND);

	static {
		for (JsonElement e : Dati.leggi("riserve").getAsJsonArray("riserve")) {
			JsonObject o = e.getAsJsonObject();
			List<int[]> rings = new ArrayList<>();
			int[] box = {Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE};
			for (JsonElement r : o.getAsJsonArray("anelli")) {
				JsonArray a = r.getAsJsonArray();
				int[] ring = new int[a.size()];
				for (int k = 0; k < ring.length; k++) {
					ring[k] = a.get(k).getAsInt();
					box[k % 2] = Math.min(box[k % 2], ring[k]);
					box[2 + k % 2] = Math.max(box[2 + k % 2], ring[k]);
				}
				rings.add(ring);
			}
			RISERVE.add(new Riserva(o.get("nome").getAsString(), o.get("ettari").getAsInt(), o.has("a_mano"), List.copyOf(rings), box[0], box[1], box[2], box[3]));
		}
	}

	private Zone() {
	}

	static List<Riserva> riserve() {
		return List.copyOf(RISERVE);
	}

	/** The reserve a point is in, or null. */
	static Riserva riserva(double x, double z) {
		for (Riserva r : RISERVE) {
			if (r.contiene(x, z)) {
				return r;
			}
		}
		return null;
	}

	/** The district of a point, or null out of the province. */
	static Ambito ambito(double x, double z) {
		Comuni.Profilo town = Comuni.at(x, z);
		return town == null ? null : Calendario.ambito(town.id());
	}

	private static double casa(CityRepository.Loaded l, int x, int z, int reach) {
		double near = Double.MAX_VALUE;
		for (int b : l.index().buildings(x - reach, z - reach, x + reach, z + reach)) {
			Polygon2 s = l.data().buildings().get(b).shape();
			near = Math.min(near, s.containsBlock(x, z) ? 0 : s.distanceToEdge(x * 10 + 5, z * 10 + 5) / 10);
			if (near < 1) {
				break;
			}
		}
		return near;
	}

	/** How far the nearest house is, up to {@code reach}; more than any number when there is none. */
	static double casa(double x, double z, int reach) {
		CityRepository.Loaded l = CityRepository.at((int) Math.floor(x), (int) Math.floor(z));
		return l == null ? Double.MAX_VALUE : casa(l, (int) Math.floor(x), (int) Math.floor(z), reach);
	}

	/** Whether there is a house in the way one looks, nearer than the law wants: nobody lets go towards it. */
	static boolean versoCase(double x, double z, double dx, double dz) {
		double n = Math.hypot(dx, dz);
		if (n < 0.05) {
			return false;
		}
		CityRepository.Loaded l = CityRepository.at((int) Math.floor(x), (int) Math.floor(z));
		for (int r = 14; l != null && r <= Calendario.VERSO_CASE; r += 14) {
			if (casa(l, (int) Math.floor(x + dx / n * r), (int) Math.floor(z + dz / n * r), 12) < 3 + r * 0.05) {
				return true;
			}
		}
		return false;
	}

	/** What a point of the country is. */
	static Dove di(double px, double pz) {
		int x = (int) Math.floor(px), z = (int) Math.floor(pz);
		Ambito district = ambito(px, pz);
		CityRepository.Loaded l = CityRepository.at(x, z);
		if (l == null || !l.data().landMask().isLand(x, z)) {
			return new Dove(Che.ACQUA, "", district);
		}
		Riserva r = riserva(px, pz);
		if (r != null) {
			return new Dove(Che.RISERVA, r.nome, district);
		}
		boolean named = false;
		for (int a : l.index().areas(x, z, x, z)) {
			if (l.data().areas().get(a).shape().containsBlock(x, z)) {
				if (CHIUSE.contains(l.data().areas().get(a).kind()) || l.data().areas().get(a).kind() == AreaKind.WATER) {
					return new Dove(l.data().areas().get(a).kind() == AreaKind.WATER ? Che.ACQUA : Che.ABITATO, "", district);
				}
				named = true;
			}
		}
		if (Abitato.of(l.data()).town(x, z) || l.data().city() && !named) {
			return new Dove(Che.ABITATO, "", district);
		}
		if (casa(l, x, z, Calendario.CASE) < Calendario.CASE) {
			return new Dove(Che.CASE, "", district);
		}
		int reach = Calendario.STRADE;
		for (int w : l.index().roads(x - reach, z - reach, x + reach, z + reach)) {
			Road way = l.data().roads().get(w);
			if (!CAMPO.contains(way.kind()) && way.line().distance(x * 10 + 5, z * 10 + 5) / 10 < reach) {
				return new Dove(Che.STRADE, way.kind() == RoadKind.RAIL ? "" : way.name() < 0 ? "" : l.data().string(way.name()), district);
			}
		}
		return new Dove(district == null || district.chiuso() ? Che.AMBITO : Che.LIBERA, "", district);
	}

	/** A square of country seen from above, a letter for each step: what the map of the phone draws. Slow: not on the server thread. */
	static Che[][] mappa(double cx, double cz, int step, int wide, int high) {
		Che[][] out = new Che[high][wide];
		for (int j = 0; j < high; j++) {
			for (int i = 0; i < wide; i++) {
				out[j][i] = di(cx + (i - wide / 2) * step, cz + (j - high / 2) * step).che;
			}
		}
		return out;
	}
}
