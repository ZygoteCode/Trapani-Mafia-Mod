package it.trapanimafia.world;

import it.trapanimafia.world.city.CityEnums;
import it.trapanimafia.world.city.CityFeatures;
import it.trapanimafia.world.live.OpenGround;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Where one arrives in a town (phase 33). The map knows a town by a point, and the point may be in the middle of somebody's kitchen: one gets there in the open instead, in the square that has a name, the
 * nearer to the town hall and to the mother church the better, or else on the widest ground there is within a couple of minutes, looking the way one sees farthest. Reads the map of the place: it is asked
 * aside, never on the thread of the game.
 */
public final class InPiazza {
	/** How far from the point one looks, and how far one sees. */
	private static final int LONTANO = 150, VISTA = 44;
	private static final Map<Long, int[]> NOTE = new ConcurrentHashMap<>();

	private InPiazza() {
	}

	/** {x, z, yaw}: the point itself where there is no open ground at all. */
	public static int[] di(int x, int z) {
		return NOTE.computeIfAbsent((long) x << 32 | z & 0xFFFFFFFFL, k -> cerca(CityRepository.at(x, z), x, z));
	}

	static int[] cerca(CityRepository.Loaded data, int x, int z) {
		if (data == null) {
			return new int[] {x, z, 0};
		}
		List<Piazza> places = new ArrayList<>();
		for (int dz = -LONTANO; dz <= LONTANO; dz += 10) {
			for (int dx = -LONTANO; dx <= LONTANO; dx += 10) {
				int open = aperto(data, x + dx, z + dz, 2, 6);
				if (open > 0) {
					places.add(new Piazza(x + dx, z + dz, open - Math.max(Math.abs(dx), Math.abs(dz)) / 14.0)); // what is farther has to be better
				}
			}
		}
		for (Piazza p : piazze(data, x, z)) {
			for (int[] d : new int[][] {{0, 0}, {8, 0}, {-8, 0}, {0, 8}, {0, -8}, {14, 0}, {-14, 0}, {0, 14}, {0, -14}}) {
				int open = aperto(data, p.x + d[0], p.z + d[1], 2, 6);
				if (open >= 7) {
					places.add(new Piazza(p.x + d[0], p.z + d[1], open + p.bonus));
				}
			}
		}
		places.sort(Comparator.comparingDouble(p -> -p.bonus));
		int[] middle = {x, z};
		double most = -1;
		for (Piazza p : places.subList(0, Math.min(60, places.size()))) { // among the best ones where one sees more: an alley may be all paved and still be an alley
			double worth = p.bonus + respiro(data, p.x, p.z) * 16;
			if (worth > most) {
				most = worth;
				middle = new int[] {p.x, p.z};
			}
		}
		int[] best = middle;
		most = -1;
		for (int dz = -8; dz <= 8; dz += 4) {
			for (int dx = -8; dx <= 8; dx += 4) {
				double open = aperto(data, middle[0] + dx, middle[1] + dz, 3, 4) - Math.hypot(dx, dz) / 20;
				if (open > most) {
					most = open;
					best = new int[] {middle[0] + dx, middle[1] + dz};
				}
			}
		}
		return new int[] {best[0], best[1], verso(data, best[0], best[1])};
	}

	/** A square with a name, and how much it counts to be that one. */
	private record Piazza(int x, int z, double bonus) {
	}

	/** The squares of the map round a point: a «piazza» before a «largo», near the town hall and the churches, not too far. */
	private static List<Piazza> piazze(CityRepository.Loaded data, int x, int z) {
		List<int[]> churches = new ArrayList<>(), halls = new ArrayList<>();
		for (CityFeatures.Poi p : data.data().pois()) {
			int px = p.blockX(), pz = p.blockZ();
			if (Math.abs(px - x) < 2 * LONTANO && Math.abs(pz - z) < 2 * LONTANO) {
				if (p.kind() == CityEnums.PoiKind.TOWNHALL) {
					halls.add(new int[] {px, pz});
				} else if (p.kind() == CityEnums.PoiKind.PLACE_OF_WORSHIP) {
					churches.add(new int[] {px, pz});
				}
			}
		}
		List<Piazza> out = new ArrayList<>();
		for (CityFeatures.Area a : data.data().areas()) {
			double worth = nome(data.data().string(a.name()));
			if (worth > 0) {
				double[] c = a.shape().centroid();
				piazza(out, Math.floorDiv((int) c[0], 10), Math.floorDiv((int) c[1], 10), x, z, worth, halls, churches);
			}
		}
		for (int r : data.index().roads(x - 2 * LONTANO, z - 2 * LONTANO, x + 2 * LONTANO, z + 2 * LONTANO)) {
			CityFeatures.Road road = data.data().roads().get(r);
			double worth = nome(data.data().string(road.name()));
			if (worth > 0) {
				int m = road.line().size() / 2;
				piazza(out, Math.floorDiv((road.line().x(m - 1) + road.line().x(m)) / 2, 10), Math.floorDiv((road.line().z(m - 1) + road.line().z(m)) / 2, 10), x, z, worth, halls, churches);
			}
		}
		return out;
	}

	private static double nome(String name) {
		String n = name == null ? "" : name.toLowerCase(Locale.ROOT);
		return n.startsWith("piazza ") ? 9 : n.startsWith("largo ") || n.startsWith("piazzetta ") ? 4 : 0;
	}

	private static void piazza(List<Piazza> out, int px, int pz, int x, int z, double worth, List<int[]> halls, List<int[]> churches) {
		double far = Math.hypot(px - x, pz - z);
		if (far < 2 * LONTANO) {
			out.add(new Piazza(px, pz, worth - far / 24 + vicino(halls, px, pz, 90) * 8 + vicino(churches, px, pz, 70) * 6));
		}
	}

	/** One beside the nearest of some points, nothing from a distance on. */
	private static double vicino(List<int[]> points, int x, int z, int none) {
		return points.stream().mapToDouble(p -> Math.max(0, 1 - Math.hypot(p[0] - x, p[1] - z) / none)).max().orElse(0);
	}

	/** How much of what is round a column is a square, a pavement, a street without cars; nothing when the column itself is not. */
	private static int aperto(CityRepository.Loaded data, int x, int z, int reach, int step) {
		if (!OpenGround.free(data.data(), data.index(), x, z, OpenGround.Where.PEOPLE) || CityLocator.buildingAt(data, x, z) >= 0) {
			return 0;
		}
		int n = 0;
		for (int dz = -reach; dz <= reach; dz++) {
			for (int dx = -reach; dx <= reach; dx++) {
				n += OpenGround.free(data.data(), data.index(), x + dx * step, z + dz * step, OpenGround.Where.PEOPLE) ? 1 : 0;
			}
		}
		return n;
	}

	/** How far one sees from a column, all round, before a house: from nought to one. */
	private static double respiro(CityRepository.Loaded data, int x, int z) {
		double sum = 0;
		for (int k = 0; k < 16; k++) {
			double a = k * Math.PI / 8;
			int far = 2;
			while (far < VISTA && CityLocator.buildingAt(data, x + (int) Math.round(Math.cos(a) * far), z + (int) Math.round(Math.sin(a) * far)) < 0) {
				far += 3;
			}
			sum += Math.min(far, VISTA);
		}
		return sum / 16 / VISTA;
	}

	/** Which way one looks as one gets there, once the place is there: not at a lamp post, nor at a trunk, when there is a clear view beside it. */
	static float sguardo(ServerLevel city, int x, int z, int yaw) {
		double y = CityTerrain.standY(x, z) + 1.62;
		float best = yaw;
		double most = -1;
		for (int k = 0; k < 9; k++) {
			float way = yaw + (k % 2 == 0 ? 1 : -1) * ((k + 1) / 2) * 15f;
			double ux = -Math.sin(Math.toRadians(way)), uz = Math.cos(Math.toRadians(way)), clear = 7;
			for (double side = -0.7; side <= 0.7; side += 0.7) {
				for (double far = 0.5; far < clear; far += 0.25) {
					BlockPos at = BlockPos.containing(x + 0.5 + ux * far - uz * side, y, z + 0.5 + uz * far + ux * side);
					if (Arrivo.ce(city, at.getX(), at.getZ()) && !city.getBlockState(at).getShape(city, at).isEmpty()) {
						clear = far;
					}
				}
			}
			if (clear > most + 0.5) {
				most = clear;
				best = way;
			}
		}
		return best;
	}

	/** The way one sees farthest before a house, with a house at the end of it. */
	private static int verso(CityRepository.Loaded data, int x, int z) {
		int best = 0, most = -1;
		for (int k = 0; k < 16; k++) {
			double a = k * Math.PI / 8;
			int far = 1;
			while (far < VISTA && CityLocator.buildingAt(data, x + (int) Math.round(Math.cos(a) * far), z + (int) Math.round(Math.sin(a) * far)) < 0) {
				far++;
			}
			int worth = far == VISTA ? VISTA / 3 : far; // a square is seen towards its houses, not towards the fields
			if (worth > most) {
				most = worth;
				best = (int) Math.round(Math.toDegrees(Math.atan2(-Math.cos(a), Math.sin(a))));
			}
		}
		return best;
	}
}
