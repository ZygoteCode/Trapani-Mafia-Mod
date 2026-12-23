package it.trapanimafia.provincia.pompieri;

import it.trapanimafia.residents.model.Gesto;

import java.util.Locale;

/**
 * What the fire brigade is called for on an ordinary day (phase 26 [VF-18, VF-20, VF-24, VF-25, VF-26]): how long it takes them, whether they run with the siren, with which piece of their gear one may help, what
 * their hands do. Nobody is hurt in any of them, and nothing tells how a fire begins.
 */
public enum Caso {
	/** A cat up a tree that does not come down any more. No siren: it would go higher. */
	GATTO(48, false, "gabbietta_gatto", Gesto.REGGE, Dove.ALBERO),
	/** A branch the wind has brought down on the street. */
	RAMO(56, true, "ramo_caduto", Gesto.SPALA, Dove.STRADA),
	/** Smoke from a kitchen: a pot forgotten on the stove. */
	PENTOLA(52, true, "manichetta_stesa", Gesto.TIRA_CORDA, Dove.PORTA),
	/** A car that smokes from its bonnet by the kerb. */
	AUTO(46, true, "estintore", Gesto.TIRA_CORDA, Dove.STRADA),
	/** An old person who has shut the door behind them, or does not hear the bell. */
	PORTA(40, false, "scala_italiana", Gesto.REGGE, Dove.PORTA),
	/** A cellar under water after a heavy rain. */
	CANTINA(60, false, "manichetta_stesa", Gesto.TIRA_CORDA, Dove.PORTA);

	/** By what one looks for a place for it. */
	public enum Dove {
		ALBERO, STRADA, PORTA
	}

	/** The seconds of work of the crew alone; the siren; the piece one helps with; what the hands do. */
	public final int secondi;
	public final boolean sirena;
	public final String pezzo;
	public final Gesto gesto;
	public final Dove dove;

	Caso(int secondi, boolean sirena, String pezzo, Gesto gesto, Dove dove) {
		this.secondi = secondi;
		this.sirena = sirena;
		this.pezzo = pezzo;
		this.gesto = gesto;
		this.dove = dove;
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	/** By its name, or null. */
	public static Caso di(String id) {
		for (Caso c : values()) {
			if (c.id().equals(id)) {
				return c;
			}
		}
		return null;
	}
}
