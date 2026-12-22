package it.trapanimafia.vehicles;

import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Folla;
import it.trapanimafia.core.provincia.Marine;
import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums;
import it.trapanimafia.world.city.CityEnums.RoadKind;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.city.Polyline2;

import it.trapanimafia.core.DailyEvents;
import it.trapanimafia.world.live.Fairs;
import it.trapanimafia.world.signals.BusStops;
import it.trapanimafia.world.signals.Parcheggi;
import it.trapanimafia.world.signals.Righe;

import java.util.ArrayList;
import java.util.List;

/**
 * Where cars are parked along a street: deterministic spots in the stalls painted on the wide streets (Righe), elsewhere on the kerb
 * (half on the sidewalk, as is common in Trapani), clear of the moving lane, of the ends of the street and of junctions. Pure functions
 * of the dataset.
 */
public final class ParkingSpots {
	/** Distance between two spots on the same side, in blocks (a city car is 3.25 blocks long). */
	public static final double SPACING = 7.0;
	/** Narrower streets have no parking: a parked car would block the lane. */
	public static final int MIN_WIDTH_DM = 70;
	/** No parking this close to the ends of a way (they are usually junctions). */
	public static final double END_CLEARANCE = 9.0;
	/** Share of spots with a car, in percent. */
	public static final int OCCUPANCY = 35;

	/** A parking spot: stable key, centre of the car in block coordinates, heading of the car. */
	public record Spot(long key, double x, double z, float yaw) {
	}

	private ParkingSpots() {
	}

	public static boolean parkable(Road r) {
		RoadKind k = r.kind();
		boolean street = k == RoadKind.RESIDENTIAL || k == RoadKind.TERTIARY || k == RoadKind.SECONDARY || k == RoadKind.UNCLASSIFIED
				|| k == RoadKind.LIVING_STREET;
		return street && r.widthDm() >= MIN_WIDTH_DM && r.layer() == 0 && !r.hasFlag(CityEnums.FLAG_BRIDGE)
				&& !r.hasFlag(CityEnums.FLAG_TUNNEL) && !r.hasFlag(CityEnums.FLAG_PASSAGE) && r.line().size() >= 2;
	}

	/** The same in a dataset: in the towns of the province also along the narrow one-way streets, on the left, with two wheels on the pavement. */
	public static boolean parkable(CityData data, Road r) {
		return parkable(r) || narrow(data, r);
	}

	private static boolean narrow(CityData data, Road r) {
		return !data.city() && r.hasFlag(CityEnums.FLAG_ONEWAY) && r.widthDm() >= 45 && r.widthDm() < MIN_WIDTH_DM && (r.kind() == RoadKind.RESIDENTIAL || r.kind() == RoadKind.TERTIARY || r.kind() == RoadKind.UNCLASSIFIED)
				&& r.layer() == 0 && !r.hasFlag(CityEnums.FLAG_BRIDGE) && !r.hasFlag(CityEnums.FLAG_TUNNEL) && !r.hasFlag(CityEnums.FLAG_PASSAGE) && r.line().size() >= 2;
	}

	/** Lateral distance of a parked car's centre from the axis of the street, in blocks: in the middle of its stall, or over the kerb. */
	public static double offset(CityData data, int road) {
		boolean[] stalls = Righe.stalls(data, road);
		double half = data.roads().get(road).widthDm() / 20.0;
		return stalls[0] || stalls[1] ? half - Righe.PARKING / 2 : half + (narrow(data, data.roads().get(road)) ? 0.35 : 0.15);
	}

	/** What tells the spots of a square of the province from those of the city and of the other squares, whose streets have the same numbers. */
	public static long salt(CityData data) {
		return data.city() ? 0 : mix(data.regionMinX() * 31L + data.regionMinZ()) & ~LOT;
	}

	/**
	 * All the spots of a road, occupied or not: the stalls where there are, on their sides; elsewhere both sides of a two-way street,
	 * facing the traffic of their side, and on a one-way street only the left side, so the moving lane on the right stays free.
	 */
	public static List<Spot> of(CityData data, int roadIndex) {
		Road r = data.roads().get(roadIndex);
		List<Spot> out = new ArrayList<>();
		if (!parkable(data, r)) {
			return out;
		}
		Polyline2 l = r.line();
		int n = l.size();
		double[] cum = new double[n];
		for (int i = 1; i < n; i++) {
			cum[i] = cum[i - 1] + Math.hypot((l.x(i) - l.x(i - 1)) / 10.0, (l.z(i) - l.z(i - 1)) / 10.0);
		}
		double total = cum[n - 1];
		double off = offset(data, roadIndex);
		boolean oneway = r.hasFlag(CityEnums.FLAG_ONEWAY);
		boolean[] stalls = Righe.stalls(data, roadIndex);
		boolean painted = stalls[0] || stalls[1], left = painted ? stalls[0] : true, right = painted ? stalls[1] : !oneway;
		int seg = 1;
		int k = 0;
		for (double s = along(painted, 0); s <= total - END_CLEARANCE; s = along(painted, ++k)) {
			while (seg < n - 1 && cum[seg] < s) {
				seg++;
			}
			double ax = l.x(seg - 1) / 10.0, az = l.z(seg - 1) / 10.0, bx = l.x(seg) / 10.0, bz = l.z(seg) / 10.0;
			double len = cum[seg] - cum[seg - 1];
			if (len < 4.0) {
				continue; // a short kink: the car would stick out of the bend
			}
			double t = (s - cum[seg - 1]) / len;
			// not across a bend: the whole car must lie on this segment
			if ((s - cum[seg - 1]) < 1.8 || (cum[seg] - s) < 1.8) {
				continue;
			}
			double dx = (bx - ax) / len, dz = (bz - az) / len;
			double cx = ax + (bx - ax) * t, cz = az + (bz - az) * t;
			// right of the direction of travel, as the moving lane of TrafficDirector
			double rx = -dz, rz = dx;
			float forward = (float) Math.toDegrees(Math.atan2(-dx, dz));
			if (right) {
				out.add(new Spot(key(roadIndex, k, true), cx + rx * off, cz + rz * off, forward));
			}
			if (left) {
				out.add(new Spot(key(roadIndex, k, false), cx - rx * off, cz - rz * off, oneway ? forward : forward + 180f));
			}
		}
		return out;
	}

	/** How far along the street the spot number {@code k} is: in the middle of its stall, counted from the beginning of the street, or one every {@link #SPACING}. */
	static double along(boolean painted, long k) {
		return painted ? (Math.ceil(END_CLEARANCE / Righe.STALL - 0.5) + 0.5 + k) * Righe.STALL : END_CLEARANCE + k * SPACING;
	}

	/** What tells the stalls of the car parks from those of the streets. */
	private static final long LOT = 1L << 58;

	/** The stalls of a car park, one spot each; most cars go in with their nose ahead. */
	public static List<Spot> of(Parcheggi.Lot lot) {
		List<Spot> out = new ArrayList<>();
		for (int n = 0; n < lot.stalls().size(); n++) {
			Parcheggi.Stall s = lot.stalls().get(n);
			long key = LOT | (long) lot.area() << 20 | n;
			float in = (float) Math.toDegrees(Math.atan2(-s.ux(), s.uz()));
			out.add(new Spot(key, s.x(), s.z(), Math.floorMod(mix(key) >>> 40, 10L) < 7 ? in : in + 180f));
		}
		return out;
	}

	/** Whether a spot is in a car park. */
	public static boolean lot(long key) {
		return (key & LOT) != 0;
	}

	/** Whether a spot has to be left free now: the car park where the market comes up on Thursday, from the evening before to the afternoon. */
	public static boolean cleared(CityData data, long key, long day, double hour) {
		return lot(key) && it.trapanimafia.world.live.Mercati.sgombera(data.areas().get((int) ((key & ~LOT) >>> 20)), day, hour) || lot(key) && (DailyEvents.market(day) && hour < 15 || DailyEvents.market(day + 1) && hour >= 21)
				&& data.areas().get((int) ((key & ~LOT) >>> 20)).shape().containsBlock(Fairs.MARKET_X, Fairs.MARKET_Z);
	}

	static long key(int roadIndex, int n, boolean right) {
		return ((long) roadIndex << 20) | ((long) n << 1) | (right ? 1L : 0L);
	}

	/** Whether a spot has a car today: decided by its key, so the same cars are there when you come back. */
	public static boolean occupied(long key) {
		return occupied(key, OCCUPANCY);
	}

	/** The same when so many places in a hundred are taken: the fuller a town is of visitors the more cars there are, and those that were there stay (phase 20 [PV-18]). */
	public static boolean occupied(long key, int share) {
		return Math.floorMod(mix(key), 100L) < share;
	}

	/** Of a hundred places about a point, how many are taken at an hour: in the towns by the sea it follows their visitors. */
	public static int share(double x, double z, long day, double hour) {
		Comuni.Profilo c = Comuni.at(x, z);
		return c == null || c.id().equals("trapani") || !Folla.meta(c) || !Marine.vicino(c.id(), x, z) ? OCCUPANCY : Folla.posti(c, day, hour);
	}

	/** Mostly city cars, some three-wheelers and scooters. */
	public static VehicleType kindFor(long key) {
		long h = Math.floorMod(mix(key) >>> 12, 100L);
		return h < 80 ? VehicleType.UTILITARIA : h < 92 ? VehicleType.MOTOCARRO : VehicleType.MOTORINO;
	}

	public static int colorFor(long key) {
		return (int) Math.floorMod(mix(key) >>> 24, (long) VehicleType.COLORS);
	}

	/**
	 * False when the spot is inside or next to the carriageway of another street (a junction, a crossing street,
	 * the start of the next way of the same street).
	 */
	public static boolean clear(Spot spot, CityData data, CityIndex index, int roadIndex) {
		int x = (int) Math.floor(spot.x()), z = (int) Math.floor(spot.z());
		for (BusStops.Zone s : BusStops.zones(data, index)) {
			if (s.holds(spot.x(), spot.z(), 1.8)) {
				return false; // the bus stops here
			}
		}
		for (int ri : index.roads(x - 16, z - 16, x + 16, z + 16)) {
			if (ri == roadIndex) {
				continue;
			}
			Road o = data.roads().get(ri);
			if (o.layer() != 0 || !(o.kind().carriesCars() || o.kind() == RoadKind.PEDESTRIAN)) {
				continue;
			}
			double reach = Math.max(1.5, o.widthDm() / 20.0) + 4.0;
			if (distanceSq(o.line(), spot.x(), spot.z()) < reach * reach) {
				return false;
			}
		}
		return true;
	}

	static double distanceSq(Polyline2 line, double px, double pz) {
		double best = Double.MAX_VALUE;
		for (int i = 1; i < line.size(); i++) {
			double ax = line.x(i - 1) / 10.0, az = line.z(i - 1) / 10.0, bx = line.x(i) / 10.0, bz = line.z(i) / 10.0;
			double dx = bx - ax, dz = bz - az, len2 = dx * dx + dz * dz;
			double t = len2 == 0 ? 0 : Math.clamp(((px - ax) * dx + (pz - az) * dz) / len2, 0.0, 1.0);
			double qx = ax + t * dx - px, qz = az + t * dz - pz;
			best = Math.min(best, qx * qx + qz * qz);
		}
		return best;
	}

	private static long mix(long z) {
		z = (z ^ (z >>> 33)) * 0xff51afd7ed558ccdL;
		z = (z ^ (z >>> 33)) * 0xc4ceb9fe1a85ec53L;
		return z ^ (z >>> 33);
	}
}
