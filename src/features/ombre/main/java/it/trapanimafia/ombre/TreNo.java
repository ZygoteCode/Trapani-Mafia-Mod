package it.trapanimafia.ombre;

import it.trapanimafia.world.gen.CityHash;

/**
 * Three ways of saying no (phase 30 [DD-27]): short, with a joke, telling the truth. In the yard of a school somebody plays who insists and somebody who answers; a grown-up helps three of them to find the words. None of the three ways is
 * wrong, and none of what is asked for is a thing: a wall to climb, a morning to skip, a joke at somebody's expense. Pure.
 *
 * @param chi whose turn it is, {@code detto} how one has said it, or -1, {@code modi} how many times each way has been used
 */
record TreNo(long giorno, int chi, int detto, int secco, int ironico, int sincero) {
	static final int RAGAZZI = 3, SITUAZIONI = 6, MODI = 3;

	static TreNo nuovo(long day) {
		return new TreNo(day, 0, -1, 0, 0, 0);
	}

	/** What is played: three different things in a morning. */
	static int situazione(long day, int who) {
		return (int) (Math.floorMod(CityHash.mix(day * 0x51ED27L), (long) SITUAZIONI) + who * (1 + 4 * Math.floorMod(day, 2L))) % SITUAZIONI;
	}

	boolean finito() {
		return chi >= RAGAZZI;
	}

	TreNo dice(int way) {
		return detto >= 0 || finito() || way < 0 || way >= MODI ? this : new TreNo(giorno, chi, way, secco + (way == 0 ? 1 : 0), ironico + (way == 1 ? 1 : 0), sincero + (way == 2 ? 1 : 0));
	}

	TreNo avanti() {
		return detto < 0 ? this : new TreNo(giorno, chi + 1, -1, secco, ironico, sincero);
	}

	/** Whether all three have been tried: then the class has seen that there is more than one. */
	boolean tutti() {
		return secco > 0 && ironico > 0 && sincero > 0;
	}
}
