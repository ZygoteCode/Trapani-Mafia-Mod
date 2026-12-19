package it.trapanimafia.core;

/** When a collaborator of justice last began to speak (phase 10 [20]): justice writes it, the archive of the investigations reads it. Not saved. */
public final class Collaboratori {
	public static volatile long lastSpoke = Long.MIN_VALUE;

	private Collaboratori() {
	}
}
