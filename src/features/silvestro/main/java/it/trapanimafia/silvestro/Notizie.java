package it.trapanimafia.silvestro;

import it.trapanimafia.core.SanSilvestro;
import it.trapanimafia.core.SanSilvestro.Fase;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.economy.Money;
import it.trapanimafia.phone.NewsDesk;

/** What the paper has to say in those days (phase 31 [CB-4, CB-17, CB-28, CB-29, CB-38, CB-39]). The figures of the night are those of the night, and nobody has a name. */
final class Notizie {
	private static final String N = "trapani_mafia.news.special.silvestro_";

	private Notizie() {
	}

	static void register() {
		NewsDesk.addSpecial(Notizie::prima);
		NewsDesk.addSpecial(Notizie::poi);
		NewsDesk.addSpecial(day -> SanSilvestro.di(day) == Fase.PRIMO ? cani(Bilancio.noto(day)) : null);
		NewsDesk.addSpecial(day -> SanSilvestro.di(day) == Fase.PRIMO ? conti(day) : null);
	}

	/** The first line of a day, or null. */
	static String prima(long day) {
		return switch (SanSilvestro.di(day)) {
			case STAGIONE -> N + (Esposti.tranquilla() ? "tranquilla" : "ordinanza");
			case SILVESTRO -> N + "programma";
			case PRIMO -> notte(Bilancio.noto(day), Esposti.tranquilla());
			default -> finita(day) ? N + "finita" : null;
		};
	}

	/** Whether the ordinance ended last midnight. */
	static boolean finita(long day) {
		return day > 1 && !SanSilvestro.feste(day) && SanSilvestro.feste(day - 1);
	}

	/** The second one. */
	static String poi(long day) {
		return Abusivo.preso(day) ? N + "segnalato" : SanSilvestro.di(day) == Fase.STAGIONE ? N + "sequestri" : Comitato.vinto(day) ? N + "comitato" : finita(day) || SanSilvestro.di(day) == Fase.FESTE && SanSilvestro.di(day - 1) == Fase.PRIMO ? N + "tuffo" : null;
	}

	/** The night, in what has really happened. Pure. */
	static String notte(Bilancio b, boolean quiet) {
		if (quiet) {
			return N + "notte_tranquilla";
		}
		if (b.multe() > 0 || b.sequestri() > 0) {
			return N + "notte_multe|=" + b.multe() + "|=" + b.sequestri();
		}
		return b.telefonate() > 0 ? N + "notte_telefonate|=" + b.telefonate() : N + "notte_calma";
	}

	/** The dogs. Pure. */
	static String cani(Bilancio b) {
		return b.scappati() == 0 ? null : N + (b.tornati() >= b.scappati() ? "cani_tornati|=" : "cani_scappati|=") + b.scappati();
	}

	private static String conti(long day) {
		Comuni.Profilo town = Comuni.of("trapani");
		Consumi c = Consumi.di(town == null ? 54_900 : town.abitanti(), Esposti.tranquilla());
		return N + "conti|=" + Money.format(c.tavola()) + "|=" + Money.format(c.botti());
	}
}
