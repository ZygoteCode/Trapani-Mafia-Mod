package it.trapanimafia.dialogue;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.CityWeather;
import it.trapanimafia.residents.model.Activity;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The proverb for the moment: the feast comes first, then the wind, the hour, what one does, the family. */
class DettiTest {
	private static String say(long day, double hour, CityWeather.Wind wind, Activity doing, boolean far, boolean commission) {
		return Detti.of(day, hour, wind, doing, far, commission, 3).id();
	}

	@Test
	void eachMomentItsProverb() {
		long plain = CityCalendar.CYCLE + 21;
		assertEquals("natale", say(CityCalendar.CYCLE + 27, 10, CityWeather.Wind.SCIROCCO, Activity.BAR, true, true), "Christmas before anything");
		assertEquals("agosto", say(CityCalendar.CYCLE + 15, 10, CityWeather.Wind.CALMO, Activity.BAR, false, false));
		assertEquals("testa", say(plain, 10, CityWeather.Wind.SCIROCCO, Activity.BAR, false, true), "under the commission, the fish and its head");
		assertEquals("vento", say(plain, 10, CityWeather.Wind.SCIROCCO, Activity.BAR, false, false));
		assertEquals("alba", say(plain, 5.5, CityWeather.Wind.CALMO, Activity.FISHING, false, false));
		assertEquals("tavola", say(plain, 13, CityWeather.Wind.CALMO, Activity.LUNCH, false, false));
		assertEquals("sera", say(plain, 19, CityWeather.Wind.CALMO, Activity.PASSEGGIATA, false, false));
		assertEquals("gusto", say(plain, 10, CityWeather.Wind.CALMO, Activity.MARKET, false, false));
		assertEquals("lontano", say(plain, 10, CityWeather.Wind.CALMO, Activity.HOME, true, false), "who has a child far away");
		Set<String> any = new HashSet<>();
		for (int d = 0; d < 8; d++) {
			any.add(Detti.of(plain + d % 4, 10, CityWeather.Wind.CALMO, Activity.HOME, false, false, 3).id());
		}
		assertTrue(any.size() >= 3, "on a day like the others, a different one now and then: " + any);
	}
}
