package it.trapanimafia.realestate.compra;

/**
 * What one pays at the notary's besides the price (phase 21 [CI-6, CI-7]). The rates are the real ones of who buys from a private seller: two in a hundred for the first home, nine for another,
 * and two fixed duties; the smallest amounts are a tenth of the real ones, as the prices of the homes of the game are. The fees of the notary and of the agency are of the game. Pure.
 */
public final class Imposte {
	public static final int PRIMA = 2, ALTRA = 9;
	/** In cents: a tenth of a thousand euros, and of fifty. */
	static final long MINIMA = 10_000, FISSA = 500;
	static final int NOTAIO = 3, AGENZIA = 3;

	/** All of it, in cents. */
	public record Conto(long registro, long fisse, long notaio, long agenzia) {
		public long totale() {
			return registro + fisse + notaio + agenzia;
		}
	}

	private Imposte() {
	}

	public static Conto di(long price, boolean first, boolean agency) {
		return new Conto(Math.max(MINIMA, price * (first ? PRIMA : ALTRA) / 100), 2 * FISSA, price * NOTAIO / 100, agency ? price * AGENZIA / 100 : 0);
	}

	/** What there is to give back when the first home is sold too early (Decadenza): the tax of the other homes less that of the first, and three tenths more. */
	public static long decadenza(long price) {
		return Math.max(0, (di(price, false, false).registro() - di(price, true, false).registro()) * 13 / 10);
	}

	/** The deposit that goes with the preliminary: a tenth of the price. */
	public static long caparra(long price) {
		return price / 10;
	}

	/** What it costs to have the preliminary entered in the registers. */
	public static long trascrizione(long price) {
		return Math.max(4_000, price / 100);
	}
}
