package it.trapanimafia.core;

/**
 * The posts of the police in confiscated buildings (phase 10 [3]): civic knows where they are, justice sends its patrols round sooner near them. A hook in the core,
 * because justice comes before civic.
 */
public final class Presidi {
	/** Whether a column is near an open post of the municipal police. */
	public static volatile java.util.function.BiPredicate<Double, Double> near = (x, z) -> false;

	private Presidi() {
	}
}
