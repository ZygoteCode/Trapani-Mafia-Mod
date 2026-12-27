package it.trapanimafia.quotidiano.mare;

import it.trapanimafia.provincia.giornate.Giornate;
import net.minecraft.server.level.ServerLevel;

/** The sea of every day (phase 32): an oar in the regatta, the song of the nets, the rod on the quay, the boats of the school. */
public final class AlMare {
	private AlMare() {
	}

	public static void register() {
		Remo.register();
		Pescatore.register();
		ScuolaVela.register();
		Giornate.gioco("cialoma", Cialoma::comincia);
	}

	public static void secondo(ServerLevel city, long day, double hour) {
		Remo.secondo(city, day, hour);
		Pescatore.secondo(city);
		Bandiere.secondo(city, day, hour);
	}

	public static void tick(ServerLevel city) {
		Remo.tick(city, city.getGameTime());
	}

	public static void clear() {
		Remo.clear();
		Pescatore.clear();
		ScuolaVela.clear();
		Bandiere.clear();
	}
}
