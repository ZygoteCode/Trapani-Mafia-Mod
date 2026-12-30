package it.trapanimafia.world;

import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityDataIO;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.city.Polyline2;
import it.trapanimafia.world.geo.TrapaniGrid;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The raised promenade of the Mura di Tramontana (TF-20) on the real dataset; build/mura.csv is a map of it. */
class WallWalkTest {
	private static final int SEA = TrapaniGrid.SEA_SURFACE_Y;
	private static CityData data;
	private static CityIndex index;
	private static WallWalk walls;

	@BeforeAll
	static void load() throws Exception {
		try (InputStream in = WallWalkTest.class.getResourceAsStream("/data/trapani_mafia/city/trapani_city.tpcd")) {
			assertNotNull(in, "bundled city data missing");
			data = CityDataIO.read(in);
		}
		index = new CityIndex(data);
		walls = WallWalk.of(data);
		assertNotNull(walls, "the promenade in the data");
		List<String> rows = new ArrayList<>();
		for (int z = -40; z < 165; z++) {
			for (int x = -1010; x < -280; x++) {
				double level = walls.level(x, z);
				boolean land = CityTerrain.land(data, x, z);
				String what = !Double.isNaN(level) ? walls.onWay(x, z) ? "way" : walls.onWalk(x, z) ? "walk" : "wall" : walls.shore(x, z) ? land ? "shore" : "sea" : land ? "land" : "sea";
				rows.add(x + ";" + z + ";" + what + ";" + (land || !Double.isNaN(level) ? StreetLevels.at(data, index, x, z, land) - SEA : 0) + ";" + (walls.gate(x, z) >= 0 ? 1 : 0)
						+ ";" + (CityTerrain.built(data, index, x, z) ? 1 : 0));
			}
		}
		Files.createDirectories(Path.of("build"));
		Files.write(Path.of("build/mura.csv"), rows);
	}

	/** Between the wall that holds up the ground and the houses there was a pit in the asphalt, four metres deep (seen in the game, 30 December 2026). */
	@Test
	void noPitsBehindTheWalls() {
		StringBuilder map = new StringBuilder();
		int deep = 0, filled = 0;
		for (int z = 4; z < 22; z++) {
			for (int x = -1000; x < -880; x++) {
				int own = CityTerrain.terrainY(x, z), level = StreetLevels.at(data, index, x, z, CityTerrain.land(data, x, z));
				map.append(walls.shore(x, z) ? '~' : Character.forDigit(Math.clamp(level - SEA, 0, 15), 16));
				filled += level > own && !walls.shore(x, z) ? 1 : 0;
				if (walls.behind(x, z) != Integer.MIN_VALUE && !CityTerrain.built(data, index, x, z)) {
					int high = 0;
					for (int[] d : new int[][] {{6, 0}, {-6, 0}, {0, 6}, {0, -6}}) {
						int there = walls.shore(x + d[0], z + d[1]) ? 0 : StreetLevels.at(data, index, x + d[0], z + d[1], CityTerrain.land(data, x + d[0], z + d[1]));
						high += there > level + 1 ? 1 : 0;
					}
					deep += high == 4 ? 1 : 0;
				}
			}
			map.append('\n');
		}
		System.out.println("il terrapieno, metri sul mare (~ la spiaggia sotto):\n" + map + filled + " colonne rialzate, " + deep + " in fondo a una buca");
		assertEquals(0, deep);
	}

	private static Road road(long osm) {
		return data.roads().stream().filter(r -> r.osmRef() == osm).findFirst().orElseThrow();
	}

	/** Walking along a line: the levels met, never more than a block from one to the next. */
	private static int[] walk(long osm) {
		Polyline2 l = road(osm).line();
		int low = Integer.MAX_VALUE, high = Integer.MIN_VALUE, before = Integer.MIN_VALUE;
		for (int s = 1; s < l.size(); s++) {
			double ax = l.x(s - 1) / 10.0, az = l.z(s - 1) / 10.0, bx = l.x(s) / 10.0, bz = l.z(s) / 10.0, len = Math.hypot(bx - ax, bz - az);
			for (double t = 0; t <= len; t += 0.5) {
				int x = (int) Math.floor(ax + (bx - ax) * t / len), z = (int) Math.floor(az + (bz - az) * t / len);
				int level = StreetLevels.at(data, index, x, z, true) - SEA;
				assertTrue(before == Integer.MIN_VALUE || Math.abs(level - before) <= 1, osm + " jumps from " + before + " to " + level + " at " + x + "," + z);
				before = level;
				low = Math.min(low, level);
				high = Math.max(high, level);
			}
		}
		return new int[] {low, high};
	}

	/** As the laser measured it: from the square at four metres up to six and a half along the walls, eight at the Bastione Conca. */
	@Test
	void thePromenadeClimbsFromTheSquareToTheBastion() {
		int[] levels = walk(162153092L);
		assertEquals(8, levels[1], "its height at the Bastione Conca");
		assertEquals(4, levels[0], "its height on the square of the fish market");
		Polyline2 l = road(162153092L).line();
		int high = 0, n = 0;
		for (int s = 1; s < l.size(); s++) {
			int x = l.x(s) / 10, z = l.z(s) / 10, level = StreetLevels.at(data, index, x, z, true) - SEA;
			if (x < -450 && x > -760) {
				n++;
				high += level == 6 || level == 7 ? 1 : 0;
			}
		}
		assertTrue(n > 3 && high == n, "six or seven metres along the walls: " + high + " of " + n);
	}

	/** The terrace behind the wall between the two bastions, eight metres over the sea or more, and the wall a little over it. */
	@Test
	void theRampartHoldsUpATerrace() {
		for (int[] p : new int[][] {{-825, 6}, {-855, 12}, {-840, 6}, {-915, 14}}) {
			double ground = TerrainModel.get().heightAt(p[0], p[1]);
			assertTrue(ground > 7.5, "the ground at " + p[0] + "," + p[1] + ": " + ground);
		}
	}

	/** The steps of OSM join the streets below, or the beach, to the promenade. */
	@Test
	void theStepsGoUpToIt() {
		for (long osm : new long[] {162275051L, 341786220L, 285115127L, 1243469794L, 1554694888L}) {
			int[] levels = walk(osm);
			assertTrue(levels[0] <= 3 && levels[1] >= 5, osm + " goes from " + levels[0] + " to " + levels[1]);
		}
	}

	/** Below the wall the beach keeps the height of the terrain: a fall of three metres or more. */
	@Test
	void theBeachLiesWellBelow() {
		int edge = 0, deep = 0;
		for (int x = -760; x < -380; x++) {
			for (int z = 40; z < 140; z++) {
				if (Double.isNaN(walls.level(x, z)) || !walls.shore(x, z - 1) || !CityTerrain.land(data, x, z - 1)) {
					continue;
				}
				edge++;
				deep += StreetLevels.at(data, index, x, z, true) - StreetLevels.at(data, index, x, z - 1, true) >= 3 ? 1 : 0;
			}
		}
		assertTrue(edge > 200, "columns of the edge over the beach: " + edge);
		assertTrue(deep >= edge * 0.85, "where it falls three blocks or more: " + deep + " of " + edge);
	}

	/** The two gates go through under the paving with three blocks of air. */
	@Test
	void theGatesPassUnderIt() {
		int through = 0;
		for (int x = -800; x < -660; x++) {
			for (int z = 50; z < 140; z++) {
				double d = walls.gate(x, z);
				if (d < 0 || d > 1 || !walls.onWalk(x, z)) {
					continue;
				}
				through++;
				int floor = walls.gateFloor(x, z), deck = walls.block(x, z);
				assertTrue(deck - floor >= 4, "air under the promenade at " + x + "," + z + ": " + (deck - floor - 1));
			}
		}
		assertTrue(through >= 12, "columns of the promenade over the gates: " + through);
	}

	/** The houses along the promenade stand at its level, in front of their doors. */
	@Test
	void theHousesOfThePromenadeOpenOntoIt() {
		int doors = 0, level = 0;
		for (int b = 0; b < data.buildings().size(); b++) {
			Building building = data.buildings().get(b);
			for (int li = 0; li < building.lots().size(); li++) {
				String street = data.string(building.lots().get(li).street());
				int x = building.lots().get(li).doorX();
				if (street == null || !street.equals("Via Mura di Tramontana Ovest") || x < -780 || x > -420) {
					continue;
				}
				doors++;
				level += CityTerrain.lotY(data, index, b, li) - SEA >= 5 ? 1 : 0;
			}
		}
		assertTrue(doors > 30 && level >= doors * 0.85, "houses level with the promenade: " + level + " of " + doors);
	}
}
