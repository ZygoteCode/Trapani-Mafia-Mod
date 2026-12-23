package it.trapanimafia.realestate.abitare;

/**
 * The works one can have done at home (phase 21 [CI-17, CI-18]) and what they ask for: nothing, a CILA, a SCIA or a permit, which is what the building code calls them. Whoever has them done with the
 * papers gets half of it back over the years for the first home, thirty-six hundredths for another; without them, one risks. Costs and days are of the game. Pure.
 */
public enum Lavoro {
	TINTEGGIATURA(Titolo.LIBERA, 2.6, 2, 0, false, null),
	IMPIANTO(Titolo.LIBERA, 7.5, 4, 0, true, Guasto.SALVAVITA),
	INFISSI(Titolo.LIBERA, 8.5, 2, 1, true, Guasto.TAPPARELLA),
	BAGNO(Titolo.CILA, 9, 5, 0, true, Guasto.PERDITA),
	CALDAIA_NUOVA(Titolo.LIBERA, 6, 1, 1, true, Guasto.CALDAIA),
	TRAMEZZO(Titolo.CILA, 5, 3, 0, true, null),
	CAPPOTTO(Titolo.CILA, 16, 7, 2, true, Guasto.INFILTRAZIONE),
	APERTURA_MURO(Titolo.SCIA, 12, 6, 0, true, null);

	/** The papers of a work: what the surveyor asks to draw them up, in cents, and how many days they take. */
	public enum Titolo {
		LIBERA(0, 0), CILA(12_000, 1), SCIA(22_000, 3);

		public final long geometra;
		public final int giorni;

		Titolo(long fee, int days) {
			geometra = fee;
			giorni = days;
		}
	}

	public final Titolo titolo;
	/** Euros for each square metre: about a hundredth of what they cost, on the scale of the prices of the homes of the game. */
	private final double alMetro;
	public final int giorni;
	/** How many letters of the energy class it gains. */
	public final int classi;
	/** Whether part of it comes back with the taxes. */
	public final boolean detraibile;
	/** What does not break any more afterwards. */
	public final Guasto guarisce;

	Lavoro(Titolo papers, double perMetre, int days, int classes, boolean deductible, Guasto cures) {
		titolo = papers;
		alMetro = perMetre;
		giorni = days;
		classi = classes;
		detraibile = deductible;
		guarisce = cures;
	}

	public String key() {
		return name().toLowerCase(java.util.Locale.ROOT);
	}

	public long costo(int metres) {
		return Math.round(alMetro * Math.max(40, metres)) * 100;
	}

	/** In how many parts what comes back is paid, and every how many days; how much, in hundredths; and what it is counted on at the most, in cents: a tenth of the real ceiling. */
	public static final int QUOTE = 10, OGNI = 7, PRIMA = 50, ALTRA = 36;
	public static final long TETTO = 960_000;

	/** One part of ten of what comes back. */
	public static long quota(long spent, boolean first) {
		return Math.min(spent, TETTO) * (first ? PRIMA : ALTRA) / 100 / QUOTE;
	}

	/** What one pays when it comes out that the papers are missing. */
	public static long multa(Titolo missing) {
		return missing == Titolo.SCIA ? 51_600 : 25_000;
	}
}
