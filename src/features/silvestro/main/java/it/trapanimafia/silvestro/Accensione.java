package it.trapanimafia.silvestro;

import it.trapanimafia.silvestro.Catalogo.Prodotto;

import java.util.Locale;

/**
 * From the hand to the end (phase 31 [CB-7, CB-8, CB-11, CB-30]): one puts it down, lights it, walks away; it goes when there is nobody within the distance on its label, and when somebody has stayed there it does not go at all. What did not
 * go is not touched: one waits, and then wets it. Pure.
 */
public final class Accensione {
	public enum Stato {
		/** On the ground, and nothing has happened yet: one can take it back. */
		POSATO,
		/** The fuse burns. */
		MICCIA,
		/** It goes. */
		VIA,
		/** It is over: what is left is swept away. */
		FINITO,
		/** It did not go: nobody goes near it for a while. */
		MANCATO,
		/** It did not go and has been wetted, or has been left alone long enough. */
		INNOCUO;

		public String key() {
			return "trapani_mafia.silvestro.stato." + name().toLowerCase(Locale.ROOT);
		}
	}

	/** How long one stays away from something that did not go, in ticks. */
	public static final int ATTESA = 20 * 60;
	/** One of so many does not go, of those that bang: it happens, and that is why there is a rule for it. */
	static final int MANCA_UNO_SU = 40;

	private Accensione() {
	}

	/** Whether that one is of those that do not go. Decided by its number, so that everybody sees the same. */
	public static boolean difettoso(Prodotto p, long seme) {
		return p.vietato() && Math.floorMod(seme * 0x9E3779B97F4A7C15L >>> 17, (long) MANCA_UNO_SU) == 0;
	}

	/** The fuse, in ticks: what one holds has none. */
	public static int miccia(Prodotto p) {
		return p.mano() ? 10 : Math.max(20, (int) Math.round(p.miccia() * 20));
	}

	/**
	 * What it is, so many ticks after it was lit.
	 *
	 * @param since  ticks from the match; less than nothing when there was none
	 * @param failed whether it did not go: because of its number, or because somebody stood within the circle when the fuse was over
	 */
	public static Stato stato(Prodotto p, int since, boolean failed) {
		int fuse = miccia(p);
		return since < 0 ? Stato.POSATO : since < fuse ? Stato.MICCIA : failed ? since < fuse + ATTESA ? Stato.MANCATO : Stato.INNOCUO : since < fuse + Regia.dura(p) ? Stato.VIA : Stato.FINITO;
	}

	/** What happens to who puts a hand on it: only then can one get hurt, and never worse than a finger under the tap. */
	public static boolean scotta(Prodotto p, Stato s) {
		return s == Stato.MANCATO || s == Stato.VIA && !p.mano();
	}
}
