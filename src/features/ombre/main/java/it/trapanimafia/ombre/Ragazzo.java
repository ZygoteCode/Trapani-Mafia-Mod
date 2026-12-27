package it.trapanimafia.ombre;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * Somebody who worries for one who is sixteen (phase 30 [DD-42]): a telephone that nobody has bought, evenings «to keep somebody company». It is told, never shown, and it is stopped: with the after-school club and the gym, or with the
 * Carabinieri, who look for the grown-up and not for the boy or the girl; and if one minds one's own business somebody else will see to it. Pure.
 *
 * @param passo  0 nothing, 1 one has listened, 2 one has answered, {@code giorno} on which day
 * @param chi    who has told one, {@code scelta} what one has said
 */
record Ragazzo(int passo, long giorno, String chi, int scelta) {
	/** What one may say: the club, the 112, nothing. */
	static final int CLUB = 0, CARABINIERI = 1, NIENTE = 2;
	/** After how many days one hears how it has gone; how long before somebody else worries. */
	static final int SI_SA = 3, RIPOSA = 28;
	private static final long MAI = Long.MIN_VALUE / 2;
	static final Ragazzo NESSUNO = new Ragazzo(0, MAI, "", -1);
	static final Codec<Ragazzo> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.optionalFieldOf("passo", 0).forGetter(Ragazzo::passo), Codec.LONG.optionalFieldOf("giorno", MAI).forGetter(Ragazzo::giorno),
			Codec.STRING.optionalFieldOf("chi", "").forGetter(Ragazzo::chi), Codec.INT.optionalFieldOf("scelta", -1).forGetter(Ragazzo::scelta)).apply(i, Ragazzo::new));

	/** Whether somebody may come to one with it. */
	boolean libero(long day) {
		return passo == 0 && day - giorno >= RIPOSA;
	}

	Ragazzo ascolta(String who, long day) {
		return libero(day) ? new Ragazzo(1, day, who, -1) : this;
	}

	Ragazzo dice(int what, long day) {
		return passo != 1 || what < 0 || what > NIENTE ? this : new Ragazzo(2, day, chi, what);
	}

	/** Whether one hears of it today. */
	boolean siSa(long day) {
		return passo == 2 && day - giorno >= SI_SA;
	}

	/** One has heard: it is over, for a while. */
	Ragazzo chiuso(long day) {
		return new Ragazzo(0, day, "", -1);
	}

	/** One has listened and gone away without a word: after a day it is as if one had said nothing. */
	Ragazzo passa(long day) {
		return passo == 1 && day > giorno ? new Ragazzo(2, giorno, chi, NIENTE) : this;
	}
}
