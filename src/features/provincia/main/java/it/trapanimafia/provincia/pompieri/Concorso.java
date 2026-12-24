package it.trapanimafia.provincia.pompieri;

import it.trapanimafia.residents.gen.NameBank;
import it.trapanimafia.world.gen.CityHash;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.SplittableRandom;

/**
 * The papers of the competition for firemen (phase 26 [VF-38]): the questions of the written test, those of the class, those for who wants to be in charge; the talk with the commander, where there is no wrong answer but some are worth
 * more; the list, with invented people in it. The questions are about what the brigade teaches to everybody, a little arithmetic, the province. Pure.
 */
public final class Concorso {
	/** Which answer is the right one to each question ("carriera.quiz.N", with ".1" to ".3" for the answers). */
	private static final int[] QUIZ = {2, 1, 3, 2, 3, 1, 2, 3, 1, 2, 1, 3, 2, 1, 3, 2, 1, 3, 2, 1, 3, 1};
	/** Those of the tests inside the Corps ("carriera.capo.N"). */
	private static final int[] CAPO = {1, 3, 2, 3, 1, 2, 3, 1, 2, 1};
	/** What each answer of the talk is worth ("carriera.colloquio.N"). */
	private static final int[][] COLLOQUIO = {{0, 2, 1}, {1, 2, 0}, {2, 0, 1}, {1, 2, 0}, {2, 0, 2}, {0, 2, 1}, {1, 0, 2}, {2, 1, 0}};
	public static final int RISPOSTE = 3, A_COLLOQUIO = 3;

	/** Somebody in the list: the name, the points. */
	public record Candidato(String nome, double punti) {
	}

	private Concorso() {
	}

	public static int quanteQuiz() {
		return QUIZ.length;
	}

	public static int quanteCapo() {
		return CAPO.length;
	}

	public static int quanteColloquio() {
		return COLLOQUIO.length;
	}

	public static boolean giusta(int question, int answer) {
		return QUIZ[question] == answer;
	}

	public static boolean giustaCapo(int question, int answer) {
		return CAPO[question] == answer;
	}

	public static int vale(int question, int answer) {
		return COLLOQUIO[question][answer - 1];
	}

	/** The question at a place, for somebody and for one time of the test: never the same twice in a test. */
	private static int pesca(int many, String who, long when, int n, int salt) {
		List<Integer> left = new ArrayList<>();
		for (int k = 0; k < many; k++) {
			left.add(k);
		}
		int out = 0;
		for (int k = 0; k <= n; k++) {
			out = left.remove((int) Math.floorMod(CityHash.mix(who.hashCode() * 0x9E3779B9L ^ when * 7_919L ^ k * 104_729L ^ salt * 15_485_863L), (long) left.size()));
		}
		return out;
	}

	/** The n-th question of the written test, for who has a call whose test begins on that day. */
	public static int quiz(String who, long from, int n) {
		return pesca(QUIZ.length, who, from, n, 1);
	}

	/** In class: others than those of the written test, as far as there are any. */
	public static int classe(String who, long from, int n) {
		return pesca(QUIZ.length, who, from + 1_000_003L, n, 1);
	}

	public static int capo(String who, long day, int n) {
		return pesca(CAPO.length, who, day, n, 2);
	}

	public static int colloquio(String who, long from, int n) {
		return pesca(COLLOQUIO.length, who, from, n, 3);
	}

	/** The others in the list of a call, the best first: invented names, points as in any class. */
	public static List<Candidato> altri(long call, int many) {
		SplittableRandom rng = new SplittableRandom(CityHash.mix(call * 0x9E3779B97F4A7C15L + 0x38));
		List<Candidato> out = new ArrayList<>();
		for (int k = 0; k < many; k++) {
			double bell = (rng.nextDouble() + rng.nextDouble() + rng.nextDouble() + rng.nextDouble() - 2) * 1.73; // about a normal one
			double points = Math.clamp(Math.round((62 + bell * 11.5) * 2) / 2.0, 34, 95);
			out.add(new Candidato(NameBank.surname(rng) + " " + "ABCDEFGILMNPRSV".charAt(rng.nextInt(15)) + ".", points));
		}
		out.sort(Comparator.comparingDouble(c -> -c.punti()));
		return out;
	}

	/** The place somebody has with so many points: who has as many as another goes before, being younger of mind. */
	public static int posto(long call, int many, double points) {
		return 1 + (int) altri(call, many).stream().filter(c -> c.punti() > points).count();
	}
}
