package it.trapanimafia.realestate;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MortgageTest {
	@Test
	void aFifthDownAndTheRestWithInterestInSixtyInstalments() {
		Mortgage.Terms t = Mortgage.of(231_600);
		assertEquals(46_320, t.downCents());
		assertEquals(Math.round((231_600 - 46_320) * 1.08), t.debtCents());
		assertTrue(t.instalmentCents() * Mortgage.DAYS >= t.debtCents(), "sixty instalments repay the debt");
		assertTrue(t.instalmentCents() * (Mortgage.DAYS - 1) < t.debtCents(), "not in fewer days");
	}

	@Test
	void theLastInstalmentIsOnlyWhatIsLeft() {
		Mortgage.Terms t = Mortgage.of(150_000);
		long debt = t.debtCents();
		int days = 0;
		while (debt > 0) {
			long due = Mortgage.due(debt, t.instalmentCents());
			assertTrue(due > 0 && due <= t.instalmentCents());
			debt -= due;
			days++;
		}
		assertEquals(0, debt);
		assertEquals(Mortgage.DAYS, days);
		assertEquals(0, Mortgage.due(0, t.instalmentCents()));
	}

	@Test
	void sellingWithAnOpenMortgagePaysTheBankFirst() {
		assertEquals(50_000, Mortgage.saleProceeds(150_000, 100_000));
		assertEquals(-20_000, Mortgage.saleProceeds(80_000, 100_000), "the seller adds the difference");
	}
}
