package it.trapanimafia.silvestro;

import it.trapanimafia.core.SanSilvestro;
import it.trapanimafia.core.SanSilvestro.Fase;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.silvestro.Catalogo.Prodotto;

import java.util.List;
import java.util.Locale;

/**
 * What is said at the counter (phase 31 [CB-3, CB-6]): to whom each thing is sold, where and when. What stands in a shop follows from what the shop is: who has a licence for it has everything, a stationer's, a supermarket and a tobacconist
 * only what sparkles. Pure.
 */
public final class Vendita {
	/** The kinds of shops, as the catalogue names them. */
	public static final String FESTA = "festa", CARTOLERIA = "cartoleria", SUPERMERCATO = "supermercato", TABACCHI = "tabacchi";

	public enum Esito {
		SI,
		/** Too young, for this one or for all. */
		ETA,
		/** For who has a permit: nobody has ever shown one here. */
		TITOLO,
		/** Not in this shop. */
		NON_QUI,
		/** Out of its days. */
		STAGIONE,
		/** The school mode and the quiet night have only what sparkles. */
		SOLO_LUCI;

		public String key() {
			return "trapani_mafia.silvestro.banco." + name().toLowerCase(Locale.ROOT);
		}
	}

	private Vendita() {
	}

	/** Whether the game has at all what bangs. */
	public static boolean soloLuci() {
		TrapaniConfig c = TrapaniConfig.get();
		return c.gameplay.schoolMode || c.newYear.quietNight;
	}

	/** Whether that shop has these things on that day: the licensed one from the twenty-sixth, one would say, to the evening of the thirty-first; the others too, and what is left goes back with the first. */
	public static boolean aperta(long day, double hour) {
		Fase f = SanSilvestro.di(day);
		return f == Fase.STAGIONE || f == Fase.SILVESTRO && hour < 19;
	}

	/** What is said to somebody of that age who asks for something. */
	public static Esito chiede(int eta, Prodotto p, String shop, long day, double hour) {
		if (eta < p.categoria().eta) {
			return Esito.ETA;
		}
		if (!p.inVendita()) {
			return Esito.TITOLO;
		}
		if (!p.dove().contains(shop)) {
			return Esito.NON_QUI;
		}
		if (p.vietato() && soloLuci()) {
			return Esito.SOLO_LUCI;
		}
		return aperta(day, hour) ? Esito.SI : Esito.STAGIONE;
	}

	/** What is on the shelves of a shop: what it may sell and, at the licensed one, what stands behind the glass. */
	public static List<Prodotto> scaffale(String shop) {
		return Catalogo.tutti().stream().filter(p -> p.dove().contains(shop) && !(p.vietato() && soloLuci())).toList();
	}
}
