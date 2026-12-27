package it.trapanimafia.quotidiano.studi;

import net.minecraft.server.level.ServerLevel;

/** Who studies, who reads (phase 32 [AD-29, AD-30, AD-32]). */
public final class Studi {
	private Studi() {
	}

	public static void register() {
		Polo.register();
		Laurea.register();
		Biblioteca.register();
	}

	public static void secondo(ServerLevel city, long day, double hour) {
		Polo.secondo(city, day, hour);
		Laurea.secondo(city, day, hour);
		Biblioteca.secondo(city, day, hour);
	}

	public static void clear() {
		Polo.clear();
		Laurea.clear();
		Biblioteca.clear();
	}
}
