package it.trapanimafia.events;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.gen.CityHash;

/**
 * The evening of the young at the Marina (phase 16 [NC-88]): on Friday and Saturday evenings one young person in three goes down to the sea, along the
 * Lungomare Dante Alighieri and at the end of Via Torrearsa by the fish market, in small groups, with a granita or a lemonade: nothing to drink but
 * that, and the night air.
 */
final class Movida {
	static final double FROM = 21.5, TO = 24;
	static final String[] PLACES = {"Lungomare Dante Alighieri", "Via Torrearsa"};

	private Movida() {
	}

	static void register() {
		Programme.register(Movida::duty);
	}

	/** Whether the evening is one of the movida: Friday and Saturday. */
	static boolean evening(long day) {
		int w = CityCalendar.weekday(day);
		return w == 4 || w == 5;
	}

	/** Whether a resident goes: from sixteen to thirty, students and those who work, one in three each evening. */
	static boolean goes(Resident r, long day) {
		int age = r.identity().age();
		return r.alive && age >= 16 && age <= 30 && r.profession() != Profession.BAMBINO && r.faction.isEmpty()
				&& Math.floorMod(CityHash.mix(r.id().getLeastSignificantBits() ^ day * 0x51ED27L), 3L) == 0;
	}

	private static Programme.Duty duty(Resident r, long day, double hour) {
		if (hour < FROM || hour >= TO || !evening(day) || !goes(r, day)) {
			return null;
		}
		CityRepository.Loaded city = CityRepository.get();
		if (city == null) {
			return null;
		}
		long h = CityHash.mix(r.id().getMostSignificantBits() ^ day);
		int[] at = city.streetMidpoint(PLACES[(int) Math.floorMod(h, (long) PLACES.length)]);
		if (at == null) {
			return null;
		}
		// in small groups: the same few metres for the friends of a group, a group every few metres along the sea
		int group = (int) Math.floorMod(h >>> 8, 6L);
		return new Programme.Duty(Activity.PASSEGGIATA, at[0] + (group - 3) * 7 + (int) Math.floorMod(h >>> 16, 3L), at[1] + (int) Math.floorMod(h >>> 24, 3L) - 1);
	}
}
