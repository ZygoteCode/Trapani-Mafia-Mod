package it.trapanimafia.events;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.phone.NewsDesk;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.guide.Atlante;
import it.trapanimafia.world.live.OpenGround;

/**
 * The August of the Madonna (phase 9 [6]; docs/studi/CULTURA_SICILIANA.md, August): in the first half of the month, the *quindicina*, the faithful go in the evening
 * to the Santuario dell'Annunziata to touch the Madonna di Trapani; on the day of the feast the Gazzetta tells of the twin procession of La Goulette, in Tunis, taken up
 * again in 2017. The procession and the fireworks of the feast are elsewhere in events.
 */
final class Agosto {
	/** The days of the quindicina in the cycle of the town: the three before the feast. */
	private static final int FROM = CityCalendar.FESTA_DAY - 3;
	private static final double EVENING = 18, LATE = 20.6;
	private static int[] square;
	private static Object of;

	private Agosto() {
	}

	static void register() {
		Programme.register(Agosto::duty);
		NewsDesk.addSpecial(day -> {
			int cycle = CityCalendar.cycleDay(day);
			return cycle == CityCalendar.FESTA_DAY ? "trapani_mafia.news.special.la_goulette" : cycle == FROM ? "trapani_mafia.news.special.quindicina" : null;
		});
	}

	/** Whether a day is one of the quindicina. */
	static boolean quindicina(long day) {
		int cycle = CityCalendar.cycleDay(day);
		return cycle >= FROM && cycle < CityCalendar.FESTA_DAY;
	}

	/** Free ground before the Santuario, where the faithful stand: {x, z}. */
	private static synchronized int[] square() {
		CityRepository.Loaded city = CityRepository.get();
		if (city == null || of == city.data()) {
			return square;
		}
		of = city.data();
		Atlante.Meta m = Atlante.get("annunziata");
		square = null;
		for (int r = 0; m != null && r < 40 && square == null; r++) {
			for (int dz = -r; dz <= r && square == null; dz++) {
				for (int dx = -r; dx <= r && square == null; dx++) {
					if (Math.max(Math.abs(dx), Math.abs(dz)) == r && OpenGround.free(city.data(), city.index(), m.x() + dx, m.z() + dz, OpenGround.Where.PEOPLE)) {
						square = new int[] {m.x() + dx, m.z() + dz};
					}
				}
			}
		}
		return square;
	}

	/** One in eleven goes in the evening of the quindicina, more of the old women; the same people every evening. */
	private static Programme.Duty duty(Resident r, long day, double hour) {
		if (!quindicina(day) || hour < EVENING || hour >= LATE || r.identity().age() < 14) {
			return null;
		}
		int share = 9 + (r.identity().female() && r.identity().age() >= 55 ? 9 : 0);
		if (Math.floorMod(CityHash.mix(r.id().getMostSignificantBits() ^ 0x0815L), 100L) >= share) {
			return null;
		}
		int[] s = square();
		return s == null ? null : new Programme.Duty(Activity.CHURCH, s[0], s[1]);
	}
}
