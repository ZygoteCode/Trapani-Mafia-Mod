package it.trapanimafia.world;

import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.city.Polyline2;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The Lungomare Dante Alighieri as in its photographs: a wide street, the red pavement, the parapet over the boulders and the beaches. */
class LungomareTest {
	private static CityRepository.Loaded city;
	private static CityData data;
	private static Lungomare sea;
	private static Lungomare.Wall wall;

	@BeforeAll
	static void load() {
		city = CityRepository.get();
		assertNotNull(city, "bundled city data missing");
		data = city.data();
		sea = Lungomare.of(data);
		wall = sea.walls().getFirst();
	}

	/** A point of the wall every {@code step} blocks and the normal to it towards the sea: {x, z, nx, nz}. */
	private static void along(double step, java.util.function.Consumer<double[]> each) {
		Polyline2 l = wall.line();
		double rest = 3;
		for (int s = 1; s < l.size(); s++) {
			double ax = l.x(s - 1) / 10.0, az = l.z(s - 1) / 10.0, ux = l.x(s) / 10.0 - ax, uz = l.z(s) / 10.0 - az, len = Math.hypot(ux, uz);
			for (; rest < len; rest += step) {
				each.accept(new double[] {ax + ux / len * rest, az + uz / len * rest, -uz / len * wall.side(), ux / len * wall.side()});
			}
			rest -= len;
		}
	}

	@Test
	void itIsTheWallOfTheLungomare() {
		Road street = data.roads().get(wall.road());
		assertEquals("Lungomare Dante Alighieri", data.string(street.name()));
		assertTrue(wall.line().lengthMetres() > 1100, "metres of wall: " + wall.line().lengthMetres());
		int wide = 0;
		for (Road r : data.roads()) {
			if (r.name() >= 0 && data.string(r.name()).equals("Lungomare Dante Alighieri") && wall.line().distance(r.line().x(0), r.line().z(0)) < 200) {
				assertTrue(r.widthDm() >= 90 && r.widthDm() <= 140, "the cars go and park on " + r.widthDm() / 10.0 + " m");
				wide++;
			}
		}
		assertTrue(wide >= 3, "pieces of the street along the wall: " + wide);
		assertFalse(sea.near(3000, 3000, 3016, 3016), "there is none inland");
	}

	/** From the street to the sea: the pavement, the parapet, what is under the wall, each at its level. */
	@Test
	void fromTheStreetToTheSea() {
		int[] count = new int[4];
		along(4, p -> {
			count[0]++;
			Lungomare.Place parapet = sea.at((int) Math.floor(p[0]), (int) Math.floor(p[1]));
			count[1] += parapet != null && parapet.part() == Lungomare.Part.PARAPET ? 1 : 0;
			int px = (int) Math.floor(p[0] - 1.9 * p[2]), pz = (int) Math.floor(p[1] - 1.9 * p[3]);
			Lungomare.Place pavement = sea.at(px, pz);
			if (pavement != null && pavement.part() == Lungomare.Part.PAVEMENT) {
				count[2]++;
				int axis = CityTerrain.streetY((int) Math.floor(p[0] - 8 * p[2]), (int) Math.floor(p[1] - 8 * p[3]));
				assertTrue(Math.abs(axis - CityTerrain.streetY(px, pz)) <= 1, "the pavement at " + px + "," + pz + " is level with the street: " + CityTerrain.streetY(px, pz) + " and " + axis);
			}
			int sx = (int) Math.floor(p[0] + 2.6 * p[2]), sz = (int) Math.floor(p[1] + 2.6 * p[3]);
			Lungomare.Place rocks = sea.at(sx, sz);
			if (rocks != null && rocks.part() == Lungomare.Part.ROCKS && CityTerrain.land(data, sx, sz) && !Beaches.sand(data, sx, sz)) {
				assertTrue(CityTerrain.streetY(sx, sz) <= rocks.level() - 2, "the boulders are under the parapet at " + sx + "," + sz);
			}
		});
		System.out.println("lungomare: " + count[0] + " points, parapet " + count[1] + ", pavement " + count[2]);
		assertTrue(count[1] > count[0] * 0.97 && count[2] > count[0] * 0.9, "the pavement and the parapet go on: " + count[1] + ", " + count[2] + " of " + count[0]);
	}

	/** Nobody falls between two pieces of the parapet: each has a side in common with the next. */
	@Test
	void theParapetHasNoHoles() {
		Set<Long> cells = new HashSet<>();
		Polyline2 l = wall.line();
		for (int z = Math.floorDiv(l.minZ, 10) - 2; z <= Math.floorDiv(l.maxZ, 10) + 2; z++) {
			for (int x = Math.floorDiv(l.minX, 10) - 2; x <= Math.floorDiv(l.maxX, 10) + 2; x++) {
				Lungomare.Place p = sea.at(x, z);
				if (p != null && p.part() == Lungomare.Part.PARAPET) {
					cells.add((long) x << 32 | z & 0xFFFFFFFFL);
				}
			}
		}
		int pieces = 0;
		Set<Long> seen = new HashSet<>();
		for (long start : cells) {
			if (!seen.add(start)) {
				continue;
			}
			pieces++;
			java.util.ArrayDeque<Long> todo = new java.util.ArrayDeque<>();
			todo.add(start);
			while (!todo.isEmpty()) {
				long c = todo.poll();
				int x = (int) (c >> 32), z = (int) c;
				for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
					long n = (long) (x + d[0]) << 32 | (z + d[1]) & 0xFFFFFFFFL;
					if (cells.contains(n) && seen.add(n)) {
						todo.add(n);
					}
				}
			}
		}
		System.out.println("parapetto: " + cells.size() + " blocchi in " + pieces + " pezzo");
		assertEquals(1, pieces, "pieces of a parapet that is one");
	}
}
