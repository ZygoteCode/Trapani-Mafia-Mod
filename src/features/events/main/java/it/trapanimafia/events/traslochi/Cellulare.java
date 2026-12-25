package it.trapanimafia.events.traslochi;

import it.trapanimafia.events.EventsFeature;
import it.trapanimafia.justice.Traduzione;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.RoadWalk;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * The van of the penitentiary police for who walks to the prison ({@link Traduzione}): it stands along the street with its doors open while they get off, then shuts them and goes on along the street, out of sight.
 */
public final class Cellulare implements Traduzione.Furgone {
	/** How fast it leaves, in blocks per tick, and for how long, in ticks. */
	private static final double PASSO = 0.32;
	private static final int VIA = 260;

	private static final class Uno {
		final FurgoneEntity van;
		final Traduzione.Via via;
		int leaving = -1;

		Uno(FurgoneEntity van, Traduzione.Via via) {
			this.van = van;
			this.via = via;
		}
	}

	private static final Map<UUID, Uno> VANS = new HashMap<>();

	public static void register() {
		Traduzione.furgone = new Cellulare();
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> VANS.clear());
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			for (Iterator<Uno> i = VANS.values().iterator(); i.hasNext(); ) {
				Uno u = i.next();
				if (u.van.isRemoved()) {
					i.remove();
				} else if (u.leaving >= 0) {
					u.leaving++;
					// the doors shut first
					double d = PASSO * Math.max(0, u.leaving - 30) * Math.min(1, Math.max(0, u.leaving - 30) / 60.0);
					double[] at = RoadWalk.along(u.via.road(), u.via.x(), u.via.z(), u.via.hx(), u.via.hz(), d);
					u.van.keep(at[0], CityTerrain.standY(at[0], at[1]), at[1], (float) at[2]);
					if (u.leaving > VIA) {
						u.van.discard();
						i.remove();
					}
				}
			}
		});
	}

	@Override
	public void tieni(ServerLevel city, UUID who, Traduzione.Via via, boolean open) {
		Uno u = VANS.get(who);
		if (u == null || u.van.isRemoved() || u.leaving >= 0) {
			FurgoneEntity van = EventsFeature.FURGONE.create(city, EntitySpawnReason.EVENT);
			if (van == null) {
				return;
			}
			van.setTraduzioni();
			van.keep(via.x(), CityTerrain.standY(via.x(), via.z()), via.z(), via.yaw());
			city.addFreshEntity(van);
			u = new Uno(van, via);
			VANS.put(who, u);
		}
		u.van.keep(via.x(), CityTerrain.standY(via.x(), via.z()), via.z(), via.yaw());
		u.van.open(open);
	}

	@Override
	public void parte(UUID who) {
		Uno u = VANS.get(who);
		if (u != null && u.leaving < 0) {
			u.van.open(false);
			u.leaving = 0;
		}
	}
}
