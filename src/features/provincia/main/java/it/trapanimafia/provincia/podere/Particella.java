package it.trapanimafia.provincia.podere;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityFeatures.Area;
import it.trapanimafia.world.city.Polygon2;
import it.trapanimafia.world.gen.CityHash;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * A piece of land one can have (phase 25 [IT-9]): a vineyard, an olive grove or a citrus grove of the map, whole, with its own borders, so that no two are ever one on the other. Looked for once in all the
 * squares of the province (PodereTest with TRAPANI_PODERI=1) and kept as data. Its sheet and its number in the land register are invented: whose the real fields are is nobody's business here.
 *
 * @param x     a place well inside it, {@code cx} the gate, on the edge nearest to a road; {@code mq} how large, {@code strada} how far the road is
 */
public record Particella(String comune, int numero, Coltura coltura, int x, int z, int cx, int cz, int mq, int strada) {
	/** How it can be had. */
	public enum Come {
		VENDITA, AFFITTO, BANDO
	}

	private static final List<Particella> TUTTE = read();
	private static final Map<String, Particella> PER_ID = TUTTE.stream().collect(java.util.stream.Collectors.toUnmodifiableMap(Particella::id, p -> p));

	public String id() {
		return comune + "/" + numero;
	}

	public static List<Particella> tutte() {
		return TUTTE;
	}

	public static Particella di(String id) {
		return PER_ID.get(id);
	}

	public static List<Particella> del(String town) {
		return TUTTE.stream().filter(p -> p.comune.equals(town)).toList();
	}

	/** The first two of a town are for sale, the third to let, the fourth, that nobody works any more, by the call of the Comune. */
	public Come come() {
		return numero < 2 ? Come.VENDITA : numero == 2 ? Come.AFFITTO : Come.BANDO;
	}

	public int foglio() {
		return 10 + (int) Math.floorMod(CityHash.mix(comune.hashCode() * 31L + numero), 90L);
	}

	public int mappale() {
		return 100 + (int) Math.floorMod(CityHash.mix(comune.hashCode() * 37L + numero * 11L), 800L);
	}

	/** What it is worth, in cents: by its crop and its size, a little more by the road, never a round number to the cent. */
	public long valore() {
		double by = strada <= 12 ? 1.08 : strada <= 30 ? 1 : 0.92, luck = 0.94 + Math.floorMod(CityHash.mix(x * 7L + z), 13L) / 100.0;
		return Math.round(coltura.ettaro * (mq / 10_000.0) * by * luck / 5_000) * 5_000;
	}

	/** What it is let for in a year of the game, in cents. */
	public long canone() {
		return Math.max(4_000, Math.round(valore() * Coltura.numero("canone_centesimi_del_valore") / 100 / 1_000) * 1_000);
	}

	/** Its borders on the map, or null while the map is not there. */
	public Polygon2 bordi() {
		CityRepository.Loaded data = CityRepository.ready(x, z);
		return data == null ? null : bordi(data);
	}

	Polygon2 bordi(CityRepository.Loaded data) {
		for (int k : data.index().areas(x, z, x, z)) {
			Area a = data.data().areas().get(k);
			if (a.kind() == coltura.area && a.shape().containsBlock(x, z)) {
				return a.shape();
			}
		}
		return null;
	}

	private static List<Particella> read() {
		try (var in = Particella.class.getResourceAsStream("/data/trapani_mafia/podere/particelle.json")) {
			List<Particella> out = new ArrayList<>();
			if (in == null) {
				return out;
			}
			try (Reader r = new InputStreamReader(in, StandardCharsets.UTF_8)) {
				for (var town : JsonParser.parseReader(r).getAsJsonObject().entrySet()) {
					int n = 0;
					for (JsonElement e : town.getValue().getAsJsonArray()) {
						JsonArray a = e.getAsJsonArray();
						out.add(new Particella(town.getKey(), n++, Coltura.di(a.get(0).getAsString()), a.get(1).getAsInt(), a.get(2).getAsInt(), a.get(3).getAsInt(), a.get(4).getAsInt(), a.get(5).getAsInt(), a.get(6).getAsInt()));
					}
				}
			}
			return List.copyOf(out);
		} catch (IOException e) {
			throw new IllegalStateException("unreadable data: podere/particelle.json", e);
		}
	}

	// ------------------------------------------------------------------ looking for them

	/** The fields of a square of the map that could be one, each with its gate; the comune is the one its middle is in. */
	static List<Particella> trova(CityRepository.Loaded data) {
		List<Particella> out = new ArrayList<>();
		for (Area a : data.data().areas()) {
			Coltura what = java.util.Arrays.stream(Coltura.values()).filter(c -> c.area == a.kind()).findFirst().orElse(null);
			Polygon2 p = a.shape();
			if (what == null || p.areaSquareMetres() < 1_800 || p.areaSquareMetres() > 11_000 || p.ringCount() != 1) {
				continue;
			}
			double[] c = p.centroid();
			int x = (int) Math.floor(c[0] / 10), z = (int) Math.floor(c[1] / 10);
			var d = data.data();
			// whole in its square, compact, with no house in it
			if (!p.containsBlock(x, z) || p.minX / 10 < d.regionMinX() + 40 || p.minZ / 10 < d.regionMinZ() + 40 || p.maxX / 10 > d.regionMaxX() - 40 || p.maxZ / 10 > d.regionMaxZ() - 40
					|| p.areaSquareMetres() < 0.5 * (p.maxX - p.minX) / 10.0 * (p.maxZ - p.minZ) / 10.0 || data.index().buildings(p.minX / 10, p.minZ / 10, p.maxX / 10, p.maxZ / 10).length > 0) {
				continue;
			}
			Comuni.Profilo town = Comuni.at(x, z);
			if (town == null || !CityTerrain.land(data, x, z)) {
				continue;
			}
			int[] xs = p.ringX(0), zs = p.ringZ(0);
			double best = 60;
			int gx = 0, gz = 0;
			for (int i = 0, j = xs.length - 1; i < xs.length; j = i++) { // every four blocks along the edge, a step outside it
				double long_ = Math.hypot(xs[i] - xs[j], zs[i] - zs[j]) / 10;
				for (double s = 3; s < long_ - 3; s += 4) {
					double ex = (xs[j] + (xs[i] - xs[j]) * s / long_) / 10, ez = (zs[j] + (zs[i] - zs[j]) * s / long_) / 10;
					CityLocator.StreetHit hit = CityLocator.nearestStreet(data, ex, ez, 60);
					if (hit != null && hit.road().kind().carriesCars() && hit.distance() < best && hit.distance() > 3) {
						best = hit.distance();
						gx = (int) Math.floor(ex);
						gz = (int) Math.floor(ez);
					}
				}
			}
			if (best < 60) {
				out.add(new Particella(town.id(), 0, what, x, z, gx, gz, (int) Math.round(p.areaSquareMetres()), (int) Math.round(best)));
			}
		}
		return out;
	}
}
