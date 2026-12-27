package it.trapanimafia.ombre;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * The free course of the Tuesdays (phase 30 [DD-33]): what anybody can do when somebody is unwell, before whoever knows how arrives. Two evenings: in the first the three things, one after the other; in the second one does them all, in their
 * order, on a dummy that has no face. There is nothing of medicine in it: what else is to be done is said by who answers at the 118. Pure.
 *
 * @param sere how many evenings one has done, {@code ultima} the last of them
 */
record Corso(int sere, long ultima) {
	/** The three things of the first evening; the four steps of the second, in their order. */
	static final int COSE = 3, PASSI = 4;
	static final Corso MAI = new Corso(0, Long.MIN_VALUE / 2);
	static final Codec<Corso> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.optionalFieldOf("sere", 0).forGetter(Corso::sere), Codec.LONG.optionalFieldOf("ultima", Long.MIN_VALUE / 2).forGetter(Corso::ultima)).apply(i, Corso::new));

	/** How many evenings it takes. */
	static int tutte() {
		return Dati.leggi("prevenzione").getAsJsonObject("corso").get("sere").getAsInt();
	}

	boolean fatto() {
		return sere >= tutte();
	}

	boolean stasera(long day) {
		return ultima == day;
	}

	Corso sera(long day) {
		return stasera(day) || fatto() ? this : new Corso(sere + 1, day);
	}

	/** The good answer to each of the three things: which of the lines. */
	static final int[] GIUSTA = {1, 0, 2};

	/** How the four steps are written on the board before one has put them in order. */
	static int[] sparsi(long seed) {
		int[] out = {2, 0, 3, 1};
		int turn = (int) Math.floorMod(it.trapanimafia.world.gen.CityHash.mix(seed), 3L);
		return turn == 0 ? out : turn == 1 ? new int[] {3, 1, 0, 2} : new int[] {1, 3, 2, 0};
	}
}
