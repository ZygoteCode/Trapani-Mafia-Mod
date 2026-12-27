package it.trapanimafia.ombre;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * To stay for some time at Casa Maestrale (phase 30 [DD-21]): three weeks, six, or three months of the house. A day there has three things in it: a morning's work, the chairs under the carob, the long table in the evening. The days of the
 * house go by faster than those of the town: whoever has been there for all three has lived four of them. The gate has no leaf: one may go whenever one likes, and then the count is lost, not what one has learnt. Pure.
 *
 * @param scelta  how long one has said, 0 when one does not live there; {@code entrato} since which day of the town
 * @param giorni  how many days of the house have gone by
 * @param oggi    the day of the town that is being lived, {@code fatti} what one has been there for, a bit for each of the three
 * @param saltati how many days in a row one has been there for nothing
 * @param finiti  how many times one has stayed as long as one had said, {@code uscito} when one left last
 */
record Comunita(int scelta, long entrato, int giorni, long oggi, int fatti, int saltati, int finiti, long uscito) {
	enum Momento {
		LAVORO(9, 12), CERCHIO(15, 17), TAVOLA(19.5, 21.5);

		final double da, a;

		Momento(double from, double to) {
			da = from;
			a = to;
		}

		String id() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}

		static Momento ora(double hour) {
			for (Momento m : values()) {
				if (hour >= m.da && hour < m.a) {
					return m;
				}
			}
			return null;
		}
	}

	private static final long MAI = Long.MIN_VALUE / 2;
	static final int[] DURATE = {21, 42, 90};
	/** How many days of the house one has lived, by how many of the three things one has been there for; after how many empty ones nobody waits any more. */
	private static final int[] VISSUTI = {0, 2, 3, 4};
	static final int PASSO = 4, VUOTI = 2;
	static final Comunita FUORI = new Comunita(0, MAI, 0, MAI, 0, 0, 0, MAI);
	static final Codec<Comunita> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.optionalFieldOf("scelta", 0).forGetter(Comunita::scelta), Codec.LONG.optionalFieldOf("entrato", MAI).forGetter(Comunita::entrato),
			Codec.INT.optionalFieldOf("giorni", 0).forGetter(Comunita::giorni), Codec.LONG.optionalFieldOf("oggi", MAI).forGetter(Comunita::oggi), Codec.INT.optionalFieldOf("fatti", 0).forGetter(Comunita::fatti),
			Codec.INT.optionalFieldOf("saltati", 0).forGetter(Comunita::saltati), Codec.INT.optionalFieldOf("finiti", 0).forGetter(Comunita::finiti), Codec.LONG.optionalFieldOf("uscito", MAI).forGetter(Comunita::uscito)).apply(i, Comunita::new));

	boolean dentro() {
		return scelta > 0;
	}

	/** One has said for how long, and is expected; and one has come through the gate. */
	Comunita entra(int howLong, long day) {
		return dentro() ? this : new Comunita(howLong, day, 0, day, 0, 0, finiti, uscito);
	}

	boolean fatto(Momento m) {
		return (fatti & 1 << m.ordinal()) != 0;
	}

	/** One has been there for one of the three. */
	Comunita presente(Momento m, long day) {
		return !dentro() || day != oggi || fatto(m) ? this : new Comunita(scelta, entrato, giorni, oggi, fatti | 1 << m.ordinal(), 0, finiti, uscito);
	}

	/** Whether this evening is the last one: with it the days are as many as one had said. */
	boolean ultima() {
		return dentro() && giorni + VISSUTI[Integer.bitCount(fatti | 1 << Momento.TAVOLA.ordinal())] >= scelta;
	}

	/** One has stayed as long as one had said. */
	Comunita conclude(long day) {
		return new Comunita(0, MAI, 0, MAI, 0, 0, finiti + 1, day);
	}

	/** One goes before the time. Nobody shuts anything behind one's back. */
	Comunita vaVia(long day) {
		return new Comunita(0, MAI, 0, MAI, 0, 0, finiti, day);
	}

	/** A day of the town is over: it is counted, by what one has been there for. A town that has gone on without one is not. */
	Comunita passa(long day) {
		if (!dentro() || day <= oggi) {
			return this;
		}
		int n = Integer.bitCount(fatti), empty = n == 0 && entrato != oggi ? saltati + 1 : 0;
		return empty >= VUOTI ? vaVia(day) : new Comunita(scelta, entrato, Math.min(scelta, giorni + VISSUTI[n]), day, 0, empty, finiti, uscito);
	}
}
