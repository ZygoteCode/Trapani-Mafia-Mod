package it.trapanimafia.realestate.compra;

import it.trapanimafia.realestate.compra.Immobile.Difetto;

import java.util.Collection;

/** What a seller says to an offer (phase 21 [CI-4]). Nobody goes under what they have in mind; who knows what is wrong with the home may ask for less. Pure. */
public final class Trattativa {
	/** The answer: accepted, a price in between, or no. */
	public record Risposta(Esito esito, long prezzo) {
	}

	public enum Esito {
		ACCETTA, RILANCIA, RIFIUTA
	}

	/** The offers one may make, in hundredths of what is asked. */
	public static final int[] OFFERTE = {80, 88, 95, 100};

	private Trattativa() {
	}

	/** The least a seller takes when these faults are on the table. */
	public static long minimo(Immobile home, Collection<Difetto> known) {
		double less = 0;
		for (Difetto d : known) {
			less += home.difetti().contains(d) ? d.sconto : 0;
		}
		// and who has been waiting for months has learnt patience, or lost it
		less += Math.min(0.05, home.giorni() / 1_800.0);
		return Math.round(home.prezzo() * Math.max(0.6, home.venditore().least - less) / 1_000) * 1_000;
	}

	/** @param round how many times one has offered already: after the third nobody moves any more */
	public static Risposta risponde(Immobile home, long offer, Collection<Difetto> known, int round) {
		long least = minimo(home, known);
		if (offer >= least) {
			return new Risposta(Esito.ACCETTA, offer);
		}
		if (offer < least * 0.88 || round >= 3) {
			return new Risposta(Esito.RIFIUTA, home.prezzo());
		}
		// half way between what is offered and what is asked, but never under the least
		return new Risposta(Esito.RILANCIA, Math.max(least, Math.round((offer + home.prezzo()) / 2.0 / 1_000) * 1_000));
	}
}
