package it.trapanimafia.provincia.pompieri;

import it.trapanimafia.world.gen.CityHash;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.SplittableRandom;

/**
 * The papers that come to an inspector's desk at the prevention office (phase 26 [VF-36, VF-38]): one a day, a place where people go, what its owner declares and what the photographs show; the rules of the game are beside it, and whoever
 * judges marks what is not in order. The rules are invented for the game, near to good sense and not to any law. Pure.
 */
public record Istruttoria(Luogo luogo, int metri, int persone, int uscite, int estintori, int mesi, boolean cartelli, boolean uscitaLibera) {
	/** What kind of place it is. */
	public enum Luogo {
		PANIFICIO, TEATRINO, PALESTRA, MAGAZZINO, TRATTORIA, ALBERGO, LUDOTECA, CANTINA;

		public String id() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	/** What may be wrong. */
	public enum Punto {
		USCITE, ESTINTORI, REVISIONE, CARTELLI, INGOMBRO;

		public String id() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	/** The rules of the game: a second way out over so many people, a third over so many; one extinguisher every so many square metres; looked over within so many months. */
	public static final int DUE_USCITE = 50, TRE_USCITE = 150, METRI = 100, MESI = 6;

	/** Those of a day at a place in the pile: some are in order, some are not. */
	public static Istruttoria di(long day, int n) {
		SplittableRandom rng = new SplittableRandom(CityHash.mix(day * 0x9E3779B97F4A7C15L + n * 7_919L + 0x36));
		Luogo what = Luogo.values()[rng.nextInt(Luogo.values().length)];
		int metres = 60 + rng.nextInt(12) * 35, people = switch (what) {
			case PANIFICIO, MAGAZZINO -> 6 + rng.nextInt(20);
			case CANTINA, LUDOTECA -> 20 + rng.nextInt(50);
			case TRATTORIA, PALESTRA -> 35 + rng.nextInt(70);
			case ALBERGO, TEATRINO -> 60 + rng.nextInt(140);
		};
		int ways = servono(people), need = (metres + METRI - 1) / METRI;
		boolean fine = rng.nextInt(10) < 3;
		return new Istruttoria(what, metres, people, !fine && ways > 1 && rng.nextInt(3) == 0 ? ways - 1 : ways + rng.nextInt(2), !fine && need > 1 && rng.nextInt(3) == 0 ? need - 1 : need + rng.nextInt(2),
				!fine && rng.nextInt(3) == 0 ? MESI + 1 + rng.nextInt(9) : 1 + rng.nextInt(MESI), fine || rng.nextInt(4) != 0, fine || rng.nextInt(4) != 0);
	}

	private static int servono(int people) {
		return people > TRE_USCITE ? 3 : people > DUE_USCITE ? 2 : 1;
	}

	/** What is not in order. */
	public Set<Punto> irregolari() {
		Set<Punto> out = EnumSet.noneOf(Punto.class);
		if (uscite < servono(persone)) {
			out.add(Punto.USCITE);
		}
		if (estintori * METRI < metri) {
			out.add(Punto.ESTINTORI);
		}
		if (mesi > MESI) {
			out.add(Punto.REVISIONE);
		}
		if (!cartelli) {
			out.add(Punto.CARTELLI);
		}
		if (!uscitaLibera) {
			out.add(Punto.INGOMBRO);
		}
		return out;
	}

	/** Whether what has been marked is what there is. */
	public boolean giusta(Set<Punto> marked) {
		return marked.equals(irregolari());
	}

	/** Those marked, as the page keeps them: the letters of their numbers. */
	public static Set<Punto> segnati(String marks) {
		Set<Punto> out = EnumSet.noneOf(Punto.class);
		for (char c : marks.toCharArray()) {
			if (c >= '0' && c < '0' + Punto.values().length) {
				out.add(Punto.values()[c - '0']);
			}
		}
		return out;
	}

	public static List<Istruttoria> giornata(long day, int many) {
		List<Istruttoria> out = new ArrayList<>();
		for (int k = 0; k < many; k++) {
			out.add(di(day, k));
		}
		return out;
	}
}
