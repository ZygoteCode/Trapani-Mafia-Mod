package it.trapanimafia.world.live.funivia;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.CityWeather;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.TerrainModel;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityFeatures.Building;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The cableway of Erice: the rope over the mountain, the cabins one after the other, the hours, the wind. */
class LineaTest {
	/** How tall a cabin is under its floor. */
	private static final double UNDER = 0.45;

	@Test
	void theCabinsTouchNothing() {
		CityData data = CityRepository.get().data();
		double least = 99, roof = 99;
		for (double s = 16; s < Linea.LENGTH - 18; s++) {
			for (double side = -4; side <= 4; side++) {
				double[] c = Linea.column(s, side);
				int x = (int) Math.floor(c[0]), z = (int) Math.floor(c[1]), ground = TerrainModel.groundBlock(x, z);
				double under = Linea.ropeY(s) - Linea.HANG - UNDER - ground - 1;
				if (s > 60 && s < Linea.LENGTH - 110) {
					least = Math.min(least, under);
					assertTrue(under > 3.2, "over the ground at " + s + ": " + under);
				}
				for (int b : CityRepository.get().index().buildings(x, z, x, z)) {
					Building building = data.buildings().get(b);
					if (building.shape().containsBlock(x, z)) {
						roof = Math.min(roof, under - building.height());
						assertTrue(under - building.height() > 0.6, "over the roof of " + building.osmRef() + " at " + s + ": " + (under - building.height()));
					}
				}
			}
		}
		System.out.printf("funivia: %.2f blocchi al tick, %.0f secondi di viaggio, almeno %.1f dal suolo e %.1f dai tetti%n", Linea.FAST, Linea.RIDE / 20, least, roof);
	}

	@Test
	void thePylonsAreWhereTheyAre() {
		assertEquals(17, Linea.PILONI.size());
		double[][] osm = {{3431.4, -680.4}, {4405.2, -1124.3}, {5965.9, -1835.9}};
		int[] number = {0, 8, 16};
		for (int k = 0; k < osm.length; k++) {
			Linea.Pilone p = Linea.PILONI.get(number[k]);
			// they are not quite in a row on the map, as the rope wants them
			assertTrue(Math.hypot(p.x() - osm[k][0], p.z() - osm[k][1]) < 7, p + " is not at " + osm[k][0] + ", " + osm[k][1]);
		}
		for (Linea.Pilone p : Linea.PILONI) {
			double high = p.rope() - TerrainModel.groundBlock(p.x(), p.z());
			assertTrue(high > 9 && high < 34, p + " is " + high + " high");
		}
	}

	@Test
	void aCabinNeverJumps() {
		for (boolean[] store : new boolean[][] {{false, false}, {true, true}}) {
			Linea.Punto before = Linea.at(0, store[0], store[1]);
			for (double t = 1; t < 2 * Linea.RIDE; t++) {
				Linea.Punto now = Linea.at(t, store[0], store[1]);
				double step = Math.hypot(now.x() - before.x(), now.z() - before.z()), up = Math.abs(now.y() - before.y());
				assertTrue(step < Linea.FAST + 0.01 && up < 0.5, "at " + t + ": " + step + ", " + up);
				assertTrue(Math.abs(net.minecraft.util.Mth.wrapDegrees(now.yaw() - before.yaw())) < 2, "turns at " + t);
				before = now;
			}
			if (!store[0]) {
				Linea.Punto first = Linea.at(0, false, false);
				assertTrue(Math.hypot(before.x() - first.x(), before.z() - first.z()) < 0.2, "the ring is not closed");
			}
		}
		// at the platforms the floor of the cabin is as high as they are
		assertEquals(Linea.VALLE_FLOOR + Linea.STEP, Linea.at(Linea.atPlatform() - 5, false, false).y(), 0.01);
		assertEquals(Linea.MONTE_FLOOR + Linea.STEP, Linea.at(Linea.RIDE - 5, false, false).y(), 0.01);
		assertEquals(Linea.HALF, Linea.at(Linea.RIDE / 2, false, false).side(), 1e-6);
		assertEquals(-Linea.HALF, Linea.at(Linea.RIDE * 1.5, false, false).side(), 1e-6);
	}

	@Test
	void theDayOfTheCableway() {
		int open = 0, wind = 0;
		for (long day = 0; day < 280; day++) {
			double[] hours = Funivia.hours(day);
			assertEquals(hours == null, Funivia.shut(day) != null);
			open += hours == null ? 0 : 1;
			wind += Funivia.shut(day) == Funivia.Stato.VENTO ? 1 : 0;
			if (CityWeather.of(day) == CityWeather.Wind.MAESTRALE) {
				assertNull(hours, "it runs in the wind");
			}
			if (hours != null && CityCalendar.weekday(day) == 0 && !CityCalendar.holiday(day)) {
				assertEquals(14, hours[0], "on Mondays");
			}
		}
		assertTrue(open > 200 && wind > 25, open + " days open, " + wind + " of wind");
		long day = calm();
		double noon = day * 24000.0 + 8000;
		List<Funivia.Cabina> all = Funivia.at(noon);
		assertTrue(all.size() >= 20, "cabins at two in the afternoon: " + all.size());
		for (int a = 0; a < all.size(); a++) {
			for (int b = 0; b < a; b++) {
				Linea.Punto p = all.get(a).at(), q = all.get(b).at();
				assertTrue(Math.hypot(p.x() - q.x(), p.z() - q.z()) > 4, "two cabins in the same place");
			}
			assertTrue(all.get(a).number() >= 1 && all.get(a).number() <= Funivia.CABINS);
		}
	}

	@Test
	void theOnesOfTheMorningComeOutOfTheStore() {
		long day = calm();
		double open = day * 24000.0 - 6000 + Funivia.hours(day)[0] * 1000;
		int seen = 0;
		for (double t = open - 500; t < open + 3000; t += 3) {
			int now = Funivia.at(t).size();
			assertTrue(Math.abs(now - seen) <= 2 || t == open - 500, now + " after " + seen);
			seen = now;
		}
		assertTrue(seen >= 12, "cabins three hours after the opening: " + seen);
		// whoever is on it when it shuts comes to the end of the way
		double shut = day * 24000.0 - 6000 + Funivia.hours(day)[1] * 1000;
		long last = (long) Math.floor((shut - 1) / Funivia.EVERY);
		assertNotNull(Funivia.ride(last, shut + 4000));
		assertTrue(Funivia.running(shut + 4000));
	}

	/** A Wednesday without wind, after one without wind. */
	private static long calm() {
		for (long day = 7; ; day++) {
			if (CityCalendar.weekday(day) == 2 && Funivia.hours(day) != null && Funivia.hours(day - 1) != null) {
				return day;
			}
		}
	}
}
