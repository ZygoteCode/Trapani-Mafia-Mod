package it.trapanimafia.vehicles;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;


import it.trapanimafia.world.TrapaniWorld;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The helmet and the highway code (phase 16 [NC-73]): who rides a scooter without anything on the head, under the eyes of a policeman, a carabiniere or a
 * municipal officer, gets the fine on the spot, once a day; the first time only a warning. Any helmet will do.
 */
final class Casco {
	static final long FINE = 8_300, SCOOTER_FINE = 5_000;
	static final double SEEN = 16;

	private static final Map<UUID, Long> FINED = new HashMap<>();
	private static final Map<UUID, Boolean> WARNED = new HashMap<>();

	private Casco() {
	}

	static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 40 == 17) {
				tick(server);
			}
		});
	}

	/** Whether who rides a vehicle must wear a helmet: on two wheels and on the three-wheeler, and on the electric scooter at any age. */
	static boolean needsHelmet(VehicleType kind) {
		return kind == VehicleType.MOTORINO || kind == VehicleType.MOTOCARRO || kind == VehicleType.MONOPATTINO;
	}

	private static boolean uniform(Resident r) {
		Profession p = r.profession();
		return p == Profession.POLIZIOTTO || p == Profession.CARABINIERE || p == Profession.VIGILE;
	}

	private static void tick(MinecraftServer server) {
		ServerLevel city = TrapaniWorld.level(server);
		if (city == null) {
			return;
		}
		long day = CityCalendar.day(city.getOverworldClockTime());
		for (ServerPlayer p : city.players()) {
			if (!(p.getVehicle() instanceof VehicleEntity v) || !needsHelmet(v.kind()) || !p.getItemBySlot(EquipmentSlot.HEAD).isEmpty()
					|| FINED.getOrDefault(p.getUUID(), Long.MIN_VALUE) == day) {
				continue;
			}
			boolean seen = !city.getEntitiesOfClass(CittadinoEntity.class, p.getBoundingBox().inflate(SEEN), e -> {
				Resident r = e.residentId() == null ? null : ResidentsFeature.resident(e.residentId());
				return r != null && uniform(r);
			}).isEmpty();
			if (!seen) {
				continue;
			}
			FINED.put(p.getUUID(), day);
			if (WARNED.putIfAbsent(p.getUUID(), true) == null) {
				p.sendSystemMessage(Component.translatable("trapani_mafia.casco.avviso").withStyle(ChatFormatting.GOLD));
				continue;
			}
			long fine = v.kind() == VehicleType.MONOPATTINO ? SCOOTER_FINE : FINE;
			long paid = Math.min(fine, EconomyService.wallet(p).total());
			if (paid > 0) {
				EconomyService.pay(p, paid, "trapani_mafia.ledger.multa_casco", "trapani_mafia.controparte.polizia_municipale");
			}
			p.sendSystemMessage(Component.translatable("trapani_mafia.casco.multa", Money.format(fine)).withStyle(ChatFormatting.RED));
		}
	}
}
