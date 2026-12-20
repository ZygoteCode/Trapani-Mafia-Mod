package it.trapanimafia.vehicles;

/**
 * The minor crash (phase 19 [UL-24]): what comes of a knock between two vehicles at a speed, who of the two caused it, which box of the friendly
 * report («constatazione amichevole», the CAI form) says what happened, what the insurance does with the class of merit, what the Polizia Municipale
 * fines, how often two cars of the traffic bump into each other near a player. Never anything serious: the town shows nobody badly hurt, and a light
 * injury only brings the vigile and a check. The amounts of the fines are those of the highway code as the project knows them, to be checked. Pure.
 */
public final class IncidenteLieve {
	/** What comes of a knock: nothing (a kiss of the bumpers), damage to the vehicles, or a light injury that brings the vigile. */
	public enum Esito {
		NULLA, DANNI, FERITO_LIEVE
	}

	/** Who caused it: the first vehicle, the second, or both. */
	public enum Colpa {
		A, B, CONCORSO
	}

	/** Below this relative speed it is a kiss of the bumpers; from this one a light injury may come (km/h). */
	static final double KISS = 6, HURT = 28;
	/** How likely a light injury is from {@link #HURT} up. */
	static final double HURT_CHANCE = 0.35;
	/** The boxes of the CAI form the game uses: 1 stopped or parked, 8 rear-ended going the same way in the same lane, 17 did not give way. */
	public static final int FERMO = 1, TAMPONAVA = 8, PRECEDENZA = 17;
	/** The fines (cents): not keeping the safety distance (art. 149), not giving way (art. 145), leaving after a crash with damage only (art. 189). */
	public static final long DISTANZA = 4_200, NON_PRECEDENZA = 16_700, FUGA = 30_200;
	/** The class of merit of the insurance: from 1, the best, to 18; one starts at 14. */
	public static final int BEST = 1, WORST = 18, START = 14;
	/** What the insurance of the other pays for a point of damage (cents). */
	static final long PER_POINT = 2_500;

	private IncidenteLieve() {
	}

	/** What comes of a knock at a relative speed (km/h), with a roll in [0, 1). */
	public static Esito esito(double kmh, double roll) {
		if (kmh < KISS) {
			return Esito.NULLA;
		}
		return kmh >= HURT && roll < HURT_CHANCE ? Esito.FERITO_LIEVE : Esito.DANNI;
	}

	/** Points off the condition of a vehicle: from six at the least to thirty at most, never a wreck. */
	public static int danno(double kmh) {
		return (int) Math.round(Math.clamp(6 + (kmh - KISS) * 0.9, 6, 30));
	}

	/**
	 * Who caused it, from where the two were and how they moved (blocks, blocks a tick): the one that ran into the other, closing much more than the
	 * other did; both when both closed alike (a crossing taken by two at once).
	 */
	public static Colpa colpa(double ax, double az, double avx, double avz, double bx, double bz, double bvx, double bvz) {
		double dx = bx - ax, dz = bz - az, d = Math.hypot(dx, dz);
		if (d < 1e-6) {
			return Colpa.CONCORSO;
		}
		double closingA = (avx * dx + avz * dz) / d, closingB = -(bvx * dx + bvz * dz) / d;
		double eps = 0.01;
		if (closingA > closingB * 1.5 + eps) {
			return Colpa.A;
		}
		if (closingB > closingA * 1.5 + eps) {
			return Colpa.B;
		}
		return Colpa.CONCORSO;
	}

	/** The box of the form for the one at fault: going the same way it rear-ended, else it did not give way; the other was stopped when it did not move. */
	public static int casella(boolean sameWay) {
		return sameWay ? TAMPONAVA : PRECEDENZA;
	}

	/** Whether two headings (degrees) go the same way, within forty-five degrees. */
	public static boolean sameWay(float yawA, float yawB) {
		double diff = Math.abs(Math.floorMod(Math.round(yawA - yawB), 360L));
		return Math.min(diff, 360 - diff) <= 45;
	}

	/** The fine of the vigile for whoever caused it, by the box. */
	public static long multa(int casella) {
		return casella == TAMPONAVA ? DISTANZA : casella == PRECEDENZA ? NON_PRECEDENZA : 0;
	}

	/** The class of merit after a crash: two worse for one at fault (the bonus-malus), the same when not at fault or when the fault is shared half and half. */
	public static int classe(int classe, Colpa colpaDelGiocatore) {
		return colpaDelGiocatore == Colpa.A ? Math.min(WORST, classe + 2) : classe;
	}

	/** A year (a cycle of the calendar) without crashes at fault: one better. */
	public static int annoSenza(int classe) {
		return Math.max(BEST, classe - 1);
	}

	/** What the insurance of the other pays the player for the damage: all when the other caused it, half when both did, nothing when the player did. */
	public static long risarcimento(int danno, Colpa colpaDelGiocatore) {
		return switch (colpaDelGiocatore) {
			case B -> danno * PER_POINT;
			case CONCORSO -> danno * PER_POINT / 2;
			case A -> 0;
		};
	}

	/**
	 * How likely two cars of the traffic bump into each other near a player in an hour of the game: a few in a hundred at the busiest hour, more in the
	 * rain, none when the streets are empty; at most one in five.
	 */
	public static double chance(double traffic, boolean rain) {
		return Math.clamp(0.06 * traffic * (rain ? 1.8 : 1.0), 0, 0.2);
	}
}
