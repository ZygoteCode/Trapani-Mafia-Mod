package it.trapanimafia.realestate;

/**
 * Mortgages on homes: a fifth of the price as down payment, the rest plus 8% interest repaid in 60 daily instalments
 * taken from the account every morning. Three instalments missed in a row and the bank takes the home back. Pure.
 */
public final class Mortgage {
	public static final int DOWN_PERCENT = 20, INTEREST_PERCENT = 8, DAYS = 60;
	public static final int MISSED_LIMIT = 3;

	/** What a mortgage on a price costs: the down payment now, the debt to repay and the daily instalment. */
	public record Terms(long downCents, long debtCents, long instalmentCents) {
	}

	private Mortgage() {
	}

	public static Terms of(long priceCents) {
		long down = Math.round(priceCents * DOWN_PERCENT / 100.0);
		long debt = Math.round((priceCents - down) * (100 + INTEREST_PERCENT) / 100.0);
		long instalment = (debt + DAYS - 1) / DAYS;
		return new Terms(down, debt, instalment);
	}

	/** The most a bank lends, in hundredths of what its surveyor says a home is worth. */
	public static final int LOAN_TO_VALUE = 80;

	/** A mortgage on a price when the bank's surveyor has been there: it lends on the lower of the two, and the rest is up to who buys (phase 21 [CI-8]). */
	public static Terms of(long priceCents, long surveyCents) {
		long loan = Math.round(Math.min(priceCents, surveyCents) * LOAN_TO_VALUE / 100.0);
		long debt = Math.round(loan * (100 + INTEREST_PERCENT) / 100.0);
		return new Terms(priceCents - loan, debt, (debt + DAYS - 1) / DAYS);
	}

	/** Today's instalment: never more than what is left. */
	public static long due(long debtCents, long instalmentCents) {
		return Math.max(0, Math.min(debtCents, instalmentCents));
	}

	/** Selling a mortgaged home: the price of the sale minus the debt still open (negative: the seller pays the bank). */
	public static long saleProceeds(long saleCents, long debtCents) {
		return saleCents - debtCents;
	}
}
