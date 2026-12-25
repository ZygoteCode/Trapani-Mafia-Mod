package it.trapanimafia.provincia.pompieri;

import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.gen.House;
import it.trapanimafia.world.gen.Houses;
import it.trapanimafia.world.gen.interior.Caserma;
import it.trapanimafia.world.gen.interior.Caserma.Stanza;
import it.trapanimafia.world.gen.interior.Interior;
import it.trapanimafia.world.gen.interior.Space;
import it.trapanimafia.world.gen.interior.Trade;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * What is inside the stations the map has, besides the headquarters (phase 26 [VF-32]): their building, and where on its ground floor somebody receives and somebody listens to the radio. The rooms are those of {@link Caserma}, that the
 * generator has built. Worked out aside, once: nobody waits for it.
 */
public final class Edifici {
	/** Where somebody works: the column, the way they look (0 north, 1 east, 2 south, 3 west), in which room. */
	public record Posto(int x, int z, int way, Stanza stanza) {
	}

	private static final Map<String, List<Posto>> POSTI = new ConcurrentHashMap<>();

	private Edifici() {
	}

	/** The building of a station: the nearest with a station on its ground floor; -1 for those in a yard, and for the headquarters, that is drawn by hand. */
	public static int di(CityRepository.Loaded d, Sedi.Sede s) {
		int best = -1;
		double near = 60;
		for (int b : d.index().buildings(s.x() - 40, s.z() - 40, s.x() + 40, s.z() + 40)) {
			var shape = d.data().buildings().get(b).shape();
			double far = shape.containsBlock(s.x(), s.z()) ? 0 : shape.distanceToEdge(s.x() * 10.0, s.z() * 10.0) / 10;
			if (far < near && Houses.trade(d.data(), d.index(), b, 0) == Trade.CASERMA) {
				near = far;
				best = b;
			}
		}
		return best;
	}

	/** The places on the ground floor. */
	static List<Posto> cerca(Sedi.Sede s) {
		CityRepository.Loaded d = CityRepository.at(s.x(), s.z());
		int b = d == null || !s.mappa() || s.id().equals("comando") ? -1 : di(d, s);
		House house = b < 0 ? null : Houses.of(d.data(), d.index(), b);
		List<Posto> out = new ArrayList<>();
		if (house == null) {
			return out;
		}
		for (Interior in : house.lot(0).inside()) {
			Map<Space, Stanza> rooms = Caserma.stanze(in);
			for (int[] p : in.posts) {
				Space room = p[3] == in.plot.floors[0] ? in.at(p[0], p[1], 0) : null;
				if (room != null && rooms.get(room) != null) {
					out.add(new Posto(p[0], p[1], p[2], rooms.get(room)));
				}
			}
		}
		return List.copyOf(out);
	}

	/** Whether a column is inside the building of a station, or in its wall. */
	public static boolean dentro(Sedi.Sede s, int x, int z) {
		CityRepository.Loaded d = CityRepository.ready(x, z);
		int b = d == null ? -1 : CityLocator.buildingAt(d, x, z);
		return b >= 0 && Houses.trade(d.data(), d.index(), b, 0) == Trade.CASERMA && Math.hypot(s.x() - x, s.z() - z) < 90;
	}

	/** The same, when it is known: empty until then. */
	public static List<Posto> posti(Sedi.Sede s) {
		List<Posto> known = POSTI.get(s.id());
		if (known == null && POSTI.putIfAbsent(s.id(), List.of()) == null) {
			Util.backgroundExecutor().execute(() -> POSTI.put(s.id(), cerca(s)));
		}
		return known == null ? List.of() : known;
	}
}
