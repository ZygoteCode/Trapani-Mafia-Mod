package it.trapanimafia.ombre;

/** What there may be of all this at a level (phase 30 [DD-1]): the only place that says it, and everybody asks here. Pure. */
final class Regole {
	enum Cosa {
		/** The schools, the van, the posters; the services and who listens. Always. */
		PREVENZIONE, SERVIZI,
		/** Citizens with a story of their own, their families, the news, the mourning. */
		STORIE,
		/** The dogs, the letters of the Prefecture, the inquiry. */
		CONTROLLI,
		/** An evening on which somebody offers something to who plays: one may always say no. */
		INCONTRI,
		/** Saying yes, and all that comes after. */
		USO,
		/** The longer shot. */
		LUNGA
	}

	private Regole() {
	}

	static boolean permesso(Livello l, Cosa what) {
		return switch (what) {
			case PREVENZIONE, SERVIZI -> true;
			case STORIE, CONTROLLI, INCONTRI -> l != Livello.SPENTO;
			case USO -> l.chiede();
			case LUNGA -> l == Livello.PIENO;
		};
	}

	/** At the level there is now. */
	static boolean permesso(Cosa what) {
		return permesso(Livello.ora(), what);
	}
}
