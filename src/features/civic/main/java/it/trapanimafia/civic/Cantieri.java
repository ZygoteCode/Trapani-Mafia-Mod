package it.trapanimafia.civic;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.world.live.RoadWorks;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;

/**
 * The noise of the road works (phase 19 [UL-19]): on the days of the works (RoadWorks, the carriageway of Via Fardella closed for a block), in their
 * hours, the jackhammer is heard by whoever is near; only by day.
 */
final class Cantieri {
	static final int HEARD = 48;

	private Cantieri() {
	}

	static void register() {
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == it.trapanimafia.world.TrapaniWorld.LEVEL && level.getGameTime() % 160 == 41) {
				tick(level);
			}
		});
	}

	private static void tick(ServerLevel city) {
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		int[] middle = RoadWorks.on(day, hour) ? RoadWorks.middle() : null;
		if (middle == null) {
			return;
		}
		double y = it.trapanimafia.world.CityTerrain.streetY(middle[0], middle[1]) + 1;
		if (city.getNearestPlayer(middle[0], y, middle[1], HEARD, false) != null) {
			city.playSound(null, middle[0] + 0.5, y, middle[1] + 0.5, CivicFeature.MARTELLO_PNEUMATICO, SoundSource.BLOCKS, 1.2f, 1.0f);
		}
	}
}
