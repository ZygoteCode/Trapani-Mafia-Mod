package it.trapanimafia.events.client;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.residents.gen.Quartiere;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.util.RandomSource;

/**
 * The confetti of Carnival (phase 11 [19]): in the afternoon and evening of the day, in the old town and in the town of the avenues, little papers of every colour
 * fall about who walks there, as if thrown from the balconies and by the children. Drawn by the client only.
 */
final class Coriandoli {
	private static final int[] COLOURS = {0xE8463C, 0xF2C230, 0x3C8CE8, 0x46B45A, 0xE86AB4, 0xF08A24, 0xFFFFFF};

	private Coriandoli() {
	}

	static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(Coriandoli::tick);
	}

	private static void tick(Minecraft mc) {
		if (mc.level == null || mc.player == null || mc.isPaused() || !mc.level.dimension().identifier().getPath().equals("trapani")
				|| it.trapanimafia.core.TrapaniConfig.get().accessibility.reduceEffects) {
			return;
		}
		long clock = mc.level.getOverworldClockTime();
		double hour = CityCalendar.hour(clock);
		if (CityCalendar.cycleDay(CityCalendar.day(clock)) != CityCalendar.CARNEVALE_DAY || hour < 15 || hour >= 20.5) {
			return;
		}
		Quartiere q = Quartiere.at(mc.player.getX(), mc.player.getZ());
		if (q != Quartiere.CENTRO && q != Quartiere.BORGO && q != Quartiere.SAN_PIETRO) {
			return;
		}
		RandomSource random = mc.level.getRandom();
		for (int k = 0; k < 4; k++) {
			double x = mc.player.getX() + (random.nextDouble() - 0.5) * 16, z = mc.player.getZ() + (random.nextDouble() - 0.5) * 16;
			double y = mc.player.getY() + 2.5 + random.nextDouble() * 4;
			mc.level.addParticle(new DustParticleOptions(COLOURS[random.nextInt(COLOURS.length)], 0.55f + random.nextFloat() * 0.3f), x, y, z,
					(random.nextDouble() - 0.5) * 0.04, -0.03, (random.nextDouble() - 0.5) * 0.04);
		}
	}
}
