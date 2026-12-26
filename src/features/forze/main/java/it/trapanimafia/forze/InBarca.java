package it.trapanimafia.forze;

import it.trapanimafia.forze.Porte.Percorso;
import it.trapanimafia.forze.Porte.Porta;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.AABB;

import java.util.List;
import java.util.Set;

/**
 * Out with the grey boat (phase 28 [FA-49]): pairs of buoys to go between, out of the basin and back. Also here: the boat at its mooring on working days. One at a time. Server thread.
 */
final class InBarca extends Lavoro {
	private static final String T = InVolo.T;
	private static final double VEDE = 120;
	private static BattelloEntity battello;
	private static java.util.UUID fuori;

	private final Percorso percorso;
	private int porta, prese;
	private long partito = -1;
	private double[] prima;

	InBarca(ServerPlayer who, String course) {
		super(who, -900, 540, 420);
		percorso = Porte.di(course);
		fuori = who.getUUID();
		dice(who, ChatFormatting.GRAY, "barca." + course);
	}

	static void clear() {
		battello = null;
		fuori = null;
	}

	static boolean libero() {
		return fuori == null;
	}

	/** Every second: it lies at the quay on working days, for who is near enough to see it. */
	static void tiene(ServerLevel city, long day, double hour) {
		if (battello != null && battello.isRemoved()) {
			battello = null;
		}
		double[] at = Porte.ORMEGGIO;
		boolean want = Corsi.acceso() && (fuori != null || Orario.feriale(day) && hour >= Corsi.DALLE - 1 && hour < Corsi.ALLE + 1) && city.players().stream().anyMatch(p -> Math.hypot(p.getX() - at[0], p.getZ() - at[1]) < (fuori != null ? 900 : VEDE));
		if (!want) {
			return;
		}
		if (battello == null) {
			if (city.getChunkSource().getChunkNow((int) Math.floor(at[0]) >> 4, (int) Math.floor(at[1]) >> 4) == null) {
				return;
			}
			List<BattelloEntity> old = city.getEntitiesOfClass(BattelloEntity.class, new AABB(at[0] - 4, 58, at[1] - 4, at[0] + 4, 68, at[1] + 4));
			battello = old.isEmpty() ? ForzeFeature.BATTELLO.create(city, EntitySpawnReason.EVENT) : old.getFirst();
			if (battello == null) {
				return;
			}
			battello.snapTo(at[0], ACQUA, at[1], (float) at[2], 0);
			if (old.isEmpty()) {
				city.addFreshEntity(battello);
			}
		}
		battello.affida(fuori);
		battello.resta();
	}

	/** Where the boat floats: the surface of the sea, less what it draws. */
	private static final double ACQUA = it.trapanimafia.world.geo.TrapaniGrid.SEA_SURFACE_Y + 0.89 - BattelloEntity.PESCAGGIO;

	@Override
	int punti() {
		return prese * 100 / percorso.porte().size();
	}

	@Override
	int tick(ServerLevel city, long now) {
		if (lontano() || now - da > percorso.tempo() + 2_400) {
			return -2;
		}
		if (battello == null || battello.isRemoved()) {
			return partito >= 0 ? -2 : -1;
		}
		battello.affida(chi.getUUID());
		battello.resta();
		if (chi.getVehicle() != battello) {
			if (now % 6 == 0) {
				for (int k = 0; k < 4; k++) {
					city.sendParticles(chi, ParticleTypes.HAPPY_VILLAGER, true, false, battello.getX(), battello.getY() + 1.6 + k * 0.5, battello.getZ(), 1, 0.1, 0.05, 0.1, 0);
				}
				chi.sendOverlayMessage(Component.translatable(T + "sali"));
			}
			return partito >= 0 && now - partito > percorso.tempo() ? voto() : -1;
		}
		double[] here = {battello.getX(), battello.getY(), battello.getZ()};
		if (partito < 0) {
			partito = now;
			prima = here;
		}
		if (porta >= percorso.porte().size() || now - partito > percorso.tempo()) {
			return voto();
		}
		Porta p = percorso.porte().get(porta);
		if (Porte.passa(p, prima, here)) {
			prese++;
			porta++;
			city.playSound(null, chi.blockPosition(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 0.8f, 1f + prese * 0.03f);
		} else if (Porte.persa(p, here[0], here[2])) {
			porta++;
			city.playSound(null, chi.blockPosition(), SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.PLAYERS, 0.7f, 0.7f);
		}
		prima = here;
		if (now % 4 == 0 && ServerPlayNetworking.canSend(chi, Mira.Rotta.TYPE)) {
			ServerPlayNetworking.send(chi, new Mira.Rotta(percorso.id(), porta, prese, -1, partito, (int) Math.max(0, percorso.tempo() - (now - partito))));
		}
		return -1;
	}

	private int voto() {
		int points = punti();
		dice(chi, points >= 85 ? ChatFormatting.GREEN : ChatFormatting.WHITE, "volo.fine", prese, percorso.porte().size(), 0);
		return points >= 85 ? 2 : points >= 55 ? 1 : 0;
	}

	@Override
	void finisce(ServerLevel city) {
		fuori = null;
		if (ServerPlayNetworking.canSend(chi, Mira.Rotta.TYPE)) {
			ServerPlayNetworking.send(chi, Mira.Rotta.NIENTE);
		}
		boolean aboard = battello != null && chi.getVehicle() == battello;
		if (aboard) {
			chi.stopRiding();
		}
		if (battello != null) {
			battello.discard(); // the mate brings it back: it is at its place again the next second
			battello = null;
		}
		if (aboard || chi.isInWater()) { // and who was aboard, or in the water, on the quay
			chi.teleportTo(city, Corsi.NOSTROMO[0] + 0.5, it.trapanimafia.world.CityTerrain.standY(Corsi.NOSTROMO[0], Corsi.NOSTROMO[1] - 2) + 0.1, Corsi.NOSTROMO[1] - 1.5, Set.of(), 0, 0, true);
		}
	}
}
