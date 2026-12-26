package it.trapanimafia.world.city;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.Derivato;
import it.trapanimafia.world.city.CityEnums.AreaKind;
import it.trapanimafia.world.city.CityEnums.BarrierKind;
import it.trapanimafia.world.city.CityEnums.BuildingKind;
import it.trapanimafia.world.city.CityEnums.Landmark;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityEnums.RoadKind;
import it.trapanimafia.world.city.CityEnums.RoofShape;
import it.trapanimafia.world.city.CityEnums.Surface;
import it.trapanimafia.world.city.CityFeatures.Area;
import it.trapanimafia.world.city.CityFeatures.Barrier;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Fixture;
import it.trapanimafia.world.city.CityFeatures.Lot;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.city.CityFeatures.Tree;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * The military zones (phase 28 [FA-2]): of each the game takes the outline that OpenStreetMap shows to everybody, and nothing else. What the map has inside (buildings, ways, yards) is taken out as the data are read, so that nothing of a
 * real place is ever built; in its stead there is a fence, a gate of ours far from any real one, and behind it the same invented yard for all of them ({@code gen/monument/ZonaMilitare}). Pure.
 */
public final class ZoneMilitari {
	public enum Tipo {
		/** The barracks in the town, a store, the side of the airport that is not for passengers, a fenced height. */
		REGGIMENTO, DEPOSITO, AEROPORTO, ALTURA,
		/** Only a fence: nobody goes in or out. */
		CHIUSA,
		/** The training ground, an invented place in the country. */
		ADDESTRAMENTO
	}

	/** The four ways: north, east, south, west, as those of the pieces. */
	private static final int[] DX = {0, 1, 0, -1}, DZ = {-1, 0, 1, 0};
	private static final String[] LATI = {"north", "east", "south", "west"};
	/** The references of what we add to the map: the fences, the lanes that go in, the outlines of the invented places. */
	static final long RECINTO = -28_000_000L, VIALE = -28_100_000L, NOSTRA = -28_200_000L;
	/** Half the opening of a gate, in blocks; how wide the lane that goes in is, in decimetres; how far inside it ends. */
	public static final int MEZZO_VARCO = 4;
	private static final int LARGA = 60, DENTRO = 11;

	/**
	 * A zone.
	 *
	 * @param refs     the areas of the map it is made of, none when the place is invented
	 * @param nome     the name the map gives it, or null: then it is only a military zone
	 * @param varco    the column of its gate, on the outline; null where nobody goes in
	 * @param verso    the way in from the gate: 0 north, 1 east, 2 south, 3 west
	 * @param contorno the corners of an invented place, in blocks, or null
	 */
	public record Zona(String id, Set<Long> refs, String nome, Tipo tipo, String comune, int[] varco, int verso, int[][] contorno) {
		/** Whether it has a gate and a yard behind it. */
		public boolean aperta() {
			return varco != null;
		}

		/** The column {@code u} blocks to the right of who goes in, {@code v} blocks beyond the gate. */
		public int x(int u, int v) {
			return varco[0] + DX[verso] * v + DX[verso + 1 & 3] * u;
		}

		public int z(int u, int v) {
			return varco[1] + DZ[verso] * v + DZ[verso + 1 & 3] * u;
		}

		/** How far to the right of the gate a column is, and how far in. */
		public int u(int x, int z) {
			return (x - varco[0]) * DX[verso + 1 & 3] + (z - varco[1]) * DZ[verso + 1 & 3];
		}

		public int v(int x, int z) {
			return (x - varco[0]) * DX[verso] + (z - varco[1]) * DZ[verso];
		}

		/** The side of the grid that is ahead of who goes in (0), on their right (1), behind them (2), on their left (3). */
		public String lato(int turn) {
			return LATI[verso + turn & 3];
		}

		public int way(int turn) {
			return verso + turn & 3;
		}

		/** Which way somebody looks who looks that way, in degrees. */
		public float yaw(int turn) {
			return ((verso + turn & 3) * 90 + 180) % 360;
		}
	}

	/** A zone on a dataset, with one of the outlines it is made of. */
	public record Contorno(Zona zona, Polygon2 forma) {
	}

	private static volatile List<Zona> zone;
	private static final Derivato<List<Contorno>> CONTORNI = new Derivato<>((data, index) -> trova(data.areas()));

	private ZoneMilitari() {
	}

	/** All of them, in the order of the file. */
	public static List<Zona> tutte() {
		List<Zona> known = zone;
		if (known != null) {
			return known;
		}
		List<Zona> out = new ArrayList<>();
		try (InputStream in = ZoneMilitari.class.getResourceAsStream("/data/trapani_mafia/city/zone_militari.json")) {
			if (in != null) {
				for (JsonElement e : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonArray("zone")) {
					JsonObject o = e.getAsJsonObject();
					Set<Long> refs = new HashSet<>();
					if (o.has("refs")) {
						o.getAsJsonArray("refs").forEach(r -> refs.add(r.getAsLong()));
					}
					int[][] ours = null;
					if (o.has("contorno")) {
						JsonArray a = o.getAsJsonArray("contorno");
						ours = new int[a.size()][];
						for (int k = 0; k < ours.length; k++) {
							ours[k] = punto(a.get(k).getAsJsonArray());
						}
					}
					out.add(new Zona(o.get("id").getAsString(), Set.copyOf(refs), o.has("nome") ? o.get("nome").getAsString() : null, Tipo.valueOf(o.get("tipo").getAsString().toUpperCase(Locale.ROOT)), o.get("comune").getAsString(),
							o.has("varco") ? punto(o.getAsJsonArray("varco")) : null, o.has("verso") ? o.get("verso").getAsInt() : 0, ours));
				}
			}
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		return zone = List.copyOf(out);
	}

	private static int[] punto(JsonArray a) {
		return new int[] {a.get(0).getAsInt(), a.get(1).getAsInt()};
	}

	public static Zona di(String id) {
		for (Zona z : tutte()) {
			if (z.id.equals(id)) {
				return z;
			}
		}
		return null;
	}

	/** The zones with a gate, that is with a yard and somebody in it. */
	public static List<Zona> aperte() {
		return tutte().stream().filter(Zona::aperta).toList();
	}

	/** The outlines a dataset has. */
	public static List<Contorno> contorni(CityData data) {
		List<Contorno> all = CONTORNI.of(data);
		return all == null ? List.of() : all;
	}

	private static List<Contorno> trova(List<Area> areas) {
		List<Contorno> out = new ArrayList<>();
		for (Area a : areas) {
			Zona z = a.kind() == AreaKind.MILITARY ? conArea(a.osmRef()) : null;
			if (z != null) {
				out.add(new Contorno(z, a.shape()));
			}
		}
		return List.copyOf(out);
	}

	/** The zone an area of the data belongs to, or null: the stations of the police and the bathing establishments are no military zones. */
	public static Zona conArea(long ref) {
		List<Zona> all = tutte();
		if (ref <= NOSTRA && ref > NOSTRA - all.size()) {
			return all.get((int) (NOSTRA - ref));
		}
		for (Zona z : all) {
			if (z.refs.contains(ref)) {
				return z;
			}
		}
		return null;
	}

	/** The zone a point is in, or null. */
	public static Zona dentro(double x, double z) {
		for (Zona near : tutte()) {
			if (near.varco != null && Math.abs(near.varco[0] - x) < 4_000 && Math.abs(near.varco[1] - z) < 4_000 || near.varco == null) {
				CityRepository.Loaded l = CityRepository.at((int) Math.floor(x), (int) Math.floor(z));
				if (l == null) {
					return null;
				}
				for (Contorno c : contorni(l.data())) {
					if (c.forma.contains(x * 10, z * 10)) {
						return c.zona;
					}
				}
				return null;
			}
		}
		return null;
	}

	/** The gate within so many blocks of a column, or null. */
	public static Zona varco(int x, int z, int far) {
		for (Zona o : tutte()) {
			if (o.varco != null && Math.abs(o.varco[0] - x) <= far && Math.abs(o.varco[1] - z) <= far) {
				return o;
			}
		}
		return null;
	}

	/** Whether somebody drives by there without asking anybody. */
	public static boolean pubblica(Road r) {
		return r.kind().carriesCars() && r.kind() != RoadKind.SERVICE && r.kind() != RoadKind.TRACK && r.layer() == 0 && !r.hasFlag(CityEnums.FLAG_TUNNEL);
	}

	// ------------------------------------------------------------------ the data without what is inside

	/**
	 * Takes out of a dataset whatever it has inside the outlines, and puts the fences and the lanes in. The buildings, the ways and the places keep their number, for the saved worlds count them: they only become nothing at all, with no
	 * door and nobody at home.
	 */
	static void adatta(List<Building> buildings, List<Road> roads, List<Area> areas, List<Poi> pois, List<Barrier> barriers, List<Tree> trees, List<Fixture> fixtures, int minX, int minZ, int maxX, int maxZ) {
		List<Zona> all = tutte();
		for (int k = 0; k < all.size(); k++) {
			int[][] ours = all.get(k).contorno;
			if (ours != null && java.util.Arrays.stream(ours).anyMatch(p -> p[0] >= minX && p[0] <= maxX && p[1] >= minZ && p[1] <= maxZ)) {
				areas.add(new Area(NOSTRA - k, AreaKind.MILITARY, forma(ours), -1, 0));
			}
		}
		List<Contorno> here = trova(areas);
		if (here.isEmpty()) {
			return;
		}
		for (int b = 0; b < buildings.size(); b++) {
			Building bd = buildings.get(b);
			double[] c = bd.shape().centroid();
			if (dentro(here, c[0], c[1])) {
				buildings.set(b, niente(bd, (int) c[0], (int) c[1]));
			}
		}
		for (int r = 0; r < roads.size(); r++) {
			Road rd = roads.get(r);
			if (!pubblica(rd) && rd.kind() != RoadKind.RAIL && parte(here, rd.line()) > 0) {
				Polyline2 l = rd.line(), left = fuori(here, l);
				roads.set(r, left == null ? new Road(rd.osmRef(), RoadKind.OTHER, new Polyline2(new int[] {l.x(0), l.x(0)}, new int[] {l.z(0), l.z(0)}), 0, rd.surface(), -1, -1, CityEnums.FLAG_TUNNEL)
						: new Road(rd.osmRef(), rd.kind(), left, rd.widthDm(), rd.surface(), rd.name(), rd.layer(), rd.flags()));
			}
		}
		for (int p = 0; p < pois.size(); p++) {
			Poi poi = pois.get(p);
			if (dentro(here, poi.xDm(), poi.zDm())) {
				pois.set(p, new Poi(poi.osmRef(), PoiKind.AMENITY_OTHER, poi.xDm(), poi.zDm(), -1, -1, -1, -1, 0));
			}
		}
		areas.removeIf(a -> {
			double[] c = a.shape().centroid();
			return a.kind() != AreaKind.MILITARY && a.kind() != AreaKind.WATER && a.kind() != AreaKind.SALT_POND && a.shape().areaSquareMetres() < 60_000 && dentro(here, c[0], c[1]);
		});
		barriers.removeIf(w -> w.kind() != BarrierKind.STREAM && w.kind() != BarrierKind.CITY_WALL && parte(here, w.line()) > 0.45);
		trees.removeIf(t -> dentro(here, t.xDm(), t.zDm()));
		fixtures.removeIf(f -> dentro(here, f.xDm(), f.zDm()));
		for (int k = 0; k < here.size(); k++) {
			Polygon2 s = here.get(k).forma;
			int n = s.ringX(0).length;
			int[] xs = java.util.Arrays.copyOf(s.ringX(0), n + 1), zs = java.util.Arrays.copyOf(s.ringZ(0), n + 1);
			xs[n] = xs[0];
			zs[n] = zs[0];
			barriers.add(new Barrier(RECINTO - k, BarrierKind.RECINTO, new Polyline2(xs, zs), 3, 0));
		}
		List<Road> lanes = new ArrayList<>();
		for (Contorno c : here) {
			Zona z = c.zona;
			if (z.aperta() && lanes.stream().noneMatch(l -> l.osmRef() == VIALE - all.indexOf(z)) && c.forma.contains(z.x(0, 6) * 10.0 + 5, z.z(0, 6) * 10.0 + 5)) {
				double[] street = strada(roads, z.varco[0] * 10.0 + 5, z.varco[1] * 10.0 + 5);
				if (street != null) {
					lanes.add(new Road(VIALE - all.indexOf(z), RoadKind.SERVICE, new Polyline2(new int[] {z.x(0, DENTRO) * 10 + 5, z.varco[0] * 10 + 5, (int) street[0]}, new int[] {z.z(0, DENTRO) * 10 + 5, z.varco[1] * 10 + 5, (int) street[1]}), LARGA,
							Surface.ASPHALT, -1, 0, 0));
				}
			}
		}
		roads.addAll(lanes);
	}

	private static Polygon2 forma(int[][] corners) {
		int[] xs = new int[corners.length], zs = new int[corners.length];
		for (int k = 0; k < corners.length; k++) {
			xs[k] = corners[k][0] * 10;
			zs[k] = corners[k][1] * 10;
		}
		return new Polygon2(new int[][] {xs}, new int[][] {zs});
	}

	private static boolean dentro(List<Contorno> here, double xDm, double zDm) {
		for (Contorno c : here) {
			if (c.forma.contains(xDm, zDm)) {
				return true;
			}
		}
		return false;
	}

	/** How much of a line is inside the outlines or on them, from 0 to 1. */
	private static double parte(List<Contorno> here, Polyline2 l) {
		boolean near = false;
		for (Contorno c : here) {
			near |= l.maxX >= c.forma.minX && l.minX <= c.forma.maxX && l.maxZ >= c.forma.minZ && l.minZ <= c.forma.maxZ;
		}
		if (!near) {
			return 0;
		}
		int in = 0, all = 0;
		for (int s = 1; s < l.size(); s++) {
			double dx = l.x(s) - l.x(s - 1), dz = l.z(s) - l.z(s - 1);
			int steps = (int) Math.max(1, Math.hypot(dx, dz) / 40);
			for (int k = 0; k < steps; k++) {
				double x = l.x(s - 1) + dx * (k + 0.5) / steps, z = l.z(s - 1) + dz * (k + 0.5) / steps;
				all++;
				boolean mine = false;
				for (Contorno c : here) {
					mine |= c.forma.contains(x, z) || c.forma.distanceToEdge(x, z) < 25;
				}
				in += mine ? 1 : 0;
			}
		}
		return in / (double) all;
	}

	/** What is left of a way outside the outlines: its longest stretch, up to three blocks from the fence; null when it is next to nothing. */
	private static Polyline2 fuori(List<Contorno> here, Polyline2 l) {
		List<int[]> best = List.of(), run = new ArrayList<>();
		double longest = 0, length = 0;
		for (int s = 1; s < l.size(); s++) {
			double dx = l.x(s) - l.x(s - 1), dz = l.z(s) - l.z(s - 1);
			int steps = (int) Math.max(1, Math.hypot(dx, dz) / 20);
			for (int k = s == 1 ? 0 : 1; k <= steps; k++) {
				int x = (int) Math.round(l.x(s - 1) + dx * k / steps), z = (int) Math.round(l.z(s - 1) + dz * k / steps);
				boolean out = true;
				for (Contorno c : here) {
					out &= !c.forma.contains(x, z) && c.forma.distanceToEdge(x, z) >= 30;
				}
				if (out) {
					// the corners of the way and the ends of the stretch are enough
					length += run.isEmpty() ? 0 : Math.hypot(x - run.getLast()[0], z - run.getLast()[1]);
					if (run.size() > 1 && k > 1) {
						run.removeLast();
					}
					run.add(new int[] {x, z});
				}
				if (length > longest) {
					longest = length;
					best = List.copyOf(run);
				}
				if (!out) {
					run = new ArrayList<>();
					length = 0;
				}
			}
		}
		if (longest < 120 || best.size() < 2) {
			return null;
		}
		return new Polyline2(best.stream().mapToInt(p -> p[0]).toArray(), best.stream().mapToInt(p -> p[1]).toArray());
	}

	/** A building that is not there: it covers no ground, it has no door. */
	private static Building niente(Building b, int x, int z) {
		Polygon2 point = new Polygon2(new int[][] {{x, x, x}}, new int[][] {{z, z, z}});
		return new Building(b.osmRef(), BuildingKind.RUINS, point, 1, 1, RoofShape.NONE, b.heightSource(), -1, -1, -1, Landmark.NONE, 0, List.of(new Lot(x, z, Integer.MIN_VALUE, Integer.MIN_VALUE, -1, -1, 0, 0, true)), b.epoch());
	}

	/** The point of a public street nearest to a point, in decimetres, or null when there is none within a hundred blocks. */
	private static double[] strada(List<Road> roads, double x, double z) {
		double least = 1_000;
		double[] best = null;
		for (Road r : roads) {
			Polyline2 l = r.line();
			if (!pubblica(r) || l.maxX < x - least || l.minX > x + least || l.maxZ < z - least || l.minZ > z + least) {
				continue;
			}
			for (int s = 1; s < l.size(); s++) {
				double ax = l.x(s - 1), az = l.z(s - 1), ex = l.x(s) - ax, ez = l.z(s) - az, len2 = ex * ex + ez * ez;
				double t = len2 == 0 ? 0 : Math.clamp(((x - ax) * ex + (z - az) * ez) / len2, 0, 1), d = Math.hypot(ax + t * ex - x, az + t * ez - z);
				if (d < least) {
					least = d;
					best = new double[] {ax + t * ex, az + t * ez};
				}
			}
		}
		return best;
	}

	// ------------------------------------------------------------------ the signs on the fence

	/** A sign on the fence, on the side of who passes: its column, and the way it looks. */
	public record Cartello(int x, int z, int verso) {
	}

	private static final int PASSO = 22;
	private static final Derivato<List<Cartello>> CARTELLI = new Derivato<>((data, index) -> cartelli(contorni(data)));

	/** The signs of the fences of a dataset: one every twenty blocks and more, never by a gate. */
	public static List<Cartello> cartelli(CityData data) {
		List<Cartello> all = CARTELLI.of(data);
		return all == null ? List.of() : all;
	}

	private static List<Cartello> cartelli(List<Contorno> here) {
		List<Cartello> out = new ArrayList<>();
		for (Contorno c : here) {
			int[] xs = c.forma.ringX(0), zs = c.forma.ringZ(0);
			double left = PASSO / 2.0;
			for (int i = 0; i < xs.length; i++) {
				int j = (i + 1) % xs.length;
				double ax = xs[i] / 10.0, az = zs[i] / 10.0, dx = xs[j] / 10.0 - ax, dz = zs[j] / 10.0 - az, len = Math.hypot(dx, dz);
				for (double t = left; t < len; t += PASSO) {
					double x = ax + dx * t / len, z = az + dz * t / len;
					// outwards, along the axis of the grid that is most across the fence
					boolean alongX = Math.abs(dx) >= Math.abs(dz);
					int way = alongX ? c.forma.contains(x * 10, (z - 2) * 10) ? 2 : 0 : c.forma.contains((x - 2) * 10, z * 10) ? 1 : 3;
					int bx = (int) Math.floor(x) + DX[way], bz = (int) Math.floor(z) + DZ[way];
					if (varco(bx, bz, 9) == null && !dentro(here, bx * 10.0 + 5, bz * 10.0 + 5)) {
						out.add(new Cartello(bx, bz, way));
					}
				}
				left = PASSO - (len - left) % PASSO;
				if (left >= PASSO) {
					left -= PASSO;
				}
			}
		}
		return List.copyOf(out);
	}
}
