package it.trapanimafia.residents.sim;

import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.live.Fresco;
import it.trapanimafia.world.live.Fresco.Doorstep;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * "Pigghiari u friscu" in the towns of the province (phase 20 [PV-18]): on the evenings of summer the old people of a street sit before one door out of a few, the house that has room for the
 * chairs, and those who live near come with them. Worked out aside, a square of people at a time, once an evening.
 */
final class FrescoPaesi {
	/** The doors of an evening and who sits before which. */
	record Sera(long day, List<Doorstep> porte, Map<UUID, int[]> seduti) {
	}

	private static final double VICINI = 34;
	private static final Map<Paesani.Gente, Sera> SERE = java.util.Collections.synchronizedMap(new WeakHashMap<>());
	private static final Set<Paesani.Gente> ASKED = java.util.Collections.synchronizedSet(new HashSet<>());

	private FrescoPaesi() {
	}

	static void register() {
		Fresco.paesi = (day, x, z) -> {
			Paesani.Gente g = Paesani.qui(x, z);
			Sera s = g == null ? null : sera(g, day);
			return s == null ? null : s.porte;
		};
	}

	/** The evening of the people of a square; null while it is being worked out. */
	private static Sera sera(Paesani.Gente g, long day) {
		Sera s = SERE.get(g);
		if (s != null && s.day == day) {
			return s;
		}
		if (ASKED.add(g)) {
			Util.backgroundExecutor().execute(() -> {
				Sera made = new Sera(day, List.of(), Map.of());
				try {
					made = fa(g, day);
				} catch (RuntimeException e) {
					it.trapanimafia.TrapaniMafiaMod.LOGGER.warn("Sedie al fresco nei paesi", e);
				}
				SERE.put(g, made);
				ASKED.remove(g);
			});
		}
		return null;
	}

	/** Who sits where. Pure, but for the map. */
	static Sera fa(Paesani.Gente g, long day) {
		List<Resident> old = new ArrayList<>();
		for (Resident r : g.census().residents()) {
			if (r.alive && r.identity().age() >= 60 && Programme.roll(r, day, 5) < 72) {
				old.add(r);
			}
		}
		old.sort(Comparator.comparing(Resident::id));
		List<Doorstep> doors = new ArrayList<>();
		Map<UUID, int[]> sitting = new HashMap<>();
		Set<Long> looked = new HashSet<>();
		for (Resident host : old) {
			int x = host.home().doorX(), z = host.home().doorZ();
			if (sitting.containsKey(host.id()) || !looked.add((long) x << 32 | z & 0xFFFFFFFFL)) {
				continue;
			}
			CityRepository.Loaded data = CityRepository.at(x, z);
			Doorstep step = data == null ? null : Fresco.paese(data, x, z);
			if (step == null) {
				continue;
			}
			int[] at = {step.x(), step.z()};
			List<Resident> near = new ArrayList<>(old.stream().filter(r -> !sitting.containsKey(r.id()) && Math.hypot(r.home().doorX() - x, r.home().doorZ() - z) < VICINI).toList());
			near.sort(Comparator.comparingDouble(r -> Math.hypot(r.home().doorX() - x, r.home().doorZ() - z)));
			near.stream().limit(step.chairs().size()).forEach(r -> sitting.put(r.id(), at));
			doors.add(step);
		}
		return new Sera(day, List.copyOf(doors), Map.copyOf(sitting));
	}

	/** The chair of somebody this evening, or null. */
	static Programme.Duty duty(Paesani.Gente g, Resident r, long day, double hour) {
		if (g == null || hour < Fresco.FROM || hour >= Fresco.TO || r.identity().age() < 60 || !Fresco.evening(day)) {
			return null;
		}
		Sera s = sera(g, day);
		int[] at = s == null ? null : s.seduti.get(r.id());
		return at != null && hour >= Fresco.FROM + 0.1 + Programme.roll(r, day, 6) / 100.0 * 1.6 && hour < Fresco.TO - Programme.roll(r, day, 7) / 100.0 * 1.1 ? new Programme.Duty(Activity.FRESCO, at[0], at[1]) : null;
	}
}
