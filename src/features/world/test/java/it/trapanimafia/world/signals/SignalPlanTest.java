package it.trapanimafia.world.signals;

import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityDataIO;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.signals.SignalPlan.Lamp;
import it.trapanimafia.world.signals.SignalPlan.Signal;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SignalPlanTest {
	private static CityData data;
	private static CityIndex index;

	@BeforeAll
	static void load() throws Exception {
		try (InputStream in = SignalPlanTest.class.getResourceAsStream("/data/trapani_mafia/city/trapani_city.tpcd")) {
			assertNotNull(in);
			data = CityDataIO.read(in);
		}
		index = new CityIndex(data);
	}

	@Test
	void trafficLightsStandAtTheRealPositionsWithPolesOnTheSidewalk() {
		List<Signal> plan = SignalPlan.plan(data, index);
		assertTrue(plan.size() >= 5, "traffic lights from OpenStreetMap: " + plan.size());
		assertEquals(plan, SignalPlan.plan(data, index), "deterministic");
		Map<Integer, boolean[]> groups = new HashMap<>();
		for (Signal s : plan) {
			assertTrue(Math.hypot(s.poleX() - s.x(), s.poleZ() - s.z()) < 14, "pole near its light");
			for (int b : index.buildings(s.poleX(), s.poleZ(), s.poleX(), s.poleZ())) {
				Building bd = data.buildings().get(b);
				assertFalse(bd.shape().containsBlock(s.poleX(), s.poleZ()), "pole inside a building");
			}
			assertEquals(1.0, Math.hypot(s.axisX(), s.axisZ()), 1e-6, "unit axis");
			groups.computeIfAbsent(s.junction(), k -> new boolean[2])[s.group()] = true;
		}
		assertTrue(groups.values().stream().anyMatch(g -> g[0] && g[1]), "at least one junction where two streets take turns");
	}

	@Test
	void theCycleIsGreenAmberRedAndCrossingStreetsNeverHaveGreenTogether() {
		Signal a = new Signal(0, 0, 1, 0, 3, 3, 0, 0, 0, 1, 0, true);
		Signal b = new Signal(0, 10, 0, 1, 3, 13, 0, 1, 0, 0, 1, true);
		Map<Lamp, Integer> seconds = new EnumMap<>(Lamp.class);
		for (long t = 0; t < SignalPlan.CYCLE; t++) {
			seconds.merge(SignalPlan.lamp(a, t), 1, Integer::sum);
			assertFalse(SignalPlan.lamp(a, t) != Lamp.RED && SignalPlan.lamp(b, t) != Lamp.RED, "both directions moving at " + t);
		}
		assertEquals(SignalPlan.GREEN, seconds.get(Lamp.GREEN));
		assertEquals(SignalPlan.AMBER, seconds.get(Lamp.AMBER));
		assertEquals(SignalPlan.CYCLE / 2, seconds.get(Lamp.RED));
	}

	@Test
	void driversStopAtTheirRedLightOnly() {
		// a light on an east-west street at x = 100
		Signal light = new Signal(100, 0, 1, 0, 100, 4, 0, 0, 0, 1, 0, true);
		long red = 25, green = 5;
		assertEquals(Lamp.RED, SignalPlan.lamp(light, red));
		assertEquals(Lamp.GREEN, SignalPlan.lamp(light, green));
		List<Signal> near = List.of(light);
		assertTrue(SignalPlan.mustStop(near, 95, 0.5, 1, 0, red), "eastbound, 5 blocks before a red light");
		assertTrue(SignalPlan.mustStop(near, 106, 0.5, -1, 0, red), "westbound, the same light");
		assertFalse(SignalPlan.mustStop(near, 95, 0.5, 1, 0, green), "green: go");
		assertFalse(SignalPlan.mustStop(near, 102, 0.5, 1, 0, red), "already past the light");
		assertFalse(SignalPlan.mustStop(near, 99.5, 0.5, 1, 0, red), "already at the line: clear the junction");
		assertFalse(SignalPlan.mustStop(near, 100.5, -6, 0, 1, red), "crossing traffic follows its own light");
		// a diagonal street of the same junction, its light also ahead and red when ours is green: ours decides
		double d = Math.sqrt(0.5);
		Signal diagonal = new Signal(101, 1, d, d, 103, 3, 0, 1, 0, d, d, true);
		assertEquals(Lamp.RED, SignalPlan.lamp(diagonal, green));
		assertFalse(SignalPlan.mustStop(List.of(diagonal, light), 95, 0.5, 1, 0, green), "the best aligned light decides");
		assertTrue(SignalPlan.mustStop(List.of(diagonal, light), 95, 0.5, 1, 0, red));
		// a light before the junction, for those who go east to it: who comes out of the junction does not stop at it
		Signal before = new Signal(100, 0, 1, 0, 100, 4, 0, 0, 0, 1, 0, false);
		assertTrue(SignalPlan.mustStop(List.of(before), 95, 0.5, 1, 0, red), "towards the junction");
		assertFalse(SignalPlan.mustStop(List.of(before), 106, 0.5, -1, 0, red), "leaving it");
	}

	@Test
	void eachLightLooksAtThoseWhoArrive() {
		int right = 0, plain = 0;
		for (Signal s : SignalPlan.plan(data, index)) {
			assertEquals(1.0, Math.hypot(s.headX(), s.headZ()), 1e-6, "unit heading");
			assertEquals(1.0, Math.abs(s.headX() * s.axisX() + s.headZ() * s.axisZ()), 1e-6, "along its street");
			// the pole on the right of those who arrive, unless a house is in the way
			double side = (s.poleX() + 0.5 - s.x()) * -s.headZ() + (s.poleZ() + 0.5 - s.z()) * s.headX();
			plain++;
			right += side > 0 ? 1 : 0;
		}
		assertTrue(right >= plain * 0.8, "poles on the right: " + right + " of " + plain);
	}
}
