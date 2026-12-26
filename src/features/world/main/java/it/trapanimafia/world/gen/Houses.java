package it.trapanimafia.world.gen;

import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.Derivato;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums.BuildingKind;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Lot;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.city.Ospedali;
import it.trapanimafia.world.city.Polygon2;
import it.trapanimafia.world.gen.interior.Chiesa;
import it.trapanimafia.world.gen.interior.Trade;

import java.util.concurrent.ConcurrentHashMap;

/**
 * The houses worked out lately (House): a street is built chunk after chunk, and its houses stand across several; whoever looks
 * for the place of a shopkeeper asks for the same ones. And which business each lot has: the place of OpenStreetMap whose nearest
 * door, in its building, is the one of the lot (TF-10), the same rule that hangs the signs.
 */
public final class Houses {
	/** How many are kept at most in each of the two generations: what a player has around in the dense old town. */
	private static final int MOST = 600;

	/**
	 * The houses met lately, in two generations: when the young ones are too many they become the old ones, and the old ones that
	 * nobody has asked for meanwhile are forgotten.
	 */
	private static final class Recent {
		private volatile ConcurrentHashMap<Integer, House> young = new ConcurrentHashMap<>(), old = new ConcurrentHashMap<>();

		House get(int b, java.util.function.IntFunction<House> make) {
			ConcurrentHashMap<Integer, House> now = young, before = old;
			House house = now.computeIfAbsent(b, k -> {
				House known = before.get(k);
				return known != null ? known : make.apply(k);
			});
			if (now.size() > MOST) {
				synchronized (this) {
					if (young == now) {
						old = now;
						young = new ConcurrentHashMap<>();
					}
				}
			}
			return house;
		}
	}

	private record Known(Recent houses, ConcurrentHashMap<Long, Object> trades, ConcurrentHashMap<Integer, Object> churches) {
	}

	private static final Object NONE = new Object();
	private static final Derivato<Known> KEPT = new Derivato<>((data, index) -> new Known(new Recent(), new ConcurrentHashMap<>(), new ConcurrentHashMap<>()));

	private Houses() {
	}

	private static Known known(CityData data) {
		return KEPT.of(data);
	}

	/** A building with its fronts and its rooms, or null for those that have no grammar: churches, towers, ruins. */
	public static House of(CityData data, CityIndex index, int b) {
		if (!Facades.grammar(data.buildings().get(b).kind())) {
			return null;
		}
		return known(data).houses.get(b, k -> new House(data, index, b, li -> trade(data, index, b, li), li -> sells(data, index, b, li)));
	}

	/** The inside of a church without a plan of its own, or null where it has none. */
	public static Chiesa church(CityData data, CityIndex index, int b) {
		Object church = known(data).churches.computeIfAbsent(b, k -> {
			Chiesa made = Chiesa.of(data, index, b);
			return made == null ? NONE : made;
		});
		return church == NONE ? null : (Chiesa) church;
	}

	/** The main building of the fire station of Marsala: OSM draws the station as the yard round it, and so has no place inside the building. */
	private static final long MARSALA_VVF = 1_253_525_671L;

	/** What is done on the ground floor of a lot, or null where people live, or keep their things. */
	public static Trade trade(CityData data, CityIndex index, int b, int li) {
		long key = ((long) b << 20) | (li & 0xFFFFF);
		Object t = known(data).trades.computeIfAbsent(key, k -> {
			OurPlaces.Place ours = OurPlaces.at(data, index, b, li);
			if (ours != null) {
				return ours.trade();
			}
			if (data.buildings().get(b).osmRef() == MARSALA_VVF) {
				return Trade.CASERMA;
			}
			if (Ospedali.di(data.buildings().get(b).osmRef()) != null) {
				return Trade.OSPEDALE;
			}
			Poi poi = business(data, index, b, li);
			Trade trade = poi == null ? null : Trade.of(poi.kind());
			BuildingKind kind = data.buildings().get(b).kind();
			return trade != null ? trade : poi != null || kind == BuildingKind.COMMERCIAL || kind == BuildingKind.RETAIL ? Trade.VARIOUS : NONE;
		});
		return t == NONE ? null : (Trade) t;
	}

	/** Whether one really buys in a lot (Trade.sells): a place of the map, not one of those of the game. */
	public static boolean sells(CityData data, CityIndex index, int b, int li) {
		Poi poi = OurPlaces.at(data, index, b, li) != null ? null : business(data, index, b, li);
		return poi != null && Trade.sells(poi.kind());
	}

	/** The place whose door a lot has: one with a name and a sign before the others, the nearest to the door among them. */
	public static Poi business(CityData data, CityIndex index, int b, int li) {
		Building bd = data.buildings().get(b);
		if (bd.lots().isEmpty() || li < 0 || li >= bd.lots().size()) {
			return null;
		}
		Lot l = bd.lots().get(li);
		Polygon2 shape = bd.shape();
		Poi best = null;
		double least = Double.MAX_VALUE;
		for (int pi : index.pois(shape.minX / 10 - 1, shape.minZ / 10 - 1, shape.maxX / 10 + 1, shape.maxZ / 10 + 1)) {
			Poi poi = data.pois().get(pi);
			if (poi.building() != b || SignWords.group(poi.kind()) == null || nearestDoor(bd, poi.blockX(), poi.blockZ()) != l) {
				continue;
			}
			double d = Math.hypot(poi.blockX() - l.doorX(), poi.blockZ() - l.doorZ()) + (poi.name() < 0 ? 100 : 0);
			if (d < least) {
				least = d;
				best = poi;
			}
		}
		return best;
	}

	/** The lot of a building whose door is the nearest to a point, or null. */
	public static Lot nearestDoor(Building bd, int x, int z) {
		Lot best = null;
		long least = Long.MAX_VALUE;
		for (Lot l : bd.lots()) {
			if (l.doorX() == Integer.MIN_VALUE) {
				continue;
			}
			long d = (long) (l.doorX() - x) * (l.doorX() - x) + (long) (l.doorZ() - z) * (l.doorZ() - z);
			if (d < least) {
				least = d;
				best = l;
			}
		}
		return best;
	}
}
