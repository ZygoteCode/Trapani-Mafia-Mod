package it.trapanimafia.justice;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CourtTest {
	private static final long FINE = 10_000;
	private static final int DETENTION = 40;

	@Test
	void guiltyPleaOnAMinorAssaultIsASmallFine() {
		Court.Verdict v = Court.decide(new Court.Case(2, 1, 0, false), Court.Plea.GUILTY, 1, FINE, DETENTION);
		assertTrue(v.convicted());
		assertEquals(Court.Penalty.FINE, v.penalty());
		assertEquals(1, v.points());
		assertEquals(FINE, v.fineCents());
	}

	@Test
	void firstOffendersGetASuspendedSentenceRepeatOffendersGoToPrison() {
		Court.Verdict first = Court.decide(new Court.Case(7, 4, 0, false), Court.Plea.GUILTY, 1, FINE, DETENTION);
		assertEquals(Court.Penalty.SUSPENDED, first.penalty());
		Court.Verdict again = Court.decide(new Court.Case(7, 4, 1, false), Court.Plea.GUILTY, 1, FINE, DETENTION);
		assertEquals(Court.Penalty.DETENTION, again.penalty());
		assertEquals(6, again.points());
		assertEquals(6 * DETENTION, again.seconds());
		assertEquals(6 * 3 * FINE, again.bailCents(), "bail offered to someone with one previous conviction");
		Court.Verdict habitual = Court.decide(new Court.Case(7, 4, 3, false), Court.Plea.GUILTY, 1, FINE, DETENTION);
		assertEquals(0, habitual.bailCents(), "no bail for habitual offenders");
	}

	@Test
	void collaborationCutsTheSentenceByHalf() {
		Court.Verdict guilty = Court.decide(new Court.Case(10, 5, 0, false), Court.Plea.GUILTY, 1, FINE, DETENTION);
		Court.Verdict collaborates = Court.decide(new Court.Case(10, 5, 0, false), Court.Plea.COLLABORATE, 1, FINE, DETENTION);
		assertEquals(7, guilty.points(), "a third less for who admits it");
		assertEquals(5, collaborates.points(), "half for who collaborates, as the law says at most");
		assertEquals(Court.Penalty.SUSPENDED, collaborates.penalty());
	}

	@Test
	void evidenceAndLawyersMoveTheOddsOfAnAcquittal() {
		double weak = Court.acquittalChance(new Court.Case(3, 0, 0, false));
		double strong = Court.acquittalChance(new Court.Case(3, 6, 0, false));
		double defended = Court.acquittalChance(new Court.Case(3, 6, 0, true));
		assertTrue(weak > strong);
		assertTrue(defended > strong);
		assertTrue(Court.acquittalChance(new Court.Case(3, 10, 9, false)) >= 0.05);
		assertTrue(Court.acquittalChance(new Court.Case(3, 0, 0, true)) <= 0.85);
	}

	@Test
	void notGuiltyPleasAreDeterministicForAGivenSeedAndSometimesAcquitted() {
		Court.Case c = new Court.Case(4, 2, 0, true);
		int acquitted = 0;
		for (long seed = 0; seed < 400; seed++) {
			Court.Verdict a = Court.decide(c, Court.Plea.NOT_GUILTY, seed, FINE, DETENTION);
			Court.Verdict b = Court.decide(c, Court.Plea.NOT_GUILTY, seed, FINE, DETENTION);
			assertEquals(a, b);
			if (!a.convicted()) {
				acquitted++;
			}
		}
		double rate = acquitted / 400.0;
		assertEquals(Court.acquittalChance(c), rate, 0.08);
		assertFalse(Court.decide(c, Court.Plea.GUILTY, 3, FINE, DETENTION).equals(Court.Verdict.ACQUITTAL));
	}

	@Test
	void recordKeepsPendingOffencesUntilTheyAreJudged() {
		JusticeData d = JusticeData.EMPTY.add("aggressione", 2, 3, 4).add("omicidio", 5, 1, 4);
		assertEquals(2, d.pending().size());
		assertEquals(7, d.pendingSeverity());
		assertEquals(4, d.pendingWitnesses());
		JusticeData charged = d.charge();
		assertTrue(charged.record().stream().allMatch(o -> Offence.CHARGED.equals(o.status())));
		JusticeData judged = charged.resolvePending(Offence.CONVICTED, "multa:20000").withConviction();
		assertTrue(judged.pending().isEmpty());
		assertEquals(1, judged.convictions());
		assertEquals("multa:20000", judged.record().getLast().outcome());
	}
}
