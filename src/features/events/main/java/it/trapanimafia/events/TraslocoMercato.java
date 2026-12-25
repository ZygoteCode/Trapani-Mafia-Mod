package it.trapanimafia.events;

import it.trapanimafia.core.DailyEvents;
import it.trapanimafia.phone.NewsDesk;
import it.trapanimafia.world.live.Fairs;

/**
 * The weekly market that leaves Piazzale Ilio for Fontanelle Sud (phase 14; the notice of the Comune of June 2026, and the signatures of those who would rather stay): the newspaper tells it a week at
 * a time, who is for it and who is against, until the first Thursday in the new place ({@link Fairs#MOVED}).
 */
final class TraslocoMercato {
	private TraslocoMercato() {
	}

	static void register() {
		NewsDesk.addSpecial(TraslocoMercato::notizia);
	}

	/** What the paper of a day says of it, or null. */
	static String notizia(long day) {
		long since = day - Fairs.MOVED;
		String what = since == -24 ? "avviso" : since == -17 ? "firme" : since == -10 ? "sorteggio" : since >= 0 && since < 7 && DailyEvents.market(day) ? "primo" : null;
		return what == null ? null : "trapani_mafia.news.special.mercato_" + what;
	}
}
