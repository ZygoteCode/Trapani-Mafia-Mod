package it.trapanimafia.vehicles;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Way for who comes with the siren (phase 26 [VF-4]): a vehicle of the city that has it on is heard from far; the cars of the traffic that go the same way before it draw to the side and wait until it has
 * passed. It goes through a red light too, but slowly ({@link PathDriver#urgent}). Server thread.
 */
public final class Precedenza {
	/** How long the two notes last before they begin again, in ticks; how far ahead one hears it and stops, how wide, in blocks; how long one waits after it. */
	static final int GIRO = 48, ATTESA = 34;
	static final double AVANTI = 42, LARGO = 5.5;

	private static final List<VehicleEntity> CHI = new CopyOnWriteArrayList<>();
	/** How often a player in the way is told to make room, in ticks; after how many of them, still there, it is no longer by chance; how near and how slow one must be for that. */
	static final int AVVISO = 100, DISPETTO = 200;
	private static final double ADDOSSO = 11;
	/** Since when each player is right in the way of a siren; when they have been told last. */
	private static final java.util.Map<java.util.UUID, Integer> DAVANTI = new java.util.HashMap<>();
	private static final java.util.Map<java.util.UUID, Long> DETTO = new java.util.HashMap<>();
	/** Who would rather not hear the sirens (phase 27 [OS-49]); what comes of a player who will not let an ambulance pass. Set by the health service, that comes later. */
	public static volatile java.util.function.Predicate<net.minecraft.server.level.ServerPlayer> senzaSirene = p -> false;
	public static volatile java.util.function.BiConsumer<net.minecraft.server.level.ServerPlayer, VehicleEntity> ostacola = (p, v) -> {
	};

	private Precedenza() {
	}

	/** Lights and siren of a vehicle: 0 nothing, 1 the lights alone, 2 the siren too. */
	public static void accende(VehicleEntity v, int how) {
		v.setSiren(how);
		if (how == 0) {
			CHI.remove(v);
		} else if (!CHI.contains(v)) {
			CHI.add(v);
		}
	}

	static void clear() {
		CHI.clear();
		DAVANTI.clear();
		DETTO.clear();
	}

	static void tick(ServerLevel city) {
		for (VehicleEntity v : CHI) {
			if (v.isRemoved() || v.siren() == 0) {
				CHI.remove(v);
				continue;
			}
			long now = city.getGameTime();
			if (v.siren() == 2 && now % GIRO == 0) {
				suona(city, v);
			}
			if (v.siren() == 2 && now % 8 == 3 && v.passo() > 0.05) {
				for (VehicleEntity o : city.getEntitiesOfClass(VehicleEntity.class, v.getBoundingBox().inflate(AVANTI, 6, AVANTI), o -> o != v && o.isTraffic() && !o.isParked() && o.siren() == 0)) {
					if (davanti(v.getYRot(), o.getX() - v.getX(), o.getZ() - v.getZ(), o.getYRot())) {
						// they set off again one after the other, not all together
						TrafficDirector.get().fallaPassare(o, now + ATTESA + Math.floorMod(o.getId(), 4) * 9L);
					}
				}
				giocatori(city, v, now);
			}
		}
	}

	/** The two notes, for whoever is near enough and has not asked not to hear them. */
	private static void suona(ServerLevel city, VehicleEntity v) {
		var sound = net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.wrapAsHolder(v.kind().sanitario() ? VehiclesFeature.SIRENA_AMBULANZA : VehiclesFeature.SIRENA_POMPIERI);
		for (net.minecraft.server.level.ServerPlayer p : city.players()) {
			if (p.distanceToSqr(v) < 116 * 116 && !senzaSirene.test(p)) {
				p.connection.send(new net.minecraft.network.protocol.game.ClientboundSoundEntityPacket(sound, SoundSource.NEUTRAL, v, 1f, 1f, city.getRandom().nextLong()));
			}
		}
	}

	/** A player at the wheel before a siren (phase 27 [OS-19]): they are told, twice, thrice; it passes them on the other lane as soon as it can, and nobody fines them; but who stays there for ten seconds is seen. */
	private static void giocatori(ServerLevel city, VehicleEntity v, long now) {
		for (net.minecraft.server.level.ServerPlayer p : city.players()) {
			boolean ahead = p.getVehicle() instanceof VehicleEntity mine && mine != v && mine.getControllingPassenger() == p && Math.abs(p.getY() - v.getY()) < 5
					&& davanti(v.getYRot(), mine.getX() - v.getX(), mine.getZ() - v.getZ(), mine.getYRot());
			if (!ahead) {
				DAVANTI.remove(p.getUUID());
				continue;
			}
			if (now - DETTO.getOrDefault(p.getUUID(), Long.MIN_VALUE / 2) >= AVVISO) {
				DETTO.put(p.getUUID(), now);
				p.sendOverlayMessage(net.minecraft.network.chat.Component.translatable(v.kind().sanitario() ? "trapani_mafia.precedenza.ambulanza" : "trapani_mafia.precedenza.sirena").withStyle(net.minecraft.ChatFormatting.AQUA));
			}
			if (p.distanceTo(v) < ADDOSSO && DAVANTI.merge(p.getUUID(), 8, Integer::sum) == DISPETTO) {
				ostacola.accept(p, v);
			}
		}
	}

	/** Whether somebody at (dx, dz) from who comes, looking that way, is before it and goes the same way: who comes the other way goes on, and frees the other lane. Pure. */
	static boolean davanti(float yaw, double dx, double dz, float other) {
		double a = Math.toRadians(yaw), fx = -Math.sin(a), fz = Math.cos(a), ahead = dx * fx + dz * fz, side = Math.abs(-fz * dx + fx * dz);
		return ahead > 0 && ahead <= AVANTI && side <= LARGO && Math.abs(net.minecraft.util.Mth.wrapDegrees(other - yaw)) < 60;
	}
}
