package it.trapanimafia.events.porto;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.events.EventsFeature;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.gen.CityHash;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;

import java.util.HashMap;
import java.util.Map;

/**
 * The lorries of the ro-ro ferry at the port (phase 19 [UL-27]). The ferry of the islands lying at the quay of the port, the «Drepanum» of the harbour,
 * makes the night crossing: in the evening the lorries come along the quay into two lanes before her stern, wait, and go up the ramp into the hold one after
 * the other ({@link TrafficoPorto}); at seven her horn; in the morning, after the arrival, they come down the ramp and drive off along the quay out of the
 * port. All of it only when a player is near: nobody keeps a lorry anywhere.
 */
public final class PortoMerci {
	/** The middle of the stern of the ferry, with its ramp, and the way along the quay away from it (north). */
	static final double STERN_X = -597, STERN_Z = 398, AWAY_X = 0, AWAY_Z = -1;
	static final double NEAR = 160, SPEED = 0.22, COME = 26;
	static final int SHOWN = 6;

	/** A lorry of the evening or of the morning: where it goes, and where it is now. */
	private static final class Camion {
		final CamionEntity entity;
		double x, z;
		final double toX, toZ;
		final boolean board;

		Camion(CamionEntity entity, double x, double z, double toX, double toZ, boolean board) {
			this.entity = entity;
			this.x = x;
			this.z = z;
			this.toX = toX;
			this.toZ = toZ;
			this.board = board;
		}
	}

	/** The lorries about, by their place in the queue of the day (morning ones from 100). */
	private static final Map<Integer, Camion> LORRIES = new HashMap<>();
	private static long day = -1;
	private static final java.util.Set<Integer> DONE = new java.util.HashSet<>();
	private static boolean horn;

	private PortoMerci() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(PortoMerci::tick);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			LORRIES.clear();
			DONE.clear();
		});
	}

	private static void tick(MinecraftServer server) {
		ServerLevel city = TrapaniWorld.level(server);
		if (city == null) {
			return;
		}
		long clock = city.getOverworldClockTime(), today = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		if (today != day) {
			day = today;
			DONE.clear();
			horn = false;
		}
		boolean near = city.getNearestPlayer(STERN_X, 64, STERN_Z, NEAR, false) != null;
		if (!near || city.getChunkSource().getChunkNow((int) STERN_X >> 4, (int) STERN_Z >> 4) == null) {
			LORRIES.values().forEach(c -> c.entity.discard());
			LORRIES.clear();
			return;
		}
		int weekday = CityCalendar.weekday(today);
		boolean summer = it.trapanimafia.core.CityCalendar.cycleDay(today) >= 12 && CityCalendar.cycleDay(today) < 20;
		int n = Math.min(SHOWN, TrafficoPorto.lorries(weekday, summer));
		TrafficoPorto.Fase phase = TrafficoPorto.fase(hour);
		if (server.getTickCount() % 10 == 0) {
			for (int k = 0; k < n; k++) {
				double[] slot = TrafficoPorto.slot(k, STERN_X, STERN_Z, AWAY_X, AWAY_Z);
				if ((phase == TrafficoPorto.Fase.CODA || phase == TrafficoPorto.Fase.IMBARCO) && hour >= TrafficoPorto.queues(k, n) && !DONE.contains(k) && !LORRIES.containsKey(k)
						&& hour < TrafficoPorto.boards(k, n)) {
					// into the queue along the quay, from the land end
					spawn(city, k, slot[0] + AWAY_X * COME, slot[1] + AWAY_Z * COME, slot[0], slot[1], false, today);
				}
				Camion c = LORRIES.get(k);
				if (phase == TrafficoPorto.Fase.IMBARCO && c != null && !c.board && hour >= TrafficoPorto.boards(k, n)) {
					// up the ramp into the hold
					LORRIES.put(k, new Camion(c.entity, c.x, c.z, STERN_X + (slot[0] - STERN_X) * 0.2, STERN_Z - AWAY_Z * 12, true));
				}
				int m = 100 + k;
				if (phase == TrafficoPorto.Fase.SBARCO && hour >= TrafficoPorto.lands(k, n) && !DONE.contains(m) && !LORRIES.containsKey(m)) {
					// down the ramp and off along the quay
					spawn(city, m, STERN_X + (slot[0] - STERN_X) * 0.2, STERN_Z - AWAY_Z * 8, slot[0], slot[1] + AWAY_Z * (COME + 20), true, today);
				}
			}
			if (!horn && hour >= TrafficoPorto.DEPARTS && hour < TrafficoPorto.DEPARTS + 0.2) {
				horn = true;
				city.playSound(null, BlockPos.containing(STERN_X, 70, STERN_Z + 40), EventsFeature.SIRENA, SoundSource.AMBIENT, 6f, 0.8f);
			}
		}
		for (Map.Entry<Integer, Camion> e : new HashMap<>(LORRIES).entrySet()) {
			Camion c = e.getValue();
			double dx = c.toX - c.x, dz = c.toZ - c.z, d = Math.hypot(dx, dz);
			if (d > SPEED) {
				c.x += dx / d * SPEED;
				c.z += dz / d * SPEED;
			} else {
				c.x = c.toX;
				c.z = c.toZ;
				if (c.board || e.getKey() >= 100) {
					c.entity.discard();
					LORRIES.remove(e.getKey());
					DONE.add(e.getKey());
					continue;
				}
			}
			float yaw = d > SPEED ? (float) Math.toDegrees(Math.atan2(-dx, dz)) : c.entity.getYRot();
			c.entity.keep(c.x, CityTerrain.surfaceY(city, c.x, c.z), c.z, yaw);
		}
	}

	private static void spawn(ServerLevel city, int k, double x, double z, double toX, double toZ, boolean leaving, long day) {
		CamionEntity e = EventsFeature.CAMION.create(city, EntitySpawnReason.EVENT);
		if (e == null) {
			return;
		}
		e.firm((int) Math.floorMod(CityHash.mix(day * 31 + k), 3L));
		float yaw = (float) Math.toDegrees(Math.atan2(-(toX - x), toZ - z));
		e.keep(x, CityTerrain.surfaceY(city, x, z), z, yaw);
		if (city.addFreshEntity(e)) {
			LORRIES.put(k, new Camion(e, x, z, toX, toZ, false));
		}
	}
}
