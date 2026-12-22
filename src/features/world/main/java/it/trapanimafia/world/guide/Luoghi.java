package it.trapanimafia.world.guide;

import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.Derivato;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * The places of the map wherever in the province (phase 20 [PV-2]): one by the number it has on the map and about where it is, or those of a kind round a point. Each square of the
 * province has its own; what is asked for in a square that is not in memory is not known, and nobody waits for it.
 */
public final class Luoghi {
	private static final Derivato<Map<Long, Poi>> PER_NUMERO = new Derivato<>((data, index) -> {
		Map<Long, Poi> out = new HashMap<>();
		data.pois().forEach(p -> out.putIfAbsent(p.osmRef(), p));
		return out;
	});

	private Luoghi() {
	}

	/** The place with a number, about a point in blocks; null when there is none, or its square is not in memory. */
	public static Poi di(long ref, int x, int z) {
		CityRepository.Loaded data = CityRepository.ready(x, z);
		return data == null ? null : PER_NUMERO.of(data.data()).get(ref);
	}

	/** The places of some kinds within so many blocks of a point, the nearest first. */
	public static List<Poi> vicini(double x, double z, double within, Predicate<PoiKind> kinds) {
		CityRepository.Loaded data = CityRepository.ready((int) Math.floor(x), (int) Math.floor(z));
		return data == null ? List.of() : vicini(data, x, z, within, kinds);
	}

	/** The nearest ground in the open to a place, that the map may keep deep inside its building: where one stands before it. Itself when it is in the open, or when the square of the point it was looked for from is not in memory. */
	public static int[] davanti(Poi p, int fromX, int fromZ) {
		CityRepository.Loaded data = CityRepository.ready(fromX, fromZ);
		for (int r = 0; data != null && r <= DENTRO; r++) {
			int[] best = null;
			for (int d = -r; d <= r; d++) {
				for (int[] at : new int[][] {{d, -r}, {d, r}, {-r, d}, {r, d}}) {
					int x = p.blockX() + at[0], z = p.blockZ() + at[1];
					if ((best == null || Math.hypot(at[0], at[1]) < Math.hypot(best[0] - p.blockX(), best[1] - p.blockZ())) && !CityTerrain.built(data.data(), data.index(), x, z)) {
						best = new int[] {x, z};
					}
				}
			}
			if (best != null) {
				return best;
			}
		}
		return new int[] {p.blockX(), p.blockZ()};
	}

	/** How deep in a building one looks for the way out. */
	private static final int DENTRO = 40;

	/** The same in a dataset one has already. Pure. */
	public static List<Poi> vicini(CityRepository.Loaded data, double x, double z, double within, Predicate<PoiKind> kinds) {
		int r = (int) Math.ceil(within), cx = (int) Math.floor(x), cz = (int) Math.floor(z);
		List<Poi> out = new ArrayList<>();
		for (int k : data.index().pois(cx - r, cz - r, cx + r, cz + r)) {
			Poi p = data.data().pois().get(k);
			if (kinds.test(p.kind()) && Math.hypot(p.blockX() - x, p.blockZ() - z) <= within) {
				out.add(p);
			}
		}
		out.sort(Comparator.comparingDouble(p -> Math.hypot(p.blockX() - x, p.blockZ() - z)));
		return out;
	}
}
