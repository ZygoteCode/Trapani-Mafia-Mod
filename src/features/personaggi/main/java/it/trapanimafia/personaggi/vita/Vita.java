package it.trapanimafia.personaggi.vita;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.world.TrapaniWorld;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

/**
 * The figures of the life of Trapani at their places (docs/studi/BLOCCHI_ARREDI_PERSONAGGI.md, section 5.3): the traffic officer at the crossing, the maresciallo in his office, the volunteers of the antiracket desk, the fishermen who mend the nets, the
 * salt workers in the summer, the priest before the church, the lady who lets down her basket. They are citizens like the others, who at some hours have this to do.
 */
public final class Vita {
	private Vita() {
	}

	public static void register() {
		Vigili.register();
		Maresciallo.register();
		Sportello.register();
		Reti.register();
		Lenze.register();
		Scalo.register();
		Raccolta.register();
		Sagrato.register();
	}

	public static void tick(MinecraftServer server) {
		ServerLevel city = TrapaniWorld.level(server);
		if (city != null && server.getTickCount() % 20 == 5) {
			Vigili.tick(city);
			Maresciallo.tick(city.getGameTime());
			Sportello.tick(CityCalendar.day(city.getOverworldClockTime()), CityCalendar.hour(city.getOverworldClockTime()));
		}
	}

	public static void clear() {
		Vigili.clear();
	}
}
