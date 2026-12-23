package it.trapanimafia.personaggi.vita;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;

import java.util.HashMap;
import java.util.Map;

/** The parish priest before the church when mass is over (P-19): he shakes hands with those who come out, and knows everybody's name. */
public final class Sagrato {
	private static final Map<Long, int[]> BEFORE = new HashMap<>();
	private static Object of;

	private Sagrato() {
	}

	static void register() {
		Programme.register(Sagrato::duty);
	}

	/** Whether a mass has just ended. */
	public static boolean after(long day, double hour) {
		return CityCalendar.weekday(day) == 6 && hour >= 11.9 && hour < 12.5 || hour >= 18.9 && hour < 19.3;
	}

	/** The same for the church of a priest, by its own hours (phase 23 [CC-1]). */
	private static boolean after(Resident r, long day, double hour) {
		it.trapanimafia.world.city.CityFeatures.Poi church = r.work().poiRef() == 0 ? null : it.trapanimafia.world.guide.Luoghi.di(r.work().poiRef(), r.work().x(), r.work().z());
		if (church == null) {
			return after(day, hour);
		}
		for (double h : it.trapanimafia.world.guide.Messe.ore(it.trapanimafia.world.guide.Messe.Comunita.PARROCCHIA, church.osmRef(), day)) {
			double end = h + it.trapanimafia.world.guide.Messe.dura(day);
			if (hour >= end && hour < end + 0.4) {
				return true;
			}
		}
		return false;
	}

	private static Programme.Duty duty(Resident r, long day, double hour) {
		CityRepository.Loaded city = r.profession() == Profession.PRETE && r.work().hasPlace() && after(r, day, hour) ? CityRepository.get() : null;
		if (city == null) {
			return null;
		}
		if (of != city) {
			of = city;
			BEFORE.clear();
		}
		int[] at = BEFORE.computeIfAbsent((long) r.work().x() << 32 | r.work().z() & 0xFFFFFFFFL, k -> {
			CityLocator.StreetHit hit = CityLocator.nearestStreet(city, r.work().x(), r.work().z(), 40);
			return hit == null ? new int[0] : new int[] {hit.x(), hit.z()};
		});
		return at.length == 0 ? null : new Programme.Duty(Activity.CHURCH, at[0], at[1]);
	}
}
