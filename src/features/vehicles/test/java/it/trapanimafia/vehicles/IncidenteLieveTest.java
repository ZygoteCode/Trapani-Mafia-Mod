package it.trapanimafia.vehicles;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The minor crash of phase 19 [UL-24]: outcomes, who caused it, the form, the insurance, the fines, how often; nobody badly hurt. */
class IncidenteLieveTest {
	@Test
	void outcomesAreNeverSerious() {
		assertEquals(IncidenteLieve.Esito.NULLA, IncidenteLieve.esito(4, 0.0), "a kiss of the bumpers");
		assertEquals(IncidenteLieve.Esito.DANNI, IncidenteLieve.esito(15, 0.0));
		assertEquals(IncidenteLieve.Esito.DANNI, IncidenteLieve.esito(40, 0.9), "fast but lucky: damage only");
		assertEquals(IncidenteLieve.Esito.FERITO_LIEVE, IncidenteLieve.esito(40, 0.1), "fast: a light injury may come");
		for (double kmh = 0; kmh <= 200; kmh += 5) {
			for (double roll = 0; roll < 1; roll += 0.1) {
				IncidenteLieve.Esito e = IncidenteLieve.esito(kmh, roll);
				assertTrue(e == IncidenteLieve.Esito.NULLA || e == IncidenteLieve.Esito.DANNI || e == IncidenteLieve.Esito.FERITO_LIEVE, "nothing beyond a light injury");
			}
			int d = IncidenteLieve.danno(kmh);
			assertTrue(d >= 6 && d <= 30, "never a wreck: " + d);
		}
		assertTrue(IncidenteLieve.danno(30) > IncidenteLieve.danno(10), "harder, more damage");
	}

	@Test
	void whoCausedIt() {
		// A goes east at speed into B stopped ahead: A rear-ended B
		assertEquals(IncidenteLieve.Colpa.A, IncidenteLieve.colpa(0, 0, 0.5, 0, 4, 0, 0, 0));
		// B comes from behind (west of A) into A slowing down
		assertEquals(IncidenteLieve.Colpa.B, IncidenteLieve.colpa(4, 0, 0.05, 0, 0, 0, 0.5, 0));
		// both into the crossing at the same pace
		assertEquals(IncidenteLieve.Colpa.CONCORSO, IncidenteLieve.colpa(0, 0, 0.4, 0, 3, 0, -0.4, 0));
		assertEquals(IncidenteLieve.Colpa.CONCORSO, IncidenteLieve.colpa(0, 0, 0.3, 0.3, 3, 3, -0.3, -0.3));
		assertEquals(IncidenteLieve.Colpa.CONCORSO, IncidenteLieve.colpa(0, 0, 0, 0, 0, 0, 0, 0), "one on the other: shared");
	}

	@Test
	void theFormTheInsuranceAndTheFines() {
		assertTrue(IncidenteLieve.sameWay(10, 350) && IncidenteLieve.sameWay(90, 120) && !IncidenteLieve.sameWay(0, 90) && !IncidenteLieve.sameWay(0, 180));
		assertEquals(IncidenteLieve.TAMPONAVA, IncidenteLieve.casella(true));
		assertEquals(IncidenteLieve.PRECEDENZA, IncidenteLieve.casella(false));
		assertEquals(IncidenteLieve.DISTANZA, IncidenteLieve.multa(IncidenteLieve.TAMPONAVA));
		assertEquals(IncidenteLieve.NON_PRECEDENZA, IncidenteLieve.multa(IncidenteLieve.PRECEDENZA));
		assertEquals(0, IncidenteLieve.multa(IncidenteLieve.FERMO), "whoever stood still is not fined");
		assertEquals(16, IncidenteLieve.classe(IncidenteLieve.START, IncidenteLieve.Colpa.A), "the malus: two classes worse");
		assertEquals(IncidenteLieve.WORST, IncidenteLieve.classe(17, IncidenteLieve.Colpa.A), "not past the worst");
		assertEquals(IncidenteLieve.START, IncidenteLieve.classe(IncidenteLieve.START, IncidenteLieve.Colpa.B));
		assertEquals(IncidenteLieve.START, IncidenteLieve.classe(IncidenteLieve.START, IncidenteLieve.Colpa.CONCORSO), "half and half: no malus");
		assertEquals(13, IncidenteLieve.annoSenza(14));
		assertEquals(IncidenteLieve.BEST, IncidenteLieve.annoSenza(IncidenteLieve.BEST));
		assertEquals(0, IncidenteLieve.risarcimento(20, IncidenteLieve.Colpa.A));
		assertEquals(2 * IncidenteLieve.risarcimento(20, IncidenteLieve.Colpa.CONCORSO), IncidenteLieve.risarcimento(20, IncidenteLieve.Colpa.B));
		assertTrue(IncidenteLieve.FUGA > IncidenteLieve.NON_PRECEDENZA, "leaving costs more than the crash");
	}

	@Test
	void howOften() {
		assertEquals(0, IncidenteLieve.chance(0, false), 1e-9, "empty streets, no crashes");
		assertTrue(IncidenteLieve.chance(1, true) > IncidenteLieve.chance(1, false), "more in the rain");
		assertTrue(IncidenteLieve.chance(1, false) > IncidenteLieve.chance(0.3, false), "more at the busy hours");
		assertTrue(IncidenteLieve.chance(5, true) <= 0.2, "rare all the same");
		assertNotEquals(IncidenteLieve.chance(1, false), 0.0);
		assertFalse(IncidenteLieve.chance(1, false) > 0.1, "a few in a hundred an hour");
	}
}
