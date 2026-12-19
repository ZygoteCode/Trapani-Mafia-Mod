package it.trapanimafia.dialogue;

import it.trapanimafia.core.NameDays;
import it.trapanimafia.phone.PhoneData;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.RoutinePlanner;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Name days (docs/studi/CULTURA_SICILIANA.md, idea 25): in the morning the phone reminds whose name day it is among
 * the contacts; wishing a happy name day, face to face or with a call, warms the relationship more than an ordinary
 * chat, once on the day. Only to people whose name the player knows.
 */
public final class NameDayWishes {
	/** Memory of the wishes of a day, on the relationship. */
	static final String MEMORY = "auguri:";
	/** Affinity gained with the wishes. */
	public static final int BONUS = 3;
	/** The day each player was last reminded (not saved: after a restart the reminder comes again). */
	private static final Map<UUID, Long> REMINDED = new ConcurrentHashMap<>();

	private NameDayWishes() {
	}

	static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 100 == 0) {
				for (ServerPlayer p : server.getPlayerList().getPlayers()) {
					remind(p, false);
				}
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> REMINDED.clear());
	}

	/** True when the player can wish a happy name day to the resident today: known by name and not yet wished. */
	public static boolean canWish(Resident r, Resident.Relation rel, long day) {
		return r != null && rel != null && rel.knowsName && NameDays.isNameDay(r.identity().firstName(), day)
				&& !rel.memories.contains(MEMORY + day);
	}

	/** True when the player has wished the resident a happy name day on that day. */
	public static boolean wished(Resident r, UUID player, long day) {
		Resident.Relation rel = r == null ? null : r.relationOrNull(player);
		return rel != null && rel.memories.contains(MEMORY + day);
	}

	/** The wishes are made: they count once. */
	public static void wish(Resident.Relation rel, long day) {
		rel.remember(MEMORY + day);
		rel.changeAffinity(BONUS);
		ResidentsFeature.markDirty();
	}

	/**
	 * After seven in the morning, once a day, a message of the phone's calendar lists the contacts whose name day it
	 * is ({@code force}: now, again; for the autotest). Returns true when a message was sent.
	 */
	public static boolean remind(ServerPlayer p, boolean force) {
		long clock = p.level().getOverworldClockTime();
		long day = RoutinePlanner.day(clock);
		Long last = REMINDED.get(p.getUUID());
		if (!force && (RoutinePlanner.hour(clock) < 7 || (last != null && last == day))) {
			return false;
		}
		REMINDED.put(p.getUUID(), day);
		List<String> names = new ArrayList<>();
		for (PhoneData.Contact c : PhoneService.data(p).contacts()) {
			Resident r = resident(c.residentId());
			if (r != null && r.alive && NameDays.isNameDay(r.identity().firstName(), day)) {
				names.add(c.name());
			}
		}
		if (names.isEmpty()) {
			return false;
		}
		PhoneService.notify(p, Component.translatable("trapani_mafia.phone.calendar"), "calendario",
				Component.translatable("trapani_mafia.phone.name_day_reminder", String.join(", ", names)));
		return true;
	}

	private static Resident resident(String id) {
		try {
			return ResidentsFeature.resident(UUID.fromString(id));
		} catch (IllegalArgumentException e) {
			return null;
		}
	}
}
