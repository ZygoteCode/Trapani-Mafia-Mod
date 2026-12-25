package it.trapanimafia.world.guide;

import it.trapanimafia.world.city.CityEnums.PoiKind;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The shutters that come down early when the air of a quarter is heavy. */
class BottegaPrestoTest {
	@AfterEach
	void calm() {
		Bottega.presto(Set.of());
	}

	@Test
	void theHoursAreCut() {
		assertArrayEquals(new double[] {8.5, 13, 16.5, 19.5}, Bottega.taglia(new double[] {8.5, 13, 16.5, 20}, 19.5));
		assertArrayEquals(new double[] {6, 19.5}, Bottega.taglia(new double[] {6, 24}, 19.5));
		assertArrayEquals(new double[] {7, 13}, Bottega.taglia(new double[] {7, 13, 20, 24}, 19.5));
		assertArrayEquals(new double[] {}, Bottega.taglia(new double[] {20, 26}, 19.5));
	}

	@Test
	void onlyThoseShops() {
		long ref = 0;
		for (long k = 1; k < 400 && ref == 0; k++) { // one that is open that evening
			ref = Bottega.aperta(PoiKind.BAR, k, 10, 20.5) ? k : 0;
		}
		assertTrue(ref > 0);
		Bottega.presto(Set.of(ref));
		assertFalse(Bottega.aperta(PoiKind.BAR, ref, 10, 20.5));
		assertTrue(Bottega.aperta(PoiKind.BAR, ref, 10, 19) || !Bottega.aperta(PoiKind.BAR, ref, 10, 18.9));
		Bottega.presto(Set.of(ref + 1));
		assertTrue(Bottega.aperta(PoiKind.BAR, ref, 10, 20.5));
	}
}
