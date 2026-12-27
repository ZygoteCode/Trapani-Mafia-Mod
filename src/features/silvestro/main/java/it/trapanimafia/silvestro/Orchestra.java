package it.trapanimafia.silvestro;

/**
 * What the band plays on the last night of the year (phase 31 [CB-17, CB-26]): three little tunes of ours, for a dance: a polka, a waltz one can hold somebody to, a tarantella for after midnight. Quavers, one after the other; nobody else's
 * music. Pure.
 */
public final class Orchestra {
	/** One moment of it: the note of the tune, of the bass, of the chord; -1 for none; whether the drum beats. From 0 to 24, as the game counts them. */
	public record Battuta(int canto, int basso, int accordo, boolean tamburo) {
		static final Battuta ZITTA = new Battuta(-1, -1, -1, false);
	}

	private static final int N = -1;
	/** Two in a bar, quick. */
	private static final int[] POLKA = {12, 14, 16, 12, 17, 16, 14, N, 11, 12, 14, 11, 16, 14, 12, N, 12, 14, 16, 19, 21, 19, 17, 16, 14, 16, 17, 14, 12, N, 12, N}, POLKA_SOTTO = {0, 5, 7, 0, 0, 5, 7, 0};
	/** Three in a bar. */
	private static final int[] VALZER = {16, N, N, 14, 12, N, 9, N, N, 11, 12, N, 14, N, N, 16, 14, N, 11, N, N, N, N, N, 16, N, N, 17, 19, N, 21, N, N, 19, 17, N, 16, N, 14, 12, N, 11, 12, N, N, N, N, N},
			VALZER_SOTTO = {0, 9, 5, 7, 0, 5, 7, 0};
	/** Six in a bar, and faster and faster in the feet. */
	private static final int[] TARANTELLA = {16, 17, 16, 14, 12, 14, 16, N, 19, 16, N, N, 14, 16, 14, 12, 11, 12, 14, N, 17, 14, N, N, 16, 17, 19, 21, 19, 17, 16, 14, 12, 14, 11, N, 12, N, N, 19, N, N, 12, N, N, N, N, N},
			TARANTELLA_SOTTO = {0, 0, 7, 7, 0, 7, 0, 0};

	private Orchestra() {
	}

	/** Which tune at which hour from midnight: the waltz before, the tarantella after. */
	static int quale(double h, long quaver) {
		return h >= 0 ? Math.floorMod(quaver / 384, 3L) == 2 ? 0 : 2 : h > -0.45 ? 1 : (int) Math.floorMod(quaver / 384, 2L);
	}

	/** A quaver of a tune: four times round, and a breath. */
	public static Battuta di(int tune, long quaver) {
		int[] song = tune == 0 ? POLKA : tune == 1 ? VALZER : TARANTELLA, under = tune == 0 ? POLKA_SOTTO : tune == 1 ? VALZER_SOTTO : TARANTELLA_SOTTO;
		int bar = tune == 0 ? 4 : 6, t = (int) Math.floorMod(quaver, song.length * 4L + 16);
		if (t >= song.length * 4) {
			return Battuta.ZITTA;
		}
		int q = t % song.length, low = under[q * under.length / song.length], beat = q % bar;
		boolean first = beat == 0, off = tune == 1 ? beat == 2 || beat == 4 : beat == bar / 2;
		return new Battuta(song[q], first ? low : -1, off ? low + 7 + (q / bar % 2 == 0 ? 0 : 5) : -1, first || tune == 0 && beat == 2);
	}

	/** Every how many ticks there is a quaver: the waltz takes its time. */
	static int passo(int tune) {
		return tune == 1 ? 4 : 3;
	}
}
