package it.trapanimafia.world;

import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.city.Polyline2;
import it.trapanimafia.world.geo.TrapaniGrid;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** The false humps of the streets (Livellamento): a block up and down again within twenty-five metres, with the bare terrain and after. */
class DossiTest {
	/** The level of the ground of a street at a point of its axis. */
	private interface Quota {
		int at(int road, int segment, double x, double z);
	}

	private static int[] count(CityData data, Quota level) {
		int humps = 0, changes = 0;
		for (int r = 0; r < data.roads().size(); r++) {
			Road rd = data.roads().get(r);
			Polyline2 l = rd.line();
			if (!StreetLevels.carriageway(rd) || rd.layer() != 0 || l.minX < -12000 || l.maxX > 45000 || l.minZ < -18000 || l.maxZ > 20000) {
				continue;
			}
			int last = Integer.MIN_VALUE, way = 0;
			double at = 0, changed = -1000;
			for (int s = 1; s < l.size(); s++) {
				double ax = l.x(s - 1) / 10.0, az = l.z(s - 1) / 10.0, ux = l.x(s) / 10.0 - ax, uz = l.z(s) / 10.0 - az, len = Math.hypot(ux, uz);
				for (double d = 0; d < len; d += 1) {
					int now = level.at(r, s, ax + ux * d / len, az + uz * d / len);
					at += 1;
					if (last != Integer.MIN_VALUE && now != last) {
						int up = Integer.signum(now - last);
						changes++;
						humps += way == -up && at - changed < 25 ? 1 : 0;
						way = up;
						changed = at;
					}
					last = now;
				}
			}
		}
		return new int[] {humps, changes};
	}

	/** Via Ammiraglio Staiti, two carriageways six metres apart: one level across. */
	@Test
	void twoCarriagewaysSideBySideAreOneRoad() {
		CityData data = CityRepository.get().data();
		it.trapanimafia.world.CityIndex index = CityRepository.get().index();
		int points = 0, level = 0;
		for (int r = 0; r < data.roads().size(); r++) {
			Road rd = data.roads().get(r);
			if (rd.name() < 0 || !"Via Ammiraglio Staiti".equals(data.string(rd.name()))) {
				continue;
			}
			Polyline2 l = rd.line();
			for (int s = 1; s < l.size(); s++) {
				double ax = l.x(s - 1) / 10.0, az = l.z(s - 1) / 10.0, ux = l.x(s) / 10.0 - ax, uz = l.z(s) / 10.0 - az, len = Math.hypot(ux, uz);
				for (double d = 3; d < len - 3; d += 4) {
					double x = ax + ux * d / len, z = az + uz * d / len;
					int here = StreetLevels.at(data, index, (int) Math.floor(x), (int) Math.floor(z), true);
					for (double off : new double[] {-6, 6}) {
						int ox = (int) Math.floor(x - uz / len * off), oz = (int) Math.floor(z + ux / len * off);
						if (StreetLevels.pick(data, index, ox, oz, true).road() >= 0) {
							points++;
							level += StreetLevels.at(data, index, ox, oz, true) == here ? 1 : 0;
						}
					}
				}
			}
		}
		System.out.printf("via Ammiraglio Staiti: %d sezioni, %d in piano%n", points, level);
		assertTrue(points > 100 && level >= points * 0.93, "level across: " + level + " of " + points);
	}

	@Test
	void theStreetsHaveNoFalseHumps() {
		CityData data = CityRepository.get().data();
		long t0 = System.nanoTime();
		Livellamento levels = Livellamento.of(data);
		double ms = (System.nanoTime() - t0) / 1e6;
		int[] before = count(data, (r, s, x, z) -> CityTerrain.terrainAt(x, z)), after = count(data, (r, s, x, z) -> {
			int l = levels.level(data, r, s, x * 10, z * 10);
			return l == Integer.MIN_VALUE ? CityTerrain.terrainAt(x, z) : l;
		});
		System.out.printf("dossi finti: %d prima, %d dopo; cambi di livello %d e %d; %d tratti spianati in %.0f ms%n", before[0], after[0], before[1], after[1], levels.flattened, ms);
		assertTrue(after[0] < before[0] / 5, "false humps left: " + after[0] + " of " + before[0]);
		// the real slopes are still there, and nothing went far from the ground
		double worst = 0;
		for (int r = 0; r < data.roads().size(); r++) {
			Polyline2 l = data.roads().get(r).line();
			for (int s = 1; s < l.size(); s++) {
				double x = (l.x(s) + l.x(s - 1)) / 20.0, z = (l.z(s) + l.z(s - 1)) / 20.0;
				int at = levels.level(data, r, s, x * 10, z * 10);
				if (at != Integer.MIN_VALUE && TerrainModel.get().covers(x, z)) {
					worst = Math.max(worst, Math.abs(at - TrapaniGrid.SEA_SURFACE_Y - Math.max(1, TerrainModel.get().heightAt(x, z))));
				}
			}
		}
		assertTrue(worst < 1.9, "a street is within two metres of its ground: " + worst);
	}
}
