package it.trapanimafia.core;

/**
 * Who of the town is away and cannot be reached (phase 10 [9]): the families under protection after a testimony. A hook in the core, because the phone and the
 * dialogues come before civic, which knows who they are.
 */
public final class Assenti {
	/** Whether a resident is away now. */
	public static volatile java.util.function.Predicate<java.util.UUID> away = id -> false;

	private Assenti() {
	}
}
