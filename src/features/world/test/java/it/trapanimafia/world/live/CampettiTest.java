package it.trapanimafia.world.live;

import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityDataIO;
import it.trapanimafia.world.city.CityEnums.AreaKind;
import it.trapanimafia.world.city.CityFeatures.Area;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.InputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The pitches given back: two goals that look at each other, inside the pitch, and the children have room to run between them. */
class CampettiTest {
	private static CityData data;

	@BeforeAll
	static void load() throws Exception {
		try (InputStream in = CampettiTest.class.getResourceAsStream("/data/trapani_mafia/city/trapani_city.tpcd")) {
			assertNotNull(in);
			data = CityDataIO.read(in);
		}
	}

	@Test
	void theGoalsStandAtTheEndsLookingAtEachOther() {
		int pitches = 0, fit = 0, spots = 0, inside = 0;
		for (Area a : data.areas()) {
			if (a.kind() != AreaKind.PITCH) {
				continue;
			}
			pitches++;
			Campetti.Campo c = Campetti.of(a.shape());
			if (c == null) {
				continue;
			}
			fit++;
			assertEquals(c, Campetti.of(a.shape()), "the same every time");
			assertEquals(-c.a().dx(), c.b().dx());
			assertEquals(-c.a().dz(), c.b().dz());
			assertEquals(2 * c.half(), Math.abs(c.b().x() - c.a().x()) + Math.abs(c.b().z() - c.a().z()), "the goals are as far as the length");
			assertTrue(c.half() >= 6 && c.wide() >= 3, "room to play: " + c);
			for (Campetti.Porta p : new Campetti.Porta[] {c.a(), c.b()}) {
				// the mouth looks at the middle
				assertTrue((c.x() - p.x()) * p.dx() + (c.z() - p.z()) * p.dz() > 0, "a goal turned away: " + c);
				for (int[] cell : Campetti.cells(p)) {
					assertTrue(a.shape().containsBlock(cell[0], cell[1]), "a goal out of its pitch: " + c);
				}
			}
			int[] goalA = c.at(-c.half(), 0), goalB = c.at(c.half(), 0);
			assertEquals(c.a().x(), goalA[0]);
			assertEquals(c.a().z(), goalA[1]);
			assertEquals(c.b().x(), goalB[0]);
			assertEquals(c.b().z(), goalB[1]);
			for (int along = -(c.half() - 1); along < c.half(); along++) {
				for (int across = -(c.wide() - 1); across < c.wide(); across++) {
					int[] at = c.at(along, across);
					spots++;
					inside += a.shape().containsBlock(at[0], at[1]) ? 1 : 0;
				}
			}
		}
		System.out.printf("campi: %d, con le porte %d; dove giocano i bambini, dentro il campo %d su %d%n", pitches, fit, inside, spots);
		assertTrue(fit >= 8, "only " + fit + " of " + pitches + " pitches can take goals");
		assertTrue(inside >= spots * 0.9, "the children would run off the pitch: " + inside + " of " + spots);
	}

	@Test
	void aPropertyFindsThePitchNearIt() {
		int found = 0, tried = 0;
		for (Area a : data.areas()) {
			if (a.kind() != AreaKind.PITCH || Campetti.of(a.shape()) == null) {
				continue;
			}
			double[] c = a.shape().centroid();
			int x = (int) (c[0] / 10) + 40, z = (int) (c[1] / 10) - 30;
			tried++;
			Campetti.Campo field = Campetti.campo(data, x, z);
			if (field != null && Math.hypot(field.x() - x, field.z() - z) <= Campetti.WITHIN) {
				found++;
			}
		}
		assertTrue(tried > 0);
		assertEquals(tried, found, "fifty blocks from a pitch, the pitch is found");
		assertEquals(null, Campetti.campo(data, 100_000, 100_000), "nothing far from town");
	}
}
