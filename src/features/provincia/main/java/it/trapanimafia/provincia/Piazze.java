package it.trapanimafia.provincia;

import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Fermate;
import it.trapanimafia.core.provincia.Mappa;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityEnums;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.city.Polyline2;
import it.trapanimafia.world.guide.Luoghi;
import net.minecraft.util.Util;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Where something can stand for some hours in the middle of a town (phase 20 [PV-14]): a level piece of a wide street near the square, not where the coach stops. Always the
 * same one. Looked for aside, because the map of the town has to be read.
 */
public final class Piazze {
	/** The middle of a level piece of street, the way it goes, half its width. */
	public record Largo(int x, int z, double ux, double uz, double half) {
		/** By the kerb on the right of who goes along it. */
		public double[] accosto() {
			double side = Math.max(0, half - 1.7);
			return new double[] {x + 0.5 - uz * side, z + 0.5 + ux * side};
		}

		public float yaw() {
			return (float) Math.toDegrees(Math.atan2(-ux, uz));
		}
	}

	/** How many blocks each way it must be level. */
	private static final int LEVEL = 9;
	private static final Map<String, Optional<Largo>> KNOWN = new ConcurrentHashMap<>();
	private static final Set<String> ASKED = ConcurrentHashMap.newKeySet();
	private static final Map<String, int[]> SEDI = new ConcurrentHashMap<>();

	private Piazze() {
	}

	/** The one of a comune; null while it is being looked for, or when there is none. */
	public static Largo di(String comune) {
		return di(comune, 0);
	}

	/** Another of its places, by a number: where the counter of the bank stands on its day, away from the tanker. */
	public static Largo di(String comune, int salt) {
		String key = salt == 0 ? comune : comune + "#" + salt;
		Optional<Largo> l = KNOWN.get(key);
		if (l == null && ASKED.add(key)) {
			Util.backgroundExecutor().execute(() -> {
				Optional<Largo> found = Optional.empty();
				try {
					found = Optional.ofNullable(trova(comune, salt));
				} catch (RuntimeException e) {
					it.trapanimafia.TrapaniMafiaMod.LOGGER.warn("Piazze: {}", comune, e);
				}
				KNOWN.put(key, found);
			});
		}
		return l == null ? null : l.orElse(null);
	}

	/** The middle of a town: the stop of the coaches, the quay of an island, or else the point the map gives. */
	public static int[] centro(String comune) {
		Fermate.Fermata boat = null;
		for (Fermate.Fermata f : Fermate.all()) {
			if (f.comune().equals(comune)) {
				if (f.mezzo() == Fermate.Mezzo.CORRIERA) {
					return new int[] {f.x(), f.z()};
				}
				boat = f.mezzo() == Fermate.Mezzo.NAVE ? f : boat;
			}
		}
		if (boat != null) {
			return new int[] {boat.x(), boat.z()};
		}
		var c = Mappa.get().confini(Comuni.of(comune).istat());
		return new int[] {c.x(), c.z()};
	}

	/** Looks for it: any thread. */
	public static Largo trova(String comune) {
		return trova(comune, 0);
	}

	public static Largo trova(String comune, int salt) {
		int[] at = centro(comune);
		CityRepository.Loaded data = CityRepository.at(at[0], at[1]);
		if (data == null) {
			return null;
		}
		Largo wide = cerca(data, at[0], at[1], 22, salt == 0 ? 130 : 190, LEVEL, salt);
		return wide != null ? wide : cerca(data, at[0], at[1], 10, 420, 6, salt); // the islands: the streets by the quay are short and narrow
	}

	/**
	 * A level piece of street round a point, not nearer than one distance nor farther than another, with so many level blocks each way: the nearest and widest, or by a number
	 * other than nought another of them.
	 */
	static Largo cerca(CityRepository.Loaded data, int x, int z, int from, int to, int level, int salt) {
		Largo best = null;
		double least = Double.MAX_VALUE;
		for (int r : data.index().roads(x - to, z - to, x + to, z + to)) {
			Road road = data.data().roads().get(r);
			boolean street = switch (road.kind()) {
				case PRIMARY, SECONDARY, TERTIARY, UNCLASSIFIED, RESIDENTIAL, LIVING_STREET, PEDESTRIAN -> true;
				default -> false;
			};
			if (!street || road.layer() != 0 || road.widthDm() < (to > 300 ? 34 : 48) || road.hasFlag(CityEnums.FLAG_BRIDGE) || road.hasFlag(CityEnums.FLAG_TUNNEL) || road.hasFlag(CityEnums.FLAG_PASSAGE)) {
				continue;
			}
			Polyline2 l = road.line();
			for (int i = 0; i + 1 < l.size(); i++) {
				double ax = l.x(i) / 10.0, az = l.z(i) / 10.0, dx = l.x(i + 1) / 10.0 - ax, dz = l.z(i + 1) / 10.0 - az, len = Math.hypot(dx, dz);
				for (double s = level; s <= len - level; s += 5) {
					double ux = dx / len, uz = dz / len, px = ax + ux * s, pz = az + uz * s, far = Math.hypot(px - x, pz - z);
					double score = far - Math.min(110, road.widthDm()) * 0.8 + (salt == 0 ? 0 : it.trapanimafia.world.gen.CityHash.at((int) px, (int) pz, salt) % 90);
					if (far < from || far > to || score >= least) {
						continue;
					}
					int y = CityTerrain.streetY((int) Math.floor(px), (int) Math.floor(pz));
					boolean flat = true;
					for (int k = -level; k <= level && flat; k += 3) {
						flat = CityTerrain.streetY((int) Math.floor(px + ux * k), (int) Math.floor(pz + uz * k)) == y;
					}
					if (flat) {
						least = score;
						best = new Largo((int) Math.floor(px), (int) Math.floor(pz), ux, uz, road.widthDm() / 20.0);
					}
				}
			}
		}
		return best;
	}

	/** Where the town hall of a comune is: before its door, or the middle of the town where the map has none; null while the map is not there. Both sides. */
	public static int[] municipio(String comune) {
		int[] known = SEDI.get(comune);
		if (known == null) {
			int[] at = centro(comune);
			if (CityRepository.ready(at[0], at[1]) == null) {
				return null;
			}
			Poi hall = Luoghi.vicini(at[0], at[1], 2_500, k -> k == CityEnums.PoiKind.TOWNHALL).stream().findFirst().orElse(null);
			SEDI.put(comune, known = hall == null ? at : Luoghi.davanti(hall, at[0], at[1]));
		}
		return known;
	}
}
