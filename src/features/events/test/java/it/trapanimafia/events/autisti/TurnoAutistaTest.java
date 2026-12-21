package it.trapanimafia.events.autisti;

import it.trapanimafia.world.signals.Linee;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The shifts at the wheel of phase 19 [UL-41], on the real timetables: the run to take, the minutes at the stops, the points, the pay, the meter. */
class TurnoAutistaTest {
	@Test
	void aRunToTakeOnAWorkingMorning() {
		long monday = 0;
		TurnoAutista.Corsa bus = TurnoAutista.next(Linee.all(), monday, 8 * 60, false);
		assertNotNull(bus, "a bus leaves soon after eight");
		assertTrue(bus.departure() >= 8 * 60 + TurnoAutista.LEAD_MIN && bus.departure() <= 8 * 60 + TurnoAutista.LEAD_MAX);
		assertTrue(!bus.line().small && !bus.line().coach);
		TurnoAutista.Corsa small = TurnoAutista.next(Linee.all(), monday, 10 * 60, true);
		if (small != null) {
			assertTrue(small.line().small, "the pollicino is one of the small ones");
		}
		int last = bus.departure();
		for (Linee.Fermata f : bus.line().stops) {
			int due = TurnoAutista.due(bus, f);
			assertTrue(due >= last, "the stops one after the other");
			last = due;
		}
		assertTrue(last <= bus.departure() + bus.line().minutes + 1, "back within the minutes of the round");
	}

	@Test
	void thePointsAndThePay() {
		assertEquals(3, TurnoAutista.points(0));
		assertEquals(3, TurnoAutista.points(1));
		assertEquals(2, TurnoAutista.points(3));
		assertEquals(1, TurnoAutista.points(5));
		assertEquals(0, TurnoAutista.points(9));
		assertEquals(0, TurnoAutista.points(-3), "never for leaving early");
		assertEquals(TurnoAutista.PAGA_BUS, TurnoAutista.pay(false, 30, 10));
		assertEquals(TurnoAutista.PAGA_BUS / 2, TurnoAutista.pay(false, 0, 10));
		assertTrue(TurnoAutista.pay(true, 15, 10) < TurnoAutista.pay(false, 15, 10), "the pollicino pays less");
	}

	@Test
	void theMeter() {
		long short_ = TurnoAutista.tassametro(400, 0, false), long_ = TurnoAutista.tassametro(2400, 0, false);
		assertTrue(short_ >= TurnoAutista.BASE && long_ > short_, "longer, dearer");
		assertEquals(TurnoAutista.tassametro(400, 0, false) + TurnoAutista.NOTTE, TurnoAutista.tassametro(400, 0, true), "at night the supplement");
		assertEquals(TurnoAutista.tassametro(400, 3, false), short_ + 3 * TurnoAutista.PER_MINUTO);
		assertTrue(TurnoAutista.night(23) && TurnoAutista.night(3) && !TurnoAutista.night(12));
	}
}
