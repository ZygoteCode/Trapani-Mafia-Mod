package it.trapanimafia.events.chiesa;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * Who has been listened to and what comes of it (phase 23 [CC-14]): one way at a time, made of steps with their day, from one to fourteen days in all. No money in hand; the bills that are paid for
 * somebody stay under a ceiling in a year. Pure.
 *
 * @param da    the day one was listened to
 * @param fatti how many steps have been done
 */
public record Ascolto(Via via, long da, int fatti) {
	/** The ways out there are: the first step after so many days, how many there are, one every so many days; whether one has to be there oneself. */
	public enum Via {
		SPESA(0, 4, 3, true), BOLLETTE(2, 1, 1, false), LAVORO(1, 1, 1, false), DEBITI(3, 1, 1, false), PAROLE(1, 3, 4, true);

		public final int primo, passi, ogni;
		public final boolean presente;

		Via(int first, int steps, int every, boolean there) {
			primo = first;
			passi = steps;
			ogni = every;
			presente = there;
		}

		public String key() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}

		/** For how many days it goes on. */
		public int dura() {
			return primo + (passi - 1) * ogni;
		}
	}

	/** What can be paid for the bills of one person in a year, in cents. */
	public static final long TETTO = 15_000;
	public static final Codec<Ascolto> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.xmap(Via::valueOf, Via::name).fieldOf("via").forGetter(Ascolto::via), Codec.LONG.fieldOf("da").forGetter(Ascolto::da),
			Codec.INT.optionalFieldOf("fatti", 0).forGetter(Ascolto::fatti)).apply(i, Ascolto::new));

	/** The day of a step. */
	public long giorno(int step) {
		return da + via.primo + (long) step * via.ogni;
	}

	public boolean finito() {
		return fatti >= via.passi;
	}

	/** Whether there is something to do or to be told on a day. Who is late loses nothing: the step waits. */
	public boolean pronto(long day) {
		return !finito() && day >= giorno(fatti);
	}

	/** A step more: the next is counted from when this one was really done. */
	public Ascolto passo(long day) {
		long late = Math.max(0, day - giorno(fatti));
		return new Ascolto(via, da + late, fatti + 1);
	}

	/** How much of a bill can be paid for who has had so much in the year: all of it or nothing. */
	public static boolean basta(long given, long bill) {
		return bill > 0 && given + bill <= TETTO;
	}
}
