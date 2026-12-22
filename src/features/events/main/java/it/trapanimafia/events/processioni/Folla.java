package it.trapanimafia.events.processioni;

import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Paesani;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.signals.Premises;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The town that watches a procession go by, standing along the walls on both sides: whoever lives in the old part goes out for an hour or two, waits where
 * a vara is about to come, and walks on with it when it has passed. The way is cut into stretches: each is a gathering in the open, its places turned to the
 * street. Server thread only.
 */
public final class Folla {
	/** How long a stretch is, and how far ahead of a vara one waits for it. */
	static final double STRETCH = 30;
	private static final double AHEAD = 24, REACH = 1500;

	private record Place(long key, Premises.Place people) {
	}

	/** Where somebody waits: the procession, the vara, the stretch. */
	private record Waits(Rito rito, int vara, int stretch) {
	}

	private static final Map<Long, Place> PLACES = new HashMap<>();
	private static final Map<UUID, Waits> WAITING = new HashMap<>();

	private Folla() {
	}

	public static void register() {
		Premises.open(Folla::at);
		Programme.register((r, day, hour) -> goes(r, null, day, hour));
		Paesani.register((r, day, hour) -> goes(r, Paesani.town(r.id()), day, hour));
	}

	static void clear() {
		PLACES.clear();
		WAITING.clear();
	}

	private static long key(int x, int z) {
		return (long) x << 32 | z & 0xFFFFFFFFL;
	}

	private static Premises.Place at(int x, int z) {
		Place p = PLACES.get(key(x, z));
		return p == null ? null : p.people;
	}

	/** The places along a stretch: two rows on each side, the second one in the gaps of the first. */
	static List<Premises.Spot> spots(Percorso way, int stretch) {
		List<Premises.Spot> out = new ArrayList<>();
		for (int row = 0; row < 2; row++) {
			for (double w = stretch * STRETCH + 0.4 + row * 0.8; w < (stretch + 1) * STRETCH && w < way.length() - 6; w += 1.6) {
				if (w < 8) {
					continue;
				}
				for (int side : new int[] {1, -1}) {
					double[] at = way.point(w, side * (3.3 + row * 0.95)), axis = way.point(w, 0);
					int sx = (int) Math.floor(at[0]), sz = (int) Math.floor(at[1]);
					double dx = axis[0] - at[0], dz = axis[1] - at[1];
					int look = Math.abs(dx) > Math.abs(dz) ? dx > 0 ? 1 : 3 : dz > 0 ? 2 : 0;
					out.add(new Premises.Spot(sx, CityTerrain.streetStandY(sx, sz), sz, look, false));
				}
			}
		}
		return out;
	}

	/** The point a stretch is known by. */
	private static int[] point(Percorso way, int stretch) {
		double[] p = way.point((stretch + 0.5) * STRETCH, 0);
		int x = (int) Math.floor(p[0]), z = (int) Math.floor(p[1]);
		PLACES.computeIfAbsent(key(x, z), k -> new Place(k, new Premises.Place(0, List.of(), spots(way, stretch))));
		return new int[] {x, z};
	}

	/** Where somebody goes now for a procession, or null. */
	private static Programme.Duty goes(Resident r, String town, long day, double hour) {
		Map<Rito, Corteo> out = Processioni.all();
		if (out.isEmpty() || r.identity().age() < 5) {
			return null;
		}
		for (Map.Entry<Rito, Corteo> e : out.entrySet()) {
			Rito rito = e.getKey();
			Corteo c = e.getValue();
			if (rito.paese == null ? town != null : !rito.paese.id().equals(town)) {
				continue; // everybody goes to that of their own town
			}
			double h = hour < rito.orario.leaves() - 2 ? hour + 24 : hour;
			long dice = CityHash.mix(r.id().getLeastSignificantBits() ^ (day * 131L + rito.ordinal()) * 0x51ED27L);
			if (Math.floorMod(dice, 100L) >= rito.crowd() || !free(r, h)) {
				continue;
			}
			// when: somebody at the beginning, somebody at the end, the most in the evening
			double all = rito.orario.over(c.vare().size()) - rito.orario.leaves(), from = rito.orario.leaves() - 0.3 + Math.floorMod(dice >>> 12, 1000L) / 1000.0 * Math.max(0.4, all - 1.5), stays = 1.2 + Math.floorMod(dice >>> 24, 100L) / 70.0;
			if (h < from || h >= from + stays) {
				WAITING.remove(r.id());
				continue;
			}
			Percorso way = c.percorso();
			Waits w = WAITING.get(r.id());
			Corteo.Vara v = w == null || w.rito != rito ? null : c.vare().get(w.vara);
			if (v == null || v.home() || v.way() > (w.stretch + 1) * STRETCH + 26) {
				int k = (int) Math.floorMod(dice >>> 32, (long) c.vare().size());
				v = c.vare().get(k);
				if (v.home() || v.way() > way.length() - 20) {
					WAITING.remove(r.id());
					continue;
				}
				w = new Waits(rito, k, (int) Math.floor((Math.max(0, v.way()) + AHEAD * (0.4 + Math.floorMod(dice >>> 40, 100L) / 60.0)) / STRETCH));
				WAITING.put(r.id(), w);
			}
			int[] p = point(way, w.stretch);
			if (Math.hypot(r.home().doorX() - p[0], r.home().doorZ() - p[1]) > REACH) {
				WAITING.remove(r.id());
				continue;
			}
			return new Programme.Duty(Activity.PASSEGGIATA, p[0], p[1]);
		}
		return null;
	}

	/** Who may go: not the bakers at night, nor who has children to put to bed after midnight. */
	private static boolean free(Resident r, double h) {
		Profession.Schedule s = r.profession().schedule();
		int age = r.identity().age();
		boolean night = h >= 24.5 && h < 30.5;
		return !(night && (age < 16 || age > 70 || s == Profession.Schedule.BAKERY || s == Profession.Schedule.FISHING)) && s != Profession.Schedule.VISITOR;
	}

	/** How many are waiting for a procession now (for the autotest). */
	public static int waiting() {
		return WAITING.size();
	}
}
