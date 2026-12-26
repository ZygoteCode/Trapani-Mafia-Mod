package it.trapanimafia.forze;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/** A swim round five marks off the seafront (phase 28 [FA-49]): in the water and by one's own arms, against a clock that is not in a hurry. Server thread. */
final class Nuoto extends Lavoro {
	/** The marks, from the beach out and back: x, z. */
	static final int[][] BOE = {{290, -362}, {276, -372}, {292, -386}, {312, -382}, {304, -368}};
	/** Where one goes in. */
	static final int[] SPIAGGIA = {300, -350};
	/** From the first mark: how long it takes who swims well, and who gets there; how long one has to come here. */
	static final int BENE = 1_100, BASTA = 2_200;
	private static final int ARRIVO = 9_600;
	private static final double VICINO = 3.4;

	private int fatte;
	private long prima = -1;

	Nuoto(ServerPlayer who) {
		super(who, SPIAGGIA[0], SPIAGGIA[1], 4_000);
		dice(who, ChatFormatting.GRAY, "nuoto");
	}

	@Override
	int punti() {
		return fatte;
	}

	@Override
	int tick(ServerLevel city, long now) {
		if (lontano() || now - da > ARRIVO || prima >= 0 && now - prima > BASTA) {
			return prima >= 0 ? 0 : -2;
		}
		if (fatte >= BOE.length) {
			long took = now - prima;
			dice(chi, took <= BENE ? ChatFormatting.GREEN : ChatFormatting.WHITE, "nuoto.fine", took / 20);
			return took <= BENE ? 2 : 1;
		}
		int[] at = BOE[fatte];
		double off = Math.hypot(chi.getX() - at[0] - 0.5, chi.getZ() - at[1] - 0.5), sea = it.trapanimafia.world.geo.TrapaniGrid.SEA_SURFACE_Y + 0.9;
		if (now % 5 == 0 && off < 120) {
			for (int k = 0; k < 7; k++) {
				city.sendParticles(chi, ParticleTypes.HAPPY_VILLAGER, true, false, at[0] + 0.5, sea + 0.3 + k * 0.5, at[1] + 0.5, 1, 0.12, 0.05, 0.12, 0);
			}
		}
		if (off < VICINO && chi.isInWater() && !chi.isPassenger()) {
			if (fatte == 0) {
				prima = now;
			}
			fatte++;
			city.playSound(null, chi.blockPosition(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 0.8f, 1f + fatte * 0.08f);
			city.sendParticles(ParticleTypes.SPLASH, at[0] + 0.5, sea, at[1] + 0.5, 24, 0.5, 0.1, 0.5, 0.1);
		}
		if (now % 20 == 0) {
			chi.sendOverlayMessage(prima < 0 ? Component.translatable(K + "nuoto.vai", Math.round(off)) : Component.translatable(K + "nuoto.boa", fatte + 1, BOE.length, (now - prima) / 20));
		}
		return -1;
	}
}
