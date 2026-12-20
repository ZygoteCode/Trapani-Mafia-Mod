package it.trapanimafia.civic;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The tank of a home (phase 19 [UL-6]): it fills in the windows, empties with use, never below nothing or above its size; the autoclave fills it faster. */
class CisternaCasaTest {
	@Test
	void fillsAndEmpties() {
		CisternaCasa.Cisterna c = new CisternaCasa.Cisterna(1000, 200);
		CisternaCasa.Cisterna wet = CisternaCasa.step(c, 4, true, true, false, 2);
		assertEquals(200 + 2 * TurniIdrici.REFILL - 4 * TurniIdrici.USE_SAVING * 2, wet.level(), 1e-9, "filled from the mains, used by four");
		assertEquals(1000, CisternaCasa.step(c, 4, true, false, false, 20).level(), 1e-9, "never more than its size");
		CisternaCasa.Cisterna dry = CisternaCasa.step(c, 4, false, false, false, 10);
		assertEquals(0, dry.level(), 1e-9, "never less than nothing");
		assertTrue(dry.empty());
		assertFalse(CisternaCasa.flows(dry, false), "empty tank, no mains: the tap coughs air");
		assertTrue(CisternaCasa.flows(dry, true));
		assertTrue(CisternaCasa.flows(c, false), "the tank gives what the mains does not");
		double plain = CisternaCasa.step(c, 0, true, false, false, 1).level(), pump = CisternaCasa.step(c, 0, true, false, true, 1).level();
		assertEquals(2 * (plain - 200), pump - 200, 1e-9, "the autoclave fills twice as fast");
	}

	@Test
	void aDayWithoutWater() {
		// a family of four with the tank of the old blocks of flats does not get through a dry day saving; with the big tank it does
		CisternaCasa.Cisterna old = new CisternaCasa.Cisterna(CisternaCasa.OLD, CisternaCasa.OLD), big = new CisternaCasa.Cisterna(CisternaCasa.capacity("serbatoio_grande"), 2000);
		for (int h = 0; h < 32; h++) {
			old = CisternaCasa.step(old, 4, false, true, false, 1);
			big = CisternaCasa.step(big, 4, false, true, false, 1);
		}
		assertTrue(old.empty(), "the old block of flats runs dry");
		assertFalse(big.empty(), "the big tank lasts: " + big.level());
		assertEquals(500, CisternaCasa.capacity("serbatoio_tetto"));
		assertEquals(0, CisternaCasa.capacity("mastello_verde"));
	}
}
