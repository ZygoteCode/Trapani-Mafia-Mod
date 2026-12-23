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
	}

	static void tick(ServerLevel city) {
		for (VehicleEntity v : CHI) {
			if (v.isRemoved() || v.siren() == 0) {
				CHI.remove(v);
				continue;
			}
			long now = city.getGameTime();
			if (v.siren() == 2 && now % GIRO == 0) {
				city.playSound(null, v, VehiclesFeature.SIRENA_POMPIERI, SoundSource.NEUTRAL, 1f, 1f);
			}
			if (v.siren() == 2 && now % 8 == 3 && v.passo() > 0.05) {
				for (VehicleEntity o : city.getEntitiesOfClass(VehicleEntity.class, v.getBoundingBox().inflate(AVANTI, 6, AVANTI), o -> o != v && o.isTraffic() && !o.isParked() && o.siren() == 0)) {
					if (davanti(v.getYRot(), o.getX() - v.getX(), o.getZ() - v.getZ(), o.getYRot())) {
						// they set off again one after the other, not all together
						TrafficDirector.get().fallaPassare(o, now + ATTESA + Math.floorMod(o.getId(), 4) * 9L);
					}
				}
			}
		}
	}

	/** Whether somebody at (dx, dz) from who comes, looking that way, is before it and goes the same way: who comes the other way goes on, and frees the other lane. Pure. */
	static boolean davanti(float yaw, double dx, double dz, float other) {
		double a = Math.toRadians(yaw), fx = -Math.sin(a), fz = Math.cos(a), ahead = dx * fx + dz * fz, side = Math.abs(-fz * dx + fx * dz);
		return ahead > 0 && ahead <= AVANTI && side <= LARGO && Math.abs(net.minecraft.util.Mth.wrapDegrees(other - yaw)) < 60;
	}
}
