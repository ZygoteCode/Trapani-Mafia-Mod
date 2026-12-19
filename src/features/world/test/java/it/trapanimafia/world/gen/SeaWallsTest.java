package it.trapanimafia.world.gen;

import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityDataIO;
import it.trapanimafia.world.city.CityEnums.BarrierKind;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.city.Polyline2;
import it.trapanimafia.world.signals.Benches;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SeaWallsTest {
	private static CityData data;
	private static CityIndex index;
	private static SeaWalls.Plan plan;

	@BeforeAll
	static void load() throws Exception {
		try (InputStream in = SeaWallsTest.class.getResourceAsStream("/data/trapani_mafia/city/trapani_city.tpcd")) {
			assertNotNull(in);
			data = CityDataIO.read(in);
		}
		index = new CityIndex(data);
		plan = SeaWalls.plan(data);
	}

	private static Poi poi(String name) {
		for (Poi p : data.pois()) {
			if (p.name() >= 0 && data.string(p.name()).equals(name)) {
				return p;
			}
		}
		throw new AssertionError("no POI named " + name);
	}

	@Test
	void theMuraDiTramontanaAreRampartsAndTheWallsOfEriceAreNot() {
		Poi conco = poi("Bastione Conco");
		int near = 0, ramparts = 0, erice = 0;
		for (int w = 0; w < data.barriers().size(); w++) {
			var b = data.barriers().get(w);
			if (b.kind() != BarrierKind.CITY_WALL) {
				assertFalse(plan.rampart(w), "only city walls can be ramparts: " + w);
				continue;
			}
			if (SeaWalls.distance(b.line(), conco.blockX() + 0.5, conco.blockZ() + 0.5) < 60) {
				near++;
				assertTrue(plan.rampart(w), "the wall " + w + " by the Bastione Conco faces the sea");
			}
			if (b.line().x(0) / 10.0 > 6000) {
				erice++;
				assertFalse(plan.rampart(w), "the walls of Erice stand on the mountain: " + w);
			}
			if (plan.rampart(w)) {
				ramparts++;
			}
		}
		assertTrue(near >= 2, "walls by the Bastione Conco: " + near);
		assertTrue(erice >= 5, "walls of Erice: " + erice);
		assertTrue(ramparts >= 3 && ramparts <= 6, "ramparts: " + ramparts);
	}

	@Test
	void theRocksLieOnTheSeaSideAndThePromenadeStaysAtStreetLevel() {
		int promenade = 0;
		for (Road r : data.roads()) {
			if (r.name() < 0 || !data.string(r.name()).equals("Via Mura di Tramontana Ovest")) {
				continue;
			}
			for (int k = 0; k < r.line().size(); k++) {
				int x = (int) Math.floor(r.line().x(k) / 10.0), z = (int) Math.floor(r.line().z(k) / 10.0);
				promenade++;
				assertFalse(SeaWalls.foreshore(data, index, plan, x, z), "the promenade is lowered at " + x + "," + z);
			}
		}
		assertTrue(promenade >= 5, "points of the promenade: " + promenade);
		for (int w = 0; w < data.barriers().size(); w++) {
			if (!plan.rampart(w)) {
				continue;
			}
			Polyline2 l = data.barriers().get(w).line();
			int seg = longest(l);
			double ax = l.x(seg - 1) / 10.0, az = l.z(seg - 1) / 10.0, bx = l.x(seg) / 10.0, bz = l.z(seg) / 10.0;
			double len = Math.hypot(bx - ax, bz - az), mx = (ax + bx) / 2, mz = (az + bz) / 2;
			double nx = -(bz - az) / len * plan.seaSide()[w], nz = (bx - ax) / len * plan.seaSide()[w];
			int rocks = 0, inland = 0;
			for (int k = 2; k <= 30; k++) {
				if (SeaWalls.foreshore(data, index, plan, (int) Math.floor(mx + nx * k), (int) Math.floor(mz + nz * k))) {
					rocks++;
				}
				if (SeaWalls.foreshore(data, index, plan, (int) Math.floor(mx - nx * k), (int) Math.floor(mz - nz * k))) {
					inland++;
				}
			}
			assertTrue(rocks >= 1, "rocks in front of the rampart " + w);
			assertEquals(0, inland, "the town behind the rampart " + w + " is not lowered");
		}
	}

	@Test
	void theBenchesOnTheMuraLookAtTheSea() {
		Map<Long, Poi> byRef = new HashMap<>();
		for (Poi p : data.pois()) {
			if (p.kind() == PoiKind.BENCH) {
				byRef.put(p.osmRef(), p);
			}
		}
		int onWall = 0;
		for (Benches.Bench b : Benches.plan(data, index)) {
			Poi p = byRef.get(b.ref());
			int[] sea = SeaWalls.towardsSea(data, index, plan, p.blockX() + 0.5, p.blockZ() + 0.5);
			if (sea != null) {
				onWall++;
				assertEquals(sea[0], b.fx(), "bench " + b.ref() + " faces the sea");
				assertEquals(sea[1], b.fz(), "bench " + b.ref() + " faces the sea");
				for (int k = -1; k <= 2; k++) {
					double s = SeaWalls.seaward(data, index, plan, b.ax() + b.axisX() * k + 0.5, b.az() + b.axisZ() * k + 0.5);
					assertTrue(Double.isNaN(s) || s <= 0, "bench " + b.ref() + " off the parapet: " + s);
				}
			}
		}
		assertTrue(onWall >= 1, "benches on the Mura di Tramontana: " + onWall);
	}

	private static int longest(Polyline2 l) {
		int best = 1;
		double bestLen = -1;
		for (int i = 1; i < l.size(); i++) {
			double len = Math.hypot(l.x(i) - l.x(i - 1), l.z(i) - l.z(i - 1));
			if (len > bestLen) {
				bestLen = len;
				best = i;
			}
		}
		return best;
	}
}
