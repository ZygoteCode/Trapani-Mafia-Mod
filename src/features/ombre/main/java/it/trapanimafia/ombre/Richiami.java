package it.trapanimafia.ombre;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.Lucidita.Esito;

import java.util.ArrayList;
import java.util.List;

/**
 * A master and who works for him (phase 30 [DD-9]): once he says it, twice he sends one home for a day, three times in ten days he lets one go, and is sorry. After fourteen days of being well one goes and talks to him, and what one could do one
 * can still do. Pure.
 *
 * @param giorni   the days on which one came to work and could not
 * @param casa     the last day on which one is to stay at home; {@code riposo} the same, when one has been in a hospital: then it is no reproach
 * @param mestiere the trade that has been lost, as it was; empty when none has
 * @param via      since which day
 */
record Richiami(List<Long> giorni, long casa, String mestiere, long via, long riposo) {
	static final int TRE = 3, DIECI = 10, PULITI = 14;
	static final Richiami NESSUNO = new Richiami(List.of(), Long.MIN_VALUE / 2, "", Long.MIN_VALUE / 2, Long.MIN_VALUE / 2);
	static final Codec<Richiami> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.listOf().optionalFieldOf("giorni", List.of()).forGetter(Richiami::giorni), Codec.LONG.optionalFieldOf("casa", Long.MIN_VALUE / 2).forGetter(Richiami::casa),
			Codec.STRING.optionalFieldOf("mestiere", "").forGetter(Richiami::mestiere), Codec.LONG.optionalFieldOf("via", Long.MIN_VALUE / 2).forGetter(Richiami::via),
			Codec.LONG.optionalFieldOf("riposo", Long.MIN_VALUE / 2).forGetter(Richiami::riposo)).apply(i, Richiami::new));

	/** How many of the last ten days, today with them. */
	int recenti(long day) {
		return (int) giorni.stream().filter(d -> d > day - DIECI && d <= day).count();
	}

	/** One has come to work, and could not. */
	Richiami sbaglia(long day) {
		if (giorni.contains(day)) {
			return this; // once a day is enough
		}
		List<Long> all = new ArrayList<>(giorni.stream().filter(d -> d > day - DIECI).toList());
		all.add(day);
		return new Richiami(List.copyOf(all), all.size() == TRE - 1 ? day + 1 : casa, mestiere, via, riposo);
	}

	/** What he says now. */
	Esito esito(long day) {
		int n = recenti(day);
		return n >= TRE ? Esito.VIA : n == TRE - 1 ? Esito.SOSPESO : n == 1 ? Esito.RICHIAMO : Esito.BENE;
	}

	boolean aCasa(long day) {
		return day <= casa;
	}

	/** Let go, with what one could do. */
	Richiami perde(String trade, long day) {
		return new Richiami(List.of(), Long.MIN_VALUE / 2, trade, day, riposo);
	}

	/** One has been in a hospital: the master has heard of it. */
	Richiami riposa(long lastDay) {
		return new Richiami(giorni, casa, mestiere, via, lastDay);
	}

	boolean fuori() {
		return !mestiere.isEmpty();
	}

	/** How many days are still missing before he listens; 0 when he does. */
	long mancano(long clean) {
		return Math.max(0, PULITI - Math.max(0, clean));
	}

	Richiami torna() {
		return NESSUNO;
	}
}
