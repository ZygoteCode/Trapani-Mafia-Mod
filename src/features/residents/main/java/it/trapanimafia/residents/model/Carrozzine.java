package it.trapanimafia.residents.model;

import it.trapanimafia.world.gen.CityHash;

/**
 * Who goes about the town in a wheelchair (phase 19 [UL-39]): some of the old, and a few of every age, always the same ones; with the work, the friends and the walks of everybody else. Pure.
 */
public final class Carrozzine {
	/** One in so many of who is past seventy, and of the others. */
	static final int ANZIANI = 60, ALTRI = 280;
	public static final int COLORI = 3;

	private Carrozzine() {
	}

	public static boolean usa(Resident r) {
		return usa(r.id().getLeastSignificantBits(), r.identity().age(), r.profession());
	}

	static boolean usa(long seed, int age, Profession p) {
		if (age < 14 || !puo(p)) {
			return false;
		}
		return Math.floorMod(CityHash.mix(seed ^ 0x5ED1AL), (long) (age >= 70 ? ANZIANI : ALTRI)) == 0;
	}

	/** The jobs that the game shows being done on one's feet, up a scaffold, on a boat or at a run are left to others: here everybody would look for the trick. */
	private static boolean puo(Profession p) {
		return switch (p) {
			case PENSIONATO, STUDENTE, IMPIEGATO, COMMERCIANTE, TABACCAIO, INSEGNANTE, AVVOCATO, GIORNALISTA, FARMACISTA, DISOCCUPATO, MAGISTRATO -> true;
			default -> false;
		};
	}

	/** Which of the three colours the frame has. */
	public static int colore(Resident r) {
		return (int) Math.floorMod(r.id().getMostSignificantBits(), (long) COLORI);
	}
}
