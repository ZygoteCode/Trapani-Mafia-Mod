package it.trapanimafia.quotidiano.serate;

import net.minecraft.server.level.ServerLevel;

/** What one does with other people when there is nothing to be done (phase 32 [AD-31, AD-33, AD-41, AD-45, AD-50]): the pictures, the Sunday stroll, the cars of a wedding, a run by the sea, a school trip that does not leave. */
public final class Serate {
	private Serate() {
	}

	public static void register() {
		AlCinema.register();
		Corsa.register();
		Gita.register();
	}

	public static void secondo(ServerLevel city, long day, double hour) {
		AlCinema.secondo(city, day, hour);
		Vasca.secondo(city, day, hour);
		Corteo.secondo(city, day, hour);
		Corsa.secondo(city, day, hour);
	}

	public static void tick(ServerLevel city) {
		Corteo.tick(city);
		Corsa.tick(city);
	}

	public static void clear() {
		AlCinema.clear();
		Vasca.clear();
		Corteo.clear();
		Corsa.clear();
		Gita.clear();
	}
}
