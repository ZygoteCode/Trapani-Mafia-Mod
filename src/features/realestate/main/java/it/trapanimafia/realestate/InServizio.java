package it.trapanimafia.realestate;

import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Paesani;
import it.trapanimafia.world.CityTerrain;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Whoever stands before a door because of a home (phase 21): the agent with the keys, the notary at the bank, the plumber, the neighbours at the meeting. They are people of the neighbourhood, dressed
 * for the job, there while they are asked for and while somebody is near enough to see them. Server thread.
 */
public final class InServizio {
	private record Posto(UUID chi, long visto) {
	}

	private static final Map<String, Posto> POSTI = new HashMap<>();
	private static final double DA_LONTANO = 72;
	/** Not asked for any more for so many ticks, one goes home. */
	private static final int LASCIA = 100;

	private InServizio() {
	}

	static void register() {
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> POSTI.clear());
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 40 != 31) {
				return;
			}
			long now = server.overworld().getGameTime();
			for (Iterator<Posto> i = POSTI.values().iterator(); i.hasNext(); ) {
				Posto p = i.next();
				if (now - p.visto > LASCIA) {
					CittadinoEntity e = ResidentsFeature.director().entityOf(p.chi);
					if (e != null) {
						e.pinnedUntil = Long.MIN_VALUE;
						CitizenAccessories.release(e);
					}
					i.remove();
				}
			}
		});
	}

	/** Keeps somebody at a place; to be asked again every couple of seconds. Without a dress they come as they are. Null while nobody is near, or nobody is free. */
	public static CittadinoEntity tiene(ServerLevel city, String key, int x, int z, Abito dress, Accessorio hand) {
		return tiene(city, key, x, z, dress, hand, r -> r.identity().age() >= 24 && r.identity().age() <= 70);
	}

	/** The same, saying who may be asked: how old, of what trade. Never who serves the law nor who is of an organisation. */
	public static CittadinoEntity tiene(ServerLevel city, String key, int x, int z, Abito dress, Accessorio hand, java.util.function.Predicate<Resident> who) {
		if (city.players().stream().noneMatch(p -> Math.hypot(p.getX() - x, p.getZ() - z) < DA_LONTANO) || city.getChunkSource().getChunkNow(x >> 4, z >> 4) == null) {
			return null;
		}
		long now = city.getServer().overworld().getGameTime();
		Posto known = POSTI.get(key);
		CittadinoEntity e = known == null ? null : ResidentsFeature.director().entityOf(known.chi);
		if (e == null) {
			for (Resident r : Paesani.neighbours(x, z, 1_500, r -> r.faction.isEmpty() && !r.profession().lawEnforcement() && who.test(r)
					&& ResidentsFeature.director().entityOf(r.id()) == null, 6)) {
				e = ResidentsFeature.director().materializeAt(city, r, new BlockPos(x, CityTerrain.standY(x, z), z), 400);
				if (e != null) {
					break;
				}
			}
		}
		if (e == null) {
			return null;
		}
		POSTI.put(key, new Posto(e.residentId(), now));
		e.pinnedUntil = Math.max(e.pinnedUntil, city.getGameTime() + 200);
		e.setTarget(x, z, Activity.WORK, 2);
		if (dress != null || hand != null) {
			CitizenAccessories.part(e, dress, null, hand, null, null);
		}
		return e;
	}

	/** Keeps somebody sitting on a chair in the open (phase 25): the assembly of a cooperative, the guests at the long table. To be asked again every couple of seconds. */
	public static CittadinoEntity siede(ServerLevel city, String key, it.trapanimafia.world.signals.Premises.Spot chair, Abito dress, java.util.function.Predicate<Resident> who) {
		if (city.players().stream().noneMatch(p -> Math.hypot(p.getX() - chair.x(), p.getZ() - chair.z()) < DA_LONTANO) || city.getChunkSource().getChunkNow(chair.x() >> 4, chair.z() >> 4) == null) {
			return null;
		}
		long now = city.getServer().overworld().getGameTime();
		Posto known = POSTI.get(key);
		CittadinoEntity e = known == null ? null : ResidentsFeature.director().entityOf(known.chi);
		if (e == null) {
			for (Resident r : Paesani.neighbours(chair.x(), chair.z(), 2_500, r -> r.faction.isEmpty() && !r.profession().lawEnforcement() && who.test(r) && POSTI.values().stream().noneMatch(q -> q.chi.equals(r.id())), 6)) {
				e = ResidentsFeature.director().entityOf(r.id());
				if (e == null || e.distanceToSqr(chair.x(), chair.y(), chair.z()) > 400) {
					e = ResidentsFeature.director().materializeAt(city, r, new BlockPos(chair.x(), chair.y(), chair.z()), 400);
				}
				if (e != null) {
					break;
				}
			}
		}
		if (e == null) {
			return null;
		}
		POSTI.put(key, new Posto(e.residentId(), now));
		e.pinnedUntil = Math.max(e.pinnedUntil, city.getGameTime() + 200);
		if (!chair.equals(e.place())) {
			e.settle(chair);
		}
		if (dress != null) {
			CitizenAccessories.part(e, dress, null, null, null, null);
		}
		return e;
	}
}
