package it.trapanimafia.world.signals;

import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums.RoadKind;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.city.Polyline2;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The crossings of the town where the traffic has nobody to tell it what to do: four streets and no lights. At the busiest an officer stands at the hours when everybody goes to
 * work, to school and home (P-18). Pure, from the city data.
 */
public final class Incroci {
	/** Seconds that a street waits while the other goes, and how long the officer takes to change his mind. */
	public static final int PHASE = 14, CHANGE = 3;
	/** How far before the middle one stops, and from how far the officer has a say, in blocks. */
	private static final double LINE = 5.5, SAY = 15;
	/** How many officers the town has for this, and how far from one another, in blocks. */
	private static final int OFFICERS = 4, APART = 260;

	/** A crossing: its middle, the way its main street goes (a unit vector), the names of its streets. */
	public record Incrocio(int x, int z, double ax, double az, Set<String> streets) {
		/** Whether somebody going that way goes along the main street, and not along the other. */
		boolean main(double fx, double fz) {
			return Math.abs(fx * ax + fz * az) >= 0.7;
		}

		/** Whether the main street has the way, at a second; during the change nobody has. */
		public Boolean mainGoes(long second) {
			long at = Math.floorMod(second + x * 7L + z * 3L, 2L * PHASE);
			return at % PHASE < CHANGE ? null : at < PHASE;
		}

		/** Whether a driver at (x, z) going that way has to wait for the officer. */
		public boolean stops(double px, double pz, double fx, double fz, long second) {
			return stops(px, pz, fx, fz, mainGoes(second));
		}

		/** The same with somebody else to decide (phase 19 [UL-44]): the main street goes (true), the other (false), nobody (null). */
		public boolean stops(double px, double pz, double fx, double fz, Boolean go) {
			double dx = x + 0.5 - px, dz = z + 0.5 - pz, ahead = dx * fx + dz * fz;
			if (ahead < LINE || ahead > SAY || Math.abs(dx * fz - dz * fx) > 7) {
				return false;
			}
			return go == null || go != main(fx, fz);
		}
	}

	private static CityData of;
	private static List<Incrocio> found = List.of();

	private Incroci() {
	}

	private static int weight(RoadKind k) {
		return switch (k) {
			case TRUNK, PRIMARY -> 9;
			case SECONDARY -> 7;
			case TERTIARY -> 5;
			case UNCLASSIFIED, RESIDENTIAL -> 2;
			default -> 0;
		};
	}

	/** The crossings of the officers, the busiest first. */
	public static synchronized List<Incrocio> of(CityData data, CityIndex index) {
		if (of != data) {
			found = find(data, index);
			of = data;
		}
		return found;
	}

	private static List<Incrocio> find(CityData data, CityIndex index) {
		/** An arm of a crossing: where it goes, how much it counts, what it is called. */
		record Arm(double dx, double dz, int weight, String name) {
		}
		Map<Long, List<Arm>> nodes = new HashMap<>();
		for (Road r : data.roads()) {
			int w = weight(r.kind());
			Polyline2 l = r.line();
			if (w == 0 || l.size() < 2) {
				continue;
			}
			String name = data.string(r.name());
			for (int i = 0; i < l.size(); i++) {
				for (int step : new int[] {-1, 1}) {
					int j = i + step;
					if (j >= 0 && j < l.size()) {
						double dx = l.x(j) - l.x(i), dz = l.z(j) - l.z(i), len = Math.hypot(dx, dz);
						if (len > 0) {
							nodes.computeIfAbsent((long) l.x(i) << 32 | l.z(i) & 0xFFFFFFFFL, k -> new ArrayList<>(4)).add(new Arm(dx / len, dz / len, w, name == null ? "" : name));
						}
					}
				}
			}
		}
		List<SignalPlan.Signal> lights = SignalPlan.of(data, index);
		record Choice(Incrocio at, double worth) {
		}
		List<Choice> all = new ArrayList<>();
		nodes.forEach((key, arms) -> {
			if (arms.size() != 4) {
				return;
			}
			int x = Math.floorDiv((int) (key >> 32), 10), z = Math.floorDiv((int) (long) key, 10);
			Set<String> names = new HashSet<>();
			arms.forEach(a -> names.add(a.name));
			names.remove("");
			if (names.size() < 2 || !data.inRegion(x, z) || data.comune() != null && !data.comune().containsBlock(x, z)
					|| lights.stream().anyMatch(s -> Math.hypot(s.x() - x, s.z() - z) < 55)) {
				return;
			}
			arms.sort(Comparator.comparingInt((Arm a) -> -a.weight));
			Arm first = arms.getFirst();
			// the other street goes across, and not beside
			if (arms.stream().noneMatch(a -> Math.abs(a.dx * first.dx + a.dz * first.dz) < 0.45)) {
				return;
			}
			double worth = arms.stream().mapToInt(Arm::weight).sum() * 4 + Math.min(60, index.pois(x - 90, z - 90, x + 90, z + 90).length);
			all.add(new Choice(new Incrocio(x, z, first.dx, first.dz, Set.copyOf(names)), worth));
		});
		all.sort(Comparator.comparingDouble((Choice c) -> -c.worth).thenComparingInt(c -> c.at.x()).thenComparingInt(c -> c.at.z()));
		List<Incrocio> out = new ArrayList<>();
		for (Choice c : all) {
			if (out.size() < OFFICERS && out.stream().allMatch(o -> Math.hypot(o.x() - c.at.x(), o.z() - c.at.z()) > APART)) {
				out.add(c.at);
			}
		}
		return List.copyOf(out);
	}
}
