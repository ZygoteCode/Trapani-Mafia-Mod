package it.trapanimafia.world.live;

import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.signals.Premises;
import it.trapanimafia.world.signals.Premises.Spot;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntPredicate;
import java.util.function.LongPredicate;

/**
 * Some stalls that stand together for some hours and then are gone (NC-17): the weekly market, the stands of a feast, the huts of
 * Christmas ({@link Fairs}). Where each stall is comes from the map, the same every time; it goes up with {@link SetUps} and is known
 * to the citizens as a gathering in the open ({@link Premises#gathering}): by the column of who sells, for the one behind it, and by
 * the lane before the stalls, for those who buy.
 */
public final class Fair {
	/**
	 * A stall.
	 *
	 * @param goods what it sells
	 * @param x     its first cell, the second is to the right of who sells
	 * @param y     the paving
	 * @param way   the side of the customers: 0 north, 1 east, 2 south, 3 west
	 * @param lane  which lane it looks onto: who buys walks along it
	 * @param hut   whether who sells is inside, behind a counter that stands one cell ahead
	 */
	public record Stall(Fair fair, int number, String goods, int x, int y, int z, int way, int lane, boolean hut) {
		/** Where who sells stands: inside the hut; or behind the second cell, the pole of the umbrella being behind the first. */
		public Spot seller() {
			int r = right(way), back = hut ? 0 : 1;
			return new Spot(x + dx(r) - dx(way) * back, y + 1, z + dz(r) - dz(way) * back, way, false);
		}

		/** Before the stall, looking at it. */
		public List<Spot> customers() {
			int r = right(way), far = hut ? 2 : 1;
			return List.of(new Spot(x + dx(way) * far, y + 1, z + dz(way) * far, way + 2 & 3, false), new Spot(x + dx(r) + dx(way) * far, y + 1, z + dz(r) + dz(way) * far, way + 2 & 3, false));
		}

		/** What trade it belongs to. */
		public PoiKind kind() {
			return switch (goods) {
				case "frutta", "verdura" -> PoiKind.GREENGROCER;
				case "formaggi", "olive" -> PoiKind.DELI;
				case "dolciumi", "calia" -> PoiKind.PASTRY;
				case "pesce", "pescato" -> PoiKind.FISHMONGER;
				case "scarpe" -> PoiKind.SHOES;
				case "casalinghi" -> PoiKind.HARDWARE;
				case "giocattoli", "souvenir" -> PoiKind.GIFT;
				default -> goods.startsWith("tipico") ? PoiKind.DELI : PoiKind.CLOTHES;
			};
		}

		public String id() {
			return (fair.paese == null ? "" : SetUps.FAR) + fair.id + "/" + number;
		}

		/** Its till, among those of the shops of the map. */
		public long ref() {
			return -7_000_000L - fair.number * 1000L - number;
		}

		/** A number of its own from 0 to 99. */
		int own(long salt) {
			return (int) Math.floorMod(CityHash.mix(number * 77L + fair.number * 7919L + salt * 31), 100L);
		}
	}

	/** Where the stalls of a fair are. */
	@FunctionalInterface
	public interface Plan {
		List<Stall> of(Fair fair, CityData data, CityIndex index);
	}

	/** What one is made of. */
	@FunctionalInterface
	public interface Make {
		Pieces of(Stall stall);
	}

	/** A lane between the stalls: the middle of it, and how many stalls look onto it. */
	public record Lane(int x, int z, int number, int stalls) {
	}

	private record Known(CityData data, List<Stall> stalls, Map<Long, Stall> bySeller, List<Lane> lanes) {
	}

	private static final List<Fair> ALL = new java.util.concurrent.CopyOnWriteArrayList<>();

	public final String id;
	/** The town of the province it is in ({@link Mercati}); null for those of the city. */
	public final String paese;
	final int number;
	private final LongPredicate days;
	/** From when to when it sells; the stalls go up within the hour before, and come down within the one after. */
	public final double opens, closes;
	private final Plan plan;
	private final Make make;
	private volatile Known known;
	/** Which stalls have somebody who sells: the residents say it. One without stays at home. */
	private volatile IntPredicate manned = n -> true;

	Fair(String id, LongPredicate days, double opens, double closes, Plan plan, Make make) {
		this(id, null, days, opens, closes, plan, make);
	}

	Fair(String id, String paese, LongPredicate days, double opens, double closes, Plan plan, Make make) {
		this.id = id;
		this.paese = paese;
		this.days = days;
		this.opens = opens;
		this.closes = closes;
		this.plan = plan;
		this.make = make;
		this.number = ALL.size();
		ALL.add(this);
	}

	public static List<Fair> all() {
		return ALL;
	}

	static void register() {
		SetUps.register(Fair::setUps);
		Premises.open(Fair::gathering);
	}

	static int right(int way) {
		return way + 1 & 3;
	}

	static int dx(int way) {
		return way == 1 ? 1 : way == 3 ? -1 : 0;
	}

	static int dz(int way) {
		return way == 2 ? 1 : way == 0 ? -1 : 0;
	}

	private static long key(int x, int z) {
		return (long) x << 32 | z & 0xFFFFFFFFL;
	}

	private Known known() {
		CityRepository.Loaded city = CityRepository.get();
		Known k = known;
		if (city != null && (k == null || k.data != city.data())) {
			known = k = read(city.data(), city.index());
		}
		return k;
	}

	Known read(CityData data, CityIndex index) {
		List<Stall> stalls = List.copyOf(plan.of(this, data, index));
		Map<Long, Stall> by = new HashMap<>();
		Map<Integer, List<Stall>> byLane = new java.util.TreeMap<>();
		for (Stall s : stalls) {
			by.put(key(s.seller().x(), s.seller().z()), s);
			byLane.computeIfAbsent(s.lane, k -> new ArrayList<>()).add(s);
		}
		List<Lane> lanes = new ArrayList<>();
		byLane.forEach((n, there) -> {
			// the place of the lane that has the most of it about: before the stall nearest to the middle of them all
			double mx = there.stream().mapToInt(Stall::x).average().orElse(0), mz = there.stream().mapToInt(Stall::z).average().orElse(0);
			Spot s = there.stream().min(java.util.Comparator.comparingDouble(o -> Math.hypot(o.x - mx, o.z - mz))).orElseThrow().customers().getFirst();
			lanes.add(new Lane(s.x(), s.z(), n, there.size()));
		});
		return new Known(data, stalls, by, List.copyOf(lanes));
	}

	/** Its stalls, always the same. */
	public List<Stall> stalls() {
		Known k = known();
		return k == null ? List.of() : k.stalls;
	}

	public List<Lane> lanes() {
		Known k = known();
		return k == null ? List.of() : k.lanes;
	}

	public void manned(IntPredicate who) {
		manned = who;
	}

	/** Whether it is a day for it. */
	public boolean on(long day) {
		return days.test(day);
	}

	/** Whether somebody sells there now. */
	public boolean open(long day, double hour) {
		return on(day) && hour >= opens && hour < closes;
	}

	private static List<SetUps.SetUp> setUps(long day) {
		List<SetUps.SetUp> out = new ArrayList<>();
		for (Fair f : ALL) {
			if (f.paese == null && f.on(day)) { // those of the towns are asked for where somebody is (Mercati)
				out.addAll(f.allestimenti(day));
			}
		}
		return out;
	}

	/** Its stalls on a day it is held. */
	List<SetUps.SetUp> allestimenti(long day) {
		List<SetUps.SetUp> out = new ArrayList<>();
		for (Stall s : stalls()) {
			if (manned.test(s.number)) {
				double own = s.own(day) / 100.0;
				out.add(new SetUps.SetUp(s.id(), s.x, s.z, opens - 1 + own * 0.9, Math.min(24, closes + 0.1 + own * 0.6), () -> blocks(s)));
			}
		}
		return out;
	}

	Map<BlockPos, BlockState> blocks(Stall s) {
		return make.of(s).blocks();
	}

	private static Premises.Place gathering(int x, int z) {
		for (Fair f : ALL) {
			Known k = f.known();
			if (k == null) {
				continue;
			}
			Stall s = k.bySeller.get(key(x, z));
			if (s != null) {
				return SetUps.up(s.id()) ? new Premises.Place(0, List.of(s.seller()), List.of()) : Premises.NOWHERE;
			}
			for (Lane lane : k.lanes) {
				if (lane.x == x && lane.z == z) {
					List<Spot> guests = new ArrayList<>();
					for (Stall o : k.stalls) {
						if (o.lane == lane.number && SetUps.up(o.id())) {
							guests.addAll(o.customers());
						}
					}
					return guests.isEmpty() ? Premises.NOWHERE : new Premises.Place(0, List.of(), guests);
				}
			}
		}
		return null;
	}

	/** The stall, of whatever fair, whose seller stands on a column; or null. */
	public static Stall stall(int x, int z) {
		for (Fair f : ALL) {
			Known k = f.known();
			Stall s = k == null ? null : k.bySeller.get(key(x, z));
			if (s != null) {
				return s;
			}
		}
		return null;
	}
}
