package it.trapanimafia.ombre;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * What one has found on the ground and has not yet handed in (phase 30 [DD-5]). It is no thing of the game: a number written beside who carries it. So nobody can sell it, give it, throw it, find it in a chest, or do anything with it at all but take
 * it to who must have it. Pure.
 *
 * @param quanti how many, {@code da} since which day
 */
record Tasca(int quanti, long da) {
	/** Over so many it is not something one has forgotten in a pocket [DD-17]. */
	static final int SOGLIA = 3;
	static final Tasca VUOTA = new Tasca(0, 0);
	static final Codec<Tasca> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.optionalFieldOf("quanti", 0).forGetter(Tasca::quanti), Codec.LONG.optionalFieldOf("da", 0L).forGetter(Tasca::da)).apply(i, Tasca::new));

	Tasca prende(long day) {
		return new Tasca(quanti + 1, quanti == 0 ? day : da);
	}

	boolean troppi() {
		return quanti > SOGLIA;
	}
}
