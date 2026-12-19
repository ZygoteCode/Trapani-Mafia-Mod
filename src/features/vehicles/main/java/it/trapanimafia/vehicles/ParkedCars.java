package it.trapanimafia.vehicles;

import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.geo.TrapaniGrid;
import it.trapanimafia.world.live.RoadWorks;
import it.trapanimafia.world.signals.Parcheggi;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Cars parked along the kerbs and in the car parks near the players. The spots and which of them are taken come from
 * {@link ParkingSpots} (deterministic), so the same cars are in the same places when a player comes back; the
 * entities exist only near players and are never saved.
 */
public final class ParkedCars {
	private static final ParkedCars INSTANCE = new ParkedCars();
	static final int RADIUS = 72;
	private static final int DESPAWN = 104;
	private static final int MAX_TOTAL = 160;
	private static final int SPAWNS_PER_PASS = 12;

	private final Map<Long, VehicleEntity> cars = new HashMap<>();
	private final Map<Integer, List<ParkingSpots.Spot>> spotsByRoad = new HashMap<>(), spotsByLot = new HashMap<>();
	/** Spots found blocked (a lamp post, a tree, a junction) in the current session. */
	private final Set<Long> blocked = new HashSet<>();

	private ParkedCars() {
	}

	public static ParkedCars get() {
		return INSTANCE;
	}

	public int count() {
		return cars.size();
	}

	public void clear() {
		for (VehicleEntity e : cars.values()) {
			e.discard();
		}
		cars.clear();
		blocked.clear();
	}

	/** Every two seconds. */
	public void tick(ServerLevel city) {
		TrapaniConfig.Vehicles cfg = TrapaniConfig.get().vehicles;
		long day = it.trapanimafia.core.CityCalendar.day(city.getOverworldClockTime());
		double hour = it.trapanimafia.core.CityCalendar.hour(city.getOverworldClockTime());
		CityRepository.Loaded loaded = CityRepository.get();
		List<ServerPlayer> players = city.players();
		Iterator<Map.Entry<Long, VehicleEntity>> it = cars.entrySet().iterator();
		while (it.hasNext()) {
			Map.Entry<Long, VehicleEntity> entry = it.next();
			VehicleEntity e = entry.getValue();
			if (e.isRemoved() || !cfg.parkedCars || loaded != null && ParkingSpots.cleared(loaded.data(), entry.getKey(), day, hour) || RoadWorks.covers(day, e.getX(), e.getZ()) || nearestSq(players, e.getX(), e.getZ()) > (double) DESPAWN * DESPAWN) {
				e.discard();
				it.remove();
			}
		}
		if (!cfg.parkedCars) {
			return;
		}
		if (loaded == null) {
			return;
		}
		int spawned = 0;
		for (ServerPlayer p : players) {
			if (spawned >= SPAWNS_PER_PASS || cars.size() >= MAX_TOTAL) {
				break;
			}
			double px = p.getX(), pz = p.getZ();
			List<ParkingSpots.Spot> near = new ArrayList<>();
			int x = p.getBlockX(), z = p.getBlockZ();
			for (int ri : loaded.index().roads(x - RADIUS, z - RADIUS, x + RADIUS, z + RADIUS)) {
				Road r = loaded.data().roads().get(ri);
				if (!ParkingSpots.parkable(r)) {
					continue;
				}
				List<ParkingSpots.Spot> spots = spotsByRoad.computeIfAbsent(ri, k -> ParkingSpots.of(loaded.data(), k));
				for (ParkingSpots.Spot s : spots) {
					double dx = s.x() - px, dz = s.z() - pz;
					if (dx * dx + dz * dz < (double) RADIUS * RADIUS && ParkingSpots.occupied(s.key()) && !RoadWorks.covers(day, s.x(), s.z())) {
						near.add(s);
					}
				}
			}
			for (Parcheggi.Lot lot : Parcheggi.in(loaded.data(), loaded.index(), x - RADIUS, z - RADIUS, x + RADIUS, z + RADIUS)) {
				for (ParkingSpots.Spot s : spotsByLot.computeIfAbsent(lot.area(), k -> ParkingSpots.of(lot))) {
					double dx = s.x() - px, dz = s.z() - pz;
					if (dx * dx + dz * dz < (double) RADIUS * RADIUS && ParkingSpots.occupied(s.key()) && !ParkingSpots.cleared(loaded.data(), s.key(), day, hour)) {
						near.add(s);
					}
				}
			}
			near.sort(Comparator.comparingDouble(s -> (s.x() - px) * (s.x() - px) + (s.z() - pz) * (s.z() - pz)));
			int around = 0;
			for (ParkingSpots.Spot s : near) {
				if (around >= cfg.parkedCarsPerPlayer || spawned >= SPAWNS_PER_PASS || cars.size() >= MAX_TOTAL) {
					break;
				}
				if (cars.containsKey(s.key())) {
					around++;
					continue;
				}
				if (blocked.contains(s.key())) {
					continue;
				}
				int bx = (int) Math.floor(s.x()), bz = (int) Math.floor(s.z());
				if (city.getChunkSource().getChunkNow(bx >> 4, bz >> 4) == null) {
					continue;
				}
				int ri = (int) (s.key() >>> 20);
				if (!ParkingSpots.lot(s.key()) && !ParkingSpots.clear(s, loaded.data(), loaded.index(), ri) || !roomFor(city, s)) {
					blocked.add(s.key());
					continue;
				}
				VehicleEntity e = spawn(city, s);
				if (e != null) {
					cars.put(s.key(), e);
					spawned++;
					around++;
				}
			}
		}
	}

	private static VehicleEntity spawn(ServerLevel city, ParkingSpots.Spot s) {
		VehicleEntity e = VehiclesFeature.type(ParkingSpots.kindFor(s.key())).create(city, EntitySpawnReason.EVENT);
		if (e == null) {
			return null;
		}
		e.setParked(true);
		e.setColor(ParkingSpots.colorFor(s.key()));
		e.snapTo(s.x(), it.trapanimafia.world.CityTerrain.surfaceY(e.level(), s.x(), s.z()), s.z(), s.yaw(), 0f);
		e.setYBodyRot(s.yaw());
		e.setYHeadRot(s.yaw());
		return city.addFreshEntity(e) ? e : null;
	}

	/** Free air for the whole car (no lamp post, bench, tree or wall) on solid ground. */
	private static boolean roomFor(ServerLevel city, ParkingSpots.Spot s) {
		double rad = Math.toRadians(s.yaw());
		double fx = -Math.sin(rad), fz = Math.cos(rad);
		for (double along : new double[]{-1.5, 0, 1.5}) {
			for (double side : new double[]{-0.6, 0.6}) {
				int x = (int) Math.floor(s.x() + fx * along - fz * side);
				int z = (int) Math.floor(s.z() + fz * along + fx * side);
				int street = it.trapanimafia.world.CityTerrain.streetY(x, z);
				BlockState ground = city.getBlockState(new BlockPos(x, street, z));
				if (ground.isAir() || !ground.getFluidState().isEmpty()) {
					return false;
				}
				for (int dy = 1; dy <= 2; dy++) {
					BlockState b = city.getBlockState(new BlockPos(x, street + dy, z));
					boolean step = dy == 1 && b.getBlock() instanceof net.minecraft.world.level.block.SlabBlock
							&& b.getValue(net.minecraft.world.level.block.SlabBlock.TYPE) == net.minecraft.world.level.block.state.properties.SlabType.BOTTOM || dy == 1 && it.trapanimafia.world.StradaBlock.slope(b);
					if (!b.isAir() && !b.canBeReplaced() && !step) { // the half slab of a step, or a slope: the car rests on it
						return false;
					}
				}
			}
		}
		return true;
	}

	private static double nearestSq(List<ServerPlayer> players, double x, double z) {
		double best = Double.MAX_VALUE;
		for (ServerPlayer p : players) {
			double dx = p.getX() - x, dz = p.getZ() - z;
			best = Math.min(best, dx * dx + dz * dz);
		}
		return best;
	}
}
