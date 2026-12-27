package it.trapanimafia.vehicles;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Fuel (phase 19 [UL-21]): consumption, range, the cost of a refill, the reserve. */
class CarburanteTest {
	@Test
	void consumptionAndRange() {
		double scooter = Carburante.range(VehicleType.MOTORINO, Carburante.capacity(VehicleType.MOTORINO), Carburante.FACTOR);
		double car = Carburante.range(VehicleType.UTILITARIA, Carburante.capacity(VehicleType.UTILITARIA), Carburante.FACTOR);
		assertEquals(23.3, scooter, 0.1, "a full scooter goes twenty-odd kilometres of the game");
		assertEquals(66.7, car, 0.1, "a full car sixty-odd");
		assertTrue(Carburante.perBlock(VehicleType.UTILITARIA, 1) * 100_000 == 6, "six litres a hundred kilometres in reality");
		assertTrue(Carburante.reserve(VehicleType.MOTORINO, 0.9));
		assertFalse(Carburante.reserve(VehicleType.MOTORINO, 2));
		assertFalse(Carburante.counts(VehicleType.AUTOBUS), "the buses are not the players' business");
	}

	@Test
	void theCostOfARefill() {
		for (long day = 0; day < 200; day++) {
			long p = Carburante.price(day);
			assertTrue(p >= 172 && p <= 212, "within a tenth of a euro and ninety-two: " + p);
			assertTrue(Math.abs(Carburante.price(day + 1) - p) <= 12, "no leaps from one day to the next: " + p + ", " + Carburante.price(day + 1));
		}
		assertEquals(Math.round(40 * Carburante.price(3)), Carburante.cost(40, 3));
	}
}
