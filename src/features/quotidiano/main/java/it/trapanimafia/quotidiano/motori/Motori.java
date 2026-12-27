package it.trapanimafia.quotidiano.motori;

import net.minecraft.server.level.ServerLevel;

/** What goes on wheels, on an ordinary day (phase 32 [AD-15, AD-16, AD-17, AD-20, NC3-123, NC3-124]): the pump, the morning's work at it, the papers that run out, the check-up, the garage. */
public final class Motori {
	private Motori() {
	}

	public static void register() {
		AllaPompa.register();
		InTurno.register();
		Scadenze.register();
		AllaRevisione.register();
		Officina.register();
	}

	public static void secondo(ServerLevel city, long day, double hour) {
		Benzinaio.secondo(city, day, hour);
		Scadenze.secondo(city, day, hour);
		Officina.secondo(city);
	}

	public static void tick(ServerLevel city) {
		AllaPompa.tick(city);
		Benzinaio.tick(city);
		InTurno.tick(city);
		AllaRevisione.tick(city);
	}

	public static void clear() {
		AllaPompa.clear();
		Benzinaio.clear();
		InTurno.clear();
		Scadenze.clear();
		AllaRevisione.clear();
		Officina.clear();
	}
}
