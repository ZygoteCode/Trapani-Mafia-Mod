package it.trapanimafia.forze.client;

import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.world.client.cielo.AereiRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/** The panes that rattle when a jet passes and one is indoors (phase 28 [FA-37]): the nearest wall says from where. */
final class Vetri {
	private static final SoundEvent TREMANO = SoundEvent.createVariableRangeEvent(TrapaniIds.id("vetri_tremano"));
	private static final double VICINO = 6_200;

	private Vetri() {
	}

	static void register() {
		AereiRenderer.passa = (ear, far) -> {
			Minecraft mc = Minecraft.getInstance();
			if (mc.level == null || far > VICINO || mc.level.canSeeSky(BlockPos.containing(ear).above())) {
				return;
			}
			double turn = (ear.x * 13 + ear.z * 7) % 6.28;
			Vec3 from = ear.add(Math.cos(turn) * 3, 1.4, Math.sin(turn) * 3);
			mc.level.playLocalSound(from.x, from.y, from.z, TREMANO, SoundSource.AMBIENT, (float) Math.clamp(0.9 * (1 - far / VICINO), 0.08, 0.8), 1f, false);
		};
	}
}
