package it.trapanimafia.justice;

import it.trapanimafia.vehicles.VehicleType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The helmet on two and three wheels, not in a car or on the bus. */
class CascoTest {
	@Test
	void helmetOnTwoWheels() {
		assertTrue(Casco.needsHelmet(VehicleType.MOTORINO));
		assertTrue(Casco.needsHelmet(VehicleType.MOTOCARRO));
		assertFalse(Casco.needsHelmet(VehicleType.UTILITARIA));
		assertFalse(Casco.needsHelmet(VehicleType.AUTOBUS));
	}
}
