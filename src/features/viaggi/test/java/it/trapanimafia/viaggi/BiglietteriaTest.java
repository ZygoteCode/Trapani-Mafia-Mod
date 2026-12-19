package it.trapanimafia.viaggi;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.CityWeather;
import it.trapanimafia.world.live.funivia.Funivia;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What the ticket machine of the cableway says, on a day it runs and on a day of wind. */
class BiglietteriaTest {
	private static long noon(long day) {
		return day * 24000 + 6000;
	}

	@Test
	void itSaysWhenItRuns() {
		long calm = -1, windy = -1;
		for (long day = 30; calm < 0 || windy < 0; day++) {
			if (calm < 0 && CityCalendar.weekday(day) == 2 && Funivia.hours(day) != null) {
				calm = day;
			}
			if (windy < 0 && CityWeather.of(day) == CityWeather.Wind.MAESTRALE) {
				windy = day;
			}
		}
		Biglietteria.Vista open = Biglietteria.view(Biglietteria.Linea.FUNIVIA, noon(calm));
		assertEquals("aperta", open.state());
		assertEquals(3, open.next().size());
		assertTrue(open.hours().startsWith("8:30"), open.hours());
		Biglietteria.Vista wind = Biglietteria.view(Biglietteria.Linea.FUNIVIA, noon(windy));
		assertEquals("vento", wind.state());
		assertTrue(wind.next().isEmpty() && wind.hours().isEmpty());
		assertEquals(400, open.oneWay());
		assertEquals(650, open.both());
		assertEquals("20:00", Biglietteria.time(20));
		assertEquals("8:30", Biglietteria.time(8.5));
		// the hydrofoils: the day on the Egadi, none with the maestrale
		Biglietteria.Vista port = Biglietteria.view(Biglietteria.Linea.EGADI, calm * 24000 + 1000);
		assertEquals("aperta", port.state());
		assertEquals("7:15", port.next().getFirst());
		assertEquals("vento", Biglietteria.view(Biglietteria.Linea.EGADI, noon(windy)).state());
		assertEquals(Biglietteria.Linea.EGADI, Biglietteria.at(new net.minecraft.core.BlockPos(-173, 1, 453)));
		assertEquals(Biglietteria.Linea.FUNIVIA, Biglietteria.at(new net.minecraft.core.BlockPos(3343, 98, -651)));
		// the trains: the machine in the hall of the station, three a day
		assertEquals(Biglietteria.Linea.TRENO, Biglietteria.at(new net.minecraft.core.BlockPos(462, 7, 80)));
		Biglietteria.Vista train = Biglietteria.view(Biglietteria.Linea.TRENO, calm * 24000 - 6000 + 500);
		assertEquals("aperta", train.state());
		assertEquals("6:00", train.next().getFirst());
		assertEquals(230, train.oneWay());
	}
}
