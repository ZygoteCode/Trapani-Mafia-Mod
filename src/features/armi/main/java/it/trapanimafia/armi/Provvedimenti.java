package it.trapanimafia.armi;

import it.trapanimafia.armi.ChiPuoPortare.Perche;
import it.trapanimafia.civic.Verbali;
import it.trapanimafia.justice.CrimeKind;
import it.trapanimafia.justice.JusticeService;
import net.minecraft.server.level.ServerPlayer;

/**
 * What follows when something is wrong (phase 29 [AR-19, AR-28, AR-31, AR-32]): a ticket for what is only untidy; for what is a crime a charge on paper and, some days later, the sheet of a judge. What is not in order is taken; the licence sleeps or is
 * taken back. Nobody is chased for it. The rules are {@link #per}; the rest on the server thread.
 */
final class Provvedimenti {
	/**
	 * What is done about one thing.
	 *
	 * @param reato   the charge, or null when a ticket is enough; {@code multa} the ticket, or what the judge will ask for
	 * @param ritira  whether it is taken away; {@code torna} whether it goes back once the papers are right
	 * @param sospesa for how many days the licences sleep
	 */
	record Misura(CrimeKind reato, long multa, boolean ritira, boolean torna, int sospesa) {
	}

	/** After how many days the sheet of the judge comes. */
	static final int DECRETO = 5;

	private Provvedimenti() {
	}

	/** What each thing that is wrong costs; null for what is not wrong. Pure. */
	static Misura per(Perche why) {
		return switch (why) {
			case SI, CHIUSA, NON_QUI, LUOGO_VIETATO, SENZA_TESSERA, SENZA_MANEGGIO -> null;
			case SENZA_TRASPORTO -> new Misura(null, 10_000, false, false, 0);
			case FUORI_CUSTODIA -> new Misura(null, 25_000, false, false, 7);
			case SENZA_TESSERINO, SENZA_ASSICURAZIONE -> new Misura(null, 20_000, false, false, 0);
			case LICENZA_SCADUTA -> new Misura(null, 20_000, true, true, 0);
			case NON_DENUNCIATA -> new Misura(CrimeKind.OMESSA_DENUNCIA, 20_000, true, true, 0);
			case LICENZA_SOSPESA -> new Misura(CrimeKind.PORTO_ABUSIVO, 60_000, true, true, 28);
			case SENZA_LICENZA, NON_TUA, DI_SERVIZIO -> new Misura(CrimeKind.PORTO_ABUSIVO, 80_000, true, false, 28);
		};
	}

	/** A charge on paper, and the judge's sheet for it after some days. */
	static void denuncia(ServerPlayer p, CrimeKind what, int witnesses, long cents, long day) {
		int number = JusticeService.denuncia(p, what.id(), what.severity(), witnesses);
		Carte.salva(p, Carte.fascicolo(p).decreto(number, day + DECRETO, cents));
	}

	/** Does it, for one thing somebody has with them. */
	static void applica(ServerPlayer p, Misura m, Perche why, int number, String thing, String where, long day) {
		if (m.reato == null) {
			Verbali.issue(p, "armi_" + why.name().toLowerCase(java.util.Locale.ROOT), where, m.multa, "trapani_mafia.armi.prefettura", "prefettura");
		} else {
			denuncia(p, m.reato, 2, m.multa, day);
		}
		if (m.ritira) {
			Custodia.togli(p, number);
			Carte.salva(p, Carte.di(p).lascia(number));
			Carte.salva(p, Carte.fascicolo(p).deposita(number, thing, day, why.name().toLowerCase(java.util.Locale.ROOT), m.torna));
		}
		if (m.sospesa > 0) {
			Carte.salva(p, Carte.di(p).sospendi(day + m.sospesa));
		}
	}

	/** Every five seconds, for each player: the sheets of the judge that have come, in the morning. */
	static void tick(ServerPlayer p, long day, double hour) {
		if (hour < 9) {
			return;
		}
		for (Fascicolo.Decreto d : Carte.fascicolo(p).decreti()) {
			if (day >= d.giorno()) {
				Carte.salva(p, Carte.fascicolo(p).senza(d));
				if (JusticeService.decreto(p, d.reato(), d.multa())) {
					Verbali.issue(p, "armi_decreto", "", d.multa(), "trapani_mafia.armi.tribunale", "tribunale");
				}
			}
		}
	}
}
