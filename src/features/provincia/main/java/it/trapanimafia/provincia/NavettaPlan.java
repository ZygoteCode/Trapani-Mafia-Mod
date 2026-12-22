package it.trapanimafia.provincia;

import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Folla;
import it.trapanimafia.core.provincia.Marine;
import it.trapanimafia.provincia.ScuolaPlan.Fermata;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Lot;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.Lidi;
import it.trapanimafia.world.signals.Parcheggi;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Where the shuttle of a town by the sea goes (phase 20 [PV-18]), read from the map: from a car park far from the water, by the square, to the beach with the most umbrellas; every piece of
 * the way a road a small bus can take. Always the same one. Worked out aside.
 */
public final class NavettaPlan {
	/**
	 * @param mareX  the beach, where who gets off walks to; {@code spiaggia} where the bus stands for it
	 * @param metri  how long the way is, one way
	 */
	public record Linea(String comune, Fermata parcheggio, Fermata centro, Fermata spiaggia, int mareX, int mareZ, int metri) {
		public List<Fermata> fermate() {
			return centro == null ? List.of(parcheggio, spiaggia) : List.of(parcheggio, centro, spiaggia);
		}
	}

	private static final Map<String, Optional<Linea>> KNOWN = new ConcurrentHashMap<>();
	private static final Set<String> ASKED = ConcurrentHashMap.newKeySet();

	private NavettaPlan() {
	}

	/** That of a comune; null while it is being looked for, or where there is none. */
	public static Linea di(String comune) {
		Comuni.Profilo c = Comuni.of(comune);
		if (!Folla.meta(c) || comune.equals("trapani")) {
			return null;
		}
		Optional<Linea> l = KNOWN.get(comune);
		if (l == null && ASKED.add(comune)) {
			Util.backgroundExecutor().execute(() -> {
				Optional<Linea> found = Optional.empty();
				try {
					found = Optional.ofNullable(trova(comune));
				} catch (RuntimeException e) {
					it.trapanimafia.TrapaniMafiaMod.LOGGER.warn("Navetta: {}", comune, e);
				}
				KNOWN.put(comune, found);
			});
		}
		return l == null ? null : l.orElse(null);
	}

	/** Looks for it: any thread. */
	public static Linea trova(String comune) {
		Marine.Marina sea = Marine.di(comune);
		CityRepository.Loaded data = sea == null || comune.equals("erice") ? null : CityRepository.at(sea.x(), sea.z());
		if (data == null) {
			return null;
		}
		int[] middle = Piazze.centro(comune), at = {sea.x(), sea.z()};
		boolean near = Math.hypot(middle[0] - at[0], middle[1] - at[1]) < 2_600;
		// the beaches, the fullest near the town first
		List<Lidi.Stretch> sand = new ArrayList<>(Lidi.all(data.data(), data.index()).stream().filter(s -> Math.hypot(s.x - at[0], s.z - at[1]) < 1_500 && here(comune, s.x, s.z)).toList());
		sand.sort(Comparator.comparingDouble(s -> -s.umbrellas() / (1 + Math.hypot(s.x - at[0], s.z - at[1]) / 500)));
		Fermata centre = near ? ScuolaPlan.accosto(data, middle[0], middle[1], 90) : null;
		for (Lidi.Stretch s : sand.stream().limit(5).toList()) {
			Fermata shore = ScuolaPlan.accosto(data, s.x, s.z, 220);
			if (shore == null) {
				continue;
			}
			Fermata town = centre == null || Math.hypot(centre.x() - shore.x(), centre.z() - shore.z()) < 180 ? null : centre;
			for (Fermata far : parcheggi(data, comune, shore, town)) {
				double metres = town == null ? ScuolaPlan.strada(data, far, shore) : ScuolaPlan.strada(data, far, town) * Math.signum(ScuolaPlan.strada(data, town, shore)) + ScuolaPlan.strada(data, town, shore);
				boolean back = ScuolaPlan.strada(data, shore, far) > 0;
				if (metres > 350 && metres < 7_000 && back) {
					return new Linea(comune, far, town, shore, s.x, s.z, (int) metres);
				}
			}
		}
		return null;
	}

	private static boolean here(String comune, double x, double z) {
		Comuni.Profilo c = Comuni.at(x, z);
		return c != null && c.id().equals(comune);
	}

	/** The places one leaves the car at: the car parks of the map far from the water, the largest first; then a street at the edge of the town. */
	private static List<Fermata> parcheggi(CityRepository.Loaded data, String comune, Fermata shore, Fermata town) {
		List<Fermata> out = new ArrayList<>();
		int x = (int) shore.x(), z = (int) shore.z();
		List<Parcheggi.Lot> lots = new ArrayList<>(Parcheggi.in(data.data(), data.index(), x - 2_600, z - 2_600, x + 2_600, z + 2_600));
		lots.removeIf(l -> l.stalls().size() < 10 || !lontano((l.x0() + l.x1()) / 2.0, (l.z0() + l.z1()) / 2.0, shore, town));
		lots.sort(Comparator.comparingInt(l -> -l.stalls().size()));
		for (Parcheggi.Lot l : lots.stream().limit(6).toList()) {
			Fermata f = ScuolaPlan.accosto(data, (l.x0() + l.x1()) / 2, (l.z0() + l.z1()) / 2, 80);
			if (f != null && here(comune, f.x(), f.z())) {
				out.add(f);
			}
		}
		for (int b : data.index().buildings(x - 1_700, z - 1_700, x + 1_700, z + 1_700)) {
			Building bd = data.data().buildings().get(b);
			if (out.size() >= 14) {
				break;
			}
			if (bd.lots().isEmpty() || CityHash.at(b, x, 0x9A7) % 23 != 0) {
				continue;
			}
			Lot l = bd.lots().getFirst();
			Fermata f = l.doorX() == Integer.MIN_VALUE || !lontano(l.doorX(), l.doorZ(), shore, town) ? null : ScuolaPlan.accosto(data, l.doorX(), l.doorZ(), 14);
			if (f != null && here(comune, f.x(), f.z())) {
				out.add(f);
			}
		}
		return out;
	}

	private static boolean lontano(double x, double z, Fermata shore, Fermata town) {
		double far = Math.hypot(x - shore.x(), z - shore.z());
		return far > 420 && far < 2_600 && (town == null || Math.hypot(x - town.x(), z - town.z()) > 260);
	}
}
