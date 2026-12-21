package it.trapanimafia.provincia;

import it.trapanimafia.arredi.ArrediInterni;
import it.trapanimafia.core.TrapaniSounds;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.world.TrapaniWorld;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;

import java.util.HashSet;
import java.util.Set;

/** Whoever goes through a street under water is seen and heard (phase 20 [PV-5]): the wheels open a wave, the feet splash. */
final class Guadi {
	private static final SoundEvent RUOTE = TrapaniSounds.register("ruote_acqua");
	private static final double NEAR = 40;

	private Guadi() {
	}

	static void register() {
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL && level.getGameTime() % 4 == 2) {
				tick(level);
			}
		});
	}

	private static void tick(ServerLevel city) {
		Block water = ArrediInterni.all().get("acqua_alta");
		Set<Entity> seen = new HashSet<>();
		for (ServerPlayer p : city.players()) {
			if (Allagamenti.oggi(p.getX(), p.getZ(), Allagamenti.oggi(city)) == null && ChiusureInStrada.posti().stream().noneMatch(q -> Math.hypot(q.x() - p.getX(), q.z() - p.getZ()) < NEAR)) {
				continue; // a dry street: nothing to look for
			}
			for (Entity e : city.getEntities((Entity) null, p.getBoundingBox().inflate(NEAR, 8, NEAR), e -> !e.isPassenger())) {
				double pace = Math.hypot(e.getX() - e.xOld, e.getZ() - e.zOld);
				if (pace < 0.04 || !seen.add(e) || !city.getBlockState(e.blockPosition()).is(water) && !city.getBlockState(e.blockPosition().above()).is(water)) {
					continue;
				}
				boolean wheels = e instanceof VehicleEntity;
				double wide = e.getBbWidth() / 2;
				city.sendParticles(ParticleTypes.SPLASH, e.getX(), e.getY() + 0.25, e.getZ(), wheels ? (int) (14 + pace * 60) : 5, wide, 0.05, wide, wheels ? 0.25 : 0.05);
				if (wheels && city.getGameTime() % 16 == 2) {
					city.playSound(null, e.blockPosition(), RUOTE, SoundSource.NEUTRAL, (float) Math.min(1, 0.4 + pace), 0.9f + city.getRandom().nextFloat() * 0.2f);
				}
			}
		}
	}
}
