package it.trapanimafia.civic;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.vehicles.Autoscuola;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.gen.CityHash;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The Polizia Municipale looks at who drives (phase 19 [UL-22]): a vigile on duty who sees a player go by on their own vehicle without the licence it asks
 * for stops them, at most once a day and one time in three; the ticket of driving without the licence is written by the town ({@link Verbali}), the
 * vehicle goes to the pound as held. The carabinieri of the checkpoint do the same on their evenings (in the vehicles feature).
 */
final class ControlliPatente {
	static final double SEEN = 10;

	private static final Map<UUID, Long> CHECKED = new HashMap<>();

	private ControlliPatente() {
	}

	static void register() {
		Autoscuola.WITHOUT.add((p, street) -> Verbali.issue(p, "senza_patente", street, Autoscuola.fineWithout()));
		// the tickets of the minor crashes (phase 19 [UL-24]): the safety distance, the right of way, leaving without stopping
		it.trapanimafia.vehicles.Incidenti.TICKETS.add(Verbali::issue);
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 40 == 23) {
				tick(server);
			}
		});
	}

	/** Whether the vigile who saw a driver without the licence stops them that day: one time in three, the same for the same day. Pure. */
	static boolean stops(UUID player, long day) {
		return Math.floorMod(CityHash.mix(player.getLeastSignificantBits() ^ day * 0x5DEECE66DL), 3L) == 0;
	}

	private static void tick(MinecraftServer server) {
		ServerLevel city = TrapaniWorld.level(server);
		if (city == null) {
			return;
		}
		long day = CityCalendar.day(city.getOverworldClockTime());
		for (ServerPlayer p : city.players()) {
			if (!(p.getVehicle() instanceof VehicleEntity v) || v.getControllingPassenger() != p || !p.getUUID().equals(v.owner()) || Autoscuola.licensed(p, v.kind())
					|| v.getDeltaMovement().horizontalDistance() < 0.05 || CHECKED.getOrDefault(p.getUUID(), Long.MIN_VALUE) == day) {
				continue;
			}
			CittadinoEntity vigile = null;
			for (CittadinoEntity c : city.getEntitiesOfClass(CittadinoEntity.class, p.getBoundingBox().inflate(SEEN))) {
				Resident r = c.residentId() == null ? null : ResidentsFeature.resident(c.residentId());
				if (r != null && r.profession() == Profession.VIGILE && r.onDuty && c.hasLineOfSight(p)) {
					vigile = c;
					break;
				}
			}
			if (vigile == null) {
				continue;
			}
			CHECKED.put(p.getUUID(), day);
			if (!stops(p.getUUID(), day)) {
				continue;
			}
			CityRepository.Loaded loaded = CityRepository.get();
			CityLocator.StreetHit hit = loaded == null ? null : CityLocator.nearestStreet(loaded, p.getX(), p.getZ(), 24);
			Resident r = ResidentsFeature.resident(vigile.residentId());
			p.sendSystemMessage(Component.translatable("trapani_mafia.patente.vigile", r == null ? "" : r.fullName()).withStyle(ChatFormatting.GOLD));
			Autoscuola.caught(p, v, hit == null ? "" : hit.name());
		}
	}
}
