package it.trapanimafia.civic;

import it.trapanimafia.arredi.ArrediInterni;
import it.trapanimafia.arredi.MultiArredoBlock;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.vehicles.SpazzatriceEntity;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.vehicles.VehiclesFeature;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.RoadWalk;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The cleaning of the streets in the game (phase 19 [UL-34]): from six of the evening before, the temporary no-parking signs at the kerb of the street
 * where a player is; at eight in the evening the phone of whoever has left a vehicle in a street swept the morning after; in the hours of the sweeping the
 * vehicles of the players still parked there go to the pound, and the green sweeper goes along the street at walking pace, the brushes turning and the
 * water spraying; then the signs go away.
 */
final class PuliziaStrade {
	/** How far back the sweeper starts, how far it goes, how fast; how near the street a parked vehicle is in the way. */
	static final double BACK = 40, LENGTH = 80, PACE = 0.15, KERB = 6;

	private static final Map<String, List<BlockPos>> SIGNS = new HashMap<>();
	private static final Set<String> SWEPT = new HashSet<>(), CLEARED = new HashSet<>();
	private static final Map<UUID, Long> TOLD = new HashMap<>();
	private static SpazzatriceEntity sweeper;
	private static double[] start, heading;
	private static it.trapanimafia.world.city.CityFeatures.Road road;
	private static double done;

	private PuliziaStrade() {
	}

	static void register() {
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() != it.trapanimafia.world.TrapaniWorld.LEVEL) {
				return;
			}
			if (sweeper != null) {
				drive(level);
			}
			if (level.getGameTime() % 40 == 31) {
				tick(level);
			}
		});
	}

	private static void tick(ServerLevel city) {
		CityRepository.Loaded data = CityRepository.get();
		if (data == null) {
			return;
		}
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		Set<String> standing = new HashSet<>();
		for (ServerPlayer p : city.players()) {
			CityLocator.StreetHit hit = CityLocator.nearestStreet(data, p.getX(), p.getZ(), 10);
			if (hit == null || hit.name() == null || hit.name().isBlank()) {
				continue;
			}
			String street = hit.name(), quarter = Rifiuti.quarter(p.getX(), p.getZ());
			if (Spazzamento.signs(street, quarter, day, hour)) {
				standing.add(street);
				if (!SIGNS.containsKey(street)) {
					SIGNS.put(street, signs(city, data, p));
				}
			}
			if (Spazzamento.sweeping(street, quarter, day, hour)) {
				String key = street + "@" + day;
				if (CLEARED.add(key)) {
					tow(city, data, street);
				}
				if (sweeper == null && !SWEPT.contains(key) && start(city, hit, p)) {
					SWEPT.add(key);
				}
			}
		}
		// the signs of the streets whose cleaning is over go away
		SIGNS.entrySet().removeIf(e -> {
			if (standing.contains(e.getKey())) {
				return false;
			}
			for (BlockPos at : e.getValue()) {
				if (city.getChunkSource().getChunkNow(at.getX() >> 4, at.getZ() >> 4) != null && city.getBlockState(at).getBlock() instanceof MultiArredoBlock m
						&& net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(m).getPath().equals("divieto_pulizia")) {
					city.removeBlock(at.above(), false);
					city.removeBlock(at, false);
				}
			}
			return true;
		});
		if (hour >= 20 && hour < 21) {
			warn(city, data, day);
		}
	}

	/** Two temporary signs at the kerb of the street by a player, some blocks apart, on firm ground under the sky. */
	private static List<BlockPos> signs(ServerLevel city, CityRepository.Loaded data, ServerPlayer p) {
		List<BlockPos> out = new ArrayList<>();
		Block sign = ArrediInterni.all().get("divieto_pulizia");
		if (!(sign instanceof MultiArredoBlock tall)) {
			return out;
		}
		for (int r = 2; r <= 14 && out.size() < 2; r++) {
			for (int dx = -r; dx <= r && out.size() < 2; dx++) {
				for (int dz = -r; dz <= r && out.size() < 2; dz++) {
					if (Math.max(Math.abs(dx), Math.abs(dz)) != r) {
						continue;
					}
					int x = p.getBlockX() + dx, z = p.getBlockZ() + dz;
					CityLocator.StreetHit hit = CityLocator.nearestStreet(data, x + 0.5, z + 0.5, 8);
					if (hit == null || hit.distance() < 3.2 || hit.distance() > 5.5 || out.stream().anyMatch(o -> o.distSqr(new BlockPos(x, o.getY(), z)) < 100)) {
						continue;
					}
					BlockPos cell = new BlockPos(x, CityTerrain.standY(x, z) + 1, z);
					if (!city.getBlockState(cell).isAir() || !city.getBlockState(cell.above()).isAir() || !city.canSeeSky(cell)
							|| !city.getBlockState(cell.below()).isFaceSturdy(city, cell.below(), Direction.UP)) {
						continue;
					}
					Direction facing = Direction.getApproximateNearest(hit.x() - x, 0, hit.z() - z);
					tall.placeWhole(city, cell, facing.getAxis().isHorizontal() ? facing : Direction.NORTH, Block.UPDATE_ALL);
					out.add(cell);
				}
			}
		}
		return out;
	}

	/** The vehicles of the players left in a street being swept: to the pound. */
	private static void tow(ServerLevel city, CityRepository.Loaded data, String street) {
		for (Entity e : city.getAllEntities()) {
			if (e instanceof VehicleEntity v && v.owner() != null && !v.isVehicle() && !v.isTaxi()) {
				CityLocator.StreetHit hit = CityLocator.nearestStreet(data, v.getX(), v.getZ(), 8);
				if (hit != null && street.equals(hit.name()) && hit.distance() <= KERB) {
					VehiclesFeature.tow(v, street, "trapani_mafia.pulizia.rimossa");
				}
			}
		}
	}

	/** At eight in the evening: who has left a vehicle in a street swept tomorrow morning hears it from the Comune. */
	private static void warn(ServerLevel city, CityRepository.Loaded data, long day) {
		for (Entity e : city.getAllEntities()) {
			if (!(e instanceof VehicleEntity v) || v.owner() == null || v.isVehicle() || TOLD.getOrDefault(v.getUUID(), Long.MIN_VALUE) == day) {
				continue;
			}
			CityLocator.StreetHit hit = CityLocator.nearestStreet(data, v.getX(), v.getZ(), 8);
			ServerPlayer owner = city.getServer().getPlayerList().getPlayer(v.owner());
			if (hit == null || hit.name() == null || hit.distance() > KERB || owner == null || !Spazzamento.day(hit.name(), day + 1)) {
				continue;
			}
			TOLD.put(v.getUUID(), day);
			double[] h = Spazzamento.hours(Rifiuti.quarter(v.getX(), v.getZ()));
			PhoneService.notify(owner, Component.translatable("trapani_mafia.pulizia.mittente"), "comune",
					Component.translatable("trapani_mafia.pulizia.domani", hit.name(), (int) h[0], (int) h[1]));
		}
	}

	/** The sweeper starts along the street of a player, from some blocks behind them. */
	private static boolean start(ServerLevel city, CityLocator.StreetHit hit, ServerPlayer p) {
		double[] park = RoadWalk.park(hit.road(), p.getBlockX(), p.getBlockZ());
		if (park == null) {
			return false;
		}
		double[] back = RoadWalk.along(hit.road(), park[0], park[1], -park[3], -park[4], BACK);
		SpazzatriceEntity s = VehiclesFeature.SPAZZATRICE.create(city, EntitySpawnReason.EVENT);
		if (s == null || city.getChunkSource().getChunkNow((int) Math.floor(back[0]) >> 4, (int) Math.floor(back[1]) >> 4) == null) {
			return false;
		}
		road = hit.road();
		start = new double[] {back[0], back[1]};
		heading = new double[] {park[3], park[4]};
		done = 0;
		s.keep(back[0], CityTerrain.streetStandY(back[0], back[1]), back[1], (float) park[2]);
		city.addFreshEntity(s);
		s.open(true);
		sweeper = s;
		return true;
	}

	/** Every tick: the sweeper along the street, the water and the brushes. */
	private static void drive(ServerLevel city) {
		done += PACE;
		if (done > LENGTH || sweeper.isRemoved()) {
			if (!sweeper.isRemoved()) {
				sweeper.discard();
			}
			sweeper = null;
			return;
		}
		double[] at = RoadWalk.along(road, start[0], start[1], heading[0], heading[1], done);
		if (city.getChunkSource().getChunkNow((int) Math.floor(at[0]) >> 4, (int) Math.floor(at[1]) >> 4) == null) {
			return;
		}
		double y = CityTerrain.streetStandY(at[0], at[1]);
		sweeper.keep(at[0], y, at[1], (float) at[2]);
		if (city.getGameTime() % 10 == 0) {
			double fx = at[0] - Math.sin(Math.toRadians(at[2])) * 1.6, fz = at[1] + Math.cos(Math.toRadians(at[2])) * 1.6;
			city.sendParticles(ParticleTypes.SPLASH, fx, y + 0.1, fz, 6, 0.5, 0.02, 0.5, 0.05);
		}
		if (city.getGameTime() % 30 == 0) {
			city.playSound(null, sweeper.blockPosition(), SoundEvents.BRUSH_GENERIC, SoundSource.NEUTRAL, 0.8f, 0.7f);
		}
	}
}
