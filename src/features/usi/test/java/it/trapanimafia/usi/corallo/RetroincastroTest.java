package it.trapanimafia.usi.corallo;

import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.gen.OurPlaces;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The retroincastro: the same holes for the same seed, the file, the fit, the grade; and the workshop in the old town. */
class RetroincastroTest {
	@Test
	void theHolesAndTheFile() {
		float[] a = Retroincastro.holes(42), b = Retroincastro.holes(42);
		assertArrayEquals(a, b, "the client and the server see the same plate");
		for (float h : a) {
			assertTrue(h >= 0.5f && h <= 0.9f);
		}
		// a patient hand reaches any hole within the tolerance: the file never takes more in a tick than the room there is
		float most = 0;
		for (int t = 0; t < 200; t++) {
			most = Math.max(most, Retroincastro.filed(t));
		}
		assertTrue(most < Retroincastro.TIGHT + Retroincastro.LOOSE, "a stroke of the file is finer than the room in a hole: " + most);
	}

	@Test
	void inTooBigOrLost() {
		assertEquals(1, Retroincastro.fit(0.62f, 0.6f));
		assertEquals(0, Retroincastro.fit(0.7f, 0.6f), "still too big");
		assertEquals(-1, Retroincastro.fit(0.5f, 0.6f), "too small: it wobbles");
	}

	@Test
	void theGradeOfThePendant() {
		float[] perfect = new float[Retroincastro.HOLES];
		assertEquals(3, Retroincastro.grade(perfect));
		float[] good = perfect.clone();
		good[3] = Float.NaN;
		good[1] = 0.02f;
		assertEquals(2, Retroincastro.grade(good));
		float[] crooked = perfect.clone();
		Arrays.fill(crooked, 0.03f);
		crooked[0] = Float.NaN;
		crooked[1] = Float.NaN;
		assertEquals(1, Retroincastro.grade(crooked));
		float[] lost = new float[Retroincastro.HOLES];
		Arrays.fill(lost, Float.NaN);
		assertEquals(0, Retroincastro.grade(lost));
		assertEquals(0, Retroincastro.grade(new float[] {0, 0}), "a plate of the wrong size from a client is nothing");
	}

	@Test
	void theWorkshopIsInTheOldTown() {
		CityRepository.Loaded city = CityRepository.get();
		boolean found = false;
		for (OurPlaces.Place p : OurPlaces.all(city.data(), city.index())) {
			found |= p.name().equals(Bottega.NAME);
		}
		assertTrue(found, "a ground floor for the coral maker");
	}
}
