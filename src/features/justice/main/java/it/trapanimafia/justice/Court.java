package it.trapanimafia.justice;

import java.util.SplittableRandom;

/**
 * The judge's decision, as a pure function (unit-tested). Loosely inspired by the Italian system: a guilty plea
 * reduces the sentence by a third (as with "patteggiamento"), first offenders with short sentences get a
 * suspended sentence ("sospensione condizionale"), a good lawyer improves the chances of acquittal.
 */
public final class Court {
	private Court() {
	}

	public enum Plea {
		/** Admits the facts: certain conviction, sentence reduced by a third. */
		GUILTY,
		/** Pleads not guilty: the evidence decides. */
		NOT_GUILTY,
		/** Collaborates with justice (organisation members only): sentence reduced by two thirds. */
		COLLABORATE
	}

	public enum Penalty {
		NONE, FINE, COMMUNITY_SERVICE, SUSPENDED, DETENTION
	}

	/**
	 * @param severity  total severity of the charges (1..15)
	 * @param witnesses strength of the evidence (0..10)
	 * @param priors    previous convictions
	 * @param lawyer    defended by a lawyer of the player's choice (otherwise a court-appointed one)
	 */
	public record Case(int severity, int witnesses, int priors, boolean lawyer) {
	}

	/**
	 * @param points    severity after reductions
	 * @param seconds   community service or detention to serve
	 * @param bailCents bail that converts the detention into a duty to report to the police (0 = not offered)
	 */
	public record Verdict(boolean convicted, Penalty penalty, int points, long fineCents, int seconds, long bailCents) {
		public static final Verdict ACQUITTAL = new Verdict(false, Penalty.NONE, 0, 0, 0, 0);
	}

	/** Probability that a not-guilty plea ends in an acquittal. */
	public static double acquittalChance(Case c) {
		double p = 0.55 - 0.07 * Math.clamp(c.witnesses(), 0, 10) - 0.06 * Math.max(0, c.priors()) + (c.lawyer() ? 0.2 : 0);
		return Math.clamp(p, 0.05, 0.85);
	}

	public static Verdict decide(Case c, Plea plea, long seed, long finePerPointCents, int detentionSecondsPerPoint) {
		int severity = Math.clamp(c.severity(), 1, 15);
		if (plea == Plea.NOT_GUILTY && new SplittableRandom(seed).nextDouble() < acquittalChance(c)) {
			return Verdict.ACQUITTAL;
		}
		double factor = switch (plea) {
			case GUILTY -> 2.0 / 3.0;
			// art. 416-bis.1, comma 3, c.p.: for who collaborates the sentence falls by a third to a half; the game gives the half (verified 2026-12-20)
			case COLLABORATE -> 1.0 / 2.0;
			case NOT_GUILTY -> 1.0;
		};
		if (c.priors() > 0) {
			factor *= 1.25;
		}
		int points = Math.max(1, (int) Math.round(severity * factor));
		if (points <= 2) {
			return new Verdict(true, Penalty.FINE, points, points * finePerPointCents, 0, 0);
		}
		if (points <= 4) {
			return new Verdict(true, Penalty.COMMUNITY_SERVICE, points, 0, 30 * points, 0);
		}
		int suspendLimit = c.lawyer() ? 8 : 7;
		if (c.priors() == 0 && points <= suspendLimit) {
			return new Verdict(true, Penalty.SUSPENDED, points, 0, 0, 0);
		}
		long bail = c.priors() <= 1 ? points * 3L * finePerPointCents : 0;
		return new Verdict(true, Penalty.DETENTION, points, 0, points * detentionSecondsPerPoint, bail);
	}
}
