package it.trapanimafia.vehicles;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The aisle of the bus: places on foot after the seats, the feet on the floor; the two steps of the door, up and down. */
class AutobusAPiediTest {
	@Test
	void theAisle() {
		VehicleType bus = VehicleType.AUTOBUS;
		assertEquals(8, bus.seatCount());
		assertEquals(14, bus.places());
		for (int i = bus.seatCount(); i < bus.places(); i++) {
			float[] p = bus.place(i);
			assertTrue(Math.abs(p[0]) < 0.2f, "in the aisle, between the seats");
			assertEquals(Passeggeri.FLOOR, p[1], 0.01, "the feet on the floor");
			assertTrue(p[2] > -3.4f && p[2] < 2.8f, "inside the bus");
		}
		assertEquals(bus.seat(3)[0], bus.place(3)[0], "the seats come first");
		assertEquals(VehicleType.MINIBUS.seatCount(), VehicleType.MINIBUS.places(), "the small bus has no aisle to stand in");
		assertEquals(VehicleType.UTILITARIA.seatCount(), VehicleType.UTILITARIA.places());
	}

	@Test
	void twoStepsUpAndDown() {
		Vec3 road = new Vec3(10, 64, 20), floor = new Vec3(11.4, 64 + Passeggeri.FLOOR, 20.2);
		assertEquals(road, Passeggeri.onTheStep(road, floor, 0));
		assertEquals(floor, Passeggeri.onTheStep(road, floor, 1));
		assertEquals(floor, Passeggeri.onTheStep(road, floor, 3), "and stays there");
		double last = road.y;
		for (int k = 1; k <= Passeggeri.STEP_TICKS; k++) {
			Vec3 at = Passeggeri.onTheStep(road, floor, k / (double) Passeggeri.STEP_TICKS);
			assertTrue(at.y >= last - 1e-9, "always up");
			last = at.y;
		}
		Vec3 half = Passeggeri.onTheStep(road, floor, 0.5);
		assertEquals(64 + Passeggeri.FLOOR / 2, half.y, 1e-9, "the first step done halfway");
		assertEquals(10.7, half.x, 1e-9, "along evenly");
		Vec3 down = Passeggeri.onTheStep(floor, road, 0.25);
		assertTrue(down.y < floor.y && down.y > road.y, "and down the same way");
	}
}
