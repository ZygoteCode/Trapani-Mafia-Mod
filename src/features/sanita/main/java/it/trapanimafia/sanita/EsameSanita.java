package it.trapanimafia.sanita;

import it.trapanimafia.world.gen.CityHash;

import java.util.ArrayList;
import java.util.List;

/** The examination of the trades of the health service (phase 27 [OS-39, OS-40]): it asks what whoever goes from door to door in the province should know, its streets, its islands, its feasts. Never a question of medicine. Pure. */
public final class EsameSanita {
	/** Which answer is the right one ("esame.N", with ".0" to ".2" for the answers). */
	private static final int[] GIUSTE = {1, 0, 2, 1, 2, 0, 1, 2, 0, 1, 0, 2, 1, 0};
	public static final int RISPOSTE = 3;

	private EsameSanita() {
	}

	public static int quante() {
		return GIUSTE.length;
	}

	public static boolean giusta(int question, int answer) {
		return GIUSTE[question] == answer;
	}

	/** The n-th question for somebody, from a day on: never the same twice in one sitting. */
	public static int domanda(String who, long day, int n) {
		List<Integer> left = new ArrayList<>();
		for (int k = 0; k < GIUSTE.length; k++) {
			left.add(k);
		}
		int out = 0;
		for (int k = 0; k <= Math.min(n, GIUSTE.length - 1); k++) {
			out = left.remove((int) Math.floorMod(CityHash.mix(who.hashCode() * 0x9E3779B9L ^ day * 7_919L ^ k * 104_729L), (long) left.size()));
		}
		return out;
	}
}
