package it.trapanimafia.quotidiano.animali;

import net.minecraft.server.level.ServerLevel;

/** The animals of every day (phase 32 [AD-55…AD-58]): the cats of nobody, the dogs that wait, one's own, and the gulls. None of them ever comes to harm. */
public final class Animali {
	private Animali() {
	}

	public static void register() {
		Gatti.register();
		Canile.register();
		Compagno.register();
		Veterinario.register();
	}

	public static void secondo(ServerLevel city, long day, double hour) {
		Gatti.secondo(city, day);
		Canile.secondo(city, day, hour);
		Compagno.secondo(city, day, hour);
		Veterinario.secondo(city, day, hour);
		Gabbiani.secondo(city, day, hour);
	}

	public static void tick(ServerLevel city) {
		Gatti.tick(city);
		Compagno.tick(city);
		Gabbiani.tick(city);
	}

	public static void clear() {
		Gatti.clear();
		Canile.clear();
		Compagno.clear();
		Veterinario.clear();
		Gabbiani.clear();
	}
}
