package it.trapanimafia.armi;

import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.core.TrapaniConfig.Weapons;

import java.util.Locale;

/**
 * The parts of the module of weapons, each with its switch (phase 29 [AR-1]): without the first there is none of the others, and none at all in a class. The first five are what one sees; the last is never on by itself.
 */
public enum Parte {
	MODULO, CACCIA, POLIGONO, ARMERIE, FODERI, PROTEZIONI, PERSONE;

	/** How much of it there is, as one chooses it when one makes a world. */
	public enum Livello {
		SPENTE, CACCIA_E_TIRO, COMPLETE;

		public String key() {
			return "trapani_mafia.armi.livello." + name().toLowerCase(Locale.ROOT);
		}

		/** What is written in the configuration for it; whether people may be hurt is not touched: that is only written by hand. */
		public void scrivi(Weapons w) {
			w.enabled = this != SPENTE;
			if (this != SPENTE) {
				w.hunting = w.range = w.gunShops = true;
				w.holsters = w.protections = this == COMPLETE;
			}
		}

		/** What the configuration says, as one of these; what somebody has mixed by hand is the nearest. */
		public static Livello di(Weapons w) {
			return !w.enabled ? SPENTE : w.holsters && w.protections ? COMPLETE : CACCIA_E_TIRO;
		}
	}

	/** What the server one plays on has on, when it is not this one; -1 otherwise. */
	private static volatile int altrove = -1;

	public boolean acceso() {
		int there = altrove;
		return there >= 0 ? (there & 1 << ordinal()) != 0 : qui();
	}

	private boolean qui() {
		TrapaniConfig c = TrapaniConfig.get();
		return acceso(c.weapons, c.weapons.schoolMode || c.gameplay.schoolMode);
	}

	/** On the screen of who plays on somebody else's server: that one says what is on. Less than nothing, and it is this one again. */
	public static void segui(int mask) {
		altrove = mask;
	}

	static int maschera() {
		int out = 0;
		for (Parte p : values()) {
			out |= p.qui() ? 1 << p.ordinal() : 0;
		}
		return out;
	}

	/** Whether it is on with these switches. */
	boolean acceso(Weapons w, boolean school) {
		return !school && w.enabled && scritto(w);
	}

	boolean scritto(Weapons w) {
		return switch (this) {
			case MODULO -> w.enabled;
			case CACCIA -> w.hunting;
			case POLIGONO -> w.range;
			case ARMERIE -> w.gunShops;
			case FODERI -> w.holsters;
			case PROTEZIONI -> w.protections;
			case PERSONE -> w.harmToPeople;
		};
	}

	void scrivi(Weapons w, boolean on) {
		switch (this) {
			case MODULO -> w.enabled = on;
			case CACCIA -> w.hunting = on;
			case POLIGONO -> w.range = on;
			case ARMERIE -> w.gunShops = on;
			case FODERI -> w.holsters = on;
			case PROTEZIONI -> w.protections = on;
			case PERSONE -> w.harmToPeople = on;
		}
	}

	/** Whether a command may do it: harm to people is only written by hand, in the file; a command can only take it away. */
	boolean daComando(boolean on) {
		return this != PERSONE || !on;
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	public String key() {
		return "trapani_mafia.armi.parte." + id();
	}

	static Parte di(String id) {
		for (Parte p : values()) {
			if (p.id().equals(id)) {
				return p;
			}
		}
		return null;
	}
}
