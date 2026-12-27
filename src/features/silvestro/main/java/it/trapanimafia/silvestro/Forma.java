package it.trapanimafia.silvestro;

import it.trapanimafia.silvestro.Catalogo.Prodotto;

/** How a flower in the sky opens, for who looks at it (phase 31 [CB-41]): names of shapes, not of what is in it. */
public enum Forma {
	/** A round one; one inside the other; a ring; long threads that fall slowly, gold; branches; with trails; one that ends in crackling; a rain. */
	SFERA, DOPPIA, ANELLO, SALICE, PALMA, CRISANTEMO, CREPITA, PIOGGIA;

	private static final Forma[] PICCOLE = {SFERA, CRISANTEMO, ANELLO, CREPITA, SFERA, SALICE};

	/** That of a shot of something bought in a shop: always the same for the same one. */
	public static Forma di(Prodotto p, int seed, int k) {
		if (p.alto() < 14) {
			return SFERA;
		}
		return PICCOLE[Math.floorMod(seed * 7 + k * 5 + p.id().length(), PICCOLE.length)];
	}
}
