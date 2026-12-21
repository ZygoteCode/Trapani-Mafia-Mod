package it.trapanimafia.world.signals;

import it.trapanimafia.world.Viali;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums;
import it.trapanimafia.world.city.CityEnums.RoadKind;
import it.trapanimafia.world.city.CityEnums.Surface;
import it.trapanimafia.world.city.CityFeatures.Fixture;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.city.Polyline2;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The paint on the asphalt (ST-06): the broken line in the middle of the two-way streets and between the lanes of the wide ones, the
 * blue and the white stalls where the cars park within the carriageway, the zebra crossings of OpenStreetMap, the line before a traffic
 * light or a stop. Each line is a straight line of the plane; a block it crosses says at which angle and through which place, so that the
 * pieces join whatever the direction of the street.
 * <p>
 * Besides the streets, the stalls of the car parks (Parcheggi), the yellow box of each bus stop, the bays of the terminal.
 * <p>
 * Pure function of the dataset. Where the streets meet there are no lines, and none on the setts of the old town. With the cycle lane of the traffic plan
 * ({@link #cycle}) the two carriageways of Via Fardella have a red lane beside the stalls and one lane for the cars instead of two (phase 19 [UL-46]).
 */
public final class Righe {
	public enum Paint {
		/** A line twelve centimetres wide; the yellow ones are where the buses stop and stand. */
		WHITE, BLUE, YELLOW,
		/** A stripe half a metre wide; and the same with the red one beside it that fills the gap, along the harbour. */
		STRIPE, RED_STRIPE,
		/** The cycle lane, a metre and a half of red between two white lines; the same with the bicycle on it, for who rides as the piece is turned and the other way. */
		CYCLE, BIKE, BIKE_BACK
	}

	/**
	 * A piece of a line in a column.
	 *
	 * @param alongX whether it is one of the angles from 90 to 180 degrees
	 * @param angle  in steps of seven degrees and a half
	 * @param place  which of the eight places across the block it goes through
	 */
	public record Piece(int x, int z, Paint paint, boolean alongX, int angle, int place) {
	}

	/** Dashes three metres long, four and a half apart; a stall every five metres and a half. */
	private static final double DASH = 3, PERIOD = 7.5;
	public static final double STALL = 5.5;
	/** The width of a stall, and from which width of the carriageway the cars park within it on both sides. */
	public static final double PARKING = 2;
	public static final int WIDE_DM = 108;

	/** The cycle lane of the avenue: how wide, how far its middle is from the line of the stalls (a door that opens has room), how often there is a bicycle on it. */
	public static final double CYCLE_WIDE = 1.5, CYCLE_FROM_STALLS = 1, BIKE_EVERY = 24;
	private static final String AVENUE = "Via Giovanbattista Fardella";
	/** Whether the cycle lane is there now: the traffic plan of the Comune says it. */
	public static volatile boolean cycle;

	/** The streets whose crossings are red between the white stripes (photographs of Via Ammiraglio Staiti). */
	private static final java.util.Set<String> RED = java.util.Set.of("Via Ammiraglio Staiti");

	private final CityData data;
	private final CityIndex index;
	private final int x0, z0, x1, z1;
	private final Map<Long, Piece> out = new LinkedHashMap<>();
	private final List<Crossings.Crossing> crossings = new ArrayList<>();
	private final List<Integer> streets = new ArrayList<>();
	private final List<BusStops.Zone> zones;
	private final boolean lanes;

	private Righe(CityData data, CityIndex index, int x0, int z0, int x1, int z1, boolean lanes) {
		this.lanes = lanes;
		this.data = data;
		this.index = index;
		this.x0 = x0;
		this.z0 = z0;
		this.x1 = x1;
		this.z1 = z1;
		zones = BusStops.zones(data, index).stream().filter(s -> s.x() > x0 - 20 && s.x() < x1 + 20 && s.z() > z0 - 20 && s.z() < z1 + 20).toList();
	}

	/** Every piece of paint in a rectangle, each column once. */
	public static Collection<Piece> in(CityData data, CityIndex index, int x0, int z0, int x1, int z1) {
		return in(data, index, x0, z0, x1, z1, cycle);
	}

	/** The same, with the cycle lane of the avenue or without. */
	public static Collection<Piece> in(CityData data, CityIndex index, int x0, int z0, int x1, int z1, boolean lanes) {
		Righe r = new Righe(data, index, x0, z0, x1, z1, lanes);
		for (int s : index.roads(x0 - 12, z0 - 12, x1 + 12, z1 + 12)) {
			if (data.roads().get(s).kind().carriesCars() && data.roads().get(s).layer() == 0) {
				r.streets.add(s);
			}
		}
		for (Crossings.Crossing c : Crossings.of(data, index)) {
			if (Crossings.touches(c, x0 - 2, z0 - 2, x1 + 2, z1 + 2)) {
				r.crossings.add(c);
			}
		}
		// the first that comes to a column has it
		r.crossings.forEach(r::zebra);
		r.stops();
		r.zones.forEach(r::buses);
		r.terminal();
		for (int s : r.streets) {
			if (painted(data.roads().get(s))) {
				r.street(s);
			}
		}
		for (Parcheggi.Lot lot : Parcheggi.in(data, index, x0, z0, x1, z1)) {
			r.lot(lot);
		}
		return r.out.values();
	}

	/** The yellow box where the bus stops, open on the side of the kerb. */
	private void buses(BusStops.Zone s) {
		Road r = SignalPlan.nearestCarRoad(data, index, s.x() + s.ux() * BusStops.Zone.LONG / 2 + s.nx(), s.z() + s.uz() * BusStops.Zone.LONG / 2 + s.nz());
		if (r == null || !painted(r)) {
			return;
		}
		double far = BusStops.Zone.WIDE;
		line(-2, s.x() + s.nx() * far, s.z() + s.nz() * far, s.ux(), s.uz(), 0, 0, BusStops.Zone.LONG, Paint.YELLOW);
		line(-2, s.x(), s.z(), s.nx(), s.nz(), 0, 0.2, far, Paint.YELLOW);
		line(-2, s.x() + s.ux() * BusStops.Zone.LONG, s.z() + s.uz() * BusStops.Zone.LONG, s.nx(), s.nz(), 0, 0.2, far, Paint.YELLOW);
	}

	/** The lines between the bays of the buses. */
	private void terminal() {
		double wide = Linee.BAYS[1][0] - Linee.BAYS[0][0];
		if (x1 < Linee.BAYS[0][0] - 4 || x0 > Linee.BAYS[0][0] + wide * Linee.BAYS.length || z1 < Linee.BAYS[0][1] - 8 || z0 > Linee.BAYS[0][1] + 8) {
			return;
		}
		for (int k = 0; k <= Linee.BAYS.length; k++) {
			double[] bay = Linee.BAYS[Math.min(k, Linee.BAYS.length - 1)];
			line(-1, bay[0] + (k < Linee.BAYS.length ? -wide / 2 : wide / 2), bay[1] - 6, 0, 1, 0, 0, 12, Paint.YELLOW);
		}
	}

	/** The stalls of a car park. */
	private void lot(Parcheggi.Lot lot) {
		for (Parcheggi.Stall s : lot.stalls()) {
			if (s.x() < x0 - 5 || s.x() > x1 + 5 || s.z() < z0 - 5 || s.z() > z1 + 5) {
				continue;
			}
			double half = Parcheggi.DEEP / 2, side = Parcheggi.WIDE / 2, ax = s.x() - s.ux() * half, az = s.z() - s.uz() * half;
			line(-1, ax, az, s.ux(), s.uz(), side, 0, Parcheggi.DEEP, Paint.WHITE);
			line(-1, ax, az, s.ux(), s.uz(), -side, 0, Parcheggi.DEEP, Paint.WHITE);
			if (s.backed()) {
				line(-1, s.x() + s.ux() * half - s.uz() * side, s.z() + s.uz() * half + s.ux() * side, s.uz(), -s.ux(), 0, 0, Parcheggi.WIDE, Paint.WHITE);
			}
		}
	}

	/** Whether a street has paint: asphalt, large enough for two. */
	private static boolean painted(Road r) {
		boolean kind = r.kind() != RoadKind.SERVICE && r.kind() != RoadKind.TRACK && r.kind() != RoadKind.LIVING_STREET;
		boolean setts = r.surface() != Surface.DEFAULT && r.surface() != Surface.ASPHALT && r.surface() != Surface.CONCRETE || r.surface() == Surface.DEFAULT && r.hasFlag(CityEnums.FLAG_HISTORIC_CENTRE);
		return kind && !setts && r.widthDm() >= 60 && r.line().size() > 1 && !r.hasFlag(CityEnums.FLAG_PASSAGE) && !r.hasFlag(CityEnums.FLAG_TUNNEL);
	}

	// ------------------------------------------------------------------ the lines

	/** On which sides the cars park within the carriageway: {left, right}. The same for the cars themselves (ParkingSpots). */
	public static boolean[] stalls(CityData data, int road) {
		Road r = data.roads().get(road);
		if (Viali.of(data).carriageway(road) && r.widthDm() >= 85) {
			return new boolean[] {false, true}; // on the left is the reservation
		}
		return new boolean[] {r.widthDm() >= WIDE_DM, r.widthDm() >= WIDE_DM};
	}

	/** Whether a street has the cycle lane when there is one: a carriageway of the avenue, with the room for it. */
	public static boolean cycleLane(CityData data, int road) {
		Road r = data.roads().get(road);
		return r.name() >= 0 && r.widthDm() >= 90 && r.hasFlag(CityEnums.FLAG_ONEWAY) && AVENUE.equals(data.string(r.name())) && Viali.of(data).carriageway(road);
	}

	/** How far to the right of the axis of its street the middle of the cycle lane runs. */
	public static double cyclePath(CityData data, int road) {
		return data.roads().get(road).widthDm() / 20.0 - PARKING - CYCLE_FROM_STALLS;
	}

	/** How far to the right of the axis of a street the cars go: in the middle of the lane on the right, whatever is parked beside it. */
	public static double lane(CityData data, int road) {
		Road r = data.roads().get(road);
		double half = r.widthDm() / 20.0;
		boolean[] stalls = stalls(data, road);
		if (!stalls[0] && !stalls[1]) {
			return Math.min(2.6, Math.max(4.0, r.widthDm() / 10.0) / 4.0);
		}
		double left = -half + (stalls[0] ? PARKING : 0), right = cycle && cycleLane(data, road) ? cyclePath(data, road) - CYCLE_WIDE / 2 : half - (stalls[1] ? PARKING : 0);
		return r.hasFlag(CityEnums.FLAG_ONEWAY) ? right - left >= 6.4 ? (left + 3 * right) / 4 : (left + right) / 2 : right / 2;
	}

	private void street(int road) {
		Road r = data.roads().get(road);
		double half = r.widthDm() / 20.0;
		boolean oneway = r.hasFlag(CityEnums.FLAG_ONEWAY);
		boolean[] stalls = stalls(data, road);
		double left = -half + (stalls[0] ? PARKING : 0), right = half - (stalls[1] ? PARKING : 0);
		boolean bikes = lanes && cycleLane(data, road);
		double path = bikes ? cyclePath(data, road) : 0, cars = bikes ? path - CYCLE_WIDE / 2 : right;
		// the stalls one pays for are blue: those of the avenues and of the centre
		Paint stall = Viali.of(data).carriageway(road) ? Paint.BLUE : Paint.WHITE;
		Polyline2 l = r.line();
		double gone = 0;
		for (int s = 1; s < l.size(); s++) {
			double ax = l.x(s - 1) / 10.0, az = l.z(s - 1) / 10.0, ux = l.x(s) / 10.0 - ax, uz = l.z(s) / 10.0 - az, len = Math.hypot(ux, uz);
			if (len < 1e-6) {
				continue;
			}
			ux /= len;
			uz /= len;
			if (Math.max(ax, ax + ux * len) > x0 - 12 && Math.min(ax, ax + ux * len) < x1 + 12 && Math.max(az, az + uz * len) > z0 - 12 && Math.min(az, az + uz * len) < z1 + 12) {
				if (bikes) {
					band(road, ax, az, ux, uz, path, len, gone);
				}
				if ((!oneway && r.widthDm() >= 65 || cars - left >= 6.4)) {
					double at = oneway ? (left + right) / 2 : 0;
					for (double d = Math.floor(gone / PERIOD) * PERIOD - gone; d < len; d += PERIOD) {
						line(road, ax, az, ux, uz, at, Math.max(0, d), Math.min(len, d + DASH), Paint.WHITE);
					}
				}
				for (int side = 0; side < 2; side++) {
					if (!stalls[side]) {
						continue;
					}
					double in = side == 0 ? left : right, kerb = side == 0 ? -half + 0.1 : half - 0.1;
					line(road, ax, az, ux, uz, in, 0, len, stall);
					for (double d = Math.ceil(gone / STALL) * STALL - gone; d < len; d += STALL) {
						// the tick between two stalls, from the line to the kerb
						double px = ax + ux * d - uz * in, pz = az + uz * d + ux * in, reach = Math.abs(kerb - in), way = side == 0 ? -1 : 1;
						line(road, px, pz, -uz * way, ux * way, 0, 0, reach, stall);
					}
				}
			}
			gone += len;
		}
	}

	/**
	 * The cycle lane along a stretch of a street: a piece for each block of the way, never two over the same length, and a bicycle every so often.
	 *
	 * @param gone how much of the street there is before the stretch
	 */
	private void band(int road, double ax, double az, double ux, double uz, double across, double len, double gone) {
		boolean alongX = Math.abs(ux) >= Math.abs(uz);
		double px = ax - uz * across, pz = az + ux * across, from = alongX ? px : pz, step = alongX ? ux : uz;
		int first = (int) Math.floor(Math.min(from, from + step * len)), last = (int) Math.floor(Math.max(from, from + step * len));
		for (int c = first; c <= last; c++) {
			double t = (c + 0.5 - from) / step;
			if (t < 0 || t >= len) {
				continue;
			}
			int x = alongX ? c : (int) Math.floor(px + ux * t), z = alongX ? (int) Math.floor(pz + uz * t) : c;
			if (x < x0 || x > x1 || z < z0 || z > z1 || out.containsKey((long) x << 32 | z & 0xFFFFFFFFL) || meets(road, x + 0.5, z + 0.5)) {
				continue;
			}
			double cx = x + 0.5 - px, cz = z + 0.5 - pz, along = cx * ux + cz * uz;
			Piece p = piece(x, z, ux, uz, along * ux - cx, along * uz - cz, Paint.CYCLE);
			if (p == null) {
				continue;
			}
			// the block of the way in which a multiple of the distance between two bicycles falls
			double block = 1 / Math.abs(step), at = gone + t;
			if (Math.floor((at + block / 2) / BIKE_EVERY) > Math.floor((at - block / 2) / BIKE_EVERY)) {
				double[] w = way(p.alongX(), p.angle());
				p = new Piece(x, z, w[0] * ux + w[1] * uz > 0 ? Paint.BIKE : Paint.BIKE_BACK, p.alongX(), p.angle(), p.place());
			}
			out.put((long) x << 32 | z & 0xFFFFFFFFL, p);
		}
	}

	/** The stripes of a zebra crossing: half a metre each and half a metre apart, along the street. */
	private void zebra(Crossings.Crossing c) {
		if (!painted(c.x(), c.z())) {
			return;
		}
		double edge = c.halfWidth() - 0.35;
		Road r = SignalPlan.nearestCarRoad(data, index, c.x(), c.z());
		for (double across = -Math.floor(edge); across <= edge; across++) {
			double px = c.x() - c.axisX() * Crossings.HALF_LENGTH, pz = c.z() - c.axisZ() * Crossings.HALF_LENGTH;
			line(-1, px, pz, c.axisX(), c.axisZ(), across, 0, 2 * Crossings.HALF_LENGTH, r.name() >= 0 && RED.contains(data.string(r.name())) ? Paint.RED_STRIPE : Paint.STRIPE);
		}
	}

	/** Whether there is asphalt in the street of a crossing: on the setts the stripes are laid in stone, not painted. */
	private boolean painted(double x, double z) {
		Road r = SignalPlan.nearestCarRoad(data, index, x, z);
		return r != null && (r.surface() == Surface.ASPHALT || r.surface() == Surface.CONCRETE || r.surface() == Surface.DEFAULT && !r.hasFlag(CityEnums.FLAG_HISTORIC_CENTRE));
	}

	/** The line one stops behind: before a traffic light and before a stop sign, across the half of the street of those who arrive. */
	private void stops() {
		for (SignalPlan.Signal s : SignalPlan.of(data, index)) {
			if (s.x() > x0 - 20 && s.x() < x1 + 20 && s.z() > z0 - 20 && s.z() < z1 + 20) {
				stop(SignalPlan.street(data, index, s), s.x() + 0.5, s.z() + 0.5, s.headX(), s.headZ(), 1.2);
			}
		}
		for (Fixture f : data.fixtures()) {
			double x = f.xDm() / 10.0, z = f.zDm() / 10.0;
			if (!"stop".equals(data.string(f.what())) || x < x0 - 20 || x > x1 + 20 || z < z0 - 20 || z > z1 + 20) {
				continue;
			}
			Road r = SignalPlan.nearestCarRoad(data, index, x, z);
			if (r == null) {
				continue;
			}
			double[] axis = SignalPlan.tangent(r.line(), x, z);
			String note = f.note() < 0 ? null : data.string(f.note());
			Polyline2 l = r.line();
			boolean back = "backward".equals(note) || !"forward".equals(note) && !r.hasFlag(CityEnums.FLAG_ONEWAY)
					&& Math.hypot(l.x(0) / 10.0 - x, l.z(0) / 10.0 - z) < Math.hypot(l.x(l.size() - 1) / 10.0 - x, l.z(l.size() - 1) / 10.0 - z);
			stop(r, x, z, back ? -axis[0] : axis[0], back ? -axis[1] : axis[1], 0.4);
		}
	}

	/** The line across the half of a street on which those who go {@code (hx, hz)} stop, some way before a point. */
	private void stop(Road r, double x, double z, double hx, double hz, double before) {
		if (r == null || !painted(r)) {
			return;
		}
		double[] q = BusStops.nearestPoint(r, x, z);
		double half = r.widthDm() / 20.0, from = r.hasFlag(CityEnums.FLAG_ONEWAY) ? -half + 0.3 : 0.2;
		// to the right of those who arrive
		double rx = -hz, rz = hx, px = q[0] - hx * before + rx * from, pz = q[1] - hz * before + rz * from;
		line(-1, px, pz, rx, rz, 0, 0, half - 0.3 - from, Paint.STRIPE);
	}

	/**
	 * A straight line.
	 *
	 * @param road   the street it belongs to: none of it where another street passes, somebody crosses or a bus stops; -1 for what is painted there, -2 for what is not
	 *               painted over a crossing
	 * @param across how far to the right of (ax, az) it goes
	 */
	private void line(int road, double ax, double az, double ux, double uz, double across, double from, double to, Paint paint) {
		double px = ax - uz * across, pz = az + ux * across;
		for (double t = from; t <= to; t += 0.2) {
			int x = (int) Math.floor(px + ux * t), z = (int) Math.floor(pz + uz * t);
			if (x < x0 || x > x1 || z < z0 || z > z1) {
				continue;
			}
			long key = (long) x << 32 | z & 0xFFFFFFFFL;
			if (out.containsKey(key)) {
				continue;
			}
			double cx = x + 0.5 - px, cz = z + 0.5 - pz, along = cx * ux + cz * uz;
			if (along < from - 0.3 || along > to + 0.3 || road >= 0 && meets(road, x + 0.5, z + 0.5) || road == -2 && crossed(x + 0.5, z + 0.5)) {
				continue;
			}
			Piece piece = piece(x, z, ux, uz, along * ux - cx, along * uz - cz, paint);
			if (piece != null) {
				out.put(key, piece);
			}
		}
	}

	/** Whether another street passes here, or a zebra crossing. */
	private boolean meets(int road, double px, double pz) {
		Road mine = data.roads().get(road);
		for (int o : streets) {
			Road other = data.roads().get(o);
			if (o != road && (other.name() != mine.name() || other.name() < 0) && other.line().distance(px * 10, pz * 10) < other.widthDm() / 2.0 + 12) {
				return true;
			}
		}
		for (BusStops.Zone s : zones) {
			if (s.holds(px, pz, 0.2)) {
				return true;
			}
		}
		return crossed(px, pz);
	}

	/** Whether one crosses here. */
	private boolean crossed(double px, double pz) {
		for (Crossings.Crossing c : crossings) {
			double dx = px - c.x(), dz = pz - c.z();
			if (Math.abs(dx * c.axisX() + dz * c.axisZ()) < Crossings.HALF_LENGTH + 0.7 && Math.abs(-dx * c.axisZ() + dz * c.axisX()) < c.halfWidth() + 1) {
				return true;
			}
		}
		return false;
	}

	// ------------------------------------------------------------------ the angles

	/** The direction of a piece and the side its places are counted to: {dx, dz, nx, nz}, as tools/gen_segnaletica.py and the game turn it. */
	public static double[] way(boolean alongX, int angle) {
		double a = Math.toRadians(angle * 7.5), sin = Math.sin(a), cos = Math.cos(a);
		return alongX ? new double[] {-cos, sin, sin, cos} : new double[] {sin, cos, cos, -sin};
	}

	/**
	 * The piece nearest to a line through a column.
	 *
	 * @param toX from the middle of the column to the line, the shortest way
	 * @return null where the line only touches a corner
	 */
	private static Piece piece(int x, int z, double ux, double uz, double toX, double toZ, Paint paint) {
		double best = -1, off = 0;
		boolean alongX = false;
		int angle = 0;
		for (int k = 0; k < 24; k++) {
			double[] w = way(k >= 12, k % 12);
			double like = Math.abs(w[0] * ux + w[1] * uz);
			if (like > best) {
				best = like;
				alongX = k >= 12;
				angle = k % 12;
				off = w[2] * toX + w[3] * toZ;
			}
		}
		int place = (int) Math.floor((off + 0.5) * 8);
		return place < 0 || place > 7 ? null : new Piece(x, z, paint, alongX, angle, place);
	}
}
