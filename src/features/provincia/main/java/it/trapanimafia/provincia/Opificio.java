package it.trapanimafia.provincia;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.RoadWalk;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityEnums.BuildingKind;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.live.OpenGround;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * The wineries and the oil mills of the towns (phase 20 [PV-20, PV-21]): where the map has the round tanks of a winery there is the cooperative one of the town, in a shed near the olive
 * groves its mill. Looked for once in all the squares of the province (FiliereTest writes comuni/opifici.json) and kept as data; no real firm is named, and which is whose is not said.
 *
 * @param cosa  cantina or frantoio
 * @param x     the corner of the yard before it, level and free, {@code largo} by {@code lungo} blocks; {@code y} its level
 * @param arrivo where a lorry or a tractor stops, by the road: x, z, the way it looks
 * @param coda  the places behind it, along the same street with its bends, for those that wait
 */
public record Opificio(String comune, String cosa, int x, int z, int largo, int lungo, double arrivoX, double arrivoZ, float arrivoVerso, String via, List<Posto> coda) {
	/** Where one works in the yard: in the middle, at the marble works between the easel and the rack. */
	public int lavoroX() {
		return x + (cosa.equals("segheria") && largo > lungo ? largo * 72 / 100 : largo / 2);
	}

	public int lavoroZ() {
		return z + (cosa.equals("segheria") && lungo >= largo ? lungo * 72 / 100 : lungo / 2);
	}

	/** A place in the queue: where, and the way one looks. */
	public record Posto(double x, double z, float yaw) {
	}

	private static volatile List<Opificio> all;

	public static List<Opificio> tutti() {
		List<Opificio> known = all;
		if (known == null) {
			known = new ArrayList<>();
			for (JsonElement e : Comuni.json("opifici").getAsJsonArray("opifici")) {
				JsonObject o = e.getAsJsonObject();
				known.add(new Opificio(o.get("comune").getAsString(), o.get("cosa").getAsString(), o.get("x").getAsInt(), o.get("z").getAsInt(), o.get("largo").getAsInt(), o.get("lungo").getAsInt(),
						o.get("ax").getAsDouble(), o.get("az").getAsDouble(), o.get("averso").getAsFloat(), o.get("via").getAsString(), posti(o)));
			}
			all = known = List.copyOf(known);
		}
		return known;
	}

	private static List<Posto> posti(JsonObject o) {
		List<Posto> out = new ArrayList<>();
		for (JsonElement e : o.has("coda") ? o.getAsJsonArray("coda") : new com.google.gson.JsonArray()) {
			out.add(new Posto(e.getAsJsonArray().get(0).getAsDouble(), e.getAsJsonArray().get(1).getAsDouble(), e.getAsJsonArray().get(2).getAsFloat()));
		}
		return List.copyOf(out);
	}

	/** The places behind one that has stopped by the road, as many as the street has room for before it ends. Any thread. */
	public static List<Posto> dietro(CityRepository.Loaded data, double x, double z, float yaw, int many, double apart) {
		List<Posto> out = new ArrayList<>();
		CityLocator.StreetHit hit = CityLocator.nearestStreet(data, x, z, 12);
		double a = Math.toRadians(yaw), hx = Math.sin(a), hz = -Math.cos(a);
		for (int k = 1; hit != null && k <= many; k++) {
			double[] p = RoadWalk.along(hit.road(), x, z, hx, hz, apart * k), next = RoadWalk.along(hit.road(), x, z, hx, hz, apart * k + 4);
			CityLocator.StreetHit there = CityLocator.nearestStreet(data, next[0], next[1], 12);
			if (there == null || there.road() != hit.road() || there.distance() > hit.distance() + 1) {
				break;
			}
			out.add(new Posto(Math.round(p[0] * 100) / 100.0, Math.round(p[1] * 100) / 100.0, Math.round(net.minecraft.util.Mth.wrapDegrees(p[2] + 180) * 10) / 10f));
		}
		return out;
	}

	/** That of a comune, or null when it has none. */
	public static Opificio di(String comune, String cosa) {
		return tutti().stream().filter(o -> o.comune.equals(comune) && o.cosa.equals(cosa)).findFirst().orElse(null);
	}

	/** The nearest to a place, of a kind. */
	public static Opificio vicino(String cosa, double x, double z) {
		return tutti().stream().filter(o -> o.cosa.equals(cosa)).min(Comparator.comparingDouble(o -> Math.hypot(o.x - x, o.z - z))).orElse(null);
	}

	// ------------------------------------------------------------------ looking for them

	/** The yard of a building: the largest level free rectangle near it with a road at hand; null where there is none. Any thread. */
	public static Opificio cortile(CityRepository.Loaded data, String comune, String cosa, int bx, int bz) {
		for (int[] size : new int[][] {{16, 9}, {9, 16}, {13, 8}, {8, 13}, {11, 7}, {7, 11}}) {
			Opificio best = null;
			double least = 99;
			for (int dx = -44; dx <= 44; dx += 2) {
				for (int dz = -44; dz <= 44; dz += 2) {
					int x = bx + dx, z = bz + dz;
					double far = Math.hypot(dx + size[0] / 2.0, dz + size[1] / 2.0);
					if (far >= least || far > 46 || OpenGround.level(data.data(), data.index(), x, z, x + size[0] - 1, z + size[1] - 1, OpenGround.Where.PEOPLE) == Integer.MIN_VALUE && !piano(data, x, z, size[0], size[1])) {
						continue;
					}
					ScuolaPlan.Fermata stop = ScuolaPlan.accosto(data, x + size[0] / 2, z + size[1] / 2, 34);
					if (stop != null) {
						best = new Opificio(comune, cosa, x, z, size[0], size[1], stop.x(), stop.z(), stop.yaw(), stop.via() == null ? "" : stop.via(), dietro(data, stop.x(), stop.z(), stop.yaw(), 3, 8.5));
						least = far;
					}
				}
			}
			if (best != null) {
				return best;
			}
		}
		return null;
	}

	/** Whether a rectangle is land without houses nor streets, nearly level: the bare ground of a yard, that is not a place for people of the map. */
	private static boolean piano(CityRepository.Loaded data, int x0, int z0, int wide, int deep) {
		int y = CityTerrain.streetY(x0, z0);
		for (int a : data.index().areas(x0, z0, x0 + wide - 1, z0 + deep - 1)) { // a playing field is level and free, and is not a yard
			var area = data.data().areas().get(a);
			switch (area.kind()) {
				case PITCH, PLAYGROUND, CEMETERY, WATER, SALT_POND -> {
					for (int x = x0; x < x0 + wide; x++) {
						for (int z = z0; z < z0 + deep; z++) {
							if (area.shape().containsBlock(x, z)) {
								return false;
							}
						}
					}
				}
				default -> {
				}
			}
		}
		for (int x = x0; x < x0 + wide; x++) {
			for (int z = z0; z < z0 + deep; z++) {
				if (!CityTerrain.land(data, x, z) || CityTerrain.built(data.data(), data.index(), x, z) || CityTerrain.streetY(x, z) != y || it.trapanimafia.world.StreetLevels.pick(data.data(), data.index(), x, z, true).road() >= 0) {
					return false;
				}
			}
		}
		return true;
	}

	/** The tanks of the wineries of a square, by the middle of each group and how many there are: the largest groups first. */
	public static List<int[]> silos(CityRepository.Loaded data) {
		List<int[]> tanks = new ArrayList<>(), groups = new ArrayList<>();
		for (Building b : data.data().buildings()) {
			if (b.kind() == BuildingKind.SILO) {
				tanks.add(new int[] {(b.shape().minX + b.shape().maxX) / 20, (b.shape().minZ + b.shape().maxZ) / 20});
			}
		}
		while (!tanks.isEmpty()) {
			int[] head = tanks.getFirst();
			List<int[]> near = tanks.stream().filter(t -> Math.hypot(t[0] - head[0], t[1] - head[1]) < 70).toList();
			groups.add(new int[] {(int) near.stream().mapToInt(t -> t[0]).average().orElse(0), (int) near.stream().mapToInt(t -> t[1]).average().orElse(0), near.size()});
			tanks.removeAll(near);
		}
		groups.sort(Comparator.comparingInt(g -> -g[2]));
		return groups;
	}
}
