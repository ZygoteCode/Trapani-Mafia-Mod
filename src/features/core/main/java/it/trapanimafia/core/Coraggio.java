package it.trapanimafia.core;

/**
 * The courage of the town against the envelope, as other features make it (phase 10 [12]): the neighbourhood radio that laughs at the bosses makes the
 * shopkeepers bolder. A hook in the core, because the racket comes before civic.
 */
public final class Coraggio {
	/** In hundredths: how much more likely a shopkeeper is to refuse the envelope now. Set by civic. */
	public static volatile java.util.function.IntSupplier radio = () -> 0;

	private Coraggio() {
	}
}
