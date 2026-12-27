package it.trapanimafia.ombre;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * The way one goes with the public service (phase 30 [DD-18]): eight meetings some days apart. One is welcomed, tells how one's days are, writes three lines that two of them propose and one oneself, and then goes back now and then to say how it
 * is going. Who misses three in a row finds the folder shut and the door open: one starts again from where one was, never from the beginning. Nothing here decides a therapy: that is no business of a game. Pure.
 *
 * @param aperto   whether somebody is expecting them
 * @param incontri how many there have been, {@code prossimo} the day of the next
 * @param assenze  how many have been missed in a row, {@code ultimo} the last day one was there
 * @param riaperto how many times one has started again, {@code patto} the line one has written: -1 not yet
 */
record Programma(boolean aperto, int incontri, long prossimo, int assenze, long ultimo, int riaperto, int patto) {
	enum Fase {
		ACCOGLIENZA, VALUTAZIONE, PATTO, MONITORAGGIO, CONCLUSO;

		String id() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	private static final long MAI = Long.MIN_VALUE / 2;
	/** After how many meetings each part is over; the last of them is all. */
	private static final int[] FINO = {1, 3, 4, 8};
	static final int INCONTRI = FINO[3], OGNI = 3, TOLLERA = 1, TRE = 3;
	/** The three lines one may write: the chairs in a ring, the truth at home, another way in the evening. */
	static final int GRUPPO = 0, CASA = 1, STRADA = 2;
	static final Programma NESSUNO = new Programma(false, 0, MAI, 0, MAI, 0, -1);
	static final Codec<Programma> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.BOOL.optionalFieldOf("aperto", false).forGetter(Programma::aperto), Codec.INT.optionalFieldOf("incontri", 0).forGetter(Programma::incontri),
			Codec.LONG.optionalFieldOf("prossimo", MAI).forGetter(Programma::prossimo), Codec.INT.optionalFieldOf("assenze", 0).forGetter(Programma::assenze), Codec.LONG.optionalFieldOf("ultimo", MAI).forGetter(Programma::ultimo),
			Codec.INT.optionalFieldOf("riaperto", 0).forGetter(Programma::riaperto), Codec.INT.optionalFieldOf("patto", -1).forGetter(Programma::patto)).apply(i, Programma::new));

	boolean mai() {
		return !aperto && incontri == 0 && riaperto == 0;
	}

	Fase fase() {
		for (int k = 0; k < FINO.length; k++) {
			if (incontri < FINO[k]) {
				return Fase.values()[k];
			}
		}
		return Fase.CONCLUSO;
	}

	boolean concluso() {
		return incontri >= INCONTRI;
	}

	/** One asks for an appointment: the first there is. Whoever had stopped goes on from where they were; whoever had finished comes back for the last part of it. */
	Programma chiede(long day) {
		if (aperto) {
			return this;
		}
		return new Programma(true, concluso() ? FINO[2] : incontri, Procedimento.feriale(day), 0, ultimo, mai() ? 0 : riaperto + 1, patto);
	}

	/** Whether there is a meeting for them on a day: on the one that was said, or on any after it until it is moved. */
	boolean atteso(long day) {
		return aperto && day >= prossimo && ultimo != day;
	}

	/** One has been there, and has said something. */
	Programma incontro(int answer, long day) {
		if (!atteso(day)) {
			return this;
		}
		int n = incontri + 1;
		return new Programma(n < INCONTRI, n, Procedimento.feriale(day + OGNI), 0, day, riaperto, fase() == Fase.PATTO ? answer : patto);
	}

	/** What the days do by themselves: a meeting that has been missed is moved, at the third the folder is shut; the same when nothing. */
	Programma passa(long day) {
		if (!aperto || day <= prossimo + TOLLERA) {
			return this;
		}
		int missed = assenze + 1;
		return new Programma(missed < TRE, incontri, Procedimento.feriale(day + 1), missed, ultimo, riaperto, patto);
	}
}
