package it.trapanimafia.realestate;

import net.minecraft.server.MinecraftServer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Guests, keys and the doorbell (phase 16 [NC-60, NC-61]): the owner of a home or a shop gives the keys to another player, who may then go in and use it
 * as their own; the others ring the bell. The keys are written in the world, owner by owner, so they hold also when the owner is away.
 */
final class Ospiti {
	private Ospiti() {
	}

	static Map<String, List<String>> all(MinecraftServer server) {
		Map<String, List<String>> m = server.overworld().getAttached(RealEstateFeature.GUESTS);
		return m == null ? Map.of() : m;
	}

	/** Whether a player has the keys of an owner. */
	static boolean hasKeys(MinecraftServer server, String owner, UUID player) {
		return all(server).getOrDefault(owner, List.of()).contains(player.toString());
	}

	/** Gives or takes back the keys. @return true if something changed */
	static boolean set(MinecraftServer server, UUID owner, UUID guest, boolean give) {
		Map<String, List<String>> m = new HashMap<>(all(server));
		List<String> keys = new ArrayList<>(m.getOrDefault(owner.toString(), List.of()));
		boolean changed = give ? !keys.contains(guest.toString()) && keys.add(guest.toString()) : keys.remove(guest.toString());
		if (changed) {
			if (keys.isEmpty()) {
				m.remove(owner.toString());
			} else {
				m.put(owner.toString(), List.copyOf(keys));
			}
			server.overworld().setAttached(RealEstateFeature.GUESTS, Map.copyOf(m));
		}
		return changed;
	}
}
