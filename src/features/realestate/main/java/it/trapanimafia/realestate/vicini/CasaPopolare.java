package it.trapanimafia.realestate.vicini;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * The public housing of the town (phase 21 [CI-43]): who has little and has no home asks for one, gets so many points, and waits for their turn. The points and the days are of the game; the notice
 * and the ranking are how it works for real. Told without a joke. Pure.
 */
public record CasaPopolare(long chiesta, int punti, long tocca) {
	public static final Codec<CasaPopolare> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.fieldOf("chiesta").forGetter(CasaPopolare::chiesta), Codec.INT.fieldOf("punti").forGetter(CasaPopolare::punti), Codec.LONG.fieldOf("tocca").forGetter(CasaPopolare::tocca)).apply(i, CasaPopolare::new));

	/** Over how much money one is not among those it is for; the rent of a day. */
	public static final long LIMITE = 120_000, CANONE = 300;

	public static boolean spetta(long money, boolean hasHome) {
		return money < LIMITE && !hasHome;
	}

	/** One point for each hundred euros one is under the limit, two for each of the family, three for who has been put out of a home. */
	public static CasaPopolare domanda(long money, int family, boolean evicted, long day) {
		int points = (int) Math.min(12, (LIMITE - money) / 10_000) + 2 * Math.min(4, family) + (evicted ? 3 : 0);
		return new CasaPopolare(day, points, day + Math.max(4, 22 - points));
	}

	/** Whether one's turn has come. */
	public boolean pronta(long day) {
		return day >= tocca;
	}

	/** About how many are before one in the ranking. */
	public int davanti(long day) {
		return (int) Math.max(0, (tocca - day) * 3);
	}
}
