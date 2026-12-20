package it.trapanimafia.events.corrieri;

import java.util.Set;

/**
 * The lockers of the parcels (phase 19 [UL-10]): numbered cells, a code of four figures that comes on the phone, typed on the keypad to open the cell; the
 * parcel waits seven days, on the fifth a reminder, after the seventh it goes back to whoever sent it. Codes are never two alike among those in use. Pure.
 */
public final class ArmadiettoRitiri {
	public static final int CELLS = 24, DAYS = 7, REMIND = 5;

	/** A cell in use: which, the code, the last day the parcel waits. */
	public record Cella(int cell, String code, long until) {
	}

	private ArmadiettoRitiri() {
	}

	/** A free cell and a new code for a parcel put in on a day; null when every cell is taken. */
	public static Cella assign(Set<Integer> usedCells, Set<String> usedCodes, long seed, long day) {
		if (usedCells.size() >= CELLS) {
			return null;
		}
		int cell = 1;
		while (usedCells.contains(cell)) {
			cell++;
		}
		long s = seed;
		String code;
		do {
			s = s * 6364136223846793005L + 1442695040888963407L;
			code = String.format(java.util.Locale.ROOT, "%04d", Math.floorMod(s >>> 17, 10_000L));
		} while (usedCodes.contains(code));
		return new Cella(cell, code, day + DAYS);
	}

	/** Whether the parcel of a cell has waited too long on a day: it goes back. */
	public static boolean expired(Cella c, long day) {
		return day > c.until();
	}

	/** Whether a day is the one of the reminder for a cell. */
	public static boolean remind(Cella c, long day) {
		return day == c.until() - (DAYS - REMIND);
	}

	/** The code as it is typed on the keypad: the figures one by one. */
	public static String typed(String code) {
		return String.join("·", code.split(""));
	}
}
