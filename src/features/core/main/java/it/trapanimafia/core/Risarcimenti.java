package it.trapanimafia.core;

/**
 * The damages paid to the civil parties of a trial of the organisations (phase 13 [7]): the Comune, the anti-racket association, the victims. Justice pays them,
 * civic decides what they become: the works of a confiscated building that had been left to decay. A hook in the core, because justice comes before civic.
 */
public final class Risarcimenti {
	/** What becomes of damages paid on a day: set by civic; returns the label of the building whose works start again, or null. */
	public static volatile java.util.function.ToLongBiFunction<Long, Long> paid = (cents, day) -> 0;
	/** The building the last damages restarted, for the message: set by civic. */
	public static volatile String lastBuilding = "";

	private Risarcimenti() {
	}
}
