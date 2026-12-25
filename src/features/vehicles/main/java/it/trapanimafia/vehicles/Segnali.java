package it.trapanimafia.vehicles;

import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.signals.StreetThings;
import it.trapanimafia.world.signals.StreetThings.Obbligo;
import net.minecraft.server.level.ServerLevel;

import java.util.List;

/**
 * The stops and the give-ways of the map, kept by the traffic (phase 19 [UL-15]): at a stop one stops, for a second and a half, also when nobody comes; at both one lets go whoever is passing on the
 * street one arrives at, from either side.
 */
final class Segnali {
	/** How long one stands at a stop, in ticks; how near the sign one is held; after how long one goes all the same, a little at a time, as everybody does. */
	static final int FERMO = 30, PAZIENZA = 160;
	static final double PRIMA = 5.5, DOPO = 1;

	private Segnali() {
	}

	/** The sign a driver has just before them: on their own street, for their way. Pure. */
	static Obbligo davanti(List<Obbligo> near, double x, double z, double fx, double fz) {
		for (Obbligo o : near) {
			double wx = o.x() - x, wz = o.z() - z, ahead = wx * fx + wz * fz, aside = Math.abs(wx * -fz + wz * fx);
			if (fx * o.hx() + fz * o.hz() > 0.8 && ahead < PRIMA && ahead > -DOPO && aside < 4) {
				return o;
			}
		}
		return null;
	}

	/** Whether somebody who drives waits here now: {@code waited} is for how long they have been waiting at this sign. */
	static boolean attende(ServerLevel city, VehicleEntity e, double fx, double fz, Obbligo sign, int waited) {
		if (sign.stop() && waited < FERMO) {
			return true;
		}
		return waited < PAZIENZA && passa(city, e, fx, fz);
	}

	static Obbligo davanti(VehicleEntity e, double fx, double fz) {
		CityRepository.Loaded data = CityRepository.ready(e.getBlockX(), e.getBlockZ());
		return data == null ? null : davanti(StreetThings.obblighi(data.data(), data.index(), e.getX(), e.getZ()), e.getX(), e.getZ(), fx, fz);
	}

	/** Whether another vehicle that is moving crosses the way just ahead, from the left or from the right. */
	private static boolean passa(ServerLevel city, VehicleEntity e, double fx, double fz) {
		for (VehicleEntity o : city.getEntitiesOfClass(VehicleEntity.class, e.getBoundingBox().inflate(17), v -> v != e && !v.isParked())) {
			if (Math.hypot(o.getX() - o.xo, o.getZ() - o.zo) < 0.03) {
				continue;
			}
			double yaw = Math.toRadians(o.getYRot());
			if (PathDriver.crosses(fx, fz, o.getX() - e.getX(), o.getZ() - e.getZ(), -Math.sin(yaw), Math.cos(yaw))) {
				return true;
			}
		}
		return false;
	}
}
