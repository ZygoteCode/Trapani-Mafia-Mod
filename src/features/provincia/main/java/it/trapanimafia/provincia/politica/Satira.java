package it.trapanimafia.provincia.politica;

import it.trapanimafia.core.Giro;

/** What the paper and the radio say of the councils when nothing has happened (phase 24 [PE-43]): forty short things, about nobody and therefore about everybody. No name of a person or of a party. Pure. */
public final class Satira {
	public static final int QUANTE = 40;
	/** Every how many days there is one. */
	private static final int OGNI = 3;

	private Satira() {
	}

	/** Whether there is one today: never on the days of silence. */
	public static boolean oggi(long day) {
		return Math.floorMod(day, (long) OGNI) == 1 && !it.trapanimafia.core.CityCalendar.quiet(day);
	}

	/** Which one: each comes once before any comes back. */
	public static int quale(long day) {
		return Giro.di(0x5A71, Math.floorDiv(day, (long) OGNI), QUANTE);
	}
}
