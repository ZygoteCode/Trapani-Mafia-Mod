package it.trapanimafia.vehicles;

import it.trapanimafia.TrapaniMafiaMod;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DailyEvents;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.city.Polyline2;
import it.trapanimafia.world.route.Closures;
import it.trapanimafia.world.route.RouteFinder;
import it.trapanimafia.world.signals.BusStops;
import it.trapanimafia.world.signals.Linee;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Util;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * The buses of the real lines ({@link Linee}): each drives along the streets of its line and stops where the line stops. They are there only near the players, and
 * they come when the timetable has them: the one that is promised at a point of the street for twenty past two is seen coming at twenty past two. Where so many
 * lines go by that there would be one every few seconds, some runs are left out. A street closed for works is gone round ({@link Closures}). At the terminal they
 * stand in their bays until it is time, and those that come back take the bay that is free, and leave again as another line.
 */
public final class LineBuses {
	private static final LineBuses INSTANCE = new LineBuses();
	/** How many buses there are at most in the town, and about one player; how long it is, at least, from one to the next. */
	private static final int MAX_TOTAL = 8, MAX_NEAR = 2, GAP_TICKS = 260;
	/** Farther than this from everybody a bus is gone; so far from the player it comes into being; so near a line has to go by. */
	private static final double DESPAWN = 176, APPROACH = 84, NEAR = 72;
	private static final int DWELL_TICKS = 100;
	/** The colours of the coaches: the firm of the towns, the shuttle of the airport, those that stand in for the trains. */
	static final int TOWNS = 0, SHUTTLE = 1, INSTEAD = 3;

	/** The vehicle of a line: the small bus of the old town, a coach, a town bus. */
	static VehicleType kind(Linee.Linea l) {
		return l != null && l.small ? VehicleType.MINIBUS : l != null && l.coach ? VehicleType.CORRIERA : VehicleType.AUTOBUS;
	}

	static int colour(Linee.Linea l) {
		return l == null || !l.small && !l.coach ? 1 : l.small ? 0 : l.label.equals(Linee.SHUTTLE) ? SHUTTLE : l.label.startsWith("S") ? INSTEAD : TOWNS;
	}
	private static final float CRUISE = 0.5f, STREET = 0.4f;
	/** From how far before a stop a bus draws up to the kerb. */
	private static final double DRAWS_UP = 26;
	/** How many ticks a minute of the town lasts. */
	public static final double TICKS_A_MINUTE = 1000 / 60.0;
	/** In how many minutes a bus comes from where it is first seen: a run of the timetable that is nearer than this, and is not in sight, does not come any more. */
	public static final int LEAD = (int) (APPROACH / STREET / TICKS_A_MINUTE) + 1;
	/** Who waits at a stop sees one bus more, and they come closer together; for how long, in ticks, and how far they may walk from there. */
	private static final int WAITS_NEAR = 3, WAITS_GAP = 80, WAITS_TICKS = 2400;
	private static final double WAITS_WITHIN = 40;
	static final double[][] BAYS = Linee.BAYS;
	/** From the bays out to the street: the last is where the lines go by, {@link #JOIN} blocks after their first point; the way in goes by them backwards. */
	private static final double[][] OUT = {{1202.1, 422.7}, {1204.8, 446.9}, {1192.6, 448.3}};
	/** From how far off the bays are filled, and how near nobody may be then. */
	private static final double TERMINAL_FROM = 190, TERMINAL_UNSEEN = 52;
	/** How long before its time, at least, a bus that comes in is given a run, in minutes; and how far ahead it looks for one. */
	private static final int REST = 6, AHEAD = 150;
	/** The longest way round that is worth it where a street is closed, in blocks. */
	private static final double ROUND = 2500;
	/** How many points before and after a closed stretch one tries to turn off and to come back. */
	private static final int[][] AROUND = {{0, 0}, {3, 0}, {0, 3}, {4, 4}, {9, 4}, {4, 9}, {12, 12}, {24, 12}, {12, 24}, {30, 30}};

	/** A stop of a line: how far along its way of today, where, and how far to the right of the middle of the street the bus stands. */
	public record Stop(double way, double x, double z, String name, double lane) {
	}

	/**
	 * A line ready to drive.
	 *
	 * @param linea what it is, with its timetable
	 * @param route the way of today, point after point
	 * @param along how far along it each point is, in blocks
	 * @param plain how far along the way of the timetable each point is: the same, unless the line goes round a closed street
	 * @param legs  the stretch of street of the map from each point to the next ({@link Closures#key}), or -1
	 */
	public record Line(Linee.Linea linea, List<double[]> route, double[] along, double[] plain, long[] legs, List<Stop> stops) {
		public String label() {
			return linea.label;
		}

		public double length() {
			return along[along.length - 1];
		}

		/** The point at a distance along the way. */
		public double[] at(double way) {
			int i = leg(way);
			double d = along[i + 1] - along[i], t = d < 1e-6 ? 0 : Math.clamp((way - along[i]) / d, 0, 1);
			double[] a = route.get(i), b = route.get(i + 1);
			return new double[] {a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t};
		}

		/** The stretch where a distance along the way is, by its first point. */
		int leg(double way) {
			int low = 0, high = along.length - 2;
			while (low < high) {
				int mid = (low + high + 1) >>> 1;
				if (along[mid] <= way) {
					low = mid;
				} else {
					high = mid - 1;
				}
			}
			return low;
		}

		/** How far along the way of the timetable a distance along the way of today is. */
		public double scheduled(double way) {
			int i = leg(way);
			double d = along[i + 1] - along[i];
			return d < 1e-6 ? plain[i] : plain[i] + (plain[i + 1] - plain[i]) * Math.clamp((way - along[i]) / d, 0, 1);
		}

		/** The places where it goes by a point, each {way, distance}: there and back it may be two. */
		List<double[]> passes(double x, double z, double within) {
			List<double[]> out = new ArrayList<>();
			double[] best = null;
			double last = -1000;
			for (int i = 1; i < along.length; i++) {
				double[] a = route.get(i - 1), b = route.get(i);
				double dx = b[0] - a[0], dz = b[1] - a[1], l = dx * dx + dz * dz, t = l == 0 ? 0 : Math.clamp(((x - a[0]) * dx + (z - a[1]) * dz) / l, 0, 1);
				double d = Math.hypot(a[0] + dx * t - x, a[1] + dz * t - z);
				if (d > within) {
					continue;
				}
				double w = along[i - 1] + Math.sqrt(l) * t;
				if (best != null && w - last > within * 2.2) {
					out.add(best);
					best = null;
				}
				if (best == null || d < best[1]) {
					best = new double[] {w, d};
				}
				last = w;
			}
			if (best != null) {
				out.add(best);
			}
			return out;
		}
	}

	/** What a bus is doing: on its line, or at the terminal, on its way out of a bay, standing in it, coming in. */
	enum Phase {
		LINE, OUT, BAY, IN
	}

	static final class Bus {
		final VehicleEntity entity;
		/** Its line; null while it stands in a bay and has no run. */
		Line line;
		Phase phase = Phase.LINE;
		/** Its bay, or the one it is going to, or -1. */
		int bay = -1;
		/** When it leaves its bay, on the clock of the town. */
		long leavesAt;
		final PathDriver driver = new PathDriver();
		/** The stretch it is in, and how far along its way it has come. */
		int leg;
		double way;
		int nextStop;
		int dwell;

		Bus(VehicleEntity entity, Line line, double way) {
			this.entity = entity;
			this.line = line;
			this.way = way;
			leg = line == null ? 0 : line.leg(way);
		}

		boolean on(String label) {
			return line != null && line.label().equals(label);
		}

		/** Looks for itself on its way, a little ahead of where it was. */
		void locate() {
			double best = Double.MAX_VALUE, from = way;
			for (int i = leg; i < line.along.length - 1 && line.along[i] < from + 40; i++) {
				double[] a = line.route.get(i), b = line.route.get(i + 1);
				double dx = b[0] - a[0], dz = b[1] - a[1], l = dx * dx + dz * dz;
				double t = l == 0 ? 0 : Math.clamp(((entity.getX() - a[0]) * dx + (entity.getZ() - a[1]) * dz) / l, 0, 1);
				double d = Math.hypot(a[0] + dx * t - entity.getX(), a[1] + dz * t - entity.getZ()), w = line.along[i] + Math.sqrt(l) * t;
				if (d < best - 0.01 && w >= from - 0.5) {
					best = d;
					leg = i;
					way = Math.max(from, w);
				}
			}
		}
	}

	private CompletableFuture<List<Line>> lines;
	/** The streets that were closed when the routes were worked out. */
	private int closures = -1;
	private final Map<UUID, Bus> buses = new HashMap<>();
	/** When the last bus came for each player, in ticks of the game; and who waits at a stop: where, {x, z}, and until when. */
	private final Map<UUID, Long> cameAt = new HashMap<>();
	private final Map<UUID, double[]> waiting = new HashMap<>();
	/** Why the buses left (for the autotest and the logs): "end", "far", "gone". */
	private final Map<String, Integer> removals = new java.util.TreeMap<>();

	public Map<String, Integer> removals() {
		return Map.copyOf(removals);
	}

	private LineBuses() {
	}

	public static LineBuses get() {
		return INSTANCE;
	}

	/** Lines with a driving route, once computed (empty until then). */
	public List<Line> lines() {
		return lines != null && lines.isDone() ? lines.getNow(List.of()) : List.of();
	}

	/** True when the city has real bus lines: the random buses of the traffic give way to them. */
	public boolean hasLines() {
		return !lines().isEmpty();
	}

	public int count() {
		return buses.size();
	}

	/** In how many ticks a bus of a line that is on the road now will be at a point of its route, or -1 when none is coming. */
	public int coming(String label, double x, double z) {
		int best = -1;
		for (Bus b : buses.values()) {
			if (b.entity.isRemoved() || !b.on(label) || b.phase == Phase.IN) {
				continue;
			}
			// one that stands in its bay leaves when it is time
			int still = b.phase == Phase.BAY ? (int) Math.max(0, b.leavesAt - b.entity.level().getOverworldClockTime()) : b.dwell;
			if (Linee.terminal((int) x, (int) z)) {
				best = b.phase != Phase.BAY ? best : best < 0 ? still : Math.min(best, still);
				continue;
			}
			for (double[] pass : b.line.passes(x, z, 25)) {
				if (pass[0] < b.way - 6) {
					continue;
				}
				int stops = 0;
				for (int i = b.nextStop; i < b.line.stops.size() && b.line.stops.get(i).way < pass[0] - 8; i++) {
					stops++;
				}
				int ticks = still + stops * DWELL_TICKS + (int) (Math.max(0, pass[0] - b.way) / STREET);
				if (best < 0 || ticks < best) {
					best = ticks;
				}
			}
		}
		return best;
	}

	/** The same in minutes of the town, or -1. */
	public int minutesTo(String label, double x, double z) {
		int ticks = coming(label, x, z);
		return ticks < 0 ? -1 : (int) (ticks / TICKS_A_MINUTE);
	}

	/** Somebody has read the panel of a stop, and waits there: the runs that are promised do come. */
	public void waits(ServerPlayer p) {
		waiting.put(p.getUUID(), new double[] {p.getX(), p.getZ(), p.level().getGameTime() + WAITS_TICKS});
	}

	private boolean isWaiting(ServerPlayer p) {
		double[] w = waiting.get(p.getUUID());
		if (w != null && (p.level().getGameTime() > w[2] || Math.hypot(p.getX() - w[0], p.getZ() - w[1]) > WAITS_WITHIN)) {
			waiting.remove(p.getUUID());
			return false;
		}
		return w != null;
	}

	/** How many buses stand at the terminal, and how many people wait at the stops (for the autotest). */
	public int standing() {
		return (int) buses.values().stream().filter(b -> b.phase == Phase.BAY).count();
	}

	public int waitingPeople() {
		return Passeggeri.waiting();
	}

	/** The line of a bus entity, or null. */
	public String lineOf(Entity e) {
		Bus b = buses.get(e.getUUID());
		return b == null || b.line == null ? null : b.line.label();
	}

	/** Who gets on a coach that is not one of these, in the towns of the province (phase 20): what happens then. */
	public static volatile java.util.function.BiConsumer<VehicleEntity, ServerPlayer> elsewhere = (coach, player) -> {
	};

	/** The colour of a coach by the code of its line: of the towns, or in place of a train. */
	public static int livery(String line) {
		return line.startsWith("S") ? INSTEAD : TOWNS;
	}

	/** Somebody has got on: which line it is, where it goes, the next stop. */
	void aboard(VehicleEntity e, ServerPlayer p) {
		Bus b = buses.get(e.getUUID());
		if (b == null) {
			elsewhere.accept(e, p);
			return;
		}
		long clock = p.level().getOverworldClockTime();
		if (b.line == null) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.bus.fermo").withStyle(ChatFormatting.YELLOW));
			return;
		}
		Linee.Linea l = b.line.linea;
		p.sendSystemMessage(Component.translatable("trapani_mafia.bus.aboard", l.label, l.towards(b.line.scheduled(b.way))).withStyle(ChatFormatting.YELLOW));
		if (l.gratis(CityCalendar.day(clock), CityCalendar.hour(clock))) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.bus.gratis").withStyle(ChatFormatting.GREEN));
		}
		if (b.phase == Phase.BAY) {
			p.sendOverlayMessage(Component.translatable("trapani_mafia.bus.parte", time(b.leavesAt)));
		} else {
			next(b);
		}
	}

	/** The time of the clock at a moment of the town. */
	private static String time(long clock) {
		double hour = CityCalendar.hour(clock) + 0.5 / 60; // the minutes of the timetable are not whole ticks
		return String.format(java.util.Locale.ROOT, "%d:%02d", (int) hour % 24, (int) (hour * 60) % 60);
	}

	public void clear() {
		for (Bus b : buses.values()) {
			b.entity.ejectPassengers();
			b.entity.discard();
		}
		buses.clear();
		cameAt.clear();
		waiting.clear();
		Passeggeri.clear();
		lines = null;
	}

	public void tick(ServerLevel city) {
		Passeggeri.steps(city);
		if (lines == null || lines.isDone() && closures != Closures.version()) {
			CityRepository.Loaded loaded = CityRepository.get();
			if (loaded == null) {
				return;
			}
			closures = Closures.version();
			lines = CompletableFuture.supplyAsync(() -> build(loaded), Util.backgroundExecutor());
			lines.thenAccept(l -> TrapaniMafiaMod.LOGGER.info("Linee degli autobus pronte: {}", l.size()));
			return;
		}
		if (!lines.isDone() || lines().isEmpty()) {
			return;
		}
		long clock = city.getOverworldClockTime();
		boolean strike = onStrike(CityCalendar.day(clock), CityCalendar.hour(clock));
		if (city.getGameTime() % 20 == 17 && !strike) {
			spawnNearPlayers(city, clock);
		}
		if (city.getGameTime() % 20 == 7) {
			fillTheBays(city, clock, strike);
		}
		if (city.getGameTime() % 40 == 23) {
			Passeggeri.atTheStops(city, clock, strike);
		}
		Iterator<Map.Entry<UUID, Bus>> it = buses.entrySet().iterator();
		while (it.hasNext()) {
			Bus b = it.next().getValue();
			String reason = b.entity.isRemoved() ? "gone" : strike && b.phase != Phase.BAY && !players(b.entity) && unseen(city, b.entity) ? "strike" : drive(city, b, clock, strike);
			if (reason != null) {
				removals.merge(reason, 1, Integer::sum);
				Passeggeri.everybodyOff(city, b);
				b.entity.ejectPassengers();
				b.entity.discard();
				it.remove();
			}
		}
	}

	/** Whether the buses are in the depot for a strike: out of the hours the law guarantees. */
	public static boolean onStrike(long day, double hour) {
		return DailyEvents.of(day) == DailyEvents.Event.SCIOPERO && !DailyEvents.guaranteed(hour);
	}

	/** Whether a player is aboard. */
	private static boolean players(Entity bus) {
		for (Entity e : bus.getPassengers()) {
			if (e instanceof ServerPlayer) {
				return true;
			}
		}
		return false;
	}

	private static boolean unseen(ServerLevel city, Entity e) {
		for (ServerPlayer p : city.players()) {
			if (p.distanceToSqr(e) < 60 * 60) {
				return false;
			}
		}
		return true;
	}

	// ------------------------------------------------------------------ the ways of today

	/** All the lines along the streets that are open today. */
	static List<Line> build(CityRepository.Loaded city) {
		List<Line> out = new ArrayList<>();
		for (Linee.Linea l : Linee.all()) {
			Line line = line(city, l, Closures.now());
			if (line != null) {
				out.add(line);
			}
		}
		return List.copyOf(out);
	}

	/** A line with the ways round the streets that are closed; where there is no way round, it ends there. */
	static Line line(CityRepository.Loaded city, Linee.Linea l, Closures.Stretch shut) {
		List<double[]> way = l.route;
		long[] legs = new long[way.size()];
		double[] far = new double[way.size()];
		for (int i = 0; i < legs.length; i++) {
			legs[i] = i + 1 < legs.length ? leg(city, way.get(i), way.get(i + 1)) : -1;
			far[i] = i == 0 ? 0 : far[i - 1] + Math.hypot(way.get(i)[0] - way.get(i - 1)[0], way.get(i)[1] - way.get(i - 1)[1]);
		}
		List<double[]> route = new ArrayList<>();
		List<Double> plain = new ArrayList<>();
		List<Long> on = new ArrayList<>();
		int i = 0;
		while (i < way.size()) {
			route.add(way.get(i));
			plain.add(far[i]);
			if (shut == null || legs[i] < 0 || !shut(shut, legs[i])) {
				on.add(legs[i]);
				i++;
				continue;
			}
			on.add(-1L);
			int end = i + 1;
			while (end < way.size() - 1 && (legs[end] < 0 || shut(shut, legs[end]))) {
				end++;
			}
			// from where one can turn off: not always the last point before, nor back on at the first after
			List<double[]> round = List.of();
			double length = Double.MAX_VALUE;
			int from = i;
			for (int[] more : AROUND) {
				int a = Math.max(0, i - more[0]), b = Math.min(way.size() - 1, end + more[1]);
				List<double[]> found = RouteFinder.drive(city.data(), city.index(), (int) way.get(a)[0], (int) way.get(a)[1], (int) way.get(b)[0], (int) way.get(b)[1]);
				double l2 = RouteFinder.length(found);
				if (found.size() > 1 && l2 <= ROUND && route.size() - 1 - (i - a) >= 0 && plain.get(route.size() - 1 - (i - a)) == far[a]) {
					round = found;
					length = l2;
					from = a;
					end = b;
					break;
				}
			}
			if (round.isEmpty()) {
				break;
			}
			for (; i > from; i--) {
				route.removeLast();
				plain.removeLast();
				on.removeLast();
			}
			on.set(on.size() - 1, -1L);
			double walked = 0;
			for (int k = 1; k < round.size() - 1; k++) {
				walked += Math.hypot(round.get(k)[0] - round.get(k - 1)[0], round.get(k)[1] - round.get(k - 1)[1]);
				route.add(round.get(k));
				plain.add(far[i] + (far[end] - far[i]) * walked / length);
				on.add(-1L);
			}
			i = end;
		}
		if (route.size() < 2) {
			return null;
		}
		double[] along = new double[route.size()];
		for (int k = 1; k < along.length; k++) {
			along[k] = along[k - 1] + Math.hypot(route.get(k)[0] - route.get(k - 1)[0], route.get(k)[1] - route.get(k - 1)[1]);
		}
		List<Stop> stops = new ArrayList<>();
		Line line = new Line(l, List.copyOf(route), along, plain.stream().mapToDouble(Double::doubleValue).toArray(), on.stream().mapToLong(Long::longValue).toArray(), stops);
		for (Linee.Fermata f : l.stops) {
			// where the line goes by as it always does; a stop in a closed street is left out
			for (int k = 0; k + 1 < along.length; k++) {
				if (line.plain[k] <= f.way() && line.plain[k + 1] >= f.way()) {
					double d = line.plain[k + 1] - line.plain[k], w = along[k] + (d < 1e-6 ? 0 : (f.way() - line.plain[k]) / d * (along[k + 1] - along[k]));
					double[] p = line.at(w);
					if (Math.hypot(p[0] - f.x(), p[1] - f.z()) < 20) {
						Stop here = stop(city, line, f, w);
						// two stops may lie by one box, where the line turns back: the second stays where it is
						stops.add(!stops.isEmpty() && here.way <= stops.getLast().way + 12 ? new Stop(w, f.x() + 0.5, f.z() + 0.5, f.name(), PathDriver.LANE) : here);
					}
					break;
				}
			}
		}
		return line;
	}

	/** A stop with its place along the kerb: the box painted on the street, where there is one on the side of who drives. */
	private static Stop stop(CityRepository.Loaded city, Line line, Linee.Fermata f, double way) {
		double at = way, lane = PathDriver.LANE, nearest = 22;
		for (BusStops.Zone s : BusStops.zones(city.data(), city.index())) {
			double half = BusStops.Zone.LONG / 2, mx = s.x() + s.ux() * half + s.nx() * BusStops.Zone.WIDE / 2, mz = s.z() + s.uz() * half + s.nz() * BusStops.Zone.WIDE / 2;
			double d = Math.hypot(mx - f.x(), mz - f.z());
			if (d >= nearest) {
				continue;
			}
			for (double[] pass : line.passes(mx, mz, 12)) {
				double[] a = line.at(Math.max(0, pass[0] - 1)), b = line.at(pass[0] + 1);
				double ux = b[0] - a[0], uz = b[1] - a[1], l = Math.max(1e-6, Math.hypot(ux, uz)), right = (-(mx - a[0]) * uz + (mz - a[1]) * ux) / l;
				if (Math.abs(pass[0] - way) < 18 && (ux * s.ux() + uz * s.uz()) / l > 0.8 && right > 0.3) {
					nearest = d;
					at = pass[0];
					lane = right;
				}
			}
		}
		return new Stop(at, f.x() + 0.5, f.z() + 0.5, f.name(), lane);
	}

	private static boolean shut(Closures.Stretch s, long key) {
		int point = (int) (key & 0xFFFFF);
		return s.leg((int) (key >> 20), point, point + 1);
	}

	/** The stretch of a street of the map between two points of a way, or -1. */
	private static long leg(CityRepository.Loaded city, double[] a, double[] b) {
		CityData data = city.data();
		for (int ri : city.index().roads((int) a[0] - 2, (int) a[1] - 2, (int) a[0] + 2, (int) a[1] + 2)) {
			Road r = data.roads().get(ri);
			Polyline2 l = r.line();
			for (int v = 0; v + 1 < l.size(); v++) {
				if (same(l, v, a) && same(l, v + 1, b) || same(l, v, b) && same(l, v + 1, a)) {
					return Closures.key(ri, v);
				}
			}
		}
		return -1;
	}

	private static boolean same(Polyline2 l, int v, double[] p) {
		return Math.abs(l.x(v) / 10.0 - p[0]) < 0.11 && Math.abs(l.z(v) / 10.0 - p[1]) < 0.11;
	}

	// ------------------------------------------------------------------ who comes, and when

	/** A run that is due: the line, how far along its way the player is, in how many minutes it has to be there. */
	private record Due(Line line, double way, int minutes) {
	}

	private void spawnNearPlayers(ServerLevel city, long clock) {
		long day = CityCalendar.day(clock), now = city.getGameTime();
		double hour = CityCalendar.hour(clock);
		for (ServerPlayer p : city.players()) {
			if (buses.size() >= MAX_TOTAL) {
				return;
			}
			int near = 0;
			for (Bus b : buses.values()) {
				near += b.phase != Phase.BAY && b.entity.distanceToSqr(p) < DESPAWN * DESPAWN * 0.7 ? 1 : 0;
			}
			boolean waits = isWaiting(p);
			if (near >= (waits ? WAITS_NEAR : MAX_NEAR) || near > 0 && now - cameAt.getOrDefault(p.getUUID(), Long.MIN_VALUE / 2) < (waits ? WAITS_GAP : GAP_TICKS)) {
				continue;
			}
			boolean room = freeBay() >= 0;
			Due due = null;
			for (Line l : lines()) {
				if (buses.values().stream().anyMatch(b -> b.on(l.label()) && b.entity.distanceToSqr(p) < DESPAWN * DESPAWN)) {
					continue;
				}
				for (double[] pass : l.passes(p.getX(), p.getZ(), NEAR)) {
					int wait = l.linea.next(day, hour, l.scheduled(pass[0]));
					// it comes from where it is first seen in the time it takes; the one that will be here at the minute that is written comes first
					if (wait >= 0 && wait <= LEAD + 1 && pass[0] > 60 && (room || l.length() - pass[0] > 60) && (due == null || wait > due.minutes)) {
						due = new Due(l, pass[0], wait);
					}
				}
			}
			if (due != null && send(city, due, p)) {
				cameAt.put(p.getUUID(), now);
			}
		}
	}

	/** Puts a bus on its way some time before the player, out of sight; false when the street is not there yet, or a procession goes by. */
	private boolean send(ServerLevel city, Due due, ServerPlayer p) {
		Line l = due.line;
		double start = Math.max(0, due.way - APPROACH);
		double[] s = l.at(start);
		while (start > 0 && Math.hypot(s[0] - p.getX(), s[1] - p.getZ()) < APPROACH * 0.8 && start > due.way - APPROACH * 2.5) {
			start = Math.max(0, start - 8); // the way bends, and it would come into being before one's eyes
			s = l.at(start);
		}
		if (city.getChunkSource().getChunkNow((int) Math.floor(s[0]) >> 4, (int) Math.floor(s[1]) >> 4) == null) {
			return false;
		}
		for (int i = l.leg(start); i < l.legs.length - 1 && l.along[i] < due.way + 60; i++) {
			int point = (int) (l.legs[i] & 0xFFFFF);
			if (l.legs[i] >= 0 && Closures.leg((int) (l.legs[i] >> 20), point, point + 1)) {
				return false;
			}
		}
		return spawn(city, l, start) != null;
	}

	private static VehicleEntity make(ServerLevel city, Linee.Linea l, double x, double z, float yaw) {
		VehicleEntity e = VehiclesFeature.type(kind(l)).create(city, EntitySpawnReason.EVENT);
		if (e == null) {
			return null;
		}
		e.setTraffic(true);
		e.setColor(colour(l));
		e.snapTo(x, it.trapanimafia.world.CityTerrain.surfaceY(e.level(), x, z), z, yaw, 0f);
		e.setYBodyRot(yaw);
		e.setYHeadRot(yaw);
		return city.addFreshEntity(e) ? e : null;
	}

	private Bus spawn(ServerLevel city, Line line, double way) {
		List<double[]> path = new ArrayList<>();
		path.add(line.at(way));
		path.addAll(line.route.subList(line.leg(way) + 1, line.route.size()));
		double[] a = path.get(0), b = path.get(1);
		VehicleEntity e = make(city, line.linea, a[0], a[1], (float) Math.toDegrees(Math.atan2(-(b[0] - a[0]), b[1] - a[1])));
		if (e == null) {
			return null;
		}
		Bus bus = new Bus(e, line, way);
		bus.driver.follow(path);
		while (bus.nextStop < line.stops.size() && line.stops.get(bus.nextStop).way < way + 4) {
			bus.nextStop++;
		}
		sign(bus);
		buses.put(e.getUUID(), bus);
		Passeggeri.aboard(city, bus);
		return bus;
	}

	/** The number and the end of the line, over the windscreen. */
	private static void sign(Bus b) {
		b.entity.setSign(b.line == null ? "" : b.line.label() + " " + b.line.linea.towards(b.line.scheduled(b.way)));
	}

	// ------------------------------------------------------------------ the terminal

	/** The first bay that nobody has or is going to, or -1. */
	private int freeBay() {
		for (int k = 0; k < BAYS.length; k++) {
			int bay = k;
			if (buses.values().stream().noneMatch(b -> b.bay == bay)) {
				return k;
			}
		}
		return -1;
	}

	/** While nobody is near enough to see them come into being, the buses that leave next stand in their bays. */
	private void fillTheBays(ServerLevel city, long clock, boolean strike) {
		boolean about = false;
		for (ServerPlayer p : city.players()) {
			double d = Math.hypot(p.getX() - Linee.TERMINAL_X, p.getZ() - Linee.TERMINAL_Z);
			if (d < TERMINAL_UNSEEN) {
				return;
			}
			about |= d < TERMINAL_FROM;
		}
		int bay = about ? freeBay() : -1;
		if (bay < 0 || buses.size() >= MAX_TOTAL) {
			return;
		}
		double x = BAYS[bay][0], z = BAYS[bay][1];
		if (city.getChunkSource().getChunkNow((int) Math.floor(x) >> 4, (int) Math.floor(z) >> 4) == null) {
			return;
		}
		Run run = nextRun(clock, null);
		VehicleEntity e = make(city, run != null ? run.line.linea : null, x, z, 180f);
		if (e == null) {
			return;
		}
		Bus b = new Bus(e, null, 0);
		b.phase = Phase.BAY;
		b.bay = bay;
		take(b, run, strike);
		buses.put(e.getUUID(), b);
		if (run != null && !strike) {
			Passeggeri.aboard(city, b);
		}
	}

	/** A departure of the timetable. */
	private record Run(Line line, long clock) {
	}

	/** The departure that comes next and that no bus in the bays has, for a bus as another, or for any when it is null; null when there is none for a while. */
	private Run nextRun(long clock, VehicleEntity as) {
		long day = CityCalendar.day(clock);
		double now = CityCalendar.hour(clock) * 60;
		Run best = null;
		for (Line l : lines()) {
			if (as != null && (kind(l.linea) != as.kind() || colour(l.linea) != as.color()) || buses.values().stream().anyMatch(b -> b.phase == Phase.BAY && b.on(l.label()))) {
				continue;
			}
			for (int wait : l.linea.waits(day, CityCalendar.hour(clock), 0, 8)) {
				if (wait >= REST && wait <= AHEAD) {
					long at = clock + Math.round((Math.floor(now) + wait - now) * TICKS_A_MINUTE);
					best = best == null || at < best.clock ? new Run(l, at) : best;
					break;
				}
			}
		}
		return best;
	}

	private static void take(Bus b, Run run, boolean strike) {
		b.line = run == null ? null : run.line;
		b.leavesAt = run == null ? Long.MAX_VALUE : run.clock;
		b.way = 0;
		b.leg = 0;
		b.nextStop = 0;
		if (strike) {
			b.entity.setSign("· Sciopero");
		} else {
			sign(b);
		}
	}

	/** In its bay: the doors are open until it is time. */
	private void stands(ServerLevel city, Bus b, long clock, boolean strike) {
		b.driver.halt();
		Passeggeri.atTheDoor(city, b);
		if (city.getGameTime() % 40 != 11) {
			return;
		}
		if (strike || b.line == null || Math.abs(b.leavesAt - clock) > AHEAD * 2 * TICKS_A_MINUTE) { // the clock may have been moved
			take(b, nextRun(clock, b.entity), strike);
			return;
		}
		if (clock < b.leavesAt || lines().stream().noneMatch(l -> b.on(l.label()))) {
			return;
		}
		b.line = lines().stream().filter(l -> b.on(l.label())).findFirst().orElseThrow(); // the ways of today, if a street has been closed meanwhile
		double[] bay = BAYS[b.bay], join = OUT[OUT.length - 1];
		List<double[]> path = new ArrayList<>(List.of(bay, new double[] {bay[0] - 3, OUT[0][1] - 1.1 * (bay[0] - OUT[0][0]) / 10}, OUT[0], OUT[1]));
		b.way = b.line.passes(join[0], join[1], 6).getFirst()[0];
		b.leg = b.line.leg(b.way);
		path.add(b.line.at(b.way));
		path.addAll(b.line.route.subList(b.leg + 1, b.line.route.size()));
		while (b.nextStop < b.line.stops.size() && b.line.stops.get(b.nextStop).way < b.way + 4) {
			b.nextStop++;
		}
		b.driver.follow(path);
		b.phase = Phase.OUT;
		next(b);
	}

	/** At the end of its round: into the bay that is free. False when there is none. */
	private boolean comesIn(Bus b) {
		int bay = freeBay();
		if (bay < 0) {
			return false;
		}
		double[] to = BAYS[bay], join = OUT[OUT.length - 1];
		b.bay = bay;
		b.phase = Phase.IN;
		// the last stretch a lane to the left, so that on the right of it one comes out in the middle of the bay
		b.driver.follow(List.of(new double[] {b.entity.getX(), b.entity.getZ()}, join, OUT[1], new double[] {to[0] - PathDriver.LANE, to[1] + 10}, to));
		return true;
	}

	/** It has come in: everybody gets off, and it takes the next run. */
	private void arrived(ServerLevel city, Bus b, long clock, boolean strike) {
		double[] bay = BAYS[b.bay];
		b.entity.setPos(bay[0], it.trapanimafia.world.CityTerrain.surfaceY(b.entity.level(), bay[0], bay[1]), bay[1]);
		b.phase = Phase.BAY;
		Passeggeri.terminal(b);
		take(b, nextRun(clock, b.entity), strike);
		for (Entity passenger : b.entity.getPassengers()) {
			if (passenger instanceof ServerPlayer p) {
				p.sendSystemMessage((b.line == null ? Component.translatable("trapani_mafia.bus.fermo")
						: Component.translatable("trapani_mafia.bus.terminal", b.line.label(), b.line.linea.to, time(b.leavesAt))).withStyle(ChatFormatting.YELLOW));
			}
		}
	}

	// ------------------------------------------------------------------ the drive

	/** @return why the bus leaves the city ("end" of the line, "far" from everyone), or null while it drives on */
	private String drive(ServerLevel city, Bus b, long clock, boolean strike) {
		VehicleEntity e = b.entity;
		double nearest = Double.MAX_VALUE;
		for (ServerPlayer p : city.players()) {
			nearest = Math.min(nearest, p.distanceToSqr(e));
		}
		if (nearest > DESPAWN * DESPAWN) {
			return "far";
		}
		switch (b.phase) {
			case BAY -> {
				stands(city, b, clock, strike);
				return null;
			}
			case IN -> {
				if (b.driver.step(city, e, STREET, STREET, false, false)) {
					arrived(city, b, clock, strike);
				}
				return null;
			}
			case OUT -> {
				double[] join = OUT[OUT.length - 1];
				if (Math.hypot(e.getX() - join[0], e.getZ() - join[1]) < 6) {
					b.phase = Phase.LINE;
					b.bay = -1;
				}
				return b.driver.step(city, e, STREET, STREET, false, false) ? "end" : null;
			}
			default -> {
			}
		}
		if (b.dwell > 0) {
			b.dwell--;
			b.driver.halt();
			if (Passeggeri.atTheDoor(city, b) && b.dwell < 20) {
				b.dwell = 20; // it does not leave with somebody on the step
			}
			if (b.dwell == 0) {
				sign(b);
				next(b);
			}
			return null;
		}
		b.locate();
		List<Stop> stops = b.line.stops;
		b.driver.keep = b.nextStop < stops.size() && stops.get(b.nextStop).way - b.way < DRAWS_UP ? stops.get(b.nextStop).lane : PathDriver.LANE;
		if (b.nextStop < stops.size() && b.way >= stops.get(b.nextStop).way - 1) {
			Stop stop = stops.get(b.nextStop++);
			if (b.way < stop.way + 14) { // not one that was skipped where nobody looks
				b.dwell = DWELL_TICKS;
				announce(b, stop);
				Passeggeri.opens(city, b, stop);
			}
			return null;
		}
		boolean unseen = nearest > 80 * 80 && !players(e);
		return b.driver.step(city, e, CRUISE, STREET, unseen, false) && !comesIn(b) ? "end" : null;
	}

	/** "Linea 23 — fermata: Via ..." for the players aboard. */
	private static void announce(Bus b, Stop stop) {
		for (Entity passenger : b.entity.getPassengers()) {
			if (passenger instanceof ServerPlayer p) {
				p.sendSystemMessage(Component.translatable("trapani_mafia.bus.stop", b.line.label(), stop.name).withStyle(ChatFormatting.YELLOW));
			}
		}
	}

	/** "Prossima fermata: ...", over the hand. */
	private static void next(Bus b) {
		Component what = b.nextStop < b.line.stops.size() ? Component.translatable("trapani_mafia.bus.next", b.line.stops.get(b.nextStop).name) : Component.translatable("trapani_mafia.bus.last");
		for (Entity passenger : b.entity.getPassengers()) {
			if (passenger instanceof ServerPlayer p) {
				p.sendOverlayMessage(what);
			}
		}
	}
}
