package it.trapanimafia.sanita;

import it.trapanimafia.sanita.Condizione.Voce;

/**
 * The call to the 118 (phase 27 [OS-2]): two touches, where and what, and the operator does the rest; and what happens to who calls for nothing. Whoever is really unwell is always believed, whatever they have said: nobody is left waiting
 * for a wrong answer. Pure.
 */
public final class Chiamata118 {
	/** What the operator makes of a call for nothing: they say so, kindly; from the third in a day on, one waits before one is heard. */
	public enum Vuota {
		RICHIAMO, ATTESA
	}

	/** How many are forgiven in a day; how many ticks one waits after them. */
	public static final int PERDONATE = 2, ATTESA = 45 * 20;

	private Chiamata118() {
	}

	/** @param quante how many calls for nothing there have been today, this one too */
	public static Vuota vuota(int quante) {
		return quante <= PERDONATE ? Vuota.RICHIAMO : Vuota.ATTESA;
	}

	/** How grave the operator takes a call to be. @param ha what the one it is for has, or null when who calls cannot tell */
	public static int livello(Condizione ha, Voce detto) {
		if (ha != null) {
			return ha.livello();
		}
		return switch (detto) {
			case TERRA, PARTO, TROPPO -> 2;
			case MALE, CIBO -> 4;
			case MALESSERE -> 3;
		};
	}

	/** Whether what one has said agrees with what one has: then the operator has understood at once. */
	public static boolean capito(Condizione ha, Voce detto) {
		return ha == null || ha.voce() == detto;
	}
}
