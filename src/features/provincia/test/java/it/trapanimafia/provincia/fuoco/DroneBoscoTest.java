package it.trapanimafia.provincia.fuoco;

import it.trapanimafia.provincia.fuoco.DroneBosco.Lettura;
import it.trapanimafia.provincia.fuoco.Evacuazione.Casa;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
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
		assertTrue(d.letture(5_100, 3).isEmpty(), "it has not looked yet");
	}

	/** Somebody pilots it: each front is known for a minute from when it was looked at, each house for as long as the fire lasts; then the battery, as after any flight. */
	@Test
	void somebodyPilotsIt() {
		DroneBosco d = new DroneBosco();
		assertFalse(d.parteGuidato(1_000, true), "not with the maestrale");
		assertTrue(d.parteGuidato(1_000, false));
		assertEquals("pilotato", d.stato(1_200, false));
		assertFalse(d.parteGuidato(1_200, false) || d.parte(1_200, false), "it is up already");
		d.letto(1, new Lettura(4, 90), 1_300);
		d.letto(2, new Lettura(2, 40), 2_000);
		assertEquals(Arrays.asList(null, new Lettura(4, 90), new Lettura(2, 40)), d.letture(2_100, 3));
		assertEquals(1, DroneBosco.peggiore(d.letture(2_100, 3)));
		assertEquals(Arrays.asList(null, null, new Lettura(2, 40)), d.letture(1_300 + DroneBosco.VALE, 3), "the first is old");
		assertTrue(d.letture(2_000 + DroneBosco.VALE, 3).isEmpty());
		d.vista(4);
		assertTrue(d.casa(4) && !d.casa(3));
		d.tornato(4_000);
		assertEquals("carica", d.stato(4_010, false));
		assertEquals("pronto", d.stato(4_000 + DroneBosco.CARICA, false));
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
