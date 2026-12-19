package it.trapanimafia.world.city;

import java.util.Locale;

/**
 * The trees of Trapani by shape (docs/studi/TRAPANI_FEDELTA_VISIVA.md, TF-13, catalogue VE-01..VE-12), recognised
 * from the species, genus or taxon that OpenStreetMap gives them (Latin or Italian), or from the type of their leaves.
 * Each kind has its own builder in the generator; the height is the usual one when OSM does not give it.
 */
public enum TreeKind {
	/** Erythrina, the coral tree of the avenues: wide sparse crown, grey trunk, red flowers (VE-01). */
	ERITRINA(10),
	/** Ficus macrophylla of the Villa Margherita: aerial roots, buttresses, an enormous crown (VE-02). */
	FICUS_GRANDE(17),
	/** Ficus microcarpa and the other figs of rows and gardens: a dense rounded crown (VE-03). */
	FICUS(8),
	/** The same left to grow, in the squares and in the gardens: a round dome of leaves on a short trunk that forks. */
	FICUS_TONDO(9),
	/** Washingtonia: tall and thin, a small fan crown and a skirt of dry fronds (VE-04). */
	WASHINGTONIA(16),
	/** Phoenix canariensis: stout scaly trunk and a big crown of arching fronds (VE-05). */
	PHOENIX_CANARIENSIS(11),
	/** Phoenix dactylifera, the date palm: slender, a lighter crown (VE-06). */
	PHOENIX_DACTYLIFERA(14),
	/** Chamaerops humilis, the dwarf palm of the coast and of the beds: a tuft of stiff fans on the ground. */
	PALMA_NANA(1),
	/** The olive (VE-07). */
	OLIVO(6),
	/** The stone pine and the Aleppo pine: a bare trunk under an umbrella of needles (VE-08). */
	PINO(13),
	/** The oleander of flower beds and avenues: a shrub with pink flowers (VE-09). */
	OLEANDRO(3),
	/** Araucaria: tall, in tiers (VE-11). */
	ARAUCARIA(18),
	/** Cypress: a narrow dark column. */
	CIPRESSO(12),
	/** Orange and lemon trees of the gardens. */
	AGRUMI(4),
	/** A broad-leaved tree of unknown species. */
	LATIFOGLIA(9),
	/** A conifer of unknown species. */
	CONIFERA(12);

	/** The usual height in metres. */
	public final int metres;

	TreeKind(int metres) {
		this.metres = metres;
	}

	/**
	 * The kind of a tree of OSM where it stands: a row without a species is a row of Ficus microcarpa, the row tree of
	 * the avenues of Trapani (VE-03); a ficus standing alone in a park is one of the great ficus (VE-02).
	 */
	public static TreeKind of(String label, boolean row, boolean inPark) {
		TreeKind kind = of(label);
		if (row && kind == LATIFOGLIA) {
			return FICUS;
		}
		if (!row && inPark && kind == FICUS) {
			return FICUS_GRANDE;
		}
		return kind;
	}

	/**
	 * The kind of a tree from the label stored for it (species, genus or taxon in Latin or Italian, or failing those
	 * the OSM leaf type "broadleaved" or "needleleaved").
	 */
	public static TreeKind of(String label) {
		if (label == null || label.isBlank()) {
			return LATIFOGLIA;
		}
		String s = label.toLowerCase(Locale.ROOT);
		if (s.contains("erythrin") || s.contains("eritrin")) {
			return ERITRINA;
		}
		if (s.contains("macrophylla") || s.contains("magnolioides") || s.contains("rubiginosa")) {
			return FICUS_GRANDE;
		}
		if (s.contains("ficus") || s.contains("fico")) {
			return FICUS;
		}
		if (s.contains("washingtonia")) {
			return WASHINGTONIA;
		}
		if (s.contains("dactylifera") || s.contains("dactilifera") || s.contains("dattero")) {
			return PHOENIX_DACTYLIFERA;
		}
		if (s.contains("phoenix") || s.contains("canarie")) {
			return PHOENIX_CANARIENSIS;
		}
		if (s.contains("chamaerops") || s.contains("nana")) {
			return PALMA_NANA;
		}
		if (s.contains("trachycarpus") || s.contains("palm") || s.contains("arecaceae")
				|| s.contains("syagrus") || s.contains("butia")) {
			return WASHINGTONIA;
		}
		// before the olive: "oleander" contains "olea"
		if (s.contains("nerium") || s.contains("oleandr")) {
			return OLEANDRO;
		}
		if (s.contains("olea") || s.contains("olivo") || s.contains("ulivo")) {
			return OLIVO;
		}
		if (s.contains("pinus") || s.contains("pino")) {
			return PINO;
		}
		if (s.contains("araucaria")) {
			return ARAUCARIA;
		}
		if (s.contains("cupress") || s.contains("cipress")) {
			return CIPRESSO;
		}
		if (s.contains("citrus") || s.contains("aranc") || s.contains("limon") || s.contains("mandarin") || s.contains("agrum")) {
			return AGRUMI;
		}
		if (s.contains("needleleaved") || s.contains("conifer")) {
			return CONIFERA;
		}
		return LATIFOGLIA;
	}
}
