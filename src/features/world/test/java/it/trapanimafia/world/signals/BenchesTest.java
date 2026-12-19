package it.trapanimafia.world.signals;

import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityDataIO;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BenchesTest {
	private static CityData data;
	private static CityIndex index;

	@BeforeAll
	static void load() throws Exception {
		try (InputStream in = BenchesTest.class.getResourceAsStream("/data/trapani_mafia/city/trapani_city.tpcd")) {
			assertNotNull(in);
			data = CityDataIO.read(in);
		}
		index = new CityIndex(data);
	}

	@Test
	void mostRealBenchesGetTwoSeatsOffTheCarriagewayFacingTheStreet() {
		long real = data.pois().stream().filter(p -> p.kind() == PoiKind.BENCH).count();
		List<Benches.Bench> benches = Benches.plan(data, index);
		assertTrue(real >= 50, "benches in the OSM data: " + real);
		assertTrue(benches.size() >= real * 0.7, "benches placed: " + benches.size() + " of " + real);
		for (Benches.Bench b : benches) {
			assertEquals(1, Math.abs(b.axisX()) + Math.abs(b.axisZ()), "two seats side by side");
			assertEquals(1, Math.abs(b.fx()) + Math.abs(b.fz()), "a cardinal facing");
			assertEquals(0, b.axisX() * b.fx() + b.axisZ() * b.fz(), "the seats run across the facing direction");
			for (int k = -1; k <= 2; k++) {
				int x = b.ax() + b.axisX() * k, z = b.az() + b.axisZ() * k;
				assertFalse(BusStops.insideBuilding(data, index, x, z), "bench cell inside a building at " + x + "," + z);
				assertTrue(BusStops.offCarriageway(data, index, x + 0.5, z + 0.5), "bench cell on the carriageway at " + x + "," + z);
				assertFalse(Benches.byBarrier(data, index, x + 0.5, z + 0.5), "bench cell against a wall at " + x + "," + z);
			}
		}
		assertEquals(benches, Benches.plan(data, index), "deterministic");
	}

	@Test
	void theNearestBenchIsFoundWithinRange() {
		Benches.Bench any = Benches.of(data, index).getFirst();
		assertEquals(any, Benches.nearest(Benches.of(data, index), any.ax() + 0.5, any.az() + 0.5, 5));
		assertEquals(null, Benches.nearest(List.of(any), any.ax() + 100, any.az(), 18));
	}
}
