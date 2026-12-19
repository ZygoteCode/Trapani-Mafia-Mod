package it.trapanimafia.events;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.phone.NewsDesk;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.gen.CityHash;

/**
 * The town and the State in debate (phase 13 [37, 38]): once a cycle the parliamentary anti-mafia commission comes to Trapani and hears the prefect, the
 * prosecutors, the mayor and the associations at the Prefecture, with the journalists waiting outside; and the Gazzetta gives a page «A confronto» to the life
 * sentence without parole and the 41-bis, two voices and no verdict.
 */
final class Dibattito {
	static final int COMMISSION_DAY = 10, DEBATE_DAY = 25;
	static final double FROM = 9.5, TO = 13;

	private Dibattito() {
	}

	static void register() {
		NewsDesk.addSpecial(day -> {
			int cycle = CityCalendar.cycleDay(day);
			return cycle == COMMISSION_DAY ? "trapani_mafia.news.special.commissione_antimafia" : cycle == DEBATE_DAY ? "trapani_mafia.news.special.a_confronto" : null;
		});
		Programme.register(Dibattito::duty);
	}

	private static Poi prefecture;
	private static Object prefectureOf;

	/** The Prefecture of Trapani on the map: the government office whose name says so. */
	static synchronized Poi prefecture() {
		CityRepository.Loaded city = CityRepository.get();
		if (city == null) {
			return null;
		}
		if (prefectureOf != city.data()) {
			prefectureOf = city.data();
			prefecture = null;
			for (Poi p : city.data().pois()) {
				String name = p.name() < 0 ? "" : city.data().string(p.name()).toLowerCase(java.util.Locale.ROOT);
				if (name.contains("prefettura")) {
					prefecture = p;
					break;
				}
			}
		}
		return prefecture;
	}

	/** The journalists of the town at the door of the Prefecture while the commission hears. */
	private static Programme.Duty duty(Resident r, long day, double hour) {
		if (CityCalendar.cycleDay(day) != COMMISSION_DAY || hour < FROM || hour >= TO || r.profession() != Profession.GIORNALISTA) {
			return null;
		}
		Poi p = prefecture();
		if (p == null) {
			return null;
		}
		long h = CityHash.mix(r.id().getLeastSignificantBits() ^ 0xC0AA15L);
		return new Programme.Duty(Activity.WORK, p.blockX() + (int) Math.floorMod(h, 7L) - 3, p.blockZ() + 3 + (int) Math.floorMod(h >>> 8, 3L));
	}
}
