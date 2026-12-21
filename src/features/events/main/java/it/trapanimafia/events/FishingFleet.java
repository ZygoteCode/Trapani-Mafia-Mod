package it.trapanimafia.events;

import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.RoutinePlanner;
import it.trapanimafia.world.geo.TrapaniGrid;
import it.trapanimafia.world.live.Marineria;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The fishing fleet (docs/studi/TRAPANI.md, idea 8): at dawn, between 4:00 and 9:30, up to five boats moored near the
 * players leave their berth with a fisherman of the census on board, rowing out towards the open sea along a line of
 * clear water; they fish there and from 7:30 they come back to the same berth. When they stay in port {@link Marineria} says it.
 */
public final class FishingFleet {
	static final int BOATS = 5;
	static final double SPEED = 0.2;
	static final String TAG = "trapani_fleet";
	private static final FishingFleet INSTANCE = new FishingFleet();

	/** A boat out at sea: where it was moored, where it fishes, who rows it. */
	private record Trip(UUID boat, Vec3 berth, float berthYaw, Vec3 offshore, UUID fisher) {
	}

	private final Map<UUID, Trip> trips = new HashMap<>();
	private long departedDay = Long.MIN_VALUE;

	private FishingFleet() {
	}

	public static FishingFleet get() {
		return INSTANCE;
	}

	/** Boats out at sea now. */
	public int sailing() {
		return trips.size();
	}

	public List<UUID> boats() {
		return List.copyOf(trips.keySet());
	}

	/** The berth of a boat out at sea, or null. */
	public Vec3 berthOf(UUID boat) {
		Trip t = trips.get(boat);
		return t == null ? null : t.berth();
	}

	public void tick(ServerLevel city) {
		if (city.getGameTime() % 2 != 0) {
			return;
		}
		long clock = city.getOverworldClockTime();
		long day = RoutinePlanner.day(clock);
		double hour = RoutinePlanner.hour(clock);
		if (city.getGameTime() % 100 == 30 && departedDay != day && hour >= 4 && hour < 9.5 && Marineria.out(day)) {
			if (depart(city) > 0) {
				departedDay = day;
			}
		}
		if (trips.isEmpty()) {
			return;
		}
		boolean back = hour >= 7.5 || hour < 3.5;
		for (Trip t : List.copyOf(trips.values())) {
			Entity e = city.getEntity(t.boat());
			if (!(e instanceof AbstractBoat boat) || boat.isRemoved()) {
				release(city, t);
				trips.remove(t.boat());
				continue;
			}
			if (hour >= 10.5 && hour < 20) {
				moor(city, boat, t); // late: whatever happened, the boat is back at its berth
				continue;
			}
			Vec3 goal = back ? t.berth() : t.offshore();
			Vec3 pos = boat.position();
			double dx = goal.x - pos.x, dz = goal.z - pos.z, dist = Math.sqrt(dx * dx + dz * dz);
			if (back && dist < 1.2) {
				moor(city, boat, t);
				continue;
			}
			if (dist < 1.5) {
				// fishing: the boat rests on the water, the oars still
				boat.setDeltaMovement(boat.getDeltaMovement().multiply(0.5, 1, 0.5));
				boat.setPaddleState(false, false);
				continue;
			}
			double speed = Math.min(SPEED, 0.04 + dist * 0.05);
			boat.setDeltaMovement(dx / dist * speed, boat.getDeltaMovement().y, dz / dist * speed);
			float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
			boat.setYRot(yaw);
			boat.setPaddleState(true, true);
		}
	}

	/** Sends out up to {@link #BOATS} moored boats near the players. @return how many left */
	public int depart(ServerLevel city) {
		List<AbstractBoat> moored = new ArrayList<>();
		Set<UUID> seen = new HashSet<>();
		for (ServerPlayer p : city.players()) {
			for (AbstractBoat b : city.getEntitiesOfClass(AbstractBoat.class, p.getBoundingBox().inflate(120),
					b -> it.trapanimafia.world.gen.HarbourWorks.trapani(b.getBlockX(), b.getBlockZ()) && b.getPassengers().isEmpty() && !b.entityTags().contains(TAG) && !trips.containsKey(b.getUUID()))) {
				if (seen.add(b.getUUID())) {
					moored.add(b);
				}
			}
		}
		int sent = 0;
		for (AbstractBoat b : moored) {
			if (trips.size() >= BOATS) {
				break;
			}
			Vec3 offshore = offshore(city, b.position());
			if (offshore == null) {
				continue;
			}
			UUID fisher = seatFisherman(city, b);
			b.addTag(TAG);
			trips.put(b.getUUID(), new Trip(b.getUUID(), b.position(), b.getYRot(), offshore, fisher));
			sent++;
		}
		return sent;
	}

	/** The farthest point (between 30 and 70 blocks) reachable in a straight line over open water from {@code from}. */
	static Vec3 offshore(ServerLevel city, Vec3 from) {
		Vec3 best = null;
		int bestRun = 29;
		for (int k = 0; k < 16; k++) {
			double a = Math.toRadians(k * 22.5);
			double ux = -Math.sin(a), uz = Math.cos(a);
			int run = 0;
			for (int s = 2; s <= 70; s++) {
				BlockPos at = BlockPos.containing(from.x + ux * s, TrapaniGrid.SEA_SURFACE_Y, from.z + uz * s);
				if (city.getChunkSource().getChunkNow(at.getX() >> 4, at.getZ() >> 4) == null || !city.getBlockState(at).is(Blocks.WATER)
						|| !city.getBlockState(at.above()).isAir()) {
					break;
				}
				run = s;
			}
			if (run > bestRun) {
				bestRun = run;
				best = new Vec3(from.x + ux * run * 0.85, from.y, from.z + uz * run * 0.85);
			}
		}
		return best;
	}

	/** A fisherman of the census who is not around yet sits in the boat. */
	private static UUID seatFisherman(ServerLevel city, AbstractBoat boat) {
		if (ResidentsFeature.census() == null) {
			return null;
		}
		for (Resident r : ResidentsFeature.census().residents()) {
			if (!r.alive || r.profession() != Profession.PESCATORE || ResidentsFeature.director().entityOf(r.id()) != null) {
				continue;
			}
			CittadinoEntity e = ResidentsFeature.director().materializeAt(city, r, boat.blockPosition(), 9000);
			if (e != null) {
				e.lastConversationTick = city.getGameTime() + 9000;
				if (e.startRiding(boat, true, true)) {
					return r.id();
				}
			}
			return null;
		}
		return null;
	}

	private void moor(ServerLevel city, AbstractBoat boat, Trip t) {
		release(city, t);
		boat.ejectPassengers();
		boat.setDeltaMovement(Vec3.ZERO);
		boat.snapTo(t.berth().x, t.berth().y, t.berth().z, t.berthYaw(), 0f);
		boat.setPaddleState(false, false);
		boat.removeTag(TAG);
		trips.remove(t.boat());
	}

	private static void release(ServerLevel city, Trip t) {
		if (t.fisher() == null) {
			return;
		}
		CittadinoEntity e = ResidentsFeature.director().entityOf(t.fisher());
		if (e != null) {
			e.stopRiding();
			e.pinnedUntil = Long.MIN_VALUE;
			e.lastConversationTick = Long.MIN_VALUE;
		}
	}

	/** Every boat out at sea back at its berth at once (admin command, autotest). */
	public void returnAll(ServerLevel city) {
		for (Trip t : List.copyOf(trips.values())) {
			if (city.getEntity(t.boat()) instanceof AbstractBoat boat) {
				moor(city, boat, t);
			} else {
				release(city, t);
				trips.remove(t.boat());
			}
		}
	}

	/** True when the boat has a fisherman on board. */
	public boolean manned(ServerLevel city, UUID boat) {
		return city.getEntity(boat) instanceof AbstractBoat b && !b.getPassengers().isEmpty();
	}
}
