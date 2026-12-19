package it.trapanimafia.vehicles;

import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.world.TrapaniWorld;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Pedestrians who step aside (phase 16 [NC-68]): in front of a player who drives, the people on the street step to the side instead of being run into,
 * and now and then they say what they think of it. The faster the vehicle, the earlier they move.
 */
final class Scansati {
	static final double MOVING = 0.08, AHEAD = 4, SIDE = 0.32;
	static final int LINES = 4;

	private Scansati() {
	}

	static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 4 == 1) {
				tick(server);
			}
		});
	}

	/** Which side a pedestrian goes to: away from the line of the vehicle. @return +1 to the right of the vehicle, -1 to the left */
	static int side(double dirX, double dirZ, double relX, double relZ) {
		return dirX * relZ - dirZ * relX >= 0 ? 1 : -1;
	}

	private static void tick(MinecraftServer server) {
		ServerLevel city = TrapaniWorld.level(server);
		if (city == null) {
			return;
		}
		for (ServerPlayer p : city.players()) {
			if (!(p.getVehicle() instanceof VehicleEntity v)) {
				continue;
			}
			Vec3 motion = v.getDeltaMovement();
			double speed = Math.hypot(motion.x, motion.z);
			if (speed < MOVING) {
				continue;
			}
			double dx = motion.x / speed, dz = motion.z / speed, reach = AHEAD + speed * 12;
			Vec3 front = v.position().add(dx * reach / 2, 0, dz * reach / 2);
			AABB box = new AABB(front.x - reach / 2, v.getY() - 1, front.z - reach / 2, front.x + reach / 2, v.getY() + 2.5, front.z + reach / 2);
			for (CittadinoEntity e : city.getEntitiesOfClass(CittadinoEntity.class, box, x -> !x.isPassenger())) {
				double rx = e.getX() - v.getX(), rz = e.getZ() - v.getZ();
				double along = rx * dx + rz * dz, across = Math.abs(rx * dz - rz * dx);
				if (along <= 0 || across > 1.8) {
					continue;
				}
				int s = side(dx, dz, rx, rz);
				// to the side of the vehicle: perpendicular to its way
				e.setDeltaMovement(e.getDeltaMovement().add(-dz * s * SIDE, 0.05, dx * s * SIDE));
				e.needsSync = true;
				if (city.getRandom().nextInt(12) == 0) {
					String key = "trapani_mafia.scansati." + city.getRandom().nextInt(LINES);
					String it = ModLang.text("it_it", key), en = ModLang.text("en_us", key), scn = ModLang.text("scn_it", key);
					String main = switch (TrapaniConfig.get().dialogue.language) {
						case "it" -> it;
						case "en" -> en;
						default -> scn;
					};
					e.say(main, it, en, 50);
				}
			}
		}
	}
}
