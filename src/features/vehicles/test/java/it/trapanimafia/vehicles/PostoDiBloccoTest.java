package it.trapanimafia.vehicles;

import it.trapanimafia.world.CityRepository;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The checkpoint: two evenings a week, on a real road into town. */
class PostoDiBloccoTest {
	@Test
	void twoEveningsOnARealRoad() {
		assertTrue(PostoDiBlocco.on(1, 22) && PostoDiBlocco.on(5, 21.5));
		assertFalse(PostoDiBlocco.on(1, 20), "before nine");
		assertFalse(PostoDiBlocco.on(2, 22), "not on Wednesday");
		assertNotNull(CityRepository.get(), "city data");
		for (long week = 0; week < 2; week++) {
			assertNotNull(PostoDiBlocco.where(week * 7 + 1), "the road of week " + week);
		}
	}
}
