package it.trapanimafia.justice;

import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.PopulationDirector;
import it.trapanimafia.world.geo.TrapaniGrid;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Officers chasing wanted players. Only on-duty Polizia di Stato and Carabinieri residents take part; they walk
 * after the player (no weapons, no violence) and make the arrest after staying next to them for two seconds.
 * Sprinting away and breaking line of sight lets the wanted level fade.
 */
final class Pursuit {
	private static final Map<UUID, List<UUID>> PURSUERS = new HashMap<>();
	private static final Map<UUID, Integer> CONTACT = new HashMap<>();
	private static final Map<UUID, Long> LAST_SEEN = new HashMap<>();

	private Pursuit() {
	}

	static int officersFor(int heat) {
		return heat <= 0 ? 0 : heat <= 2 ? 1 : heat <= 4 ? 2 : 3;
	}

	static void markSeen(ServerPlayer p) {
		LAST_SEEN.put(p.getUUID(), p.level().getGameTime());
	}

	static long lastSeen(ServerPlayer p) {
		return LAST_SEEN.getOrDefault(p.getUUID(), p.level().getGameTime());
	}

	static List<UUID> pursuers(ServerPlayer p) {
		return List.copyOf(PURSUERS.getOrDefault(p.getUUID(), List.of()));
	}

	static boolean busy(UUID resident) {
		for (List<UUID> l : PURSUERS.values()) {
			if (l.contains(resident)) {
				return true;
			}
		}
		return false;
	}

	/**
	 * One second of chase.
	 *
	 * @return the officer making the arrest, or null
	 */
	static Resident tick(ServerLevel city, ServerPlayer p, int heat) {
		PopulationDirector director = ResidentsFeature.director();
		List<UUID> list = PURSUERS.computeIfAbsent(p.getUUID(), k -> new ArrayList<>());
		list.removeIf(id -> director.entityOf(id) == null);
		int wanted = officersFor(heat);
		if (list.size() < wanted) {
			Resident r = pickOfficer(city, p);
			if (r != null) {
				CittadinoEntity e = director.entityOf(r.id());
				if (e == null) {
					e = materializeBehind(city, p, r);
				}
				if (e != null) {
					list.add(r.id());
					Dialogue.say(e, r, p, "police_chase", null);
				}
			}
		}
		long now = city.getGameTime();
		boolean seen = false;
		CittadinoEntity closest = null;
		for (UUID id : list) {
			CittadinoEntity e = director.entityOf(id);
			if (e == null) {
				continue;
			}
			e.follow(p, 1.35, 60);
			e.pinnedUntil = Math.max(e.pinnedUntil, now + 200);
			double d2 = e.distanceToSqr(p);
			if (d2 < 40 * 40 && e.hasLineOfSight(p)) {
				seen = true;
			}
			if (d2 < 2.5 * 2.5 && (closest == null || d2 < closest.distanceToSqr(p))) {
				closest = e;
			}
		}
		if (seen) {
			LAST_SEEN.put(p.getUUID(), now);
		}
		if (closest == null) {
			CONTACT.put(p.getUUID(), 0);
			return null;
		}
		int contact = CONTACT.merge(p.getUUID(), 1, Integer::sum);
		return contact >= 2 ? closest.resident() : null;
	}

	/** Ends the chase: officers go back to their duties. */
	static void release(ServerPlayer p) {
		PopulationDirector director = ResidentsFeature.director();
		List<UUID> list = PURSUERS.remove(p.getUUID());
		CONTACT.remove(p.getUUID());
		if (list == null) {
			return;
		}
		for (UUID id : list) {
			CittadinoEntity e = director.entityOf(id);
			if (e != null) {
				e.stopFollowing();
				e.pinnedUntil = Long.MIN_VALUE;
			}
		}
	}

	static void forget(UUID player) {
		PURSUERS.remove(player);
		CONTACT.remove(player);
		LAST_SEEN.remove(player);
	}

	/** An on-duty patrol officer: one already on the street nearby if possible, else the nearest on duty. */
	private static Resident pickOfficer(ServerLevel city, ServerPlayer p) {
		Census census = ResidentsFeature.census();
		if (census == null) {
			return null;
		}
		PopulationDirector director = ResidentsFeature.director();
		Resident best = null;
		double bestD = Double.MAX_VALUE;
		for (Resident r : census.residents()) {
			if (!r.alive || !r.profession().patrols() || r.activity != Activity.WORK || busy(r.id())) {
				continue;
			}
			CittadinoEntity e = director.entityOf(r.id());
			double d = e != null ? e.distanceTo(p) : 10_000 + Math.hypot(r.targetX - p.getX(), r.targetZ - p.getZ());
			if (d < bestD) {
				bestD = d;
				best = r;
			}
		}
		return best;
	}

	/** Puts the officer on the street ~22 blocks behind the player (or to a side if that is not walkable). */
	private static CittadinoEntity materializeBehind(ServerLevel city, ServerPlayer p, Resident r) {
		Vec3 look = p.getLookAngle();
		Vec3 back = new Vec3(-look.x, 0, -look.z);
		if (back.lengthSqr() < 1e-4) {
			back = new Vec3(0, 0, 1);
		}
		back = back.normalize();
		Vec3[] dirs = {back, new Vec3(back.z, 0, -back.x), new Vec3(-back.z, 0, back.x)};
		for (Vec3 d : dirs) {
			BlockPos at = BlockPos.containing(p.getX() + d.x * 22, it.trapanimafia.world.CityTerrain.streetStandY(p.getX() + d.x * 22, p.getZ() + d.z * 22), p.getZ() + d.z * 22);
			if (city.getChunkSource().getChunkNow(at.getX() >> 4, at.getZ() >> 4) == null) {
				continue;
			}
			CittadinoEntity e = ResidentsFeature.director().materializeAt(city, r, at, 600);
			if (e != null) {
				return e;
			}
		}
		return null;
	}
}
