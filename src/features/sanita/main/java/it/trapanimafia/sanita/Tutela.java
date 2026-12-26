package it.trapanimafia.sanita;

import java.util.Locale;

/** What a player may ask not to go through (phase 27 [OS-49]), from the app of the health: each of them for themselves, at any time. */
public enum Tutela {
	/** One is told that one has been looked after, and that is all; no sirens near; nothing of who dies; no warning before the scenes, for who wants to see them all. */
	SENZA_CURE, SENZA_SIRENE, SENZA_LUTTO, SENZA_AVVISI;

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	public String key() {
		return "trapani_mafia.sanita.tutela." + id();
	}
}
