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
public record Particella(String comune, int numero, Coltura coltura, int x, int z, int cx, int cz, int mq, int strada, Varieta varieta) {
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

	/** The first two of a town are for sale, the third to let, the fourth, that nobody works any more, by the call of the Comune; the citrus groves, a part of a larger one, are let. */
	public Come come() {
		return numero < 2 ? Come.VENDITA : numero == 3 ? Come.BANDO : Come.AFFITTO;
	}

	/** Whether what it gives does not go to a winery nor to a mill by tractor: on an island a lorry comes for it, as for the oranges. */
	public boolean alCancello() {
		return coltura.opificio.isEmpty() || Comuni.of(comune).isola();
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

	/** What it is worth in the year of a day. */
	public long valore(long day) {
		return Math.round(valore() * PrezzoTerra.indice(coltura, comune, day) / 5_000) * 5_000;
	}

	/** What it is let for in a year of the game, in cents. */
	public long canone(long day) {
		return Math.max(4_000, Math.round(valore(day) * Coltura.numero("canone_centesimi_del_valore") / 100 / 1_000) * 1_000);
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
						out.add(new Particella(town.getKey(), n++, Coltura.di(a.get(0).getAsString()), a.get(1).getAsInt(), a.get(2).getAsInt(), a.get(3).getAsInt(), a.get(4).getAsInt(), a.get(5).getAsInt(), a.get(6).getAsInt(),
								a.size() > 7 ? Varieta.di(a.get(7).getAsString()) : Varieta.scelta(Coltura.di(a.get(0).getAsString()), town.getKey(), false, a.get(1).getAsInt() * 31L + a.get(2).getAsInt())));
					}
				}
			}
			return List.copyOf(out);
		} catch (IOException e) {
			throw new IllegalStateException("unreadable data: podere/particelle.json", e);
		}
	}

	// ------------------------------------------------------------------ looking for them

	/** How many houses stand in a field. */
	private static int caseDentro(CityRepository.Loaded data, Polygon2 p) {
		int n = 0;
		for (int b : data.index().buildings(p.minX / 10, p.minZ / 10, p.maxX / 10, p.maxZ / 10)) {
			double[] c = data.data().buildings().get(b).shape().centroid();
			n += p.contains(c[0], c[1]) ? 1 : 0;
		}
		return n;
	}

	/** How far the nearest way of any kind is, a track as well. */
	private static double sentiero(CityRepository.Loaded data, double x, double z, int reach) {
		double best = Double.MAX_VALUE;
		for (int r : data.index().roads((int) x - reach, (int) z - reach, (int) x + reach, (int) z + reach)) {
			best = Math.min(best, data.data().roads().get(r).line().distance(x * 10, z * 10) / 10);
		}
		return best > reach ? Double.MAX_VALUE : best;
	}

	/** The most one has of a citrus grove, that on the map are few and very large: a part of it, in square metres. */
	private static final int GIARDINO = 8_000;

	/** The fields of a square of the map that could be one, each with its gate; the comune is the one its middle is in. */
	static List<Particella> trova(CityRepository.Loaded data) {
		List<Particella> out = new ArrayList<>();
		for (int k = 0; k < data.data().areas().size(); k++) {
			Area a = data.data().areas().get(k);
			Coltura what = java.util.Arrays.stream(Coltura.values()).filter(c -> c.area == a.kind()).findFirst().orElse(null);
			Polygon2 p = a.shape();
			boolean garden = what == Coltura.AGRUMI;
			if (what == null || p.areaSquareMetres() < 1_800 || p.areaSquareMetres() > 120_000 || p.ringCount() != 1) {
				continue;
			}
			double[] c = p.centroid();
			int x = (int) Math.floor(c[0] / 10), z = (int) Math.floor(c[1] / 10);
			var d = data.data();
			Comuni.Profilo town = Comuni.at(x, z);
			boolean few = garden || town != null && town.isola() && !town.id().equals("pantelleria"); // where there are few one is less hard to please: a part of a large one, a house in the middle, a track to get there
			if (p.areaSquareMetres() > (few ? 120_000 : 11_000)) {
				continue;
			}
			// whole in its square, compact, with no house in it
			if (!p.containsBlock(x, z) || p.minX / 10 < d.regionMinX() + 40 || p.minZ / 10 < d.regionMinZ() + 40 || p.maxX / 10 > d.regionMaxX() - 40 || p.maxZ / 10 > d.regionMaxZ() - 40
					|| p.areaSquareMetres() < (garden ? 0.22 : few ? 0.34 : 0.5) * (p.maxX - p.minX) / 10.0 * (p.maxZ - p.minZ) / 10.0
					|| (few ? caseDentro(data, p) > 2 : data.index().buildings(p.minX / 10, p.minZ / 10, p.maxX / 10, p.maxZ / 10).length > 0)) {
				continue;
			}
			if (town == null || !CityTerrain.land(data, x, z)) {
				continue;
			}
			int reach = few ? 200 : 60;
			int[] xs = p.ringX(0), zs = p.ringZ(0);
			double best = reach;
			int gx = 0, gz = 0;
			for (int i = 0, j = xs.length - 1; i < xs.length; j = i++) { // every four blocks along the edge, a step outside it
				double long_ = Math.hypot(xs[i] - xs[j], zs[i] - zs[j]) / 10;
				for (double s = 3; s < long_ - 3; s += 4) {
					double ex = (xs[j] + (xs[i] - xs[j]) * s / long_) / 10, ez = (zs[j] + (zs[i] - zs[j]) * s / long_) / 10;
					CityLocator.StreetHit hit = few ? null : CityLocator.nearestStreet(data, ex, ez, reach);
					double off = few ? sentiero(data, ex, ez, reach) : hit != null && hit.road().kind().carriesCars() ? hit.distance() : Double.MAX_VALUE;
					if (off < best && off > 3) {
						best = off;
						gx = (int) Math.floor(ex);
						gz = (int) Math.floor(ez);
					}
				}
			}
			if (best < reach) {
				boolean black = Math.floorMod(CityHash.mix(k), 4) == 0; // as the generator has it (Campagna)
				out.add(new Particella(town.id(), 0, what, x, z, gx, gz, (int) Math.min(few ? GIARDINO : 1 << 20, Math.round(p.areaSquareMetres())), (int) Math.round(best),
						Varieta.scelta(what, town.id(), black, x * 31L + z)));
			}
		}
		return out;
	}
}
