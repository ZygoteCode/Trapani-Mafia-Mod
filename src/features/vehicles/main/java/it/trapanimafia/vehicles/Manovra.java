package it.trapanimafia.vehicles;

/**
 * What a driver does before a road that is closed, or behind something that does not move ([NC2-16]): looks for a moment, goes back a few metres; where the road is closed turns round and does
 * not come that way again for some minutes; where it is only taken, tries to get by on the other half, twice at most, and then turns round too. One step a tick. Pure.
 */
final class Manovra {
	enum Fa {
		/** Drives as usual. */
		AVANTI,
		/** Stands and looks. */
		FERMO,
		/** Goes back, slowly, the wheels straight. */
		INDIETRO,
		/** Turns round, now. */
		GIRA,
		/** Goes over to the other half to get by. */
		SCAVALCA
	}

	/** How long one looks, how long one goes back; behind what does not move, how long one waits before trying. */
	static final int GUARDA = 34, RETRO = 42, PAZIENZA = 150;
	/** How often one tries to get by before one gives up. */
	static final int PROVE = 2;

	private int look, back, tried, calm;
	private boolean closed;

	/** Whether a manoeuvre is under way: then the driver does nothing else. */
	boolean inCorso() {
		return look > 0 || back > 0;
	}

	/**
	 * @param shut    the road is closed just ahead
	 * @param stalled for how many ticks something has been standing in the way
	 * @param clear   whether there is nobody behind
	 * @param side    whether the other half of the road is free for long enough
	 */
	Fa passo(boolean shut, int stalled, boolean clear, boolean side) {
		if (look > 0) {
			if (--look == 0) {
				back = RETRO;
			}
			return Fa.FERMO;
		}
		if (back > 0) {
			back--;
			if (back > 0) {
				return clear ? Fa.INDIETRO : Fa.FERMO;
			}
			if (closed || tried > PROVE) {
				tried = 0;
				closed = false;
				return Fa.GIRA;
			}
			return side ? Fa.SCAVALCA : Fa.AVANTI;
		}
		if (shut) {
			closed = true;
			look = GUARDA;
			return Fa.FERMO;
		}
		if (stalled >= PAZIENZA) {
			calm = 0;
			tried++;
			look = GUARDA / 2;
			return Fa.FERMO;
		}
		if (stalled == 0 && tried > 0 && ++calm > 400) { // it has been going well for a while: forgotten
			tried = calm = 0;
		}
		return Fa.AVANTI;
	}
}
