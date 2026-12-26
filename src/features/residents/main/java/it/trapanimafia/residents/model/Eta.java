package it.trapanimafia.residents.model;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.world.gen.CityHash;

import java.util.UUID;

/**
 * The years that pass (leftover of the second phase [NC-28]): everybody has a birthday, one day of the cycle that is always the same, and on that day is a year older; who grows gets taller, and
 * from fifty on there is a year that is the last one, with about the figures of Italy. Pure.
 */
public final class Eta {
	/** School at six, work at nineteen, or a degree and work at twenty-five; the pension. */
	public static final int SCUOLA = 6, MEDIE = 11, SUPERIORI = 14, LAVORO = 19, LAUREA = 25, PENSIONE = 67;
	/** Of a thousand people of an age, how many do not see the next birthday: the men, the women. */
	private static final int[] ANNI = {50, 60, 70, 80, 90, 100, 110};
	private static final double[] UOMINI = {2.5, 7, 19, 56, 170, 400, 900}, DONNE = {1.5, 4, 10, 36, 135, 370, 900};

	private Eta() {
	}

	/** The day of the cycle somebody was born on, from 0 to 27. */
	public static int giorno(UUID id) {
		return (int) Math.floorMod(CityHash.mix(id.getLeastSignificantBits() * 0x2545F4914F6CDD1DL ^ id.getMostSignificantBits()), (long) CityCalendar.CYCLE);
	}

	/** Whether it is their birthday. */
	public static boolean compie(UUID id, long day) {
		return giorno(id) == oggi(day);
	}

	/** The day of the cycle as the calendar on the wall has it: the real Holy Week moves the Misteri, not the birthdays. */
	private static int oggi(long day) {
		return (int) Math.floorMod(day, (long) CityCalendar.CYCLE);
	}

	/** In how many days their next birthday is: nought on the day itself. */
	public static int mancano(UUID id, long day) {
		return Math.floorMod(giorno(id) - oggi(day), CityCalendar.CYCLE);
	}

	/** How tall one is at an age, against a grown man; who is grown up already keeps their own height. */
	static float misura(Resident.Identity i, int age) {
		if (age < 12) {
			return 0.6f + age * 0.025f;
		}
		if (age < 16) {
			return 0.9f;
		}
		if (i.age() >= 16) {
			return i.scale() - (age == 76 ? 0.03f : 0);
		}
		return (i.female() ? 0.93f : 0.98f) + Math.floorMod(CityHash.mix(i.id().getMostSignificantBits() ^ 0x5CA1EL), 7L) * 0.01f;
	}

	/** The same person a year older. */
	public static Resident.Identity cresce(Resident.Identity i) {
		int age = i.age() + 1;
		return new Resident.Identity(i.id(), i.index(), i.firstName(), i.lastName(), i.nickname(), i.female(), age, i.appearance(), misura(i, age), i.traits());
	}

	/** When one stops working: the uniforms earlier, the judges and the priests later. */
	public static int pensione(Profession job) {
		return switch (job) {
			case MILITARE -> 60;
			case POLIZIOTTO, CARABINIERE, VIGILE, FINANZIERE, GUARDIA_COSTIERA -> 62;
			case MAGISTRATO -> 70;
			case PRETE -> 75;
			default -> PENSIONE;
		};
	}

	/** Out of one, how many of an age do not see the next birthday; nobody before fifty. */
	public static double mortalita(boolean female, int age) {
		if (age < ANNI[0]) {
			return 0;
		}
		double[] of = female ? DONNE : UOMINI;
		int k = 0;
		while (k < ANNI.length - 2 && age >= ANNI[k + 1]) {
			k++;
		}
		double t = Math.min(1, (age - ANNI[k]) / (double) (ANNI[k + 1] - ANNI[k]));
		return Math.min(1, of[k] * Math.pow(of[k + 1] / of[k], t) / 1000);
	}

	/** Whether that is the last day of somebody: one day of the year, in the years it happens. */
	public static boolean ultimo(Resident.Identity i, long day) {
		long year = Math.floorDiv(day, (long) CityCalendar.CYCLE), roll = CityHash.mix(i.id().getMostSignificantBits() ^ year * 0x9E3779B97F4A7C15L ^ 0x1A57L);
		return Math.floorMod(roll >>> 24, (long) CityCalendar.CYCLE) == oggi(day) && (roll & 0xFFFFFF) / (double) 0x1000000 < mortalita(i.female(), i.age());
	}
}
