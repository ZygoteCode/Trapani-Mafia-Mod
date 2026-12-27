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

	/** What is judged is what the hands did, not what somebody says they did (phase 32 [NC3-344]). */
	@Test
	void theServerMakesItAgain() {
		java.util.SplittableRandom luck = new java.util.SplittableRandom(8);
		int[] grades = new int[4];
		for (long seed = 0; seed < 200; seed++) {
			Retroincastro.Opera o = new Retroincastro.Opera(seed);
			java.util.List<Integer> all = new java.util.ArrayList<>();
			int tick = 10, shaky = (int) (seed % 5);
			while (!o.finita() && all.size() < Retroincastro.COLPI * 2) {
				all.add(tick);
				int late = shaky == 0 ? 0 : luck.nextInt(shaky * 2);
				while (o.grano > o.fori[o.foro] + 0.008f || late-- > 0) { // they file until it looks right, and a little longer
					o.lima(++tick);
				}
				if (tick == all.getLast()) {
					o.lima(++tick);
				}
				all.add(tick);
				o.prova();
				tick += 5 + luck.nextInt(20);
			}
			int[] strokes = all.stream().mapToInt(n -> n).toArray();
			float[] again = Retroincastro.rifatta(seed, strokes, tick);
			assertArrayEquals(o.errori, again, "seed " + seed);
			grades[Retroincastro.grade(again)]++;
			assertEquals(null, Retroincastro.rifatta(seed, strokes, strokes[strokes.length - 1] - 1), "in less time than they have sat there");
		}
		assertTrue(grades[3] > 30, "a steady hand makes " + grades[3] + " fine pendants of 200");
		assertTrue(grades[0] + grades[1] + grades[2] > 20, "a shaky hand does as well as a steady one");
		assertEquals(0, Retroincastro.grade(Retroincastro.rifatta(3, new int[] {5, 2}, 100)), "backwards");
		assertEquals(0, Retroincastro.grade(Retroincastro.rifatta(3, new int[] {5}, 100)), "half a gesture");
		assertEquals(0, Retroincastro.grade(Retroincastro.rifatta(3, new int[] {}, 100)), "nothing at all");
		assertEquals(0, Retroincastro.grade(Retroincastro.rifatta(3, new int[Retroincastro.COLPI * 2 + 2], 100)), "too many");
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
