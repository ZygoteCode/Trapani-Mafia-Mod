package it.trapanimafia.civic;

import com.mojang.serialization.JsonOps;
import it.trapanimafia.world.CityRepository;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Radio Tramontana: the courage of a week on the air, the risks, the place. */
class RadioTest {
	@Test
	void aWeekOnTheAirMakesTheShopkeepersBolder() {
		Radio.Data d = Radio.Data.EMPTY;
		assertEquals(0, d.courage(10));
		for (long day = 10; day < 20; day++) {
			d = d.aired(day);
		}
		assertEquals(Radio.WEEK, d.onAir().size(), "only the last week is kept");
		assertEquals(Radio.COURAGE_MAX, d.courage(19), "never more than the most");
		assertEquals(Radio.COURAGE_PER_DAY, Radio.Data.EMPTY.aired(5).courage(5));
		assertEquals(0, Radio.Data.EMPTY.aired(5).courage(12), "a week later it has passed");
	}

	@Test
	void theFirstDayOfTheWeekIsSafe() {
		for (long day = 0; day < 200; day++) {
			assertEquals(0, Radio.risk(day, 1));
		}
		int broken = 0, threats = 0;
		for (long day = 0; day < 800; day++) {
			int r = Radio.risk(day, 3);
			broken += r == 2 ? 1 : 0;
			threats += r == 1 ? 1 : 0;
		}
		assertTrue(broken > 40 && broken < 160, "the aerial, one day in eight: " + broken);
		assertTrue(threats > 120 && threats < 280, "a message, one day in four: " + threats);
	}

	@Test
	void theRegisterIsKeptAndTheRadioIsInTown() {
		Radio.Data d = new Radio.Data(List.of(3L, 4L), 6, 4);
		var json = Radio.Data.CODEC.encodeStart(JsonOps.INSTANCE, d).getOrThrow();
		assertEquals(d, Radio.Data.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
		assertNotNull(CityRepository.get(), "city data");
		assertNotNull(Radio.place(), "a ground floor for the radio");
	}
}
