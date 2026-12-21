package it.trapanimafia.events;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Allerte;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.saveddata.WeatherData;

/**
 * The rain falls when the day has it (phase 20 [PV-40]): from the hour to the hour that {@link Allerte#pioggia} says, a storm on the days of the heavy rain; the same weather the
 * phone, the radio and the roads speak of. The sky changes at the hours it must change and is left alone in between: whoever sets it by hand has it until then. With the
 * weather cycle switched off nothing is touched.
 */
public final class MeteoDelGiorno {
	/** From how many millimetres it thunders. */
	static final int STORM = 28;
	/** So long that the game never changes it by itself. */
	private static final int LONG = 1_000_000;
	private static int last = -1;

	private MeteoDelGiorno() {
	}

	/** The sky of a moment: 0 dry, 1 rain, 2 a storm. */
	static int sky(long day, double hour) {
		int mm = Allerte.piove(day, hour);
		return mm == 0 ? 0 : mm < STORM ? 1 : 2;
	}

	static void tick(MinecraftServer server) {
		if (server.getTickCount() % 100 != 13 || !server.overworld().getGameRules().get(GameRules.ADVANCE_WEATHER)) {
			return;
		}
		long clock = server.overworld().getOverworldClockTime();
		int now = sky(CityCalendar.day(clock), CityCalendar.hour(clock));
		if (now == last) {
			return;
		}
		last = now;
		WeatherData w = server.overworld().getWeatherData();
		w.setClearWeatherTime(now == 0 ? LONG : 0);
		w.setRaining(now > 0);
		w.setRainTime(LONG);
		w.setThundering(now == 2);
		w.setThunderTime(LONG);
	}

	/** Looks at the sky again: the server has started, or the weather of the day has been changed by hand. */
	static void again() {
		last = -1;
	}
}
