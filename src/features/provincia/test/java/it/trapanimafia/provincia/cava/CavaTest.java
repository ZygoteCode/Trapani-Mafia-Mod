package it.trapanimafia.provincia.cava;

import it.trapanimafia.core.provincia.Mappa;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.gen.Cave;
import it.trapanimafia.world.route.GrandeVia;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The quarry of Custonaci at work (phase 20 [PV-23]), on the ground the generator makes: a floor, a face six high for the wire, room for the machines, and the way out for a lorry. */
class CavaTest {
	private static int floor(double x, double z) {
		return CityTerrain.streetY((int) Math.floor(x), (int) Math.floor(z));
	}

	@Test
	void theYardIsWhereTheMachinesStand() {
		for (double[] at : new double[][] {Cava.FILO, Cava.ESCAVATORE, Cava.PALA}) {
			for (int dz = -2; dz <= 2; dz++) {
				for (int dx = -2; dx <= 2; dx++) {
					assertEquals(Cava.PIANO - 1, floor(at[0] + dx, at[1] + dz), "the floor under a machine at " + (at[0] + dx) + "," + (at[1] + dz));
				}
			}
		}
		// the wire goes up over an edge six blocks higher, six blocks before the machine
		for (int dx = -2; dx <= 1; dx++) {
			assertEquals(Cava.PIANO - 1, floor(Cava.FILO[0] + dx, Cava.FILO[1] + 5.5), "the floor up to the face");
			assertEquals(Cava.PIANO - 1 + Cave.GRADONE, floor(Cava.FILO[0] + dx, Cava.FILO[1] + 6.5), "the edge of the step");
			assertEquals(Cava.PIANO - 1 + Cave.GRADONE, floor(Cava.FILO[0] + dx, Cava.FILO[1] + 9), "and its top");
		}
		// the loader goes eleven blocks ahead, to the west
		for (int k = 0; k <= MacchinaCavaEntity.CORSA + 5; k++) {
			assertEquals(Cava.PIANO - 1, floor(Cava.PALA[0] - k, Cava.PALA[1]), "the way of the loader, " + k);
		}
	}

	@Test
	void whatIsThere() {
		long day = 0;
		while (!Cava.lavora(day)) {
			day++;
		}
		Set<String> taken = new HashSet<>();
		for (var s : Cava.arredo(day)) {
			assertTrue(taken.add(s.x() + "," + s.z()), "two things in one place: " + s.id());
			if (s.x() > 10_000) {
				assertEquals(Cava.PIANO - 1, floor(s.x(), s.z()), "on the floor of the yard: " + s.id());
			}
		}
		assertTrue(taken.size() > 20, "a yard with its things: " + taken.size());
		int most = 0;
		for (long d = 0; d < 60; d++) {
			most = Math.max(most, Cava.inBanchina(d));
			assertTrue(Cava.inBanchina(d) >= 0 && Cava.inBanchina(d) <= 27);
		}
		assertTrue(most >= 12, "enough for a ship: " + most);
	}

	@Test
	void aLorryGetsOut() {
		double[] to = {Cava.PORTO_X, Cava.PORTO_Z};
		GrandeVia.Lunga way = GrandeVia.of(Cava.X, Cava.Z, to[0], to[1], true);
		assertNotNull(way, "a road to Trapani");
		System.out.println("cava: al porto " + (int) Mappa.get().via(Cava.X, Cava.Z, to[0], to[1], Set.of()).metri() + " m");
		CityRepository.Loaded city = CityRepository.get();
		double near = city.data().roads().stream().filter(r -> r.kind().carriesCars()).mapToDouble(r -> r.line().distance(to[0] * 10, to[1] * 10) / 10).min().orElse(999);
		assertTrue(near < 8, "a road by the quay: " + near);
		assertTrue(CityTerrain.land(city, (int) to[0], (int) to[1]) && !CityTerrain.built(city.data(), city.index(), (int) to[0], (int) to[1]), "on the ground, in the open");
		// from the yard to the track: never more than a block at a time
		int before = floor(14_503, -6795.5);
		for (double x = 14_503; x >= 14_488; x -= 1) {
			int y = floor(x, -6796);
			assertTrue(Math.abs(y - before) <= 1, "a step of " + (y - before) + " at " + x);
			before = y;
		}
	}

	@Test
	void theQuarriesOfTheProvince() {
		List<int[]> spots = List.of(new int[] {14_518, -6782}, new int[] {16_800, -3600}, new int[] {25_600, 13_700});
		for (int[] at : spots) {
			Cave.Cava c = Cave.at(CityRepository.at(at[0], at[1]).data(), at[0], at[1]);
			assertNotNull(c, at[0] + "," + at[1]);
			int steps = 0;
			for (int k = -120; k < 120; k++) {
				int a = Cave.y(CityRepository.at(at[0] + k, at[1]).data(), at[0] + k, at[1]), b = Cave.y(CityRepository.at(at[0] + k + 1, at[1]).data(), at[0] + k + 1, at[1]);
				steps += a != Integer.MIN_VALUE && b != Integer.MIN_VALUE && Math.abs(a - b) >= 4 ? 1 : 0;
			}
			System.out.println("cava " + at[0] + "," + at[1] + ": " + c.marmo() + " " + c.viva() + ", gradoni in 240 m: " + steps);
			assertTrue(steps >= 1, "cut in steps");
		}
	}
}
