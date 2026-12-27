package it.trapanimafia.silvestro;

import it.trapanimafia.silvestro.Catalogo.Prodotto;

import java.util.Locale;

/**
 * Whether one can put something down and light it (phase 31 [CB-7, CB-8, CB-11]): the thing itself says no where it would be foolish. What the ordinance forbids is another matter: that one can do, and somebody may come. Pure.
 */
final class Regole {
	enum Perche {
		SI,
		/** Under a roof. */
		CHIUSO,
		CHIESA, OSPEDALE, SCUOLA, CAMPOSANTO, SECCO, CARBURANTE, ACQUA,
		/** Somebody else is within the distance on the label. */
		GENTE,
		/** An animal is. */
		BESTIE,
		/** In this town, tonight, only what sparkles. */
		SOLO_LUCI,
		/** Nobody lets it off: it was behind the glass, or it has no label. */
		TITOLO;

		String key() {
			return "trapani_mafia.silvestro.no." + name().toLowerCase(Locale.ROOT);
		}
	}

	private Regole() {
	}

	/**
	 * May one light it here?
	 *
	 * @param indoors whether there is a roof over it
	 * @param people  how many others are within the distance of the label
	 * @param animals the same for animals
	 */
	static Perche accende(Prodotto p, Luogo.Che where, boolean indoors, int people, int animals) {
		if (!p.inVendita()) {
			return Perche.TITOLO;
		}
		if (p.vietato() && Vendita.soloLuci()) {
			return Perche.SOLO_LUCI;
		}
		if (where != Luogo.Che.LIBERO && !(p.alChiuso() && (where == Luogo.Che.SCUOLA || where == Luogo.Che.SECCO && p.famiglia() == Catalogo.Famiglia.CORIANDOLI))) {
			return Perche.valueOf(where.name());
		}
		if (indoors && !p.alChiuso()) {
			return Perche.CHIUSO;
		}
		return people > 0 ? Perche.GENTE : animals > 0 ? Perche.BESTIE : Perche.SI;
	}

	/** Within how many blocks nobody else may be when it is lit; those one holds want only an arm's length. */
	static double cerchio(Prodotto p) {
		return p.mano() || p.categoria() == Catalogo.Categoria.F1 ? Math.min(2, p.distanza()) : p.distanza();
	}
}
