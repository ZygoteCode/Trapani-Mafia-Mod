package it.trapanimafia.events.chiesa;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * The shopping somebody has already paid for at a counter, for whoever needs it (phase 23 [CC-19]): how many are left in the jar, and the day they were last counted. Who takes them is not written
 * anywhere. Pure.
 */
public record Sospeso(int restano, long giorno) {
	public static final Codec<Sospeso> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.fieldOf("restano").forGetter(Sospeso::restano), Codec.LONG.fieldOf("giorno").forGetter(Sospeso::giorno)).apply(i, Sospeso::new));
	/** What one is worth, in cents, and how many a jar holds. */
	public static final long VALE = 500;
	public static final int PIENO = 12;

	public Sospeso piu() {
		return new Sospeso(Math.min(PIENO, restano + 1), giorno);
	}

	/** Brings it to a day: from one to three go in a day, the more families are in difficulty round about. */
	public Sospeso fino(long day, int families) {
		if (day <= giorno) {
			return this;
		}
		long gone = Math.min(restano, (day - giorno) * Math.clamp((families + 3) / 6, families == 0 ? 0 : 1, 3));
		return new Sospeso((int) (restano - gone), day);
	}
}
