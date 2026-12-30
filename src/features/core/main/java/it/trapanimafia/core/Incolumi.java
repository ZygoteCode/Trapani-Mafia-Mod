package it.trapanimafia.core;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;

/**
 * Nobody of the town dies of the town itself (phase 33, seen in the game on 30 December 2026: two citizens gone without breath in a wall that had been put up where they
 * stood). The people and the animals of the mod take no harm from walls, crowds, water, falls, cold or thorns; whoever finds themself in a wall steps out of it. What
 * somebody does to them is another matter, and is decided elsewhere.
 */
public final class Incolumi {
	/** How far one looks for a free place, in blocks. */
	private static final int PASSI = 5;

	private Incolumi() {
	}

	static void register() {
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((who, source, amount) -> {
			if (!nostro(who) || !dellaCitta(source)) {
				return true;
			}
			if (source.is(DamageTypes.IN_WALL) && who.tickCount % 10 == 0 && !who.isPassenger() && who.level() instanceof ServerLevel level) {
				esce(level, who);
			}
			return false;
		});
	}

	private static boolean nostro(LivingEntity who) {
		return TrapaniIds.id("x").getNamespace().equals(BuiltInRegistries.ENTITY_TYPE.getKey(who.getType()).getNamespace());
	}

	/** Harm nobody has done: no hand behind it, and no command. */
	private static boolean dellaCitta(DamageSource source) {
		return source.getEntity() == null && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
	}

	/** To the nearest place with room for them, first on their own level. */
	private static void esce(ServerLevel level, LivingEntity who) {
		BlockPos from = who.blockPosition();
		for (int r = 1; r <= PASSI; r++) {
			for (int dy : new int[] {0, 1, -1, 2, -2, 3, -3}) {
				for (int dx = -r; dx <= r; dx++) {
					for (int dz = -r; dz <= r; dz++) {
						BlockPos to = from.offset(dx, dy, dz);
						if (Math.max(Math.abs(dx), Math.abs(dz)) == r && !level.getBlockState(to.below()).getCollisionShape(level, to.below()).isEmpty()
								&& level.noCollision(who, who.getBoundingBox().move(to.getX() + 0.5 - who.getX(), to.getY() - who.getY(), to.getZ() + 0.5 - who.getZ()))) {
							who.teleportTo(to.getX() + 0.5, to.getY(), to.getZ() + 0.5);
							return;
						}
					}
				}
			}
		}
	}
}
