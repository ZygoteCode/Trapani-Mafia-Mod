package it.trapanimafia.world.signals;

import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.Derivato;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Lot;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.gen.Facades;
import it.trapanimafia.world.gen.House;
import it.trapanimafia.world.gen.Houses;
import it.trapanimafia.world.gen.OurPlaces;
import it.trapanimafia.world.gen.interior.Chiesa;
import it.trapanimafia.world.gen.interior.Interior;
import it.trapanimafia.world.gen.interior.Ospedale;
import it.trapanimafia.world.gen.interior.Trade;
import it.trapanimafia.world.gen.monument.Column;
import it.trapanimafia.world.gen.monument.Monument;
import it.trapanimafia.world.gen.monument.PiantaPronto;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;

/**
 * The insides of the businesses, of the offices and of the churches for whoever works, buys or sits there: where one stands behind
 * the counter, the chairs, the benches, on the ground floor. Read from the same plans the generator builds ({@link House},
 * {@link Chiesa}, {@link Monument}), so without looking at the world. A plan of a large building takes some tenths of a second: it
 * is made aside, and whoever asks meanwhile is told to come back.
 */
public final class Premises {
	/** A place to stand, or to sit: the cell of the feet or of the chair, and the way one looks (0 north, 1 east, 2 south, 3 west). */
	public record Spot(int x, int y, int z, int way, boolean seat) {
		public float yaw() {
			return way * 90f - 180f;
		}

		/** One step ahead. */
		public int dx() {
			return way == 1 ? 1 : way == 3 ? -1 : 0;
		}

		public int dz() {
			return way == 2 ? 1 : way == 0 ? -1 : 0;
		}
	}

	/** One of those places of OpenStreetMap: who serves stands at its posts, who comes stands or sits at the others. */
	public record Place(long ref, List<Spot> posts, List<Spot> guests) {
		public boolean empty() {
			return posts.isEmpty() && guests.isEmpty();
		}
	}

	public static final Place NOWHERE = new Place(0, List.of(), List.of());
	/** A church has more benches than there are citizens about. */
	private static final int MOST = 120;

	/** What stands at a point of the map: the building, the lot (-1 to look for the nearest door), whether it is a church. */
	private record Where(long ref, int building, int lot, int x, int z, boolean worship) {
	}

	private record Known(Map<Long, Where> byColumn, ConcurrentHashMap<Long, CompletableFuture<Place>> places) {
	}

	private static final Derivato<Known> KEPT = new Derivato<>(Premises::known);
	/** Gatherings in the open that come and go: the market of a Thursday, the square of a concert, the chairs before a door. */
	@FunctionalInterface
	public interface Gathering {
		/** Who is at the gathering known by the column (x, z) now, or null when that is none of its points. */
		Place at(int x, int z);
	}

	private static final List<Gathering> OPEN = new java.util.concurrent.CopyOnWriteArrayList<>();

	private Premises() {
	}

	public static void open(Gathering gathering) {
		OPEN.add(gathering);
	}

	/** An answer that takes longer than this is worth a line in the log, one every ten seconds. */
	private static final long SLOW = 8_000_000;
	private static volatile long said;

	/** The gathering in the open whose point is the column (x, z), or null: one sees it from afar, and walks through it. */
	public static Place gathering(int x, int z) {
		for (Gathering g : OPEN) {
			long t = System.nanoTime();
			Place p = g.at(x, z);
			if (System.nanoTime() - t > SLOW && t - said > 10_000_000_000L) {
				said = t;
				it.trapanimafia.TrapaniMafiaMod.LOGGER.warn("Ritrovi: {} ms per sapere chi c'e' a {} {} da {}", (System.nanoTime() - t) / 1_000_000, x, z, g.getClass().getName());
			}
			if (p != null) {
				return p;
			}
		}
		return null;
	}

	private static long key(int x, int z) {
		return (long) x << 32 | z & 0xFFFFFFFFL;
	}

	private static Where where(Poi p) {
		return new Where(p.osmRef(), p.building(), -1, p.blockX(), p.blockZ(), p.kind() == PoiKind.PLACE_OF_WORSHIP);
	}

	private static Known known(CityData data, CityIndex index) {
		Map<Long, Poi> first = new HashMap<>();
		for (Poi p : data.pois()) {
			if (p.building() >= 0) {
				first.merge(key(p.blockX(), p.blockZ()), p, (a, b) -> a.name() >= 0 || b.name() < 0 ? a : b);
			}
		}
		Map<Long, Where> by = new HashMap<>();
		first.forEach((column, p) -> by.put(column, where(p)));
		// the places of the game are known by their door
		for (OurPlaces.Place o : OurPlaces.all(data, index)) {
			by.put(key(o.doorX(), o.doorZ()), new Where(0, o.building(), o.lot(), o.doorX(), o.doorZ(), false));
		}
		return new Known(by, new ConcurrentHashMap<>());
	}

	/**
	 * The inside of the place whose point on the map is the column (x, z): {@link #NOWHERE} where there is none, null while it is
	 * being worked out.
	 */
	public static Place at(int x, int z, Executor aside) {
		Place gathering = gathering(x, z);
		if (gathering != null) {
			return gathering;
		}
		CityRepository.Loaded city = CityRepository.at(x, z);
		if (city == null) {
			return NOWHERE;
		}
		Known k = KEPT.of(city.data(), city.index());
		Where at = k.byColumn.get(key(x, z));
		if (at == null) {
			return NOWHERE;
		}
		CompletableFuture<Place> place = k.places.computeIfAbsent(key(x, z), n -> CompletableFuture.supplyAsync(() -> plan(city.data(), city.index(), at), aside)
				.exceptionally(error -> {
					it.trapanimafia.TrapaniMafiaMod.LOGGER.error("L'interno di {} non si legge", at, error);
					return NOWHERE;
				}));
		return place.isDone() ? place.join() : null;
	}

	/** The room of the council of a town hall: the bench of who presides, the seats of the councillors and of the public, the nearest to the bench first; {@link #NOWHERE} where it has none. */
	public static Place consiglio(CityData data, CityIndex index, Poi hall) {
		int b = hall.building();
		Building bd = b < 0 ? null : data.buildings().get(b);
		Lot door = bd == null || Monument.ofBuilding(data, b) != null || !Facades.grammar(bd.kind()) ? null : Houses.nearestDoor(bd, hall.blockX(), hall.blockZ());
		if (door == null) {
			return NOWHERE;
		}
		int li = bd.lots().indexOf(door), y = CityTerrain.lotY(data, index, b, li) + 1;
		for (Interior in : Houses.of(data, index, b).lot(li).inside()) {
			for (var room : in.spaces) {
				if (room.use != it.trapanimafia.world.gen.interior.Use.COUNCIL) {
					continue;
				}
				List<Spot> bench = new ArrayList<>(), seats = new ArrayList<>();
				// the storeys above may have the same plan: the lowest floor is that of the room
				int floor = room.storey == 0 ? 0 : in.posts.stream().filter(p -> p[3] > 0 && in.at(p[0], p[1], room.storey) == room).mapToInt(p -> p[3]).min().orElse(0);
				for (int[] p : in.posts) {
					if (in.at(p[0], p[1], room.storey) == room && p[3] == floor) {
						bench.add(new Spot(p[0], y + p[3], p[1], p[2], true));
					}
				}
				for (int[] p : in.customers) {
					if (in.at(p[0], p[1], room.storey) == room && p[4] == floor) {
						seats.add(new Spot(p[0], y + p[4], p[1], p[2], p[3] == 1));
					}
				}
				if (!bench.isEmpty() && seats.size() >= 4) {
					Spot first = bench.get(bench.size() / 2);
					seats.sort(java.util.Comparator.comparingInt(q -> Math.abs(q.x() - first.x()) + Math.abs(q.z() - first.z())));
					return new Place(hall.osmRef(), List.copyOf(bench), List.copyOf(seats));
				}
			}
		}
		return NOWHERE;
	}

	/** Reads the plans: pure, whatever the thread. */
	public static Place plan(CityData data, CityIndex index, Poi poi) {
		return plan(data, index, where(poi));
	}

	private static Place plan(CityData data, CityIndex index, Where at) {
		int b = at.building;
		if (b < 0) {
			return NOWHERE;
		}
		Building bd = data.buildings().get(b);
		List<Spot> posts = new ArrayList<>(), guests = new ArrayList<>();
		Monument monument = Monument.ofBuilding(data, b);
		if (monument != null) {
			int y = monument.level(data, index) + 1;
			if (at.worship) {
				benches(monument, y, guests);
			}
			if (bd.osmRef() != PiantaPronto.OSM) { // who works there and who waits there is told by the shifts of the hospital (phase 27)
				monument.posts().forEach(p -> posts.add(lavora(monument, p, y)));
				monument.guests().forEach(p -> guests.add(new Spot(p[0], y, p[1], p[2], p[3] == 1)));
			}
		} else if (Facades.grammar(bd.kind())) {
			Lot door = at.lot >= 0 ? bd.lots().get(at.lot) : Houses.nearestDoor(bd, at.x, at.z);
			if (door == null) {
				return NOWHERE;
			}
			int li = bd.lots().indexOf(door), y = CityTerrain.lotY(data, index, b, li) + 1;
			for (Interior in : Houses.of(data, index, b).lot(li).inside()) {
				if (in.trade == Trade.OSPEDALE) {
					ospedale(in, y, posts, guests);
				} else if (in.trade != null) {
					// in a courthouse the bench of the courtroom comes before the desks of the offices
					add(posts, in.trade != Trade.COURT ? in.posts : in.posts.stream().sorted(java.util.Comparator.comparingInt(p -> {
						var room = in.at(p[0], p[1], 0);
						return room != null && room.use == it.trapanimafia.world.gen.interior.Use.SHOP ? 0 : 1;
					})).toList(), in, y, false);
					add(guests, in.customers, in, y, true);
				}
			}
		} else if (bd.kind().isReligious()) {
			Chiesa church = Houses.church(data, index, b);
			int y = CityTerrain.lotY(data, index, b, 0) + 1;
			for (int[] s : church == null ? List.<int[]>of() : church.seats()) {
				guests.add(new Spot(s[0], y, s[1], s[2], true));
			}
		}
		return new Place(at.ref, List.copyOf(posts), List.copyOf(guests.size() > MOST ? guests.subList(0, MOST) : guests));
	}

	/** Of a hospital only the clinics, the offices and the seats of the halls: the emergency room and the wards have shifts of their own (phase 27 [NC2-22]). */
	private static void ospedale(Interior in, int y, List<Spot> posts, List<Spot> guests) {
		var rooms = Ospedale.camere(in);
		java.util.function.BiPredicate<int[], java.util.Set<Ospedale.Stanza>> is = (p, kinds) -> {
			var room = rooms.get(in.at(p[0], p[1], 0));
			return room != null && kinds.contains(room.stanza());
		};
		add(posts, in.posts.stream().filter(p -> is.test(p, java.util.Set.of(Ospedale.Stanza.AMBULATORIO, Ospedale.Stanza.UFFICIO, Ospedale.Stanza.MEDICI))).toList(), in, y, false);
		add(guests, in.customers.stream().filter(p -> is.test(p, java.util.Set.of(Ospedale.Stanza.ATRIO, Ospedale.Stanza.CUP, Ospedale.Stanza.BAR, Ospedale.Stanza.PRELIEVI, Ospedale.Stanza.ATTESA))).toList(), in, y, true);
	}

	/** One of the places of who works in a building drawn by hand, as {@link #plan} gives it. */
	public static Spot lavora(Monument monument, int[] post, int y) {
		return lavora(post[0], y, post[1], post[2], monument.plan(post[0], post[1], new Column()).get(1));
	}

	/** The place of who works at a desk is its chair, and they sit on it; behind a counter one stands. Until phase 33 the clerks and the judges stood on their chairs. */
	private static Spot lavora(int x, int y, int z, int way, String block) {
		if (block == null || !block.startsWith("trapani_mafia:sedia_")) {
			return new Spot(x, y, z, way, false);
		}
		int at = block.indexOf("facing=") + 7;
		return new Spot(x, y, z, at < 7 ? way : "nesw".indexOf(block.charAt(at)), true);
	}

	private static void add(List<Spot> out, List<int[]> places, Interior in, int y, boolean seats) {
		for (int[] p : places) {
			int row = seats ? p[4] : p[3];
			if (row == 0) {
				out.add(seats ? new Spot(p[0], y, p[1], p[2], p[3] == 1) : lavora(p[0], y, p[1], p[2], in.block(p[0], p[1], row + 1)));
			}
		}
	}

	/** The benches of a church built by hand: they are blocks of its plan. */
	private static void benches(Monument church, int y, List<Spot> out) {
		Column c = new Column();
		for (int z = church.minZ(); z <= church.maxZ(); z++) {
			for (int x = church.minX(); x <= church.maxX(); x++) {
				String block = church.plan(x, z, c).get(1);
				if (block != null && block.startsWith("trapani_mafia:banco_chiesa")) {
					int at = block.indexOf("facing=") + 7;
					out.add(new Spot(x, y, z, "nesw".indexOf(block.charAt(at)), true));
				}
			}
		}
	}
}
