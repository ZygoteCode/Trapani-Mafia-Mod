package it.trapanimafia.civic;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DailyEvents;
import it.trapanimafia.world.gen.CityHash;

import java.util.UUID;

/**
 * Parking by the blue stripes and in the second row (phase 19 [UL-17, UL-18]); pure. The blue stalls along the avenues are paid from Monday to Saturday
 * from eight to eight, in summer on Sunday too: a euro an hour at the meter, half an hour at least, six euros a day at most — figures of the game close
 * to the real ones, declared. In the middle of the carriageway one is in the second row. The parking attendants and the vigili go round: in an hour
 * a car without the ticket is found one time in three, one in the second row one time in two; the ticket costs 42 euros, as the highway code says for
 * both (articles 7 and 158), less if paid soon (Verbali).
 */
final class SostaPagamento {
	static final long HOUR = 100, LEAST = 50, DAY_CAP = 600, FINE = 4_200;
	static final double FROM = 8, TO = 20, MIDDLE = 2.5;
	static final int FOUND_UNPAID = 3, FOUND_DOUBLE = 2;

	private SostaPagamento() {
	}

	/** Whether the blue stalls are paid at an hour of a day. */
	static boolean paid(long day, double hour) {
		int wd = CityCalendar.weekday(day);
		boolean open = wd < 6 && !CityCalendar.holiday(day) || DailyEvents.bathing(day);
		return open && hour >= FROM && hour < TO;
	}

	/** What so many hours at the meter cost: half an hour at least, never more than the day. */
	static long cost(double hours) {
		return Math.min(DAY_CAP, Math.max(LEAST, Math.round(hours * HOUR)));
	}

	/** Whether a parked car is in the second row: in the middle of the carriageway. */
	static boolean secondRow(double fromMiddle) {
		return fromMiddle <= MIDDLE;
	}

	/** Whether the round of an hour finds a car (always the same answer for the same car and hour), one time in so many. */
	static boolean found(UUID car, long hourOfTheGame, int oneIn) {
		return Math.floorMod(CityHash.mix(car.getLeastSignificantBits() ^ hourOfTheGame * 0x9E3779B1L), (long) oneIn) == 0;
	}
}
