package it.trapanimafia.forze;

import it.trapanimafia.forze.Porte.Percorso;
import it.trapanimafia.forze.Porte.Porta;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;

import java.util.HashSet;
import java.util.Set;

/**
 * A flight (phase 28 [FA-45, FA-49]): one is already in the air over the sea when it begins, and on the ground again when it ends; between the two, rings to go through, or first the target flown from the ground to be kept before the nose. The
 * seat does not open in the air: whoever asks twice is taken back. Two at a time at the most. Server thread.
 */
final class InVolo extends Lavoro {
	static final String T = "trapani_mafia.forze.volo.";
	static final int INSIEME = 2;
	private static final Set<java.util.UUID> SU = new HashSet<>();
	private static final int PRONTI = 50;

	private final Percorso percorso;
	private CacciaEntity jet;
	private int porta, prese, tenuti;
	private boolean segue;
	private long partito = -1, chiesto = Long.MIN_VALUE / 2;
	private double[] prima;

	InVolo(ServerPlayer who, String course) {
		super(who, (Pilotaggio.X0 + Pilotaggio.X1) / 2, (Pilotaggio.Z0 + Pilotaggio.Z1) / 2, 1e6);
		percorso = Porte.di(course);
		segue = percorso.segue();
		SU.add(who.getUUID());
		dice(who, ChatFormatting.GRAY, "volo." + course);
	}

	static void clear() {
		SU.clear();
	}

	static boolean libero() {
		return SU.size() < INSIEME;
	}

	/** Rings gone through, out of a hundred of what there was to do. */
	@Override
	int punti() {
		int all = percorso.porte().size(), got = prese * 100 / all;
		return percorso.segue() ? (got + Math.min(100, tenuti * 100 / Porte.SEGUE)) / 2 : got;
	}

	private static int voto(int points) {
		return points >= 85 ? 2 : points >= 55 ? 1 : 0;
	}

	/** Up: the piece of sea is asked for, the jet is there, one sits in it. */
	private boolean parte(ServerLevel city, long now) {
		double[] at = segue ? Porte.dietro() : percorso.inizio();
		city.getChunk(Mth.floor(at[0]) >> 4, Mth.floor(at[2]) >> 4);
		jet = ForzeFeature.CACCIA.create(city, EntitySpawnReason.EVENT);
		if (jet == null) {
			return false;
		}
		jet.snapTo(at[0], at[1], at[2], (float) at[3], 0);
		Rientro.segna(chi);
		chi.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0, true, false));
		chi.teleportTo(city, at[0], at[1], at[2], Set.of(), (float) at[3], 0, true);
		city.addFreshEntity(jet);
		jet.resta();
		if (!chi.startRiding(jet, true, true)) {
			return false;
		}
		partito = now;
		prima = at;
		chi.sendSystemMessage(Component.translatable(T + "come").withStyle(ChatFormatting.AQUA));
		return true;
	}

	@Override
	int tick(ServerLevel city, long now) {
		if (jet == null) {
			return parte(city, now) ? -1 : -2;
		}
		if (jet.isRemoved()) {
			return -2;
		}
		jet.resta();
		if (chi.getVehicle() != jet) {
			if (now - chiesto < 80) {
				return -2; // asked twice: back
			}
			chiesto = now;
			chi.sendOverlayMessage(Component.translatable(T + "chiuso").withStyle(ChatFormatting.YELLOW));
			chi.startRiding(jet, true, true);
			return -1;
		}
		double[] here = {jet.getX(), jet.getY(), jet.getZ()};
		long gone = now - partito;
		if (gone < PRONTI) {
			prima = here;
			mostra(now);
			return -1;
		}
		if (gone > percorso.tempo() + PRONTI || porta >= percorso.porte().size()) {
			int points = punti();
			dice(chi, points >= 85 ? ChatFormatting.GREEN : ChatFormatting.WHITE, percorso.segue() ? "volo.fine.segue" : "volo.fine", prese, percorso.porte().size(), tenuti / 20);
			return voto(points);
		}
		if (segue) {
			if (Porte.segue(here, jet.assetto().verso(), Porte.bersaglio(gone))) {
				tenuti++;
				if (tenuti % 40 == 1) {
					city.playSound(null, chi.blockPosition(), SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.PLAYERS, 0.4f, 1.5f);
				}
			}
			if (tenuti >= Porte.SEGUE || gone > percorso.tempo() * 6 / 10) { // enough, or it is time to go down
				segue = false;
				chi.sendSystemMessage(Component.translatable(T + (tenuti >= Porte.SEGUE ? "tenuto" : "scappato"), tenuti / 20).withStyle(ChatFormatting.AQUA));
			}
		} else {
			Porta p = percorso.porte().get(porta);
			if (Porte.passa(p, prima, here)) {
				prese++;
				porta++;
				city.playSound(null, chi.blockPosition(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 0.8f, 1f + prese * 0.05f);
			} else if (Porte.persa(p, here[0], here[2])) {
				porta++;
				city.playSound(null, chi.blockPosition(), SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.PLAYERS, 0.7f, 0.7f);
			}
		}
		prima = here;
		mostra(now);
		return -1;
	}

	private void mostra(long now) {
		if (now % 4 == 0 && ServerPlayNetworking.canSend(chi, Mira.Rotta.TYPE)) {
			ServerPlayNetworking.send(chi, new Mira.Rotta(percorso.id(), porta, prese, segue ? tenuti : -1, partito, (int) Math.max(0, percorso.tempo() + PRONTI - (now - partito))));
		}
	}

	@Override
	void finisce(ServerLevel city) {
		SU.remove(chi.getUUID());
		if (ServerPlayNetworking.canSend(chi, Mira.Rotta.TYPE)) {
			ServerPlayNetworking.send(chi, Mira.Rotta.NIENTE);
		}
		if (jet != null) {
			chi.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0, true, false));
			chi.stopRiding();
			jet.discard();
			Rientro.riporta(chi);
		}
	}
}
