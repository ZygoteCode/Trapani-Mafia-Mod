package it.trapanimafia.forze;

import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.gen.CityHash;

/**
 * Who has done the draft (phase 28 [FA-16, FA-17]): the men born before 1986, for it has been suspended since the first of January 2005 (law 226 of 2004); not all of them, for somebody was turned down at the visit and somebody asked for the
 * civil service instead. In the game it is only something one tells: nobody is called up again. The shares are of the game. Pure.
 */
public final class Leva {
	public enum Come {
		/** A woman, or born too late. */
		MAI,
		/** Twelve months, more or less, somewhere far. */
		SOLDATO,
		/** The same time with the old people, or in a library: a conscientious objector. */
		OBIETTORE,
		/** Sent home at the visit. */
		RIFORMATO
	}

	/** The year it is in the town, and the last year of birth of who was called. */
	static final int ANNO = 2026, ULTIMA_CLASSE = 1985;
	/** From which year of birth on one could ask for the civil service without going to prison for it: the law is of 1972. */
	static final int DAL = 1952;

	private Leva() {
	}

	public static Come di(Resident r) {
		return r == null ? Come.MAI : di(r.identity().female(), r.identity().age(), CityHash.mix(r.id().getMostSignificantBits() ^ 0x1E7AL));
	}

	static Come di(boolean female, int age, long seed) {
		int born = ANNO - age;
		if (female || born > ULTIMA_CLASSE) {
			return Come.MAI;
		}
		int die = (int) Math.floorMod(seed, 100L);
		return die < 18 ? Come.RIFORMATO : die < 30 && born >= DAL ? Come.OBIETTORE : Come.SOLDATO;
	}

	/** Which topic of the dialogue tells how it was for them; for who never did it, whether they are young or a woman of those years. */
	static String argomento(Resident r) {
		return switch (di(r)) {
			case SOLDATO -> "naia_soldato";
			case OBIETTORE -> "naia_obiettore";
			case RIFORMATO -> "naia_riformato";
			case MAI -> ANNO - r.identity().age() > ULTIMA_CLASSE ? "naia_giovane" : "naia_donna";
		};
	}
}
