package it.trapanimafia.provincia.pompieri;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The work of a crew, and the hand somebody gives them (phase 26 [VF-18], [NC3-346]): one step after the other, it goes on by itself; each time one helps with the thing the step asks for it goes on faster, up to a point, and who does it
 * at the wrong moment, or with the wrong thing, is told why not. With the animals the rule is another: slowly, for who runs frightens them, and the cat goes up again. Pure.
 */
final class Lavoro {
	enum Esito {
		/** The crew is not there yet; it is over; one moment, not so often; one has done enough; it helped; one was running and the cat has gone up again; now something else is needed. */
		NON_ANCORA, FINITO, PIANO, BASTA, BENE, SCAPPA, ALTRO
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

	/** Which step they are at; the last one when it is over. */
	int passo() {
		double left = fatto;
		int k = 0;
		while (k < caso.passi.size() - 1 && left >= caso.passi.get(k).secondi()) {
			left -= caso.passi.get(k++).secondi();
		}
		return k;
	}

	/** The seconds of the steps before the one they are at. */
	private double prima() {
		int k = passo();
		return caso.passi.stream().limit(k).mapToInt(Caso.Passo::secondi).sum();
	}

	/** How far the step they are at is, 0 to 1. */
	double delPasso() {
		return Math.clamp((fatto - prima()) / ora().secondi(), 0, 1);
	}

	/** Some seconds more, or less, without leaving the step they are at but for the next. */
	void avanza(double by) {
		double first = prima();
		fatto = Math.clamp(fatto + by, first, Math.min(caso.secondi, first + ora().secondi()));
	}

	Caso.Passo ora() {
		return caso.passi.get(passo());
	}

	Esito aiuta(UUID who, long now, boolean there, boolean running, String piece) {
		if (!there) {
			return Esito.NON_ANCORA;
		}
		if (finito()) {
			return Esito.FINITO;
		}
		if (caso.piano() && running) {
			corre();
			return Esito.SCAPPA;
		}
		if (!ora().pezzo().equals(piece)) {
			return Esito.ALTRO;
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

	/** Somebody runs, under the tree or near the horse. */
	void corre() {
		if (caso.piano() && !finito()) {
			fatto = Math.max(0, fatto - PERDE);
		}
	}
}
