package it.trapanimafia.quotidiano.tempo;

import net.minecraft.server.level.ServerLevel;

/** The second part of the phase: the weather, the alerts, the light, the heat (phase 32 [AD-1, AD-3, AD-5, AD-6, AD-80, NC3-121]). */
public final class IlTempo {
	private IlTempo() {
	}

	public static void register() {
		AppMeteo.register();
		Portoni.register();
		AlBuio.register();
		Soli.register();
		Assistenti.register();
	}

	/** Every second, in the town. */
	public static void secondo(ServerLevel city, long day, double hour) {
		AlBuio.tick(city, day, hour);
		Soli.tick(city, day, hour);
		if (city.getGameTime() % 1200 < 20) {
			Assistenti.tick(city.getServer(), day);
		}
	}

	public static void clear() {
		AlBuio.clear();
		Soli.clear();
		Assistenti.clear();
	}
}
