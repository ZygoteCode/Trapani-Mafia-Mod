package it.trapanimafia.economy;

import it.trapanimafia.economy.shop.Forno;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityEnums;
import it.trapanimafia.world.city.CityFeatures.Poi;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The round of the bread (phase 16 [NC-46]): at seven one baker of every bakery takes the baskets of the morning to the nearest grocer, stays the time it
 * takes to hand them over, and walks back to the oven. The one who goes is always the same, the youngest of the bakery; the grocer is the nearest one within
 * a walk. Worked out from the census, the same every day.
 */
final class Garzoni {
	/** How far the round goes, in blocks: farther than this the grocer has its own oven. */
	static final double REACH = 420;
	/** The round ends a quarter of an hour before the grocer opens its bread: then the baker is back at the oven. */
	static final double BACK = Forno.DELIVERED - 0.25;

	/** The baker who goes, for every bakery that has a grocer within reach, and where. */
	private static Map<UUID, int[]> rounds;
	private static int seen = -1;

	private Garzoni() {
	}

	static void register() {
		Programme.register(Garzoni::duty);
	}

	static Programme.Duty duty(Resident r, long day, double hour) {
		if (r.profession() != Profession.PANETTIERE || hour < Forno.ROUND || hour >= BACK || !r.alive || !r.work().hasPlace()) {
			return null;
		}
		int[] to = rounds().get(r.id());
		return to == null ? null : new Programme.Duty(Activity.WORK, to[0], to[1]);
	}

	private static Map<UUID, int[]> rounds() {
		Census census = ResidentsFeature.census();
		CityRepository.Loaded city = CityRepository.get();
		int size = census == null ? -1 : census.size();
		if (rounds != null && size == seen) {
			return rounds;
		}
		seen = size;
		rounds = census == null || city == null ? Map.of() : plan(census.residents(), city.data().pois());
		return rounds;
	}

	/** Who goes from each bakery, and to which grocer: the youngest baker, the nearest grocer within reach. */
	static Map<UUID, int[]> plan(List<Resident> people, List<Poi> pois) {
		Map<Long, Resident> boy = new HashMap<>();
		for (Resident r : people) {
			if (r.profession() != Profession.PANETTIERE || !r.alive || !r.work().hasPlace()) {
				continue;
			}
			boy.merge(r.work().poiRef(), r, (a, b) -> b.identity().age() < a.identity().age()
					|| b.identity().age() == a.identity().age() && b.identity().index() < a.identity().index() ? b : a);
		}
		List<Poi> grocers = new ArrayList<>();
		Map<Long, Poi> bakeries = new HashMap<>();
		for (Poi p : pois) {
			if ((p.flags() & CityEnums.FLAG_IN_COMUNE) == 0) {
				continue;
			}
			if (Forno.grocer(p.kind())) {
				grocers.add(p);
			} else if (Forno.oven(p.kind())) {
				bakeries.put(p.osmRef(), p);
			}
		}
		Map<UUID, int[]> out = new HashMap<>();
		boy.forEach((ref, baker) -> {
			Poi oven = bakeries.get(ref);
			if (oven == null) {
				return;
			}
			Poi best = null;
			double near = REACH * REACH;
			for (Poi g : grocers) {
				double dx = g.blockX() - oven.blockX(), dz = g.blockZ() - oven.blockZ(), d = dx * dx + dz * dz;
				if (d < near) {
					near = d;
					best = g;
				}
			}
			if (best != null) {
				out.put(baker.id(), new int[] {best.blockX(), best.blockZ()});
			}
		});
		return out;
	}
}
