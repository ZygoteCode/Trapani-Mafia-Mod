package it.trapanimafia.provincia.usura;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.provincia.Tabella;

import java.util.ArrayList;
import java.util.List;

/**
 * Money taken «without papers» from somebody who only wants to help (phase 25 [IT-49]), and the way out. What is owed grows whatever one pays: that is what usury is, a crime of who lends and a trap for who
 * borrows. The way out is one: the report, with the association at one's side. From that day nothing more is owed, and the Solidarity Fund lends without interest, over ten years, to begin again. Who
 * plays can fall into it, and can never be the one who lends. Saved as its fields; money in cents. Pure.
 */
public final class Debito {
	/** The day somebody will ring up, or -1; how many times one has said no. */
	public long offerta = -1;
	public int rifiuti;
	/** Since when; what was taken, what is asked now, what has been paid so far. */
	public long dal = -1, giorno = -1, preso, debito, dato;
	public int chiamate;
	/** The loan of the Fund: what is still to be given back, a week's instalment, since when. */
	public long mutuo, rata, mutuoDal = -1, mutuoTutto;
	public int denunce;

	public boolean aperto() {
		return debito > 0;
	}

	/** One takes it. */
	public void prende(long day) {
		preso = Tabella.cents("usura.prestito");
		debito = preso;
		dato = 0;
		chiamate = 0;
		dal = giorno = day;
		offerta = -1;
	}

	/**
	 * The days go by.
	 *
	 * @return what there is to tell: "chiama|n|cents" when he rings up, "rata|cents" when the instalment of the Fund is due
	 */
	public List<String> fino(long day) {
		List<String> out = new ArrayList<>();
		for (long d = Math.max(giorno + 1, day - 2L * CityCalendar.CYCLE); d <= day; d++) {
			if (aperto() && (d - dal) % Tabella.intero("usura.ogni_giorni") == 0) {
				debito += Math.round(debito * Tabella.numero("usura.cresce") / 100);
				if ((d - dal) % (2L * Tabella.intero("usura.ogni_giorni")) == 0) {
					chiamate++;
					out.add("chiama|" + Math.min(3, chiamate) + "|" + debito);
				}
			}
			// the first year of the loan nothing is asked back; then a little a week
			if (mutuo > 0 && d - mutuoDal >= CityCalendar.CYCLE && (d - mutuoDal) % 7 == 0) {
				long now = Math.min(mutuo, rata);
				mutuo -= now;
				out.add("rata|" + now);
			}
		}
		giorno = Math.max(giorno, day);
		return out;
	}

	/** One pays something: most of it «was only the interest». @return how much less is asked */
	public long paga(long cents) {
		long less = Math.min(debito, Math.round(cents * Tabella.numero("usura.scala") / 100));
		dato += cents;
		debito -= less;
		return less;
	}

	/** What it would be in a year, in hundredths: over the line of the law it is a crime. */
	public static long tassoAnnuo() {
		double times = (double) CityCalendar.CYCLE / Tabella.intero("usura.ogni_giorni");
		return Math.round((Math.pow(1 + Tabella.numero("usura.cresce") / 100, times) - 1) * 100);
	}

	/** One reports it: nothing more is owed, and the Fund lends what was taken from one, without interest. @return the loan */
	public long denuncia(long day) {
		if (!aperto()) {
			return 0;
		}
		mutuoTutto = mutuo = Math.clamp(dato, Tabella.cents("usura.mutuo_minimo"), Tabella.cents("usura.mutuo_massimo"));
		rata = Math.max(100, mutuo / (Tabella.intero("usura.mutuo_anni") * 4L));
		mutuoDal = giorno = day;
		debito = 0;
		denunce++;
		return mutuo;
	}
}
