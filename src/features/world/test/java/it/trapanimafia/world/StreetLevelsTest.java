package it.trapanimafia.world;

import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityDataIO;
import it.trapanimafia.world.city.CityEnums.RoadKind;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.city.Polyline2;
import it.trapanimafia.world.geo.TrapaniGrid;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.InputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The streets of the city on the real terrain (NC-9): cut into the hillside, level across, continuous along. */
class StreetLevelsTest {
	private static CityData data;
	private static CityIndex index;

	@BeforeAll
	static void load() throws Exception {
		try (InputStream in = StreetLevelsTest.class.getResourceAsStream("/data/trapani_mafia/city/trapani_city.tpcd")) {
			assertNotNull(in, "bundled city data missing");
			data = CityDataIO.read(in);
		}
		index = new CityIndex(data);
		assertNotNull(TerrainModel.get(), "bundled terrain missing");
	}

	@Test
	void everyRoadThatClaimsAColumnLiesWithinTheSearch() {
		for (Road rd : data.roads()) {
			double reach = StreetLevels.reachDm(rd);
			assertTrue(reach / 10.0 + 2 < StreetLevels.SEARCH, "road " + rd.osmRef() + " reaches " + reach / 10.0 + " blocks");
		}
	}

	/** Within the city (the comune of Trapani up to the foot of the mountain): no jump of more than a block along a street. */
	@Test
	void streetsClimbAtMostOneBlockAtATime() {
		long steps = 0, jumps = 0, worst = 0;
		for (int r = 0; r < data.roads().size(); r++) {
			Road rd = data.roads().get(r);
			if (StreetLevels.reachDm(rd) < 0 || rd.layer() != 0 || rd.kind() == RoadKind.RAIL || rd.kind() == RoadKind.STEPS) {
				continue;
			}
			Polyline2 l = rd.line();
			int px = Integer.MIN_VALUE, pz = 0, pl = 0;
			for (int s = 1; s < l.size(); s++) {
				double ax = l.x(s - 1) / 10.0, az = l.z(s - 1) / 10.0, bx = l.x(s) / 10.0, bz = l.z(s) / 10.0;
				double length = Math.hypot(bx - ax, bz - az);
				for (double t = 0; t <= length; t += 0.5) {
					int x = (int) Math.floor(ax + (bx - ax) * t / Math.max(length, 1e-9));
					int z = (int) Math.floor(az + (bz - az) * t / Math.max(length, 1e-9));
					if (x == px && z == pz || Math.abs(x) > 6000 || z < -4000 || z > 3000 || !CityTerrain.land(data, x, z)) {
						continue;
					}
					int level = StreetLevels.at(data, index, x, z, true);
					if (px != Integer.MIN_VALUE && Math.abs(x - px) + Math.abs(z - pz) == 1) {
						steps++;
						int jump = Math.abs(level - pl);
						if (jump > 1) {
							jumps++;
							worst = Math.max(worst, jump);
						}
					}
					px = x;
					pz = z;
					pl = level;
				}
			}
		}
		assertTrue(steps > 50_000, "steps checked: " + steps);
		assertTrue(jumps <= steps / 100, "jumps of more than a block along the streets: " + jumps + " of " + steps + " (worst " + worst + ")");
	}

	/** A street is level across its carriageway: the two kerbs of a wide street in the old town stand at one level. */
	@Test
	void wideStreetsAreLevelAcross() {
		int pairs = 0, level = 0;
		for (int r = 0; r < data.roads().size(); r++) {
			Road rd = data.roads().get(r);
			if (!StreetLevels.carriageway(rd) || rd.widthDm() < 60 || rd.layer() != 0) {
				continue;
			}
			Polyline2 l = rd.line();
			for (int s = 1; s < l.size(); s++) {
				double ax = l.x(s - 1), az = l.z(s - 1), bx = l.x(s), bz = l.z(s);
				double length = Math.hypot(bx - ax, bz - az);
				if (length < 40) {
					continue;
				}
				double mx = (ax + bx) / 2, mz = (az + bz) / 2, nx = -(bz - az) / length, nz = (bx - ax) / length;
				double off = StreetLevels.halfWidthDm(rd) - 6;
				int x1 = (int) Math.floor((mx + nx * off) / 10.0), z1 = (int) Math.floor((mz + nz * off) / 10.0);
				int x2 = (int) Math.floor((mx - nx * off) / 10.0), z2 = (int) Math.floor((mz - nz * off) / 10.0);
				if (Math.abs(x1) > 6000 || z1 < -4000 || z1 > 3000 || !CityTerrain.land(data, x1, z1) || !CityTerrain.land(data, x2, z2)) {
					continue;
				}
				StreetLevels.Pick a = StreetLevels.pick(data, index, x1, z1, true), b = StreetLevels.pick(data, index, x2, z2, true);
				if (a.road() != r || b.road() != r || a.segment != s || b.segment != s) {
					continue; // another street crosses here, or the other leg of a hairpin bend is nearer
				}
				pairs++;
				int la = StreetLevels.level(data, a, x1, z1, true), lb = StreetLevels.level(data, b, x2, z2, true);
				assertTrue(Math.abs(la - lb) <= 1, "street " + rd.osmRef() + " tilts across by " + Math.abs(la - lb) + " at " + x1 + "," + z1);
				if (la == lb) {
					level++;
				}
			}
		}
		assertTrue(pairs > 500, "street sections checked: " + pairs);
		assertTrue(level >= pairs * 9 / 10, "level across: " + level + " of " + pairs);
	}

	/** The slabs of the Corso go on over the lanes that cross it: in the game there was a patch of asphalt at every corner (30 December 2026). */
	@Test
	void thePavingOfTheCorsoIsWhole() {
		int looked = 0, cut = 0;
		StringBuilder by = new StringBuilder();
		for (int r = 0; r < data.roads().size(); r++) {
			Road rd = data.roads().get(r);
			if (rd.kind() != it.trapanimafia.world.city.CityEnums.RoadKind.PEDESTRIAN || rd.name() < 0 || !"Corso Vittorio Emanuele".equals(data.string(rd.name()))) {
				continue;
			}
			Polyline2 l = rd.line();
			for (int s = 1; s < l.size(); s++) {
				double dx = l.x(s) - l.x(s - 1), dz = l.z(s) - l.z(s - 1), length = Math.hypot(dx, dz);
				for (double at = 0; at < length; at += 10) {
					for (int side = -1; side <= 1; side++) {
						double off = side * Math.max(0, StreetLevels.halfWidthDm(rd) - 8);
						int x = (int) Math.floor((l.x(s - 1) + dx * at / length - dz / length * off) / 10), z = (int) Math.floor((l.z(s - 1) + dz * at / length + dx / length * off) / 10);
						int road = StreetLevels.pick(data, index, x, z, true).road();
						looked++;
						if (road < 0 || data.roads().get(road).kind() != rd.kind()) {
							cut++;
							by.append(x).append(',').append(z).append(road < 0 ? "" : ":" + data.roads().get(road).kind()).append(' ');
						}
					}
				}
			}
		}
		System.out.println("Corso Vittorio Emanuele: " + looked + " punti, " + cut + " non lastricati " + (by.length() > 400 ? by.substring(0, 400) : by));
		assertTrue(looked > 900, "" + looked);
		assertTrue(cut < looked / 25, cut + " of " + looked + ": " + by);
	}

	@Test
	void theCorsoStandsAFewMetresAboveTheSea() {
		int[] corso = null;
		for (Road rd : data.roads()) {
			if (rd.name() >= 0 && "Corso Vittorio Emanuele".equals(data.string(rd.name()))) {
				Polyline2 l = rd.line();
				corso = new int[]{l.x(l.size() / 2) / 10, l.z(l.size() / 2) / 10};
				break;
			}
		}
		assertNotNull(corso, "the Corso in the data");
		int level = StreetLevels.at(data, index, corso[0], corso[1], true);
		assertTrue(level >= TrapaniGrid.SEA_SURFACE_Y + 2 && level <= TrapaniGrid.SEA_SURFACE_Y + 10, "the Corso at Y " + level);
	}

	@Test
	void theWaterKeepsTheDeckLevel() {
		assertEquals(TrapaniGrid.GROUND_Y, StreetLevels.at(data, index, -600, -1500, false));
	}
}
