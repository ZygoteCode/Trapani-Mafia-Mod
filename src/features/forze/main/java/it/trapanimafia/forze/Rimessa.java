package it.trapanimafia.forze;

import it.trapanimafia.forze.ParcoMezzi.Fermo;
import it.trapanimafia.forze.ParcoMezzi.Mezzo;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.vehicles.VehicleType;
import it.trapanimafia.vehicles.VehiclesFeature;
import it.trapanimafia.world.city.ZoneMilitari;
import it.trapanimafia.world.city.ZoneMilitari.Zona;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntitySpawnReason;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The vehicles in their bays (phase 28 [FA-41]): those of the training ground and those of the yards stand there locked while somebody can see them; one of the first is lent to who may have it, and comes back to its bay when they give it
 * up, when their time is over, when they take it out of the fence. Nothing of it is saved: after a restart everything is in its place. Server thread.
 */
final class Rimessa {
	private static final String K = "trapani_mafia.forze.mezzi.";
	/** From how far they are seen, and where they are let go; how near one must be not to see one appear out of nothing. */
	private static final double VEDE = 130, LASCIA = 170, ADDOSSO = 9;
	/** How long one may be outside the fence before it is fetched, in ticks. */
	private static final int PAZIENZA = 100;

	/** One that is lent. */
	private static final class Uso {
		final Mezzo mezzo;
		final VehicleEntity v;
		/** Until when, or never. */
		final long fino;
		long fuori = Long.MIN_VALUE;
		boolean avvisato;

		Uso(Mezzo mezzo, VehicleEntity v, long fino) {
			this.mezzo = mezzo;
			this.v = v;
			this.fino = fino;
		}
	}

	/** Those that stand, by where: "terrequiete/2", "giannettino/0". */
	private static final Map<String, VehicleEntity> FERMI = new HashMap<>();
	private static final Map<UUID, Uso> IN_USO = new HashMap<>();
	/** The bays whose vehicle is somewhere else for a while: in the column, over the pit. */
	private static final Map<String, Long> VIA = new HashMap<>();

	private Rimessa() {
	}

	static void clear() {
		FERMI.clear();
		IN_USO.clear();
		VIA.clear();
	}

	/** Makes one and puts it down. */
	static VehicleEntity mette(ServerLevel city, VehicleType kind, int livery, double[] at) {
		VehicleEntity v = VehiclesFeature.type(kind).create(city, EntitySpawnReason.EVENT);
		if (v == null) {
			return null;
		}
		v.setColor(livery);
		v.snapTo(at[0], at[1], at[2], (float) at[3], 0f);
		v.setYBodyRot((float) at[3]);
		v.setYHeadRot((float) at[3]);
		return v;
	}

	private static double vicino(ServerLevel city, double[] at) {
		double best = Double.MAX_VALUE;
		for (ServerPlayer p : city.players()) {
			best = Math.min(best, Math.hypot(p.getX() - at[0], p.getZ() - at[2]));
		}
		return best;
	}

	/** Every second. */
	static void tick(ServerLevel city, long day, double hour) {
		boolean on = Sistema.MEZZI.acceso() && Sistema.ZONE.acceso();
		for (Mezzo m : ParcoMezzi.parco()) {
			boolean away = IN_USO.values().stream().anyMatch(u -> u.mezzo == m);
			tiene(city, Terrequiete.ZONA + "/" + m.baia(), m.tipo(), m.livrea(), ParcoMezzi.posto(m), on && !away);
		}
		for (Zona z : ParcoMezzi.cortili()) {
			if (!it.trapanimafia.world.Arrivo.qualcuno(city, z.varco()[0], z.varco()[1], 600)) {
				continue;
			}
			for (Fermo f : ParcoMezzi.cortile(z.id())) {
				boolean away = Colonna.lontano(z.id(), f.baia(), day, hour) || CasermeAperte.aperto(day, hour) && z.id().equals(CasermeAperte.ZONA);
				tiene(city, z.id() + "/" + f.baia(), f.tipo(), f.livrea(), ParcoMezzi.posto(z, f), on && !away);
			}
		}
		long now = city.getGameTime();
		VIA.values().removeIf(until -> until < now);
		for (Map.Entry<UUID, Uso> e : List.copyOf(IN_USO.entrySet())) {
			segue(city, e.getKey(), e.getValue(), now, on);
		}
	}

	/** One stands in its bay while it is wanted there and somebody can see it. */
	private static void tiene(ServerLevel city, String where, VehicleType kind, int livery, double[] at, boolean wanted) {
		VehicleEntity v = FERMI.get(where);
		double near = vicino(city, at);
		boolean want = wanted && !VIA.containsKey(where);
		if (v != null && (v.isRemoved() || !want || near > LASCIA)) {
			v.discard();
			FERMI.remove(where);
			return;
		}
		if (v == null && want && near < VEDE && near > ADDOSSO && city.getChunkSource().getChunkNow(Mth.floor(at[0]) >> 4, Mth.floor(at[2]) >> 4) != null) {
			VehicleEntity one = mette(city, kind, livery, at);
			if (one != null) {
				one.setParked(true);
				if (city.addFreshEntity(one)) {
					FERMI.put(where, one);
				}
			}
		}
	}

	/** The one that stands in a bay, or null. */
	static VehicleEntity fermo(String where) {
		return FERMI.get(where);
	}

	/** A bay is empty for so many ticks: what stood there is somewhere else. */
	static void vuota(String where, int ticks, long now) {
		VIA.put(where, now + ticks);
		VehicleEntity v = FERMI.remove(where);
		if (v != null) {
			v.discard();
		}
	}

	static void riempie(String where) {
		VIA.remove(where);
	}

	/** Whether one of the shed is lent, or away. */
	static boolean occupato(Mezzo m) {
		return VIA.containsKey(Terrequiete.ZONA + "/" + m.baia()) || IN_USO.values().stream().anyMatch(u -> u.mezzo == m);
	}

	/** What somebody has been lent, or null. */
	static VehicleEntity di(UUID who) {
		Uso u = IN_USO.get(who);
		return u == null ? null : u.v;
	}

	/** How many ticks somebody may still keep it, or -1. */
	static long resta(UUID who, long now) {
		Uso u = IN_USO.get(who);
		return u == null || u.fino == Long.MAX_VALUE ? -1 : Math.max(0, u.fino - now);
	}

	/** Lends one to somebody, who finds it before the shed with its engine on. @return the vehicle, or null */
	static VehicleEntity presta(ServerPlayer p, ServerLevel city, Mezzo m, int ticks) {
		if (occupato(m) || IN_USO.containsKey(p.getUUID())) {
			return null;
		}
		VehicleEntity stood = FERMI.remove(Terrequiete.ZONA + "/" + m.baia());
		if (stood != null) {
			stood.discard();
		}
		VehicleEntity v = mette(city, m.tipo(), m.livrea(), ParcoMezzi.posto(m));
		if (v == null) {
			return null;
		}
		VehiclesFeature.affida(v, p.getUUID());
		if (!city.addFreshEntity(v)) {
			VehiclesFeature.ritira(v.getUUID());
			return null;
		}
		IN_USO.put(p.getUUID(), new Uso(m, v, ticks < 0 ? Long.MAX_VALUE : city.getGameTime() + ticks));
		if (p.getVehicle() != null) {
			p.stopRiding();
		}
		p.startRiding(v);
		return v;
	}

	/** It goes back to its bay. */
	static void rende(UUID who) {
		Uso u = IN_USO.remove(who);
		if (u != null) {
			u.v.ejectPassengers();
			VehiclesFeature.ritira(u.v.getUUID());
			u.v.discard();
		}
	}

	private static void segue(ServerLevel city, UUID who, Uso u, long now, boolean on) {
		ServerPlayer p = city.getServer().getPlayerList().getPlayer(who);
		if (p == null || u.v.isRemoved() || !on) {
			rende(who);
			return;
		}
		if (now >= u.fino) {
			p.sendSystemMessage(Component.translatable(K + "finito").withStyle(ChatFormatting.YELLOW));
			rende(who);
			return;
		}
		if (u.fino != Long.MAX_VALUE && u.fino - now < 600 && !u.avvisato) {
			u.avvisato = true;
			p.sendSystemMessage(Component.translatable(K + "quasi").withStyle(ChatFormatting.GRAY));
		}
		if (Terrequiete.dentro(Terrequiete.u(u.v.getX(), u.v.getZ()), Terrequiete.v(u.v.getX(), u.v.getZ()))) {
			u.fuori = Long.MIN_VALUE;
		} else if (u.fuori == Long.MIN_VALUE) {
			u.fuori = now;
			p.sendSystemMessage(Component.translatable(K + "fuori").withStyle(ChatFormatting.RED));
		} else if (now - u.fuori > PAZIENZA) {
			p.sendSystemMessage(Component.translatable(K + "ripreso").withStyle(ChatFormatting.YELLOW));
			if (InCorso.di(p) != null && InCorso.di(p).conMezzo()) {
				InCorso.basta(p, true);
			} else {
				rende(who);
			}
			if (ZoneMilitari.dentro(p.getX(), p.getZ()) == null) {
				InCampo.alCampo(p, city, "ripreso");
			}
		}
	}
}
