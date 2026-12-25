package it.trapanimafia.residents.sim;

import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Resident;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Where the families of the census live, door by door and storey by storey: their windows are lit when somebody is really at home,
 * and dark when they are all out or asleep (TownLife). Server thread only.
 */
public final class Households {
	private record Key(int doorX, int doorZ, int storey) {
	}

	private static Census of;
	private static int size = -1;
	private static final Map<Key, List<List<Resident>>> HOMES = new HashMap<>();

	private Households() {
	}

	private static void read(Census census) {
		Map<Key, TreeMap<Integer, List<Resident>>> found = new HashMap<>();
		for (Resident r : census.residents()) {
			Resident.Home h = r.home();
			List<Resident> family = found.computeIfAbsent(new Key(h.doorX(), h.doorZ(), h.floor()), k -> new TreeMap<>()).computeIfAbsent(h.household(), k -> new ArrayList<>());
			if (r.alive) { // a flat nobody lives in any more keeps its place: the others do not move
				family.add(r);
			}
		}
		HOMES.clear();
		found.forEach((k, v) -> HOMES.put(k, new ArrayList<>(v.values())));
		of = census;
		size = census.changes();
	}

	/** The family in the {@code nth} dwelling of a storey, or null when nobody of the census lives there. */
	public static List<Resident> at(int doorX, int doorZ, int storey, int nth) {
		Census census = ResidentsFeature.census();
		if (census == null) {
			return null;
		}
		if (census != of || census.changes() != size) {
			read(census);
		}
		List<List<Resident>> there = HOMES.get(new Key(doorX, doorZ, storey));
		return there == null ? Paesani.family(doorX, doorZ, storey, nth) : nth >= there.size() ? null : there.get(nth);
	}

	/** Whether somebody of that family is at home and awake; null for a family that is not in the census. */
	public static Boolean awake(int doorX, int doorZ, int storey, int nth) {
		List<Resident> family = at(doorX, doorZ, storey, nth);
		if (family == null) {
			return null;
		}
		for (Resident r : family) {
			if (r.alive && (r.activity == Activity.HOME || r.activity == Activity.LUNCH)) {
				return true;
			}
		}
		return false;
	}
}
