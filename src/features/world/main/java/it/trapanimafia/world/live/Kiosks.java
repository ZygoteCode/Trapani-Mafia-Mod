package it.trapanimafia.world.live;

import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.gen.monument.Chiosco;
import it.trapanimafia.world.gen.monument.Monument;
import it.trapanimafia.world.signals.Premises;
import it.trapanimafia.world.signals.Premises.Spot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Who sells in the newsstands and in the kiosks that stand by themselves ({@link Chiosco}), and who stops before them. */
public final class Kiosks {
	private record Known(CityData data, Map<Long, Premises.Place> places) {
	}

	private static volatile Known known;

	private Kiosks() {
	}

	public static void register() {
		Premises.open(Kiosks::at);
	}

	private static long key(int x, int z) {
		return (long) x << 32 | z & 0xFFFFFFFFL;
	}

	private static Premises.Place at(int x, int z) {
		CityRepository.Loaded city = CityRepository.get();
		if (city == null) {
			return null;
		}
		Known k = known;
		if (k == null || k.data != city.data()) {
			Map<Long, Premises.Place> places = new HashMap<>();
			for (Monument m : Monument.all(city.data())) {
				if (m instanceof Chiosco c) {
					int dx = Fair.dx(c.way), dz = Fair.dz(c.way), r = Fair.right(c.way), y = c.level(city.data(), city.index()) + 1;
					List<Spot> guests = new ArrayList<>();
					for (int s = -1; s <= 1; s++) {
						guests.add(new Spot(c.x + dx * 2 + Fair.dx(r) * s, y, c.z + dz * 2 + Fair.dz(r) * s, c.way + 2 & 3, false));
					}
					Premises.Place place = new Premises.Place(c.ref, List.of(new Spot(c.x, y, c.z, c.way, false)), guests);
					places.put(key(c.x, c.z), place);
					for (Poi p : city.data().pois()) {
						if (p.osmRef() == c.ref) {
							places.put(key(p.blockX(), p.blockZ()), place); // where the map has it, to the block
						}
					}
				}
			}
			known = k = new Known(city.data(), places);
		}
		return k.places.get(key(x, z));
	}
}
