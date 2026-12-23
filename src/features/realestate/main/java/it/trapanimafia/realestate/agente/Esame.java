package it.trapanimafia.realestate.agente;

import it.trapanimafia.world.gen.CityHash;

import java.util.ArrayList;
import java.util.List;

/**
 * The course and the examination to become an estate agent (phase 21 [CI-34]): a lesson a day, one question each, then ten questions before the board of the Chamber of Commerce. The answers are what
 * the game itself teaches to who buys and lets a home. Pure.
 */
public final class Esame {
	/** How many questions there are ("agente.domanda.N", with ".1" to ".3" for the answers), and which answer is the right one. */
	private static final int[] GIUSTE = {2, 1, 3, 1, 2, 3, 1, 2, 1, 3, 2, 1, 3, 2};
	public static final int LEZIONI = 5, DOMANDE = 10, SUFFICIENTE = 7, RISPOSTE = 3;
	/** The course, the examination and the entry in the register, in cents; every how many days one may try again. */
	public static final long CORSO = 28_000, TASSA = 7_700;
	public static final int RIPROVA = 3;

	private Esame() {
	}

	public static int quante() {
		return GIUSTE.length;
	}

	public static boolean giusta(int question, int answer) {
		return GIUSTE[question] == answer;
	}

	/** The question of a lesson: never the same twice in a course. */
	public static int lezione(String who, int lesson) {
		return ordine(who, 0).get(lesson);
	}

	/** The question of the examination at a place, for who tries on a day. */
	public static int domanda(String who, long day, int n) {
		return ordine(who, day).get(n);
	}

	private static List<Integer> ordine(String who, long salt) {
		List<Integer> left = new ArrayList<>(), out = new ArrayList<>();
		for (int k = 0; k < GIUSTE.length; k++) {
			left.add(k);
		}
		for (int k = 0; !left.isEmpty(); k++) {
			out.add(left.remove((int) Math.floorMod(CityHash.mix(who.hashCode() * 0x9E3779B9L ^ salt * 7_919L ^ k * 104_729L), (long) left.size())));
		}
		return out;
	}
}
