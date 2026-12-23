package it.trapanimafia.provincia.pompieri;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The work of a crew, and the hand somebody gives them (phase 26 [VF-18], [NC3-346]): it goes on by itself; each time one helps it goes on faster, up to a point, and who does it at the wrong moment is told why not.
 * With the cat the rule is another: slowly, for who runs sends it up again. Pure.
 */
final class Lavoro {
	enum Esito {
		/** The crew is not there yet; it is over; one moment, not so often; one has done enough; it helped; one was running and the cat has gone up again. */
		NON_ANCORA, FINITO, PIANO, BASTA, BENE, SCAPPA
	}

	/** How many ticks between a hand and the next; how many each may give; how many seconds each is worth, how many the cat loses. */
	static final int RESPIRO = 24, MANI = 8;
	static final double VALE = 2.5, PERDE = 7;

	final Caso caso;
	double fatto;
	/** How many times each has helped, and when last. */
	final Map<UUID, Integer> mani = new HashMap<>();
	private final Map<UUID, Long> ultima = new HashMap<>();

	Lavoro(Caso caso) {
		this.caso = caso;
	}

	/** Another second of theirs. */
	void secondo() {
		fatto = Math.min(caso.secondi, fatto + 1);
	}

	boolean finito() {
		return fatto >= caso.secondi;
	}

	/** How far it is, 0 to 1. */
	double parte() {
		return Math.min(1, fatto / caso.secondi);
	}

	Esito aiuta(UUID who, long now, boolean there, boolean running) {
		if (!there) {
			return Esito.NON_ANCORA;
		}
		if (finito()) {
			return Esito.FINITO;
		}
		if (caso == Caso.GATTO && running) {
			corre();
			return Esito.SCAPPA;
		}
		if (now - ultima.getOrDefault(who, Long.MIN_VALUE / 2) < RESPIRO) {
			return Esito.PIANO;
		}
		if (mani.getOrDefault(who, 0) >= MANI) {
			return Esito.BASTA;
		}
		ultima.put(who, now);
		mani.merge(who, 1, Integer::sum);
		fatto = Math.min(caso.secondi, fatto + VALE);
		return Esito.BENE;
	}

	/** Somebody runs under the tree. */
	void corre() {
		if (caso == Caso.GATTO && !finito()) {
			fatto = Math.max(0, fatto - PERDE);
		}
	}
}
