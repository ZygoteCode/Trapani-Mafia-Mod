package it.trapanimafia.world.live;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.CityWeather;
import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.StreetLevels;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums.Landmark;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.gen.monument.Monument;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * What the morning leaves behind (NC-16): the empty crates of the fish, heaped on the quays where the fishing boats lie and round the
 * old fish market, from when the selling is over until somebody takes them away in the evening. Not on a Sunday, and not when the
 * maestrale has kept the boats in port.
 */
public final class Crates {
	private static final double FROM = 12.4, TO = 19.5;

	private record Heap(int number, int x, int y, int z, int way) {
	}

	private record Known(CityData data, List<Heap> heaps) {
	}

	private static volatile Known known;

	private Crates() {
	}

	public static void register() {
		SetUps.register(Crates::setUps);
	}

	private static List<Heap> heaps(CityData data, CityIndex index) {
		Known k = known;
		if (k == null || k.data != data) {
			List<Heap> out = new ArrayList<>();
			for (Monument m : Monument.all(data)) {
				if (m.name().startsWith("peschereccio")) {
					round(data, index, m.minX(), m.minZ(), m.maxX(), m.maxZ(), 2, out);
				}
			}
			for (Building b : data.buildings()) {
				if (b.landmark() == Landmark.MERCATO_PESCE) {
					round(data, index, b.shape().minX / 10, b.shape().minZ / 10, b.shape().maxX / 10, b.shape().maxZ / 10, 6, out);
				}
			}
			known = k = new Known(data, List.copyOf(out));
		}
		return k.heaps;
	}

	/** Some heaps on the free ground about a rectangle, apart from one another, off the way of the cars. */
	private static void round(CityData data, CityIndex index, int x0, int z0, int x1, int z1, int wanted, List<Heap> out) {
		record Cell(int x, int z, long order) {
		}
		List<Cell> cells = new ArrayList<>();
		for (int z = z0 - 5; z <= z1 + 5; z++) {
			for (int x = x0 - 5; x <= x1 + 5; x++) {
				if (OpenGround.free(data, index, x, z, OpenGround.Where.ANYWHERE)) {
					int r = StreetLevels.pick(data, index, x, z, true).road();
					if (r < 0 || !StreetLevels.carriageway(data.roads().get(r))) {
						cells.add(new Cell(x, z, CityHash.mix(x * 31L + z * 7919L)));
					}
				}
			}
		}
		cells.sort(Comparator.comparingLong(Cell::order));
		int found = 0;
		for (Cell c : cells) {
			if (found < wanted && out.stream().noneMatch(h -> Math.hypot(h.x - c.x, h.z - c.z) < 4)) {
				out.add(new Heap(out.size(), c.x, CityTerrain.streetY(c.x, c.z), c.z, (int) Math.floorMod(c.order, 4L)));
				found++;
			}
		}
	}

	private static List<SetUps.SetUp> setUps(long day) {
		CityRepository.Loaded city = CityRepository.get();
		if (city == null || CityCalendar.weekday(day) == 6 || CityCalendar.holiday(day) || CityWeather.of(day) == CityWeather.Wind.MAESTRALE) {
			return List.of();
		}
		List<SetUps.SetUp> out = new ArrayList<>();
		for (Heap h : heaps(city.data(), city.index())) {
			double own = Math.floorMod(CityHash.mix(h.number * 53L + day), 100L) / 100.0;
			if (own < 0.8) {
				out.add(new SetUps.SetUp("cassette/" + h.number, h.x, h.z, FROM + own, TO + own, () -> new Pieces().add("cassette_vuote", h.x, h.y + 1, h.z, h.way).blocks()).vicino(3));
			}
		}
		return out;
	}
}
