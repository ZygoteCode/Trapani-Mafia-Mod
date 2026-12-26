package it.trapanimafia.sanita;

import it.trapanimafia.sanita.Condizione.Sintomo;

/**
 * What becomes of somebody who is hurt or unwell (phase 27 [OS-1, OS-28]), as rules of the game: which condition a blow leaves, what it turns into with the hours, what the screen shows of it. Nobody dies of it, nothing one has is
 * lost: at the worst one faints, and somebody comes. Pure.
 */
public final class ModelloSalute {
	/** Where a blow comes from. */
	public enum Causa {
		CADUTA, URTO, FUOCO, FUMO, ACQUA, FERITA, FAME, ALTRO
	}

	/** Half hearts: what is less than this is only a scare. */
	static final float GRAFFIO = 3, FORTE = 6, FORTISSIMO = 13;

	private ModelloSalute() {
	}

	/**
	 * What a blow leaves.
	 *
	 * @param danno  how many half hearts it takes
	 * @param sviene whether it would have been the last
	 * @param casco  whether one had a helmet on: it counts, on two wheels
	 * @return the name of a condition, or null when it is nothing
	 */
	public static String daColpo(Causa causa, float danno, boolean sviene, boolean casco) {
		float hard = causa == Causa.URTO && casco ? danno * 0.6f : danno;
		if (sviene) {
			return switch (causa) {
				case CADUTA, URTO -> hard >= FORTISSIMO ? "trauma" : "frattura";
				case FUOCO, FUMO -> "fumo";
				case ACQUA -> "acqua";
				case FERITA -> "ferita_seria";
				case FAME, ALTRO -> "svenimento";
			};
		}
		return switch (causa) {
			case CADUTA, URTO -> hard >= FORTE ? "frattura" : hard >= GRAFFIO ? "botta" : null;
			case FUOCO -> hard >= GRAFFIO ? "scottatura" : null;
			case FERITA -> hard >= GRAFFIO + 1 ? "ferita" : null;
			case FUMO, ACQUA, FAME, ALTRO -> null;
		};
	}

	/** The graver of two, by their names: one has one thing at a time, the one that counts. */
	public static String peggiore(String a, String b) {
		Condizione one = Condizione.di(a), other = Condizione.di(b);
		return one == null ? b : other == null || one.livello() <= other.livello() ? a : b;
	}

	/**
	 * What somebody has at an hour, who has had something since another.
	 *
	 * @param curato whether what the chemist gives has been taken: then it goes in half the time, and does not get worse
	 * @return the name of what one has now, empty when it has passed
	 */
	public static String aOra(String id, double da, double ora, boolean curato) {
		Condizione c = Condizione.di(id);
		if (c == null) {
			return "";
		}
		double gone = ora - da;
		if (curato) {
			return gone >= Math.max(3, c.ore() / 2) ? "" : id;
		}
		if (c.ore() > 0 && gone >= c.ore()) {
			return "";
		}
		if (!c.diventa().isEmpty() && c.dopo() > 0 && gone >= c.dopo()) {
			return c.diventa();
		}
		return id;
	}

	/** How much of a symptom the screen shows, 0 to 1: a grave thing more than a light one, half as much once one has been looked after. */
	public static float quanto(Condizione c, Sintomo s, boolean curato) {
		if (c == null || !c.sintomi().contains(s)) {
			return 0;
		}
		float all = switch (c.livello()) {
			case 1 -> 1f;
			case 2 -> 0.85f;
			case 3 -> 0.6f;
			case 4 -> 0.4f;
			default -> 0.25f;
		};
		return curato ? all / 2 : all;
	}

	/** By which part of one's pace one goes slower. */
	public static double passo(Condizione c, boolean curato) {
		return -0.32 * quanto(c, Sintomo.LENTO, curato);
	}
}
