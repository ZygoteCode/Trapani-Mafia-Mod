package it.trapanimafia.ombre;

import it.trapanimafia.civic.Radio;
import it.trapanimafia.ombre.Regole.Cosa;

/**
 * The trade of the organisations, as the town speaks of it (phase 30 [DD-41]): it is laughed at on the radio, with a line of service after it; it is fought with an after-school club and a gym; it is told to the Carabinieri. There is no job of
 * theirs that has to do with it, for a player, and nothing of theirs is earned by it: there is nothing to say here but this.
 */
final class Merce {
	/** How many pieces; one evening out of so many is about them. */
	static final int PEZZI = 4, OGNI = 4;
	static final String T = "trapani_mafia.ombre.radio.";

	private Merce() {
	}

	static void register() {
		Radio.PEZZI.add(day -> Regole.permesso(Cosa.STORIE) ? pezzo(day) : null);
	}

	/** The piece of an evening and what is said after it; null on the others. */
	static String[] pezzo(long day) {
		if (Math.floorMod(day, (long) OGNI) != OGNI - 1) {
			return null;
		}
		long k = Math.floorMod(Math.floorDiv(day, (long) OGNI), (long) PEZZI);
		return new String[] {T + "satira." + k, T + "controvoce." + k};
	}
}
