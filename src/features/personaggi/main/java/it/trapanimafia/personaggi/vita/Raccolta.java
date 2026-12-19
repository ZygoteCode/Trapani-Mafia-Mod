package it.trapanimafia.personaggi.vita;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.gen.SaltPans;
import it.trapanimafia.world.gen.SaltWorks.Heap;
import it.trapanimafia.world.live.SaltYear;
import it.trapanimafia.world.signals.Premises;
import it.trapanimafia.world.signals.Premises.Spot;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The harvest of the salt (P-26), in July and August in the cool hours: the salt workers, three by three, about the heaps that are still growing; two shovel and one carries the basket on the
 * shoulder, with the straw hat and the trousers rolled up.
 */
public final class Raccolta {
	private static final int TEAM = 3;
	private static final Map<UUID, Integer> WHERE = new HashMap<>();
	private static Object census, of;
	private static List<Heap> heaps = List.of();

	private Raccolta() {
	}

	static void register() {
		Programme.register(Raccolta::duty);
		Premises.open(Raccolta::place);
	}

	/** Whether the salt is being gathered. */
	public static boolean season(long day) {
		return SaltYear.of(day) == SaltYear.Tempo.RACCOLTA;
	}

	public static boolean hours(long day, double hour) {
		return season(day) && CityCalendar.weekday(day) != 6 && !CityCalendar.holiday(day) && (hour >= 6 && hour < 11 || hour >= 16.8 && hour < 19.4);
	}

	/** The heaps that are still growing, the ones by the mills first: that is where one sees them from the road. */
	public static synchronized List<Heap> heaps(CityRepository.Loaded city) {
		if (of != city.data()) {
			of = city.data();
			List<Heap> open = new ArrayList<>(SaltPans.of(city.data()).works(city.data()).heaps().stream().filter(h -> !h.covered()).toList());
			List<int[]> mills = new ArrayList<>();
			for (var p : city.data().pois()) {
				if (p.kind() == it.trapanimafia.world.city.CityEnums.PoiKind.WINDMILL) {
					mills.add(new int[] {p.blockX(), p.blockZ()});
				}
			}
			open.sort(Comparator.comparingDouble((Heap h) -> mills.stream().mapToDouble(m -> Math.hypot(m[0] - h.x(), m[1] - h.z())).min().orElse(0)).thenComparingInt(Heap::x));
			heaps = List.copyOf(open);
		}
		return heaps;
	}

	private static List<Heap> heaps() {
		CityRepository.Loaded city = CityRepository.get();
		return city == null ? List.of() : heaps(city);
	}

	/** Where the three stand: two at the open end, where the tools are, one at the side. */
	public static List<Spot> team(Heap h) {
		int s = h.forward() ? 1 : -1, end = s * (h.half() + 2);
		List<Spot> out = new ArrayList<>();
		for (int[] uv : new int[][] {{end, -1}, {end, 1}, {s * (h.half() - 1), 3}}) {
			int x = h.x() + (h.alongX() ? uv[0] : uv[1]), z = h.z() + (h.alongX() ? uv[1] : uv[0]);
			boolean side = uv[1] == 3;
			int way = h.alongX() == side ? (side ? 0 : s > 0 ? 0 : 2) : (side ? 3 : s > 0 ? 3 : 1);
			out.add(new Spot(x, CityTerrain.standY(x, z), z, way, false));
		}
		return out;
	}

	private static Premises.Place place(int x, int z) {
		for (Heap h : heaps()) {
			if (h.x() == x && h.z() == z) {
				return new Premises.Place(0, team(h), List.of());
			}
		}
		return null;
	}

	private static Programme.Duty duty(Resident r, long day, double hour) {
		if (r.profession() != Profession.SALINARO || !hours(day, hour)) {
			return null;
		}
		if (census != ResidentsFeature.census()) {
			census = ResidentsFeature.census();
			WHERE.clear();
			int k = 0;
			for (Resident m : ResidentsFeature.census() == null ? List.<Resident>of() : ResidentsFeature.census().residents()) {
				if (m.alive && m.profession() == Profession.SALINARO) {
					WHERE.put(m.id(), k++ / TEAM);
				}
			}
		}
		Integer k = WHERE.get(r.id());
		return k == null || k >= heaps().size() ? null : new Programme.Duty(Activity.WORK, heaps().get(k).x(), heaps().get(k).z());
	}
}
