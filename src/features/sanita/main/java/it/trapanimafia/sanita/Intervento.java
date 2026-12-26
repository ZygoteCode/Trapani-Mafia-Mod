package it.trapanimafia.sanita;

/**
 * What happens from when an ambulance is seen to when who was unwell is in the hands of the hospital (phase 27 [OS-5]), one step after the other, and how long each takes. Pure.
 */
public final class Intervento {
	public enum Fase {
		/** The centre has been told; it drives up; they get off with the stretcher; they look at who is unwell; they lay them on it; back to the ambulance; the road; out at the hospital; it goes back. */
		ATTESA, IN_ARRIVO, DISCESA, VALUTAZIONE, CARICO, RITORNO, TRASPORTO, SBARCO, RIENTRO, FINE;

		public Fase dopo() {
			return this == FINE ? FINE : values()[ordinal() + 1];
		}
	}

	/** Blocks a tick of who walks beside a stretcher, empty and loaded. */
	public static final double PASSO = 0.115, CARICA = 0.09;
	/** How long the doors take, how long a look, a hand to lie down. */
	static final int PORTE = 34, SGUARDO = 120, MANO = 70;

	private Intervento() {
	}

	/**
	 * How many ticks a step takes; 0 for those that end when something has arrived.
	 *
	 * @param passi how many blocks there are to walk
	 */
	public static int ticks(Fase f, double passi, boolean medico, Condizione c) {
		return switch (f) {
			case DISCESA -> PORTE + (int) Math.ceil(passi / PASSO);
			// with a doctor on board more is done there; a chest pain asks for the strip of paper with its line
			case VALUTAZIONE -> SGUARDO + (medico ? 60 : 0) + (c != null && c.rete().equals("cuore") ? 60 : 0);
			case CARICO -> MANO;
			case RITORNO -> PORTE + (int) Math.ceil(passi / CARICA) + 20;
			case SBARCO -> PORTE + (int) Math.ceil(passi / CARICA);
			default -> 0;
		};
	}
}
