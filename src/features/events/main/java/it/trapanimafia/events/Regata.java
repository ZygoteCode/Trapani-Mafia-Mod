package it.trapanimafia.events;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.CityWeather;
import it.trapanimafia.phone.NewsDesk;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.gen.CityHash;

/**
 * The regatta of the gozzi (phase 16 [NC-93]): on a summer evening the crews of the quarters (invented) race the old wooden boats in the harbour, and
 * the town lines the quays of the Lungomare to watch; the Gazzetta tells it in the morning. Not with the maestrale: then it is put off.
 */
final class Regata {
	static final int DAY = 14;
	static final double FROM = 17.5, TO = 19.5;
	static final String QUAY = "Lungomare Dante Alighieri";

	private Regata() {
	}

	static void register() {
		Programme.register(Regata::duty);
		NewsDesk.addSpecial(day -> CityCalendar.cycleDay(day) == DAY
				? (held(day) ? "trapani_mafia.news.special.regata" : "trapani_mafia.news.special.regata_rinviata") : null);
	}

	/** Whether the regatta is held on a day: its day of the cycle, without the maestrale. */
	static boolean held(long day) {
		return CityCalendar.cycleDay(day) == DAY && CityWeather.of(day) != CityWeather.Wind.MAESTRALE;
	}

	private static Programme.Duty duty(Resident r, long day, double hour) {
		if (hour < FROM || hour >= TO || !held(day) || r.identity().age() < 8) {
			return null;
		}
		long h = CityHash.mix(r.id().getLeastSignificantBits() ^ day * 0x4E6A7AL);
		if (Math.floorMod(h, 12L) != 0) {
			return null;
		}
		CityRepository.Loaded city = CityRepository.get();
		int[] at = city == null ? null : city.streetMidpoint(QUAY);
		return at == null ? null : new Programme.Duty(Activity.PASSEGGIATA, at[0] + (int) Math.floorMod(h >>> 8, 120L) - 60, at[1] + (int) Math.floorMod(h >>> 20, 5L) - 2);
	}
}
