package it.trapanimafia.civic;

import it.trapanimafia.factions.Profile;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The anti-usury fund: the debt in the profile, paid back in instalments, without interest. */
class FondoAntiusuraTest {
	@Test
	void paidBackWithoutInterest() {
		Profile p = Profile.NONE;
		assertEquals(0, FondoAntiusura.owed(p));
		p = FondoAntiusura.owing(p, FondoAntiusura.LOAN);
		assertEquals(FondoAntiusura.LOAN, FondoAntiusura.owed(p));
		int mornings = 0;
		while (FondoAntiusura.owed(p) > 0) {
			p = FondoAntiusura.owing(p, FondoAntiusura.owed(p) - FondoAntiusura.instalment(FondoAntiusura.owed(p)));
			mornings++;
		}
		assertEquals(20, mornings, "six hundred euros, thirty a morning, not a cent more");
		assertEquals(0, p.flags().size(), "no debt left in the profile");
	}
}
