package it.trapanimafia.quotidiano.studi;

import it.trapanimafia.world.gen.CityHash;

import java.util.Collection;
import java.util.List;

/**
 * The course of the Polo (phase 32 [AD-29]): six exams, each of two lessons with three things apiece that are true of these places, and an oral of five questions on them. What is asked is what has been taught: whoever has listened passes. The mark
 * goes from eighteen to thirty with honours, as everywhere, and may be refused, as everywhere. Pure.
 */
public final class Esame {
	public static final List<String> MATERIE = List.of("storia", "saline", "geografia", "arte", "diritto", "lingua");
	public static final int LEZIONI = 2, PER_LEZIONE = 3, FATTI = LEZIONI * PER_LEZIONE, DOMANDE = 5, RISPOSTE = 3;
	/** Within how many seconds an answer is a quick one, and after how many it is a silence. */
	static final int PRONTA = 8, SILENZIO = 26;
	/** Thirty with honours, and a hundred and ten with honours. */
	public static final int LODE = 31, CENTODIECI_E_LODE = 111;

	private Esame() {
	}

	private static int[] mescola(int[] of, long seed) {
		for (int k = of.length - 1; k > 0; k--) {
			int o = (int) Math.floorMod(CityHash.mix(seed * 31 + k * 7_919L), (long) (k + 1)), was = of[k];
			of[k] = of[o];
			of[o] = was;
		}
		return of;
	}

	/** Which of the six things are asked, in which order. */
	static int[] domande(long seed) {
		int[] all = new int[FATTI];
		for (int k = 0; k < FATTI; k++) {
			all[k] = k;
		}
		return java.util.Arrays.copyOf(mescola(all, seed), DOMANDE);
	}

	/** In which order the three answers stand; the right one is number 0. */
	static int[] ordine(long seed, int question) {
		return mescola(new int[] {0, 1, 2}, seed * 131 + question);
	}

	/** The mark of an oral, or 0 for «we shall meet again». */
	public static int voto(int right, int quick) {
		return switch (Math.clamp(right, 0, DOMANDE)) {
			case 5 -> quick >= 4 ? LODE : quick >= 2 ? 30 : 29;
			case 4 -> 25 + Math.min(2, quick);
			case 3 -> 18 + 2 * Math.min(2, quick);
			default -> 0; // whoever guesses gets three in one oral out of five
		};
	}

	/** The mean of the marks, in hundredths; honours count thirty. */
	public static int media(Collection<Integer> marks) {
		return marks.isEmpty() ? 0 : (int) Math.round(marks.stream().mapToInt(v -> Math.min(30, v)).average().orElse(0) * 100);
	}

	/** The mark of the degree: out of the mean, the thesis, half a point for each honours; {@link #CENTODIECI_E_LODE} for the best. */
	public static int laurea(Collection<Integer> marks, int thesis) {
		double from = media(marks) / 100.0 * 110 / 30 + thesis + marks.stream().filter(v -> v == LODE).count() * 0.5;
		return from >= 113 ? CENTODIECI_E_LODE : (int) Math.min(110, Math.round(from));
	}

	/** How a mark is written. */
	public static String scritto(int mark) {
		return mark == LODE ? "30L" : mark == CENTODIECI_E_LODE ? "110L" : String.valueOf(mark);
	}
}
