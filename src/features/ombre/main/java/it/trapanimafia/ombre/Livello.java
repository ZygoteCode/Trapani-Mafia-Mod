package it.trapanimafia.ombre;

import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.core.TrapaniConfig.Shadows;

import java.util.Locale;

/** How much of the addictions one sees (phase 30 [DD-1]). On a server it is the server that says it, never one player. */
public enum Livello {
	SPENTO, RACCONTO, FILM, PIENO;

	/** The edition of the notice: when its words change, it has to be read again. */
	public static final int AVVISO = 1;
	/** What the server one plays on has, when it is not this one; -1 otherwise. */
	private static volatile int altrove = -1;

	/** What is on now. */
	public static Livello ora() {
		int there = altrove;
		return there >= 0 ? values()[there] : qui();
	}

	static Livello qui() {
		TrapaniConfig c = TrapaniConfig.get();
		return vale(c.shadows, c.gameplay.schoolMode, Modulo.presente());
	}

	/** On the screen of who plays on somebody else's server: that one says it. Less than nothing, and it is this one again. */
	public static void segui(int level) {
		altrove = level >= values().length ? RACCONTO.ordinal() : level;
	}

	/** What is written, as far as it holds: in a class nothing; without the second file, or without somebody of age who has read the notice, no more than a story. Pure. */
	static Livello vale(Shadows s, boolean school, boolean module) {
		Livello l = school ? SPENTO : di(s.level);
		return l.chiede() && (!module || s.noticeConfirmed < AVVISO) ? RACCONTO : l;
	}

	/** Whether it wants the notice and a grown-up. */
	public boolean chiede() {
		return this == FILM || this == PIENO;
	}

	/** Writes it down; {@code read} whether somebody of age has just read the notice. */
	public void scrivi(Shadows s, boolean read) {
		s.level = id();
		if (read) {
			s.noticeConfirmed = AVVISO;
		} else if (!chiede()) {
			s.noticeConfirmed = 0; // whoever goes back is asked again
		}
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	public String key() {
		return "trapani_mafia.ombre.livello." + id();
	}

	/** By its name; what nobody can read is a story. */
	public static Livello di(String id) {
		for (Livello l : values()) {
			if (l.id().equals(id)) {
				return l;
			}
		}
		return RACCONTO;
	}
}
