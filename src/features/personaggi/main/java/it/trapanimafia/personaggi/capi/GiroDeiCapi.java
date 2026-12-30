package it.trapanimafia.personaggi.capi;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DailyEvents;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.Riguardo;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.city.Polyline2;
import it.trapanimafia.world.gen.CityHash;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Where one comes across the four bosses of the town: a walk before lunch or before dinner, some days of the week, in a street of their part of it; and, one evening of the
 * cycle, all of them together on the seafront ({@link Riunione}). Never by a church, a school or a memorial, never in a street named after a victim or a magistrate, never on
 * the day of memory, on Good Friday and on the feasts of the patrons. Pure: the same for everybody on the same day.
 */
public final class GiroDeiCapi {
	/** A walk: who, about where, from which hour to which. */
	public record Uscita(Capo who, int x, int z, double from, double to) {
		public boolean at(double hour) {
			return hour >= from && hour < to;
		}
	}

	/** How far from a church, a school or a memorial, in blocks. */
	static final int REGARD = 40;
	private static CityRepository.Loaded of;
	private static final Map<Capo, List<int[]>> PLACES = new EnumMap<>(Capo.class);

	private GiroDeiCapi() {
	}

	/** The streets they walk in, looked for before anybody meets them. */
	public static void register() {
		it.trapanimafia.world.Preparativi.aggiungi("giro dei capi", city -> {
			for (Capo who : Capo.values()) {
				if (!who.province()) {
					places(city, who);
				}
			}
		});
	}

	/** Whether the bosses keep to their homes on a day: what is remembered and prayed for is not theirs. */
	public static boolean quiet(long day) {
		return CityCalendar.quiet(day) || CityCalendar.holiday(day) || CityCalendar.cycleDay(day) == CityCalendar.MISTERI_DAY || DailyEvents.feast(day);
	}

	/** The points of the streets of a boss where they may show themselves, a score of steps from one another. */
	public static synchronized List<int[]> places(CityRepository.Loaded city, Capo who) {
		if (of != city) {
			of = city;
			PLACES.clear();
		}
		return PLACES.computeIfAbsent(who, w -> {
			List<int[]> out = new ArrayList<>();
			for (String street : w.streets()) {
				for (Road r : city.data().roads()) {
					if (!street.equals(city.data().string(r.name()))) {
						continue;
					}
					Polyline2 l = r.line();
					for (int i = 0; i < l.size(); i++) {
						int x = Math.floorDiv(l.x(i), 10), z = Math.floorDiv(l.z(i), 10);
						if (out.stream().allMatch(p -> Math.hypot(p[0] - x, p[1] - z) > 20) && Riguardo.fit(city, x, z, REGARD)) {
							out.add(new int[] {x, z});
						}
					}
				}
			}
			return List.copyOf(out);
		});
	}

	/** The walks of a day. */
	public static List<Uscita> of(CityRepository.Loaded city, long day) {
		List<Uscita> out = new ArrayList<>();
		if (quiet(day)) {
			return out;
		}
		for (Capo who : Capo.values()) {
			List<int[]> places = who.province() ? List.of() : places(city, who);
			long h = CityHash.mix(day * 31 + who.ordinal() * 7919L);
			// four days in seven; on the evening of the meeting they are all there
			if (places.isEmpty() || Math.floorMod(h, 7L) >= 4) {
				continue;
			}
			boolean morning = (h >>> 8 & 1) == 0;
			if (!morning && Riunione.on(day)) {
				continue;
			}
			int[] at = places.get((int) Math.floorMod(h >>> 16, (long) places.size()));
			double from = (morning ? 10.2 : 17.8) + Math.floorMod(h >>> 24, 100L) / 100.0 * 0.8;
			out.add(new Uscita(who, at[0], at[1], from, from + (morning ? 1.9 : 2.2)));
		}
		return out;
	}
}
