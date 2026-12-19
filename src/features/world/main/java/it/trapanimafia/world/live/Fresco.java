package it.trapanimafia.world.live;

import it.trapanimafia.core.CityWeather;
import it.trapanimafia.core.DailyEvents;
import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.StreetLevels;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Lot;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.gen.Fronts;
import it.trapanimafia.world.signals.Premises;
import it.trapanimafia.world.signals.Premises.Spot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.LongFunction;

/**
 * "Pigghiari u friscu" (NC-16): on the evenings of summer, when it does not blow, the old people of the lanes take a chair out before
 * the door and sit there with the neighbours until it is time to sleep. The chairs stand with their backs to the wall on the two
 * sides of the door, where the lane has room for them and no traffic. Who sits there is the business of the residents: the world
 * knows the doors and the chairs.
 */
public final class Fresco {
	public static final double FROM = 18.8, TO = 23.0;
	private static final int MOST = 4;

	/** The chairs before one door, known by the column in front of it. */
	public record Doorstep(int doorX, int doorZ, int x, int z, List<Spot> chairs) {
		private String id(int chair) {
			return "fresco/" + doorX + "/" + doorZ + "/" + chair;
		}
	}

	private static Map<Long, int[]> lots;
	private static CityData of;
	private static final Map<Long, Doorstep> STEPS = new HashMap<>();
	private static final Map<Long, Doorstep> TONIGHT = new HashMap<>();
	private static LongFunction<List<int[]>> hosts = day -> List.of();

	private Fresco() {
	}

	public static void register() {
		SetUps.register(Fresco::setUps);
		Premises.open(Fresco::at);
	}

	/** Who sits out tonight: the doors, by day. */
	public static void hosts(LongFunction<List<int[]>> doors) {
		hosts = doors;
	}

	private static long key(int x, int z) {
		return (long) x << 32 | z & 0xFFFFFFFFL;
	}

	/** Whether it is an evening for it: summer, no maestrale. With the scirocco it is the only place one can breathe. */
	public static boolean evening(long day) {
		return DailyEvents.summer(day) && !it.trapanimafia.core.CityCalendar.quiet(day) && CityWeather.of(day) != CityWeather.Wind.MAESTRALE;
	}

	/** The chairs before a door of the old town, or null where there is no room for any. Server thread. */
	public static Doorstep before(int doorX, int doorZ) {
		CityRepository.Loaded city = CityRepository.get();
		return city == null ? null : before(city.data(), city.index(), doorX, doorZ);
	}

	static Doorstep before(CityData data, CityIndex index, int doorX, int doorZ) {
		if (of != data) {
			lots = new HashMap<>();
			for (int b = 0; b < data.buildings().size(); b++) {
				Building bd = data.buildings().get(b);
				if (bd.hasFlag(CityEnums.FLAG_HISTORIC_CENTRE)) {
					for (int li = 0; li < bd.lots().size(); li++) {
						Lot l = bd.lots().get(li);
						lots.put(key(l.doorX(), l.doorZ()), new int[] {b, li});
					}
				}
			}
			of = data;
			STEPS.clear();
		}
		int[] lot = lots.get(key(doorX, doorZ));
		if (lot == null) {
			return null;
		}
		return STEPS.computeIfAbsent(key(doorX, doorZ), k -> plan(data, index, lot[0], lot[1], doorX, doorZ));
	}

	private static Doorstep plan(CityData data, CityIndex index, int b, int li, int doorX, int doorZ) {
		Building bd = data.buildings().get(b);
		int level = CityTerrain.lotY(data, index, b, li);
		Fronts fronts = Fronts.of(bd, (x, z) -> !CityTerrain.built(data, index, x, z));
		for (Fronts.Front f : fronts.all) {
			if (f.door < 0 || f.yard || f.x(f.door) != doorX || f.z(f.door) != doorZ) {
				continue;
			}
			int dx = f.side.dx, dz = f.side.dz, way = dz < 0 ? 0 : dx > 0 ? 1 : dz > 0 ? 2 : 3;
			int ox = doorX + dx, oz = doorZ + dz;
			List<Spot> chairs = new ArrayList<>();
			// on one side of the door first, then on the other: never on the step
			int first = Math.floorMod(CityHash.mix(doorX * 31L + doorZ), 2L) == 0 ? 1 : -1;
			for (int c : new int[] {2 * first, 3 * first, -2 * first, 4 * first}) {
				if (chairs.size() < MOST && f.level(f.door, f.door + c)) {
					int x = f.x(f.door + c) + dx, z = f.z(f.door + c) + dz;
					if (quiet(data, index, x, z) && CityTerrain.streetY(x, z) == level) {
						chairs.add(new Spot(x, level + 1, z, way, true));
					}
				}
			}
			return new Doorstep(doorX, doorZ, ox, oz, List.copyOf(chairs));
		}
		return new Doorstep(doorX, doorZ, doorX, doorZ, List.of());
	}

	/** Free ground of a lane, of a small street or of a square: not of one where the traffic goes by. */
	private static boolean quiet(CityData data, CityIndex index, int x, int z) {
		if (!OpenGround.free(data, index, x, z, OpenGround.Where.ANYWHERE)) {
			return false;
		}
		int r = StreetLevels.pick(data, index, x, z, true).road();
		Road road = r < 0 ? null : data.roads().get(r);
		return road == null || StreetLevels.rank(road.kind()) <= 5;
	}

	private static List<SetUps.SetUp> setUps(long day) {
		TONIGHT.clear();
		if (!evening(day)) {
			return List.of();
		}
		List<SetUps.SetUp> out = new ArrayList<>();
		for (int[] door : hosts.apply(day)) {
			Doorstep step = before(door[0], door[1]);
			if (step == null || step.chairs.isEmpty()) {
				continue;
			}
			TONIGHT.put(key(step.x, step.z), step);
			double own = Math.floorMod(CityHash.mix(door[0] * 91L + door[1] + day), 100L) / 100.0 * 0.5;
			for (int k = 0; k < step.chairs.size(); k++) {
				Spot s = step.chairs.get(k);
				out.add(new SetUps.SetUp(step.id(k), s.x(), s.z(), FROM - 0.4 + own, TO + 0.1 + own,
						() -> new Pieces().add("sedia_impagliata", s.x(), s.y(), s.z(), s.way()).blocks()));
			}
		}
		return out;
	}

	private static Premises.Place at(int x, int z) {
		Doorstep step = TONIGHT.get(key(x, z));
		if (step == null) {
			return null;
		}
		List<Spot> chairs = new ArrayList<>();
		for (int k = 0; k < step.chairs.size(); k++) {
			if (SetUps.up(step.id(k))) {
				chairs.add(step.chairs.get(k));
			}
		}
		return chairs.isEmpty() ? Premises.NOWHERE : new Premises.Place(0, List.of(), chairs);
	}
}
