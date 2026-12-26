package it.trapanimafia.forze;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Allerte;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.gen.CityHash;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The evening out (phase 28 [FA-9]): from half past six on some of the young ones who serve go into town in their own clothes, two or three together: the Corso, something to eat, the sea; the last before eleven, before midnight on Saturdays.
 * Between six and fourteen of them, fewer when it rains. They talk of home. Server thread.
 */
public final class LiberaUscita {
	static final double DALLE = 18.5, ALLE = 23, SABATO = 24;
	private static final int[] QUANTI = {6, 6, 7, 8, 10, 14, 8};
	private static final List<String> CORSO = List.of("Corso Vittorio Emanuele", "Via Giuseppe Garibaldi", "Via Torrearsa"), MARE = List.of("Viale Regina Elena", "Lungomare Dante Alighieri", "Via Ammiraglio Staiti");

	private static long giorno = Long.MIN_VALUE;
	private static int gente = -1;
	private static final Map<UUID, Integer> FUORI = new HashMap<>();

	private LiberaUscita() {
	}

	static void register() {
		Programme.register(LiberaUscita::duty);
	}

	static void clear() {
		giorno = Long.MIN_VALUE;
		gente = -1;
		FUORI.clear();
	}

	static double fino(long day) {
		return CityCalendar.weekday(day) == 5 ? SABATO : ALLE;
	}

	/** How many go out. */
	static int quanti(long day, boolean rain) {
		int n = QUANTI[CityCalendar.weekday(day)];
		return rain ? n / 2 : n;
	}

	/** Who goes out on an evening: the young ones, never those of the evening before if there are others. Pure. */
	static List<Resident> scegli(List<Resident> all, long day, int many) {
		List<Resident> young = new ArrayList<>(all.stream().filter(r -> r.identity().age() < 34).toList());
		young.sort(Comparator.comparingLong(r -> CityHash.mix(r.id().getLeastSignificantBits() ^ day * 0x51ED27L)));
		return young.subList(0, Math.min(many, young.size()));
	}

	/** Whether somebody is out this evening, and in which group: -1 for no. */
	public static int gruppo(UUID who, long day) {
		List<Resident> all = new ArrayList<>(Organico.di(it.trapanimafia.world.city.ZoneMilitari.di("giannettino")));
		all.addAll(Organico.di(it.trapanimafia.world.city.ZoneMilitari.di("birgi")));
		if (day != giorno || all.size() != gente) {
			giorno = day;
			gente = all.size();
			FUORI.clear();
			List<Resident> out = scegli(all, day, quanti(day, Allerte.piove(day, 19.5) > 0));
			for (int k = 0; k < out.size(); k++) {
				FUORI.put(out.get(k).id(), k / 3);
			}
		}
		return FUORI.getOrDefault(who, -1);
	}

	private static Programme.Duty duty(Resident r, long day, double hour) {
		if (hour < DALLE || hour >= fino(day) || r.profession() != it.trapanimafia.residents.model.Profession.MILITARE) {
			return null;
		}
		int group = gruppo(r.id(), day);
		CityRepository.Loaded city = CityRepository.get();
		if (group < 0 || city == null) {
			return null;
		}
		double from = DALLE + group % 3 * 0.25;
		if (hour < from || hour >= fino(day) - group % 2 * 0.5) {
			return null;
		}
		if (hour >= 20 && hour < 21.3) {
			return new Programme.Duty(Activity.RESTAURANT, r.habits().barX(), r.habits().barZ());
		}
		List<String> where = hour < 20 ? CORSO : MARE;
		int[] at = city.streetMidpoint(where.get((int) Math.floorMod(day + group, (long) where.size())));
		if (at == null) {
			return null;
		}
		// they walk up and down some forty metres of it, the group together
		long h = CityHash.mix(r.id().getMostSignificantBits() ^ day);
		int walk = (int) Math.round(20 * Math.sin(hour * 4 + group * 1.7));
		return new Programme.Duty(Activity.PASSEGGIATA, at[0] + walk + (int) Math.floorMod(h, 3L), at[1] + (int) Math.floorMod(h >>> 8, 3L) - 1);
	}
}
