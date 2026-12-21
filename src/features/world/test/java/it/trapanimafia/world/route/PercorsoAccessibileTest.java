package it.trapanimafia.world.route;

import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityDataIO;
import it.trapanimafia.world.city.CityEnums.RoadKind;
import it.trapanimafia.world.city.CityFeatures.Road;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The way without steps of phase 19 [UL-39], on the real town: no steps, no steep legs, and an alternative where the usual way takes steps. */
class PercorsoAccessibileTest {
	private static CityData data;
	private static CityIndex index;

	@BeforeAll
	static void load() throws Exception {
		try (InputStream in = PercorsoAccessibileTest.class.getResourceAsStream("/data/trapani_mafia/city/trapani_city.tpcd")) {
			assertNotNull(in, "bundled city data missing");
			data = CityDataIO.read(in);
		}
		index = new CityIndex(data);
	}

	@Test
	void whereTheUsualWayTakesStepsThereIsAnotherWithout() {
		int tried = 0, usualSteps = 0, alternatives = 0;
		for (Road r : data.roads()) {
			if (r.kind() != RoadKind.STEPS || r.line().size() < 2 || tried >= 40) {
				continue;
			}
			double ax = r.line().x(0) / 10.0, az = r.line().z(0) / 10.0, bx = r.line().x(r.line().size() - 1) / 10.0, bz = r.line().z(r.line().size() - 1) / 10.0;
			if (Math.hypot(bx - ax, bz - az) < 6) {
				continue;
			}
			tried++;
			PercorsoAccessibile.Confronto c = PercorsoAccessibile.compare(data, index, ax, az, bx, bz);
			if (c.usual() == null || c.steps() == 0) {
				continue;
			}
			usualSteps++;
			if (c.level() != null) {
				alternatives++;
				assertEquals(0, PercorsoAccessibile.steps(data, c.level()), "no steps on the way without steps");
				StringBuilder why = new StringBuilder();
				StreetGraph.Path p = c.level();
				for (int k = 2; k + 3 < p.size(); k++) {
					double s = PercorsoAccessibile.slope(p.x()[k], p.z()[k], p.x()[k + 1], p.z()[k + 1]);
					if (s > PercorsoAccessibile.MAX_SLOPE && p.way()[k] != StreetGraph.OFF) {
						why.append(" leg ").append(k).append("/").append(p.size()).append(" way=").append(p.way()[k])
								.append(p.way()[k] >= 0 ? " " + data.roads().get(p.way()[k]).kind() : " square").append(String.format(" (%.1f,%.1f)->(%.1f,%.1f) %.3f", p.x()[k], p.z()[k], p.x()[k + 1], p.z()[k + 1], s));
					}
				}
				assertTrue(PercorsoAccessibile.steepest(c.level()) <= PercorsoAccessibile.MAX_SLOPE + 1e-9, "no leg steeper than eight in a hundred:" + why);
				// the usual way weighs the streets (steps and big roads a little more), so the one without steps may come out a few metres shorter, not much
				assertTrue(c.extra() >= -Math.max(5, 0.1 * c.usual().metres()), "the way without steps is never much shorter than the usual one: " + c.extra());
			}
		}
		assertTrue(tried >= 5, "the town has steps: " + tried);
		assertTrue(usualSteps >= 3, "somewhere the usual way goes up or down steps: " + usualSteps);
		assertTrue(alternatives >= 1, "and there is a way round: " + alternatives + " of " + usualSteps);
	}

	@Test
	void inTheFlatTownTheWayWithoutStepsIsNearlyTheSame() {
		Random rng = new Random(39);
		int found = 0;
		double usual = 0, level = 0;
		for (int k = 0; k < 30; k++) {
			double fx = 200 + rng.nextDouble() * 2000, fz = -600 + rng.nextDouble() * 900, tx = 200 + rng.nextDouble() * 2000, tz = -600 + rng.nextDouble() * 900;
			PercorsoAccessibile.Confronto c = PercorsoAccessibile.compare(data, index, fx, fz, tx, tz);
			if (c.usual() == null || c.level() == null) {
				continue;
			}
			found++;
			usual += c.usual().metres();
			level += c.level().metres();
			assertTrue(PercorsoAccessibile.steepest(c.level()) <= PercorsoAccessibile.MAX_SLOPE + 1e-9);
		}
		assertTrue(found >= 20, "most walks of the flat town have a way without steps: " + found);
		assertTrue(level <= usual * 1.15, "and it is hardly longer: " + (int) level + " against " + (int) usual);
	}
}
