package it.trapanimafia.world.client;

import it.trapanimafia.core.Effetti;
import it.trapanimafia.core.TrapaniConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ParticleTypes;

import java.util.Set;

/** The effects as this player wants them (phase 26 [VF-50]): fewer with {@code accessibility.reduceEffects} of the mod, or with «hide lightning flashes» of the game's accessibility settings. Client only. */
public final class EffettiClient {
	private static final Set<ParticleType<?>> FUOCO = Set.of(ParticleTypes.FLAME, ParticleTypes.SMALL_FLAME, ParticleTypes.LAVA, ParticleTypes.LARGE_SMOKE, ParticleTypes.CAMPFIRE_COSY_SMOKE, ParticleTypes.CAMPFIRE_SIGNAL_SMOKE);
	private static final Effetti CONTO = new Effetti();

	private EffettiClient() {
	}

	/** Whether this player asks for fewer effects. */
	public static boolean pochi() {
		return TrapaniConfig.get().accessibility.reduceEffects || Minecraft.getInstance().options.hideLightningFlash().get();
	}

	/** Whether a particle is drawn: those of a fire are counted, the others always are. */
	public static boolean passa(ParticleOptions what, long tick) {
		return !FUOCO.contains(what.getType()) || CONTO.passa(tick, pochi());
	}
}
