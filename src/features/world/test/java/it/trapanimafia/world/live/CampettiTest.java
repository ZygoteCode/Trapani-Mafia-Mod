package it.trapanimafia.world.live;

import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityDataIO;
import it.trapanimafia.world.city.CityEnums.AreaKind;
import it.trapanimafia.world.city.CityFeatures.Area;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.InputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The pitches given back: two goals that look at each other, inside the pitch, and the children have room to run between them. */
class CampettiTest {
	private static CityData data;
	private static CityIndex index;

	@BeforeAll
	static void load() throws Exception {
		try (InputStream in = CampettiTest.class.getResourceAsStream("/data/trapani_mafia/city/trapani_city.tpcd")) {
			assertNotNull(in);
			data = CityDataIO.read(in);
		}
		index = new CityIndex(data);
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
		data.areas().stream().filter(a -> a.kind() == AreaKind.PITCH).map(a -> Campetti.of(a.shape())).filter(java.util.Objects::nonNull)
				.filter(c -> !Campetti.built(data, index, c)).sorted(java.util.Comparator.comparingDouble(c -> Math.hypot(c.x() + 300, c.z() - 100))).limit(10)
				.forEach(c -> System.out.println("    vicino al centro, libero: " + c));
		long built = data.areas().stream().filter(a -> a.kind() == AreaKind.PITCH).map(a -> Campetti.of(a.shape())).filter(java.util.Objects::nonNull)
				.filter(c -> Campetti.built(data, index, c)).count();
		System.out.println("campi coperti da case: " + built);
		assertTrue(fit >= 8, "only " + fit + " of " + pitches + " pitches can take goals");
		assertTrue(inside >= spots * 0.9, "the children would run off the pitch: " + inside + " of " + spots);
	}

	@Test
	void theLinesCloseThePitch() {
		for (Area a : data.areas()) {
			Campetti.Campo c = a.kind() == AreaKind.PITCH ? Campetti.of(a.shape()) : null;
			if (c == null) {
				continue;
			}
			java.util.List<Campetti.Riga> lines = Campetti.righe(c);
			java.util.Set<Long> cells = new java.util.HashSet<>();
			int corners = 0, joints = 0;
			for (Campetti.Riga r : lines) {
				assertTrue(cells.add(((long) r.x() << 32) ^ (r.z() & 0xFFFFFFFFL)), "two pieces in one cell: " + r);
				corners += r.piece().equals("riga_campo_angolo") ? 1 : 0;
				joints += r.piece().equals("riga_campo_t") ? 1 : 0;
				for (Campetti.Porta p : new Campetti.Porta[] {c.a(), c.b()}) {
					for (int[] cell : Campetti.cells(p)) {
						assertFalse(cell[0] == r.x() && cell[1] == r.z(), "a line under a goal: " + r);
					}
				}
			}
			assertEquals(4, corners, "four corners: " + c);
			assertEquals(2, joints, "the halfway line meets both sides: " + c);
			// sides, goal lines without the goals, halfway line, corners
			int expected = 2 * (2 * c.half() - 1) + 3 * (2 * c.wide() - 1) - 2 * 3 + 4;
			assertEquals(expected, lines.size(), "every piece of the lines: " + c);
		}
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
			Campetti.Campo field = Campetti.campo(data, index, x, z);
			if (field != null && Math.hypot(field.x() - x, field.z() - z) <= Campetti.WITHIN) {
				found++;
			}
		}
		assertTrue(tried > 0);
		assertTrue(found >= tried * 0.8, "fifty blocks from a pitch, a free pitch is found: " + found + " of " + tried);
		assertEquals(null, Campetti.campo(data, index, 100_000, 100_000), "nothing far from town");
	}
}
