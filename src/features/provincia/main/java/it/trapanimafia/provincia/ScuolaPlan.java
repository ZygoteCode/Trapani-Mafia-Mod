package it.trapanimafia.provincia;

import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.RoadWalk;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Lot;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.gen.Fronts;
import it.trapanimafia.world.guide.Luoghi;
import it.trapanimafia.world.route.RouteFinder;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The school of a town and the round of its bus (phase 20 [PV-29]), read from the map: the school nearest to the square, four corners far from it where children live, one after the
 * other round the town, every piece of the way a road a small bus can take; and a stretch of the wall of the school with room before it. Always the same ones. Worked out aside.
 */
public final class ScuolaPlan {
	/** Where the bus stands beside the road, the way it looks, and the name of the street. */
	public record Fermata(double x, double z, float yaw, String via) {
	}

	/** A piece of wall three blocks long with nothing before it: its first cell and the way it looks (0 north, 1 east, 2 south, 3 west). */
	public record Muro(int x, int z, int verso) {
	}

	/**
	 * @param scuolaX the school on the map; {@code scuola} where the bus stands before it
	 * @param metri   how long the round is
	 */
	public record Giro(String comune, int scuolaX, int scuolaZ, Fermata scuola, List<Fermata> fermate, int metri, List<Muro> muri) {
	}

	/** How many corners, how far from the school at least and at most, how far one from the other at least. */
	static final int FERMATE = 4, VICINO = 240, LONTANO = 1_350, TRA = 230;
	private static final Map<String, Optional<Giro>> KNOWN = new ConcurrentHashMap<>();
	private static final Set<String> ASKED = ConcurrentHashMap.newKeySet();

	private ScuolaPlan() {
	}

	/** That of a comune; null while it is being looked for, or where the map has no school. */
	public static Giro di(String comune) {
		Optional<Giro> g = KNOWN.get(comune);
		if (g == null && ASKED.add(comune)) {
			Util.backgroundExecutor().execute(() -> {
				Optional<Giro> found = Optional.empty();
				try {
					found = Optional.ofNullable(trova(comune));
				} catch (RuntimeException e) {
					it.trapanimafia.TrapaniMafiaMod.LOGGER.warn("Scuola: {}", comune, e);
				}
				KNOWN.put(comune, found);
			});
		}
		return g == null ? null : g.orElse(null);
	}

	/** Beside the road nearest to a place, where a small bus can stand; null where there is none so near. */
	static Fermata accosto(CityRepository.Loaded data, int x, int z, int within) {
		CityLocator.StreetHit hit = CityLocator.nearestStreet(data, x + 0.5, z + 0.5, within);
		if (hit == null || !RouteFinder.drivable(hit.road()) || hit.road().widthDm() < 34) {
			return null;
		}
		double[] at = RoadWalk.park(hit.road(), x, z);
		return at == null ? null : new Fermata(at[0], at[1], (float) at[2], hit.name());
	}

	/** Looks for it: any thread. */
	public static Giro trova(String comune) {
		int[] at = Piazze.centro(comune);
		CityRepository.Loaded data = CityRepository.at(at[0], at[1]);
		if (data == null) {
			return null;
		}
		for (Poi school : Luoghi.vicini(data, at[0], at[1], 1_900, k -> k == PoiKind.SCHOOL).stream().limit(4).toList()) {
			int sx = school.blockX(), sz = school.blockZ();
			Fermata before = accosto(data, sx, sz, 60);
			if (before == null) {
				continue;
			}
			// the corners where somebody lives, in an order of their own
			List<Fermata> maybe = new ArrayList<>();
			for (int b : data.index().buildings(sx - LONTANO, sz - LONTANO, sx + LONTANO, sz + LONTANO)) {
				Building bd = data.data().buildings().get(b);
				if (bd.ingresso() == null || CityHash.at(b, sx, 0x5C0) % 9 != 0 || !it.trapanimafia.world.guide.Facciate.abitata(data, b)) {
					continue;
				}
				Lot l = bd.ingresso();
				double far = Math.hypot(l.doorX() - sx, l.doorZ() - sz);
				Fermata f = far < VICINO || far > LONTANO ? null : accosto(data, l.doorX(), l.doorZ(), 12);
				if (f != null) {
					maybe.add(f);
				}
			}
			List<Fermata> stops = scegli(data, before, maybe);
			if (stops.size() < 3) {
				continue;
			}
			// round the town, not to and fro
			stops.sort(Comparator.comparingDouble(f -> Math.atan2(f.z() - before.z(), f.x() - before.x())));
			double metres = 0;
			Fermata last = before;
			for (Fermata f : stops) {
				metres += strada(data, last, f);
				last = f;
			}
			metres += strada(data, last, before);
			return new Giro(comune, sx, sz, before, List.copyOf(stops), (int) metres, muri(data, school, before));
		}
		return null;
	}

	/** Those farthest from the school and from each other, that one really reaches. */
	private static List<Fermata> scegli(CityRepository.Loaded data, Fermata school, List<Fermata> maybe) {
		List<Fermata> out = new ArrayList<>(), left = new ArrayList<>(maybe);
		for (int tries = 0; out.size() < FERMATE && !left.isEmpty() && tries < 14; tries++) {
			Fermata best = null;
			double most = 0;
			for (Fermata f : left) {
				double least = Math.hypot(f.x() - school.x(), f.z() - school.z());
				for (Fermata o : out) {
					least = Math.min(least, Math.hypot(f.x() - o.x(), f.z() - o.z()));
				}
				if (least > most) {
					most = least;
					best = f;
				}
			}
			if (best == null || most < TRA) {
				break;
			}
			left.remove(best);
			double way = strada(data, school, best);
			if (way > 0 && way < 3_600) {
				out.add(best);
			}
		}
		return out;
	}

	/** How long the way is by car between two places; 0 where there is none. */
	static double strada(CityRepository.Loaded data, Fermata a, Fermata b) {
		return RouteFinder.length(RouteFinder.drive(data.data(), data.index(), (int) a.x(), (int) a.z(), (int) b.x(), (int) b.z()));
	}

	/** Where something can hang on the wall of the school: that the map puts in the building, or in the yard beside it, and then it is the one with the longest walls about there. */
	private static List<Muro> muri(CityRepository.Loaded data, Poi school, Fermata bus) {
		int x = school.blockX(), z = school.blockZ(), here = CityLocator.buildingAt(data, x, z);
		List<Integer> near = new ArrayList<>();
		for (int b : data.index().buildings(x - CORTILE, z - CORTILE, x + CORTILE, z + CORTILE)) {
			if (b != here) {
				near.add(b);
			}
		}
		near.sort(Comparator.comparingInt((Integer b) -> -Fronts.of(data.data().buildings().get(b), (cx, cz) -> true).all.stream().mapToInt(Fronts.Front::length).sum()));
		if (here >= 0) {
			near.addFirst(here);
		}
		List<Muro> out = List.of();
		for (int k = 0; k < Math.min(5, near.size()) && out.isEmpty(); k++) {
			out = muri(data, near.get(k));
		}
		// first those that who gets off the bus sees
		return out.stream().sorted(Comparator.comparingDouble(m -> Math.hypot(m.x() - bus.x(), m.z() - bus.z()))).limit(16).toList();
	}

	private static final int CORTILE = 38;

	/** The places of the walls of a building with level ground before them. */
	private static List<Muro> muri(CityRepository.Loaded data, int b) {
		List<Muro> out = new ArrayList<>();
		List<Fronts.Front> fronts = new ArrayList<>(Fronts.of(data.data().buildings().get(b), (x, z) -> !CityTerrain.built(data.data(), data.index(), x, z)).all);
		fronts.removeIf(f -> f.yard || f.length() < 6);
		for (Fronts.Front f : fronts) {
			int way = switch (f.side) {
				case NORTH -> 0;
				case EAST -> 1;
				case SOUTH -> 2;
				case WEST -> 3;
			};
			// a big piece runs to the right of who looks at it from behind: the first cell is the one at that end
			boolean up = way == 0 || way == 3 ? false : true;
			for (int c = 1; c + 3 < f.length(); c += 2) {
				if (!f.level(c, c + 1) || !f.level(c, c + 2) || f.cuneo(c) != null || f.cuneo(c + 1) != null || f.cuneo(c + 2) != null) { // not where the wall is made of wedges
					continue;
				}
				int[] ground = new int[3];
				for (int k = 0; k < 3; k++) {
					ground[k] = CityTerrain.streetY(f.x(c + k) + f.side.dx, f.z(c + k) + f.side.dz);
				}
				if (ground[0] == ground[1] && ground[1] == ground[2]) {
					int first = up ? c + 2 : c;
					out.add(new Muro(f.x(first) + f.side.dx, f.z(first) + f.side.dz, way));
				}
			}
		}
		return out;
	}
}
