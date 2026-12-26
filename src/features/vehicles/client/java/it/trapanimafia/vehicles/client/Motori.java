package it.trapanimafia.vehicles.client;

import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.vehicles.VehicleType;
import it.trapanimafia.vehicles.VehiclesFeature;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The engines one hears (phase 16): each vehicle near the player that is running has its loop (tools/gen_suoni.py: the buzz of the scooter, the hum of the
 * small car, the putt-putt of the three-wheeler, the rumble of the diesel), higher and louder the faster it goes, quiet when it stands with nobody at the
 * wheel. Only the six nearest, so the street does not become a roar.
 */
public final class Motori {
	/** How far one hears an engine, how many at once, how long a vehicle that stood still keeps its engine on, in ticks. */
	static final double HEARD = 26;
	static final int AT_ONCE = 6, IDLE = 60;
	private static final Map<Integer, Motore> ON = new HashMap<>();

	private Motori() {
	}

	/** The loop of a kind of vehicle; the minibus is electric and is not heard. */
	static net.minecraft.sounds.SoundEvent sound(VehicleType kind) {
		return switch (kind) {
			case MOTORINO -> VehiclesFeature.MOTORE_MOTORINO;
			case UTILITARIA, FUORISTRADA, FUORISTRADA_VVF, FURGONE_VVF, AMBULANZA, AUTOMEDICA, FUORISTRADA_TELONATO -> VehiclesFeature.MOTORE_UTILITARIA;
			case MOTOCARRO -> VehiclesFeature.MOTORE_MOTOCARRO;
			case AUTOBUS, CAMION, CORRIERA, CISTERNA, PIANALE, AUTOPOMPA, AUTOSCALA, AUTOBOTTEPOMPA, AUTOGRU, CARRO_SOCCORSO, MEZZO_AEROPORTUALE, CAMION_TELONATO -> VehiclesFeature.MOTORE_AUTOBUS;
			case TRATTORE -> VehiclesFeature.MOTORE_TRATTORE;
			case BLINDATO -> VehiclesFeature.MOTORE_BLINDATO;
			case CINGOLATO -> VehiclesFeature.MOTORE_CINGOLATO;
			case MONOPATTINO -> it.trapanimafia.vehicles.Monopattini.MOTORE;
			case MINIBUS, BICI, AUTOEMOTECA -> null;
		};
	}

	/** How high an engine sounds by how fast it goes, from 0 to 1 of its top pace. Pure. */
	static float pitch(VehicleType kind, double pace) {
		double k = Math.clamp(pace, 0.0, 1.0);
		return (float) ((kind == VehicleType.MOTORINO ? 0.85 : 0.75) + (kind == VehicleType.AUTOBUS ? 0.55 : 0.8) * k);
	}

	/** How loud: a murmur when it idles, more with the pace. Pure. */
	static float volume(double pace, boolean running) {
		return running ? (float) (0.22 + 0.5 * Math.clamp(pace, 0.0, 1.0)) : 0f;
	}

	static void tick(Minecraft mc) {
		if (mc.level == null || mc.player == null || mc.isPaused()) {
			return;
		}
		ON.values().removeIf(m -> m.isStopped());
		List<VehicleEntity> near = mc.level.getEntitiesOfClass(VehicleEntity.class, mc.player.getBoundingBox().inflate(HEARD), v -> sound(v.kind()) != null);
		near.sort(Comparator.comparingDouble(v -> v.distanceToSqr(mc.player)));
		for (int k = 0; k < Math.min(AT_ONCE, near.size()); k++) {
			VehicleEntity v = near.get(k);
			if (!ON.containsKey(v.getId())) {
				Motore m = new Motore(v);
				ON.put(v.getId(), m);
				mc.getSoundManager().play(m);
			}
		}
	}

	/** The loop of one vehicle, following it. */
	static final class Motore extends AbstractTickableSoundInstance {
		private final VehicleEntity vehicle;
		private double lastX, lastZ;
		private int still;

		Motore(VehicleEntity vehicle) {
			super(sound(vehicle.kind()), SoundSource.NEUTRAL, RandomSource.create());
			this.vehicle = vehicle;
			this.looping = true;
			this.delay = 0;
			this.volume = 0.01f;
			this.x = vehicle.getX();
			this.y = vehicle.getY();
			this.z = vehicle.getZ();
			this.lastX = vehicle.getX();
			this.lastZ = vehicle.getZ();
		}

		@Override
		public void tick() {
			Minecraft mc = Minecraft.getInstance();
			if (vehicle.isRemoved() || mc.player == null || vehicle.distanceToSqr(mc.player) > HEARD * HEARD * 1.2) {
				stop();
				return;
			}
			double moved = Math.hypot(vehicle.getX() - lastX, vehicle.getZ() - lastZ);
			lastX = vehicle.getX();
			lastZ = vehicle.getZ();
			still = moved > 0.005 ? 0 : still + 1;
			boolean running = still < IDLE || vehicle.getControllingPassenger() != null;
			double pace = moved / Math.max(0.01, vehicle.kind().maxSpeed());
			volume = Mth.lerp(0.12f, volume, volume(pace, running));
			pitch = Mth.lerp(0.15f, pitch, pitch(vehicle.kind(), pace));
			x = vehicle.getX();
			y = vehicle.getY();
			z = vehicle.getZ();
		}
	}
}
