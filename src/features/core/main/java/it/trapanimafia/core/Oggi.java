package it.trapanimafia.core;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.MinecraftServer;

import java.util.HashMap;
import java.util.Map;

/**
 * «Already done today» [NC3-308]: when somebody has last done a thing that is paid, or thanked, once a day. It is saved with the world, so that going out and coming in again does not make another day of the
 * same one. Used as the map it takes the place of. Server thread.
 */
public final class Oggi {
	private static DelMondo<Map<String, Long>> fatti;
	private static MinecraftServer server;

	private final String what;
	/** Without a world, as in the tests. */
	private final Map<String, Long> here = new HashMap<>();

	public Oggi(String what) {
		this.what = what;
	}

	static void register() {
		fatti = new DelMondo<>("fatto_oggi", Codec.unboundedMap(Codec.STRING, Codec.LONG), Map.of());
		ServerLifecycleEvents.SERVER_STARTING.register(s -> server = s);
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> server = null);
	}

	private boolean world() {
		return server != null && fatti != null && server.overworld() != null;
	}

	/** When it was last done by somebody, or by a town; null for never. */
	public Long get(Object who) {
		return world() ? fatti.di(server).get(what + "/" + who) : here.get(String.valueOf(who));
	}

	public long getOrDefault(Object who, long never) {
		Long last = get(who);
		return last == null ? never : last;
	}

	/** All that is written down of this kind: who, and when. */
	public Map<String, Long> tutti() {
		if (!world()) {
			return Map.copyOf(here);
		}
		Map<String, Long> out = new HashMap<>();
		fatti.di(server).forEach((k, v) -> {
			if (k.startsWith(what + "/")) {
				out.put(k.substring(what.length() + 1), v);
			}
		});
		return out;
	}

	/** Writes it down. @return when it had been done before, or null */
	public Long put(Object who, long day) {
		Long before = get(who);
		if (!world()) {
			here.put(String.valueOf(who), day);
		} else if (before == null || before != day) {
			Map<String, Long> all = new HashMap<>(fatti.di(server));
			all.put(what + "/" + who, day);
			fatti.salva(server, Map.copyOf(all));
		}
		return before;
	}
}
