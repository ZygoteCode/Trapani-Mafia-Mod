package it.trapanimafia.provincia.fuoco;

import it.trapanimafia.provincia.fuoco.DroneBosco.Lettura;
import it.trapanimafia.provincia.fuoco.Evacuazione.Casa;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The drone of the command post at a great fire [VF-48]. */
class DroneBoscoTest {
	/** Up, down, the battery, up again; never with the maestrale; what it has seen is of use for a minute. */
	@Test
	void aFlightAndTheBattery() {
		DroneBosco d = new DroneBosco();
		assertEquals("pronto", d.stato(5_000, false));
		assertEquals("vento", d.stato(5_000, true));
		assertFalse(d.parte(5_000, true));
		assertTrue(d.parte(5_000, false));
		assertEquals("vola", d.stato(5_100, false));
		assertFalse(d.parte(5_100, false), "one flight at a time");
		assertTrue(d.inVolo(5_000 + DroneBosco.VOLO - 1));
		assertFalse(d.inVolo(5_000 + DroneBosco.VOLO));
		assertEquals("carica", d.stato(5_000 + DroneBosco.VOLO, false));
		assertFalse(d.parte(5_000 + DroneBosco.VOLO + 10, false), "the battery");
		assertTrue(d.parte(5_000 + DroneBosco.VOLO + DroneBosco.CARICA, false));
		assertTrue(d.letture(5_100).isEmpty(), "it has not looked yet");
	}

	/** The hottest front first; between two as hot, the one that is nearer to a house; a front that is out never. */
	@Test
	void whereTheAircraftGo() {
		List<Casa> houses = List.of(new Casa(100, 0, 0, 1, Evacuazione.Perche.SUBITO), new Casa(0, 300, 0, 1, Evacuazione.Perche.SUBITO));
		Lettura far = DroneBosco.legge(40, 0, 0, houses), near = DroneBosco.legge(40, 70, 0, houses), out = DroneBosco.legge(0, 100, 0, houses), big = DroneBosco.legge(200, 0, -400, houses);
		assertEquals(100, far.casa());
		assertEquals(30, near.casa());
		assertEquals(0, out.calore());
		assertEquals(5, big.calore());
		assertEquals(1, DroneBosco.peggiore(List.of(far, near, out)));
		assertEquals(2, DroneBosco.peggiore(List.of(far, near, big)));
		assertEquals(-1, DroneBosco.peggiore(List.of(out)));
		assertEquals(-1, DroneBosco.peggiore(List.of()));
		assertEquals(-1, DroneBosco.legge(10, 0, 0, List.of()).casa(), "no houses about");
		for (int n = 1; n < 300; n++) {
			assertTrue(DroneBosco.calore(n) >= DroneBosco.calore(n - 1) && DroneBosco.calore(n) >= 1);
		}
	}
}
