package it.trapanimafia.quotidiano.sportelli;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** The first part of the phase: the windows, the papers, the pension, who looks for work (phase 32 [AD-7…AD-13, AD-61, AD-64, AD-86]). */
public final class Sportelli {
	private Sportelli() {
	}

	/** Once, while the mod starts. */
	public static void register() {
		Messaggi.register();
		MieCarte.register();
		Uffici.register();
		Anagrafe.register();
		AllaPosta.register();
		Caf.register();
		Impiego.register();
		InAula.register();
		DietroIlVetro.register();
		Accompagna.register();
		Nipote.register();
		Rinnovo.register();
		Accertamento.register();
		Smarrita.register();
		Cabina.register();
	}

	/** Every second, in the town. */
	public static void secondo(ServerLevel city, long day, double hour) {
		Uffici.tick(city, day, hour);
		Accompagna.tick(city, day, hour);
		for (ServerPlayer p : city.players()) {
			DietroIlVetro.tick(city, p, day, hour);
			Accertamento.tick(city, p, day, hour);
			if (city.getGameTime() % 100 < 20) {
				MieCarte.tick(p, day);
				Caf.tick(p, day);
				InAula.tick(p, day, hour);
			}
		}
		if (city.getGameTime() % 600 < 20) {
			Impiego.tick(city.getServer(), day);
		}
	}

	public static void clear() {
		Uffici.clear();
		Anagrafe.clear();
		Impiego.clear();
		InAula.clear();
		DietroIlVetro.clear();
		Accompagna.clear();
		Nipote.clear();
		Rinnovo.clear();
	}
}
