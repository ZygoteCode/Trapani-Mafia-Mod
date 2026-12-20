package it.trapanimafia.events.corrieri;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The couriers and the lockers of phase 19 [UL-9, UL-10]: hours, days of travel, the round, the outcomes, the cells and the codes. */
class GiroCorrieriTest {
	@Test
	void theHoursOfTheRounds() {
		assertTrue(GiroCorrieri.working(0, false, 8) && GiroCorrieri.working(4, false, 17.9));
		assertFalse(GiroCorrieri.working(4, false, 18), "until six");
		assertTrue(GiroCorrieri.working(5, false, 12.5) && !GiroCorrieri.working(5, false, 13), "Saturday morning");
		assertFalse(GiroCorrieri.working(6, false, 10), "nobody on Sunday");
		assertFalse(GiroCorrieri.working(2, true, 10), "nor on holidays");
	}

	@Test
	void theDaysOfTravel() {
		// Sundays (day % 7 == 6) are no working days
		java.util.function.LongPredicate working = d -> Math.floorMod(d, 7L) != 6;
		assertEquals(1, GiroCorrieri.arrives(0, GiroCorrieri.Origine.PROVINCIA, working));
		assertEquals(3, GiroCorrieri.arrives(0, GiroCorrieri.Origine.CONTINENTE, working));
		assertEquals(7, GiroCorrieri.arrives(5, GiroCorrieri.Origine.PROVINCIA, working), "Saturday's order skips Sunday");
		assertTrue(GiroCorrieri.arrives(10, GiroCorrieri.Origine.CONTINENTE, working) > GiroCorrieri.arrives(10, GiroCorrieri.Origine.SICILIA, working));
		int far = 0;
		for (long seed = 0; seed < 100; seed++) {
			far += GiroCorrieri.origine(seed) == GiroCorrieri.Origine.CONTINENTE ? 1 : 0;
		}
		assertTrue(far > 40, "most come from off the island");
	}

	@Test
	void theRoundAndItsOutcomes() {
		List<int[]> stops = List.of(new int[] {100, 0}, new int[] {10, 0}, new int[] {50, 0}, new int[] {200, 0});
		List<int[]> round = GiroCorrieri.order(stops, 0, 0);
		assertEquals(4, round.size(), "every stop is done");
		assertEquals(10, round.get(0)[0]);
		assertEquals(50, round.get(1)[0]);
		assertEquals(200, round.get(3)[0]);
		double minutes = GiroCorrieri.minutes(round, 0, 0);
		assertTrue(minutes >= 4 * GiroCorrieri.STOP_MINUTES && minutes < 4 * GiroCorrieri.STOP_MINUTES + 5, "the stops and the way: " + minutes);
		// a parcel never disappears: every case ends in one of the three
		for (boolean home : new boolean[] {true, false}) {
			for (boolean neighbour : new boolean[] {true, false}) {
				assertNotNull(GiroCorrieri.esito(home, neighbour));
			}
		}
		assertEquals(GiroCorrieri.Esito.CONSEGNATO, GiroCorrieri.esito(true, true));
		assertEquals(GiroCorrieri.Esito.VICINO, GiroCorrieri.esito(false, true));
		assertEquals(GiroCorrieri.Esito.GIACENZA, GiroCorrieri.esito(false, false));
	}

	@Test
	void theLocker() {
		Set<Integer> cells = new HashSet<>();
		Set<String> codes = new HashSet<>();
		List<ArmadiettoRitiri.Cella> all = new ArrayList<>();
		for (int k = 0; k < ArmadiettoRitiri.CELLS; k++) {
			ArmadiettoRitiri.Cella c = ArmadiettoRitiri.assign(cells, codes, 42, 10);
			assertNotNull(c);
			assertTrue(cells.add(c.cell()), "a cell once");
			assertTrue(codes.add(c.code()), "a code once among those in use");
			assertEquals(4, c.code().length());
			all.add(c);
		}
		assertNull(ArmadiettoRitiri.assign(cells, codes, 42, 10), "full");
		ArmadiettoRitiri.Cella c = all.getFirst();
		assertEquals(10 + ArmadiettoRitiri.DAYS, c.until());
		assertFalse(ArmadiettoRitiri.expired(c, 17));
		assertTrue(ArmadiettoRitiri.expired(c, 18), "after the seventh day it goes back");
		assertTrue(ArmadiettoRitiri.remind(c, 15) && !ArmadiettoRitiri.remind(c, 14), "the reminder on the fifth day");
		cells.remove(c.cell());
		codes.remove(c.code());
		assertEquals(c.cell(), ArmadiettoRitiri.assign(cells, codes, 7, 11).cell(), "an emptied cell is used again");
		assertEquals("4·8·1·3", ArmadiettoRitiri.typed("4813"));
	}
}
