package it.trapanimafia.provincia;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.world.gen.CityHash;

import java.util.List;
import java.util.Locale;

/**
 * What one asks for at the counter of the town hall (phase 20 [PV-31]) and how long it takes: a day or three, a stamp for what the law wants stamped, and now and then a day more, because one
 * signature is missing. Nobody can make it shorter, and nobody is asked for anything besides. The days are of the game. Pure.
 */
public enum Pratica {
	/** One's residence in the town: one has to have a home there. With it comes the card to vote. */
	RESIDENZA(2, false),
	/** A place of one's own at the market for a cycle: the permit to stand on public ground. */
	SUOLO(3, true),
	/** Something that does not work in the town: the technical office looks at what is worst. */
	SEGNALAZIONE(1, false),
	/** The permit to fish with a rod in the protected sea of the Egadi, only at Favignana (Egadi, [NC3-120]); how many days it takes and how long it lasts are of the game. */
	PESCA(3, false);

	/** How many days the permit for the market lasts. */
	public static final int DURATA_SUOLO = CityCalendar.CYCLE;
	public static final int DURATA_PESCA = CityCalendar.CYCLE;
	/** What a duty stamp costs, in cents. */
	public static final long BOLLO = 1_600;
	static final int SCUSE = 5;

	public final int giorni;
	/** Whether it wants a duty stamp. */
	public final boolean bollo;

	Pratica(int days, boolean stamp) {
		giorni = days;
		bollo = stamp;
	}

	public String key() {
		return name().toLowerCase(Locale.ROOT);
	}

	public static Pratica di(String key) {
		return List.of(values()).stream().filter(p -> p.key().equals(key)).findFirst().orElse(null);
	}

	/** Whether the counter is open: in the morning from Monday to Friday, on Thursday in the afternoon too. */
	public static boolean aperto(long day, double hour) {
		int w = CityCalendar.weekday(day);
		return w < 5 && !CityCalendar.holiday(day) && (hour >= 9 && hour < 13 || w == 3 && hour >= 15 && hour < 17);
	}

	/** Whether it will be a day late, for who asks for it on a day: one time in three. */
	public static boolean ritardo(String comune, Pratica what, long asked) {
		return Math.floorMod(CityHash.mix(asked * 977 + comune.hashCode() * 31L + what.ordinal()), 100L) < 32;
	}

	/** The reason of the delay, by its number. */
	public static int scusa(String comune, long asked) {
		return (int) Math.floorMod(CityHash.mix(asked * 131 + comune.hashCode()), (long) SCUSE);
	}

	/** The first working day on which it can be fetched. */
	public static long pronta(String comune, Pratica what, long asked) {
		long day = asked;
		for (int left = what.giorni + (ritardo(comune, what, asked) ? 1 : 0); left > 0; ) {
			day++;
			left -= CityCalendar.weekday(day) < 5 && !CityCalendar.holiday(day) ? 1 : 0;
		}
		return day;
	}
}
