package it.trapanimafia.ombre;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;

/**
 * Some chairs in a ring, two evenings a week (phase 30 [DD-23]). Somebody tells how it went, the others listen; one may say something or nothing. Every evening leaves something, always the same, and there is nothing in it one could finish or
 * win. Pure.
 *
 * @param volte how many evenings one has been there, {@code ultima} the last
 */
record Gruppo(int volte, long ultima) {
	/** The stories there are; the three things one may say, and the fourth, that is nothing. */
	static final int STORIE = 8, TACE = 3;
	static final Gruppo MAI = new Gruppo(0, Long.MIN_VALUE / 2);
	static final Codec<Gruppo> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.optionalFieldOf("volte", 0).forGetter(Gruppo::volte), Codec.LONG.optionalFieldOf("ultima", Long.MIN_VALUE / 2).forGetter(Gruppo::ultima)).apply(i, Gruppo::new));

	/** Whose turn it is on an evening: another one each time, until all have spoken. */
	static int storia(long day) {
		int week = (int) Math.floorMod(Math.floorDiv(day, 7L), 4L);
		return (week * 2 + (CityCalendar.weekday(day) >= 3 ? 1 : 0)) % STORIE;
	}

	boolean stasera(long day) {
		return ultima == day;
	}

	Gruppo viene(long day) {
		return stasera(day) ? this : new Gruppo(volte + 1, day);
	}

	/** Whether one has been there in the last week: then one is not alone. */
	boolean segue(long day) {
		return day - ultima <= 7;
	}
}
