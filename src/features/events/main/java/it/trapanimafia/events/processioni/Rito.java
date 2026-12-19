package it.trapanimafia.events.processioni;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.HolyWeek;
import it.trapanimafia.core.TrapaniConfig;

import java.util.List;
import java.util.Locale;

/**
 * The processions of the year, each with its day, its hours and who goes out. The hours of Holy Week are the official ones of 2025 and 2026; the
 * painting of the porters spends the night in a chapel in Piazza Lucatelli and goes back the evening after, when the one of the people has met it.
 */
public enum Rito {
	MASSARI(HolyWeek.Phase.TUESDAY, -1, new Orario(16, 22, 46.5, 48.5, 0), true, Gruppo.MASSARI),
	POPOLO(HolyWeek.Phase.WEDNESDAY, -1, new Orario(14.5, 18.4, 19, 22.5, 0), true, Gruppo.POPOLO),
	/** Out at two on Good Friday, a rest in Piazza Vittorio Emanuele until one in the night, back from half past eight in the morning. */
	MISTERI(HolyWeek.Phase.GOOD_FRIDAY, -1, new Orario(14, 20, 25, 32.5, 0.11), true, Gruppo.MISTERI.toArray(Gruppo[]::new)),
	RISORTO(HolyWeek.Phase.EASTER, -1, Orario.straight(9.2, 11), true, Gruppo.RISORTO),
	PAOLA(null, CityCalendar.SANTU_PATRI_DAY, new Orario(16, 18.7, 19.5, 22, 0), false, Gruppo.PAOLA),
	ALBERTO(null, CityCalendar.SANT_ALBERTO_DAY, Orario.straight(18.5, 23), false, Gruppo.ALBERTO),
	MADONNA(null, CityCalendar.FESTA_DAY, Orario.straight(20.75, 23.9), false, Gruppo.MADONNA);

	private final HolyWeek.Phase phase;
	private final int cycle;
	public final Orario orario;
	/** It leaves from the church where the groups are kept that year, which is a choice of the server. */
	private final boolean fromTheChurch;
	public final List<Gruppo> gruppi;

	Rito(HolyWeek.Phase phase, int cycle, Orario orario, boolean fromTheChurch, Gruppo... gruppi) {
		this.phase = phase;
		this.cycle = cycle;
		this.orario = orario;
		this.fromTheChurch = fromTheChurch;
		this.gruppi = List.of(gruppi);
	}

	public String key() {
		return name().toLowerCase(Locale.ROOT);
	}

	/** Whether it leaves on a day. */
	public boolean on(long day) {
		return day >= 1 && (phase != null ? HolyWeek.of(day) == phase : CityCalendar.cycleDay(day) == cycle);
	}

	/** Whether the groups are at the Collegio this year, as in 2026, and not at the Purgatorio. */
	public static boolean collegio() {
		return "collegio".equalsIgnoreCase(TrapaniConfig.get().events.misteriChurch);
	}

	/** The name of its itinerary. */
	public String itinerary() {
		return !fromTheChurch ? key() : key() + (collegio() ? "_collegio" : "_purgatorio");
	}

	public boolean mourning() {
		return gruppi.getFirst().mourning();
	}

	/** Of a hundred people of the old town, how many go and see it. */
	public int crowd() {
		return switch (this) {
			case MISTERI -> 66;
			case MADONNA -> 52;
			case PAOLA -> 44;
			case MASSARI, POPOLO -> 34;
			case ALBERTO -> 26;
			case RISORTO -> 22;
		};
	}
}
