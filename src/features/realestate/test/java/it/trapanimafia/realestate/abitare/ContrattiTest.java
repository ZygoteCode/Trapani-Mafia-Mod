package it.trapanimafia.realestate.abitare;

import it.trapanimafia.realestate.abitare.Contratti.Come;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The contracts of a home just bought (phase 21 [CI-13]). */
class ContrattiTest {
	@Test
	void whatIsOfWhoWasThereBeforeWorksForAWhile() {
		int shut = 0;
		for (int k = 0; k < 200; k++) {
			Contratti c = Contratti.trovati("lot/" + k + "/0", 10);
			assertEquals(Come.VOLTURA, c.di(Utenze.ACQUA));
			assertEquals(Come.CHIUSO, c.di(Utenze.LINEA));
			shut += c.di(Utenze.GAS) == Come.CHIUSO ? 1 : 0;
		}
		assertTrue(shut > 60 && shut < 140, "the gas is closed half of the times: " + shut);
		Contratti c = Contratti.trovati("lot/1/0", 10);
		assertTrue(c.passa(10 + Contratti.ENTRO, 12, false).chiusi().isEmpty());
		assertTrue(c.passa(11 + Contratti.ENTRO, 12, false).chiusi().contains(Utenze.ACQUA), "nobody asked for it: cut off");
		c = c.chiede(Utenze.ACQUA, 10);
		long when = c.quando(Utenze.ACQUA);
		assertTrue(when > 10 && when <= 14);
		assertFalse(c.puo(Utenze.ACQUA), "one does not ask twice");
		assertEquals(Come.FATTO, c.passa(when, 10, false).contratti().di(Utenze.ACQUA), "the name changes by itself");
	}

	@Test
	void theTechnicianWantsSomebodyAtHome() {
		Contratti c = Contratti.trovati("lot/2/0", 10).chiede(Utenze.LINEA, 10);
		long when = c.quando(Utenze.LINEA);
		assertTrue(c.tecnico(when, 10) && !c.tecnico(when, 14) && !c.tecnico(when - 1, 10));
		assertTrue(c.passa(when, 10, false).aperti().isEmpty(), "still waiting downstairs");
		assertTrue(c.passa(when, 10, true).aperti().contains(Utenze.LINEA));
		Contratti.Passo late = c.passa(when, 13.5, true);
		assertTrue(late.mancati().contains(Utenze.LINEA) && late.contratti().puo(Utenze.LINEA), "missed, and to be asked again");
	}
}
