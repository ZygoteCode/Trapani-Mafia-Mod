package it.trapanimafia.provincia;

import it.trapanimafia.events.autisti.Autisti;
import it.trapanimafia.provincia.ScuolaPlan.Fermata;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.vehicles.VehicleType;
import it.trapanimafia.vehicles.VehiclesFeature;
import it.trapanimafia.world.CityTerrain;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** What the rounds a player does with the small bus of a comune have in common (phase 20 [PV-18, PV-29]): the bus, the pin on the map, who waits at a stop, gets on and gets off. Server thread. */
final class Giri {
	/** How near a stop counts as there, how slow is standing still, from how far those who wait are out. */
	static final double QUI = 8, ASPETTANO = 95;
	private static final double STILL = 0.06;

	private Giri() {
	}

	/** The bus of a round, before its first stop; null when there is no room for it. */
	static VehicleEntity parte(ServerLevel city, ServerPlayer p, Fermata f, int livery, String sign) {
		VehicleEntity bus = VehiclesFeature.type(VehicleType.MINIBUS).create(city, EntitySpawnReason.EVENT);
		if (bus == null) {
			return null;
		}
		bus.snapTo(f.x(), CityTerrain.surfaceY(city, f.x(), f.z()), f.z(), f.yaw(), 0f);
		bus.setYBodyRot(f.yaw());
		bus.setYHeadRot(f.yaw());
		bus.setColor(livery);
		bus.setSign(sign);
		VehiclesFeature.affida(bus, p.getUUID());
		bus.setDuty(true);
		return city.addFreshEntity(bus) ? bus : null;
	}

	/** The pin on the map of who drives; without a stop it goes away. */
	static void meta(ServerPlayer p, Fermata f, String name) {
		if (ServerPlayNetworking.canSend(p, Autisti.Meta.TYPE)) {
			ServerPlayNetworking.send(p, f == null ? new Autisti.Meta(0, 0, "", 0) : new Autisti.Meta((int) Math.floor(f.x()), (int) Math.floor(f.z()), name, 0xFFE0A800));
		}
	}

	static boolean ferma(VehicleEntity bus) {
		return bus.passo() < STILL;
	}

	static double lontano(Entity bus, Fermata f) {
		return Math.hypot(bus.getX() - f.x(), bus.getZ() - f.z());
	}

	/** Some people come out on the pavement of a stop, on the right of the bus. */
	static List<UUID> aspettano(ServerLevel city, Fermata f, List<Resident> who, Activity doing) {
		List<UUID> out = new ArrayList<>();
		double side = Math.toRadians(f.yaw());
		for (Resident r : who) {
			int k = out.size();
			int x = (int) Math.floor(f.x() - Math.cos(side) * 2.4 - Math.sin(side) * (k - 1)), z = (int) Math.floor(f.z() - Math.sin(side) * 2.4 + Math.cos(side) * (k - 1));
			CittadinoEntity e = ResidentsFeature.director().materializeAt(city, r, new BlockPos(x, CityTerrain.standY(x, z), z), 2_400);
			if (e != null) {
				e.setTarget(x, z, doing, 1);
				out.add(r.id());
			}
		}
		return out;
	}

	/** Those who wait get on. @return their names */
	static List<String> salgono(ServerLevel city, VehicleEntity bus, List<UUID> who) {
		porte(city, bus);
		List<String> names = new ArrayList<>();
		for (UUID id : who) {
			CittadinoEntity e = ResidentsFeature.director().entityOf(id);
			Resident r = ResidentsFeature.resident(id);
			if (e != null && r != null) {
				e.pinnedUntil = city.getGameTime() + 6_000;
				e.startRiding(bus, true, true);
				names.add(r.identity().firstName());
			}
		}
		return names;
	}

	/** Everybody but who drives gets off, and goes where they were going. @return how many */
	static int scendono(ServerLevel city, VehicleEntity bus, int x, int z, Activity doing) {
		porte(city, bus);
		int n = 0;
		for (Entity e : List.copyOf(bus.getPassengers())) {
			if (e instanceof CittadinoEntity who) {
				who.stopRiding();
				who.setTarget(x, z, doing, 2);
				who.pinnedUntil = city.getGameTime() + 400;
				n++;
			}
		}
		return n;
	}

	private static void porte(ServerLevel city, VehicleEntity bus) {
		city.playSound(null, bus.getX(), bus.getY() + 1, bus.getZ(), Autisti.PORTE, SoundSource.NEUTRAL, 1f, 1.02f);
	}
}
