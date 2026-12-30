package it.trapanimafia.vehicles;

import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.world.Arrivo;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.gen.Abitato;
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
	/** How far one has to be not to see a car that is no longer there. */
	private static final double PARTITE = 52;
	private static final int MAX_TOTAL = 160;
	private static final int SPAWNS_PER_PASS = 12;

	/** A spot of a dataset: the city, or a square of the province (phase 20 [PV-38]). */
	private record Key(int set, long spot) {
	}

	private static final class Placed {
		final VehicleEntity entity;
		final it.trapanimafia.world.city.CityData data;

		Placed(VehicleEntity entity, it.trapanimafia.world.city.CityData data) {
			this.entity = entity;
			this.data = data;
		}
	}

	private final Map<Key, Placed> cars = new HashMap<>();
	private final Map<Key, List<ParkingSpots.Spot>> spotsByRoad = new HashMap<>(), spotsByLot = new HashMap<>();
	/** Spots found blocked (a lamp post, a tree, a junction) in the current session. */
	private final Set<Key> blocked = new HashSet<>();

	private ParkedCars() {
	}

	public static ParkedCars get() {
		return INSTANCE;
	}

	public int count() {
		return cars.size();
	}

	public void clear() {
		for (Placed c : cars.values()) {
			c.entity.discard();
		}
		cars.clear();
		blocked.clear();
		spotsByRoad.clear();
		spotsByLot.clear();
	}

	/** Every two seconds. */
	public void tick(ServerLevel city) {
		TrapaniConfig.Vehicles cfg = TrapaniConfig.get().vehicles;
		long day = it.trapanimafia.core.CityCalendar.day(city.getOverworldClockTime());
		double hour = it.trapanimafia.core.CityCalendar.hour(city.getOverworldClockTime());
		List<ServerPlayer> players = city.players();
		Iterator<Map.Entry<Key, Placed>> it = cars.entrySet().iterator();
		while (it.hasNext()) {
			Map.Entry<Key, Placed> entry = it.next();
			VehicleEntity e = entry.getValue().entity;
			if (e.isRemoved() || !cfg.parkedCars || entry.getValue().data.city() && ParkingSpots.cleared(entry.getValue().data, entry.getKey().spot(), day, hour) || RoadWorks.covers(day, e.getX(), e.getZ()) || nearestSq(players, e.getX(), e.getZ()) > (double) DESPAWN * DESPAWN
					|| nearestSq(players, e.getX(), e.getZ()) > PARTITE * PARTITE && !ParkingSpots.occupied(entry.getKey().spot() ^ ParkingSpots.salt(entry.getValue().data), ParkingSpots.share(e.getX(), e.getZ(), day, hour))) {
				e.discard();
				it.remove();
			}
		}
		if (!cfg.parkedCars) {
			return;
		}
		if (spotsByRoad.size() > 4000) { // whoever has travelled far
			spotsByRoad.clear();
			spotsByLot.clear();
		}
		int spawned = 0;
		for (ServerPlayer p : players) {
			if (spawned >= SPAWNS_PER_PASS || cars.size() >= MAX_TOTAL) {
				break;
			}
			double px = p.getX(), pz = p.getZ();
			CityRepository.Loaded loaded = CityRepository.at(p.getBlockX(), p.getBlockZ());
			if (loaded == null) {
				continue; // at sea
			}
			int set = loaded.data().kept().number;
			long salt = ParkingSpots.salt(loaded.data());
			boolean town = loaded.data().city();
			int share = ParkingSpots.share(px, pz, day, hour);
			List<ParkingSpots.Spot> near = new ArrayList<>();
			int x = p.getBlockX(), z = p.getBlockZ();
			for (int ri : loaded.index().roads(x - RADIUS, z - RADIUS, x + RADIUS, z + RADIUS)) {
				Road r = loaded.data().roads().get(ri);
				if (!ParkingSpots.parkable(loaded.data(), r) || !town && !Abitato.of(loaded.data()).hamlet(x, z)) {
					continue; // nobody leaves a car on the edge of a country road
				}
				List<ParkingSpots.Spot> spots = spotsByRoad.computeIfAbsent(new Key(set, ri), k -> ParkingSpots.of(loaded.data(), ri));
				for (ParkingSpots.Spot s : spots) {
					double dx = s.x() - px, dz = s.z() - pz;
					if (dx * dx + dz * dz < (double) RADIUS * RADIUS && ParkingSpots.occupied(s.key() ^ salt, share) && !RoadWorks.covers(day, s.x(), s.z())) {
						near.add(s);
					}
				}
			}
			for (Parcheggi.Lot lot : Parcheggi.pronti(loaded.data(), loaded.index(), x - RADIUS, z - RADIUS, x + RADIUS, z + RADIUS)) {
				for (ParkingSpots.Spot s : spotsByLot.computeIfAbsent(new Key(set, lot.area()), k -> ParkingSpots.of(lot))) {
					double dx = s.x() - px, dz = s.z() - pz;
					if (dx * dx + dz * dz < (double) RADIUS * RADIUS && ParkingSpots.occupied(s.key() ^ salt, share) && !(town && ParkingSpots.cleared(loaded.data(), s.key(), day, hour))) {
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
				Key key = new Key(set, s.key());
				if (cars.containsKey(key)) {
					around++;
					continue;
				}
				if (blocked.contains(key)) {
					continue;
				}
				int bx = (int) Math.floor(s.x()), bz = (int) Math.floor(s.z());
				if (!Arrivo.ce(city, bx - 3, bz - 3, bx + 3, bz + 3)) {
					continue; // a car may stand across two pieces of world: the one that is not there yet is not to be waited for
				}
				int ri = (int) (s.key() >>> 20);
				if (!ParkingSpots.lot(s.key()) && !ParkingSpots.clear(s, loaded.data(), loaded.index(), ri) || !roomFor(city, s)) {
					blocked.add(key);
					continue;
				}
				VehicleEntity e = spawn(city, s, salt);
				if (e != null) {
					cars.put(key, new Placed(e, loaded.data()));
					spawned++;
					around++;
				}
			}
		}
	}

	private static VehicleEntity spawn(ServerLevel city, ParkingSpots.Spot s, long salt) {
		VehicleEntity e = VehiclesFeature.type(ParkingSpots.kindFor(s.key() ^ salt)).create(city, EntitySpawnReason.EVENT);
		if (e == null) {
			return null;
		}
		e.setParked(true);
		e.setColor(ParkingSpots.colorFor(s.key() ^ salt));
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
