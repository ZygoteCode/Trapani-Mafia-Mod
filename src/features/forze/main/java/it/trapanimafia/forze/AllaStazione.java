package it.trapanimafia.forze;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.world.TrapaniWorld;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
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

/**
 * A turn on the station (phase 28 [FA-46]): one gets on, and for a whole round of the model aeroplane keeps it in the ring by looking at it; the tubes come after one's eyes a little late, so one looks ahead of it. Nothing is thrown: it is a
 * matter of patience and of the neck. Also here: when the trailer is there. Server thread.
 */
final class AllaStazione extends Lavoro {
	private static final String S = K + "stazione.";
	private static final double VEDE = 170;
	private static final int PRONTI = 50, MASSIMO = 4_800;
	private static Stazione viva;

	private final boolean ospite;
	private long salito = -1;
	private int contati, tenuti;
	private boolean dentro;

	/** {@code guest}: somebody who has come to see, on the day of the exercise. */
	AllaStazione(ServerPlayer who, boolean guest) {
		super(who, Inseguimento.posto()[0], Inseguimento.posto()[2], 170);
		ospite = guest;
		dice(who, ChatFormatting.GRAY, "stazione");
	}

	static void register() {
		PayloadTypeRegistry.clientboundPlay().register(Mira.Tenuto.TYPE, Mira.Tenuto.CODEC);
	}

	static void clear() {
		viva = null;
	}

	/** Whether somebody may ask for a turn now: the aeroplane is up, and nobody sits there. */
	static boolean libera(long day, double hour) {
		return LineaDiTiro.acceso() && Ventomuto.vola(day, hour) > 0.99 && (viva == null || viva.getPassengers().isEmpty());
	}

	boolean ospite() {
		return ospite;
	}

	/** How much of it one has kept it in the ring, out of a hundred. */
	@Override
	int punti() {
		return contati == 0 ? 0 : tenuti * 100 / contati;
	}

	/** Every second: it is there while there is something to follow, for who is near enough to see it. */
	static void tiene(ServerLevel city, long day, double hour) {
		if (viva != null && viva.isRemoved()) {
			viva = null;
		}
		double[] at = Inseguimento.posto();
		boolean want = LineaDiTiro.acceso() && Ventomuto.cielo(day) != null && hour > Ventomuto.cielo(day).da() - 0.6 && hour < Ventomuto.cielo(day).a() + 0.6 && city.players().stream().anyMatch(p -> Math.hypot(p.getX() - at[0], p.getZ() - at[2]) < VEDE);
		if (!want || city.getChunkSource().getChunkNow((int) Math.floor(at[0]) >> 4, (int) Math.floor(at[2]) >> 4) == null) {
			return;
		}
		if (viva == null) {
			// one that was left by a reload of the square
			List<Stazione> old = city.getEntitiesOfClass(Stazione.class, new AABB(at[0] - 3, at[1] - 3, at[2] - 3, at[0] + 3, at[1] + 4, at[2] + 3));
			viva = old.isEmpty() ? ForzeFeature.STAZIONE.create(city, EntitySpawnReason.EVENT) : old.getFirst();
			if (viva == null) {
				return;
			}
			viva.snapTo(at[0], at[1], at[2], (float) at[3], 0);
			if (old.isEmpty()) {
				city.addFreshEntity(viva);
			}
		}
		viva.tiene();
		if (Ventomuto.vola(day, hour) > 0) { // who flies the aeroplane, with the box of the levers
			InCampo.tiene(city, "operatore", Inseguimento.POSTO_U + 4, Inseguimento.POSTO_V - 1, 0, it.trapanimafia.residents.model.Abito.MIMETICA, it.trapanimafia.personaggi.Accessorio.BERRETTO_MIMETICO, it.trapanimafia.personaggi.Accessorio.RADIOCOMANDO, null, 24, 46);
		}
	}

	/** Somebody touches it. */
	static void tocca(ServerPlayer p, Stazione s) {
		if (InCorso.di(p) instanceof AllaStazione && s.getPassengers().isEmpty()) {
			p.setYRot(s.getYRot() + s.punta().giro());
			p.setXRot(-s.punta().alza());
			p.startRiding(s);
		} else {
			p.sendOverlayMessage(Component.translatable(S + (s.getPassengers().isEmpty() ? "chiedi" : "presa")));
		}
	}

	@Override
	int tick(ServerLevel city, long now) {
		if (viva == null || viva.isRemoved() || lontano() || now - da > MASSIMO) {
			return -2;
		}
		long clock = city.getServer().getLevel(TrapaniWorld.LEVEL) == null ? 0 : city.getServer().overworld().getOverworldClockTime();
		double high = Ventomuto.vola(CityCalendar.day(clock), CityCalendar.hour(clock));
		if (chi.getVehicle() != viva) {
			if (salito >= 0) {
				return finito();
			}
			if (now % 6 == 0) {
				for (int k = 0; k < 5; k++) {
					city.sendParticles(chi, ParticleTypes.HAPPY_VILLAGER, true, false, viva.getX(), viva.getY() + 2.6 + k * 0.5, viva.getZ(), 1, 0.15, 0.05, 0.15, 0);
				}
				chi.sendOverlayMessage(Component.translatable(S + "sali"));
			}
			return high <= 0 ? -2 : -1;
		}
		if (salito < 0) {
			salito = now;
			dice(chi, ChatFormatting.GRAY, "stazione.come");
			city.playSound(null, viva.blockPosition(), SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.PLAYERS, 0.5f, 1.3f);
		}
		if (now - salito < PRONTI) {
			mostra(now, false);
			return -1;
		}
		if (contati >= Aeromodello.giro() || high < 0.9) {
			return finito();
		}
		contati++;
		boolean in = Inseguimento.fuori(viva.punta(), viva.getX(), viva.getY(), viva.getZ(), viva.getYRot(), Aeromodello.dove(clock, high)) < Inseguimento.ANELLO;
		if (in) {
			tenuti++;
			if (!dentro) {
				city.playSound(null, chi.blockPosition(), SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.PLAYERS, 0.35f, 1.6f);
			}
		}
		dentro = in;
		mostra(now, in);
		return -1;
	}

	private int finito() {
		if (contati < Aeromodello.giro() / 3) {
			return -2;
		}
		int percent = punti();
		dice(chi, percent >= Inseguimento.BENE ? ChatFormatting.GREEN : ChatFormatting.WHITE, "stazione.fine", contati / 20, tenuti / 20);
		return Inseguimento.voto(percent);
	}

	private void mostra(long now, boolean in) {
		if (now % 4 == 0 && ServerPlayNetworking.canSend(chi, Mira.Tenuto.TYPE)) {
			ServerPlayNetworking.send(chi, new Mira.Tenuto(punti(), in, Math.max(0, Aeromodello.giro() - contati)));
		}
	}

	@Override
	void finisce(ServerLevel city) {
		if (viva != null && chi.getVehicle() == viva) {
			chi.stopRiding();
		}
		if (ServerPlayNetworking.canSend(chi, Mira.Tenuto.TYPE)) {
			ServerPlayNetworking.send(chi, Mira.Tenuto.NIENTE);
		}
	}
}
