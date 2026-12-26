package it.trapanimafia.factions;

import com.mojang.serialization.Codec;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;

/**
 * The organisations as a simulated system: membership among residents (a small minority, so that Trapani
 * is never presented as a city of criminals), and the relations between organisations, which drift every
 * day and produce alliances, rivalries and crises.
 */
public final class FactionWorld {
	/** Relations between organisations, keyed "a|b" (alphabetical), -100..100. */
	public static final Codec<Map<String, Integer>> RELATIONS_CODEC = Codec.unboundedMap(Codec.STRING, Codec.INT);

	private FactionWorld() {
	}

	public static String key(Faction a, Faction b) {
		return a.ordinal() < b.ordinal() ? a.id() + "|" + b.id() : b.id() + "|" + a.id();
	}

	static Map<String, Integer> initialRelations() {
		Map<String, Integer> m = new HashMap<>();
		m.put(key(Faction.COPPOLA_STORTA, Faction.COMPARI), -10);
		m.put(key(Faction.COPPOLA_STORTA, Faction.BUSTA), 25);
		m.put(key(Faction.COPPOLA_STORTA, Faction.CANNOLO_SOVRANO), -35);
		m.put(key(Faction.COMPARI, Faction.BUSTA), -20);
		m.put(key(Faction.COMPARI, Faction.CANNOLO_SOVRANO), 15);
		m.put(key(Faction.BUSTA, Faction.CANNOLO_SOVRANO), -10);
		return m;
	}

	/** One day of diplomacy: small random drift, pulled back from the extremes. */
	static Map<String, Integer> drift(Map<String, Integer> current, long day, long seed) {
		SplittableRandom rng = new SplittableRandom(seed ^ (day * 0x9E3779B97F4A7C15L));
		Map<String, Integer> next = new HashMap<>(current);
		for (Map.Entry<String, Integer> e : current.entrySet()) {
			int v = e.getValue() + rng.nextInt(11) - 5;
			if (v > 70) {
				v -= rng.nextInt(6);
			}
			if (v < -70) {
				v += rng.nextInt(6);
			}
			next.put(e.getKey(), Math.clamp(v, -100, 100));
		}
		return next;
	}

	/** District of the organisation (rough areas of the real city, by home position). */
	public static Faction district(int x, int z) {
		if (x < 150) {
			return Faction.COPPOLA_STORTA;
		}
		if (x < 1500 && z > -700 && z < 900) {
			return Faction.COMPARI;
		}
		if (z >= 900 || (x >= 1500 && z > 300)) {
			return Faction.BUSTA;
		}
		return Faction.CANNOLO_SOVRANO;
	}

	/**
	 * Gives organisation membership to ~10 adults per organisation in its district (once per census).
	 * Police, magistrates, priests, doctors and teachers are never chosen.
	 */
	static boolean assignMembers(Census census) {
		if (census.residents().stream().anyMatch(r -> !r.faction.isEmpty())) {
			return false;
		}
		SplittableRandom rng = new SplittableRandom(census.seed ^ 0xFA_C710L);
		Map<Faction, List<Resident>> candidates = new HashMap<>();
		for (Resident r : census.residents()) {
			int age = r.identity().age();
			Profession p = r.profession();
			boolean excluded = switch (p) {
				case POLIZIOTTO, CARABINIERE, VIGILE, FINANZIERE, GUARDIA_COSTIERA, MILITARE, MAGISTRATO, PRETE, MEDICO, INSEGNANTE, STUDENTE, BAMBINO -> true;
				default -> false;
			};
			if (age >= 22 && age <= 72 && !excluded) {
				candidates.computeIfAbsent(district(r.home().doorX(), r.home().doorZ()), k -> new ArrayList<>()).add(r);
			}
		}
		for (Faction f : Faction.values()) {
			List<Resident> list = candidates.getOrDefault(f, new ArrayList<>());
			for (int k = 0; k < 10 && !list.isEmpty(); k++) {
				Resident r = list.remove(rng.nextInt(list.size()));
				r.faction = f.id();
				r.factionRank = k == 0 ? 1 : k == 1 ? 2 : 0;
			}
		}
		return true;
	}

	/** The organisation member who receives newcomers (rank 1), or null. */
	public static Resident contact(Faction f) {
		return member(f, 1);
	}

	/** The organisation's local boss for introductions (rank 2), or null. */
	public static Resident referente(Faction f) {
		return member(f, 2);
	}

	private static Resident member(Faction f, int rank) {
		Census c = ResidentsFeature.census();
		if (c == null) {
			return null;
		}
		for (Resident r : c.residents()) {
			if (f.id().equals(r.faction) && r.factionRank == rank && r.alive) {
				return r;
			}
		}
		return null;
	}
}
