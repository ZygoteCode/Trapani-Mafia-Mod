package it.trapanimafia.justice;

import it.trapanimafia.core.Presidi;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityEnums.RoadKind;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.city.Polyline2;
import it.trapanimafia.world.geo.TrapaniGrid;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Routine patrols: two on-duty officers walk up and down the sidewalk of a main street near each player, even when
 * nobody is wanted. They are often the first to see a crime; when the player becomes wanted they join the chase
 * (the pursuit takes over), when the player moves away they go back to their duties.
 */
public final class PatrolDirector {
	/** Blocks walked each way from the point of the street nearest to the player. */
	static final double REACH = 45;
	/** Twenty seconds between the end of a patrol (or a failed attempt) and the next one around the same player. */
	private static final long RETRY_TICKS = 400;
	private static final Map<UUID, Patrol> PATROLS = new HashMap<>();
	private static final Map<UUID, Long> NEXT_TRY = new HashMap<>();
	private static final Map<UUID, String> LAST_FAILURE = new HashMap<>();

	private static final class Patrol {
		final UUID leader;
		final UUID partner;
		final List<double[]> route;
		int index;
		int dir = 1;

		Patrol(UUID leader, UUID partner, List<double[]> route) {
			this.leader = leader;
			this.partner = partner;
			this.route = route;
		}
	}

	private PatrolDirector() {
	}

	static int count() {
		return PATROLS.size();
	}

	/** Why the last patrol around a player could not start (for logs and the autotest), or null. */
	static String lastFailure(UUID player) {
		return LAST_FAILURE.get(player);
	}

	/** Ends the patrol around a player, if any, and tries a new one at the next pass (autotest, admin). */
	static void request(ServerPlayer p) {
		Patrol old = PATROLS.remove(p.getUUID());
		if (old != null) {
			release(old, false);
		}
		NEXT_TRY.put(p.getUUID(), Long.MIN_VALUE);
	}

	/** The officers of the patrol around a player (leader first), or an empty list. */
	static List<UUID> officers(UUID player) {
		Patrol p = PATROLS.get(player);
		return p == null ? List.of() : List.of(p.leader, p.partner);
	}

	/** Every two seconds. */
	static void tick(ServerLevel city) {
		long now = city.getGameTime();
		Iterator<Map.Entry<UUID, Patrol>> it = PATROLS.entrySet().iterator();
		while (it.hasNext()) {
			Map.Entry<UUID, Patrol> e = it.next();
			ServerPlayer p = city.getServer().getPlayerList().getPlayer(e.getKey());
			Patrol patrol = e.getValue();
			CittadinoEntity leader = ResidentsFeature.director().entityOf(patrol.leader);
			boolean wanted = p != null && JusticeService.heat(p) > 0;
			if (p == null || p.level() != city || leader == null || leader.distanceToSqr(p) > 140 * 140 || wanted) {
				release(patrol, wanted);
				it.remove();
				NEXT_TRY.put(e.getKey(), now + RETRY_TICKS);
			}
		}
		for (ServerPlayer p : city.players()) {
			Patrol patrol = PATROLS.get(p.getUUID());
			if (patrol != null) {
				walk(city, patrol);
				continue;
			}
			if (now >= NEXT_TRY.getOrDefault(p.getUUID(), Long.MIN_VALUE) && JusticeService.heat(p) == 0 && p.getVehicle() == null) {
				// near a post of the municipal police in a confiscated building the patrols come round twice as often
				NEXT_TRY.put(p.getUUID(), now + (Presidi.near.test(p.getX(), p.getZ()) ? RETRY_TICKS / 2 : RETRY_TICKS));
				patrol = start(city, p);
				if (patrol != null) {
					PATROLS.put(p.getUUID(), patrol);
					LAST_FAILURE.remove(p.getUUID());
				}
			}
		}
	}

	private static void walk(ServerLevel city, Patrol patrol) {
		CittadinoEntity leader = ResidentsFeature.director().entityOf(patrol.leader);
		CittadinoEntity partner = ResidentsFeature.director().entityOf(patrol.partner);
		if (leader == null) {
			return;
		}
		long now = city.getGameTime();
		leader.pinnedUntil = Math.max(leader.pinnedUntil, now + 400);
		double[] target = patrol.route.get(patrol.index);
		if (leader.distanceToSqr(target[0], leader.getY(), target[1]) < 2.5 * 2.5) {
			if (patrol.index + patrol.dir < 0 || patrol.index + patrol.dir >= patrol.route.size()) {
				patrol.dir = -patrol.dir;
			}
			patrol.index += patrol.dir;
			target = patrol.route.get(patrol.index);
		}
		if (leader.following() == null) {
			leader.setTarget((int) Math.floor(target[0]), (int) Math.floor(target[1]), Activity.WORK, 0);
		}
		if (partner != null) {
			partner.pinnedUntil = Math.max(partner.pinnedUntil, now + 400);
			if (partner.following() == null || partner.following() == leader) {
				partner.follow(leader, 0.9, 80);
			}
		}
	}

	private static Patrol start(ServerLevel city, ServerPlayer p) {
		CityRepository.Loaded loaded = CityRepository.get();
		Census census = ResidentsFeature.census();
		if (loaded == null || census == null) {
			return null;
		}
		double px = p.getX(), pz = p.getZ();
		Road road = mainStreetNear(loaded, px, pz, 60);
		if (road == null) {
			LAST_FAILURE.put(p.getUUID(), "no main street within 60 blocks");
			return null;
		}
		double side = road.kind() == RoadKind.PEDESTRIAN || road.kind() == RoadKind.LIVING_STREET ? 1.0 : road.widthDm() / 20.0 + 1.3;
		List<double[]> route = stretch(road.line(), px, pz, REACH, side);
		if (route.size() < 2 || pathLength(route) < 20) {
			LAST_FAILURE.put(p.getUUID(), "stretch of street too short");
			return null;
		}
		Resident a = null, b = null;
		double bestA = Double.MAX_VALUE, bestB = Double.MAX_VALUE;
		for (Resident r : census.residents()) {
			if (!r.alive || !r.profession().patrols() || r.activity != Activity.WORK || Pursuit.busy(r.id())
					|| ResidentsFeature.director().entityOf(r.id()) != null) {
				continue;
			}
			double d = Math.hypot(r.targetX - px, r.targetZ - pz);
			if (d < bestA) {
				b = a;
				bestB = bestA;
				a = r;
				bestA = d;
			} else if (d < bestB) {
				b = r;
				bestB = d;
			}
		}
		if (a == null || b == null) {
			LAST_FAILURE.put(p.getUUID(), "fewer than two officers on duty and free");
			return null;
		}
		Patrol patrol = new Patrol(a.id(), b.id(), route);
		// they come into view from the end of the stretch farther from the player
		double[] first = route.getFirst(), last = route.getLast();
		if (Math.hypot(last[0] - px, last[1] - pz) > Math.hypot(first[0] - px, first[1] - pz)) {
			patrol.index = route.size() - 1;
			patrol.dir = -1;
		}
		double[] s = route.get(patrol.index);
		CittadinoEntity ea = ResidentsFeature.director().materializeAt(city, a, BlockPos.containing(s[0], it.trapanimafia.world.CityTerrain.streetStandY(s[0], s[1]), s[1]), 600);
		CittadinoEntity eb = ResidentsFeature.director().materializeAt(city, b, BlockPos.containing(s[0], it.trapanimafia.world.CityTerrain.streetStandY(s[0], s[1]), s[1]), 600);
		if (ea == null || eb == null) {
			for (CittadinoEntity e : new CittadinoEntity[]{ea, eb}) {
				if (e != null) {
					e.pinnedUntil = Long.MIN_VALUE;
				}
			}
			LAST_FAILURE.put(p.getUUID(), "no walkable spot at the end of the stretch");
			return null;
		}
		return patrol;
	}

	/** The stretch of pavement somebody on patrol walks up and down near a place: at least twenty blocks long, or null. Pure. */
	public static List<double[]> giro(CityRepository.Loaded city, double x, double z) {
		Road road = mainStreetNear(city, x, z, 60);
		if (road == null) {
			return null;
		}
		List<double[]> way = stretch(road.line(), x, z, REACH, road.kind() == RoadKind.PEDESTRIAN || road.kind() == RoadKind.LIVING_STREET ? 1.0 : road.widthDm() / 20.0 + 1.3);
		return way.size() < 2 || pathLength(way) < 20 ? null : way;
	}

	/** The nearest named main street (where a patrol is seen) within {@code radius} blocks, or null. */
	static Road mainStreetNear(CityRepository.Loaded city, double px, double pz, int radius) {
		int x = (int) Math.floor(px), z = (int) Math.floor(pz);
		Road best = null;
		double bestD = (double) radius * radius;
		for (int ri : city.index().roads(x - radius, z - radius, x + radius, z + radius)) {
			Road r = city.data().roads().get(ri);
			RoadKind k = r.kind();
			boolean main = k == RoadKind.PRIMARY || k == RoadKind.SECONDARY || k == RoadKind.TERTIARY || k == RoadKind.RESIDENTIAL
					|| k == RoadKind.PEDESTRIAN || k == RoadKind.LIVING_STREET;
			if (!main || r.name() < 0 || r.line().size() < 2 || r.layer() != 0) {
				continue;
			}
			double d = nearest(r.line(), px, pz)[0];
			if (d < bestD) {
				bestD = d;
				best = r;
			}
		}
		return best;
	}

	/**
	 * The stretch of a street within {@code reach} blocks (along the street) of the point nearest to (px, pz), as
	 * block coordinates shifted {@code side} blocks to one side of the street's axis (onto the sidewalk).
	 */
	static List<double[]> stretch(Polyline2 line, double px, double pz, double reach, double side) {
		int n = line.size();
		double[] cum = new double[n];
		for (int i = 1; i < n; i++) {
			cum[i] = cum[i - 1] + Math.hypot((line.x(i) - line.x(i - 1)) / 10.0, (line.z(i) - line.z(i - 1)) / 10.0);
		}
		double at = nearest(line, px, pz)[1];
		double from = Math.max(0, at - reach), to = Math.min(cum[n - 1], at + reach);
		List<double[]> out = new ArrayList<>();
		out.add(pointAt(line, cum, from, side));
		for (int i = 1; i < n - 1; i++) {
			if (cum[i] > from + 0.5 && cum[i] < to - 0.5) {
				out.add(pointAt(line, cum, cum[i], side));
			}
		}
		out.add(pointAt(line, cum, to, side));
		return out;
	}

	/** {squared distance from (px, pz) to the polyline, distance along the polyline of the nearest point}, in blocks. */
	static double[] nearest(Polyline2 line, double px, double pz) {
		double best = Double.MAX_VALUE, at = 0, walked = 0;
		for (int i = 1; i < line.size(); i++) {
			double ax = line.x(i - 1) / 10.0, az = line.z(i - 1) / 10.0, bx = line.x(i) / 10.0, bz = line.z(i) / 10.0;
			double dx = bx - ax, dz = bz - az, len2 = dx * dx + dz * dz, len = Math.sqrt(len2);
			double t = len2 == 0 ? 0 : Math.clamp(((px - ax) * dx + (pz - az) * dz) / len2, 0.0, 1.0);
			double qx = ax + t * dx, qz = az + t * dz;
			double d = (qx - px) * (qx - px) + (qz - pz) * (qz - pz);
			if (d < best) {
				best = d;
				at = walked + t * len;
			}
			walked += len;
		}
		return new double[]{best, at};
	}

	private static double[] pointAt(Polyline2 line, double[] cum, double s, double side) {
		int n = line.size();
		for (int i = 1; i < n; i++) {
			if (s <= cum[i] || i == n - 1) {
				double ax = line.x(i - 1) / 10.0, az = line.z(i - 1) / 10.0, bx = line.x(i) / 10.0, bz = line.z(i) / 10.0;
				double seg = cum[i] - cum[i - 1];
				double t = seg < 1e-9 ? 0 : Math.clamp((s - cum[i - 1]) / seg, 0.0, 1.0);
				double len = Math.max(1e-9, Math.hypot(bx - ax, bz - az));
				double nx = -(bz - az) / len, nz = (bx - ax) / len;
				return new double[]{ax + (bx - ax) * t + nx * side, az + (bz - az) * t + nz * side};
			}
		}
		return new double[]{line.x(0) / 10.0, line.z(0) / 10.0};
	}

	static double pathLength(List<double[]> path) {
		double total = 0;
		for (int i = 1; i < path.size(); i++) {
			total += Math.hypot(path.get(i)[0] - path.get(i - 1)[0], path.get(i)[1] - path.get(i - 1)[1]);
		}
		return total;
	}

	private static void release(Patrol patrol, boolean chase) {
		for (UUID id : new UUID[]{patrol.leader, patrol.partner}) {
			CittadinoEntity e = ResidentsFeature.director().entityOf(id);
			if (e != null && !chase) {
				e.stopFollowing();
				e.pinnedUntil = Long.MIN_VALUE;
			}
		}
	}

	static void forget(UUID player) {
		Patrol p = PATROLS.remove(player);
		NEXT_TRY.remove(player);
		LAST_FAILURE.remove(player);
		if (p != null) {
			release(p, false);
		}
	}
}
