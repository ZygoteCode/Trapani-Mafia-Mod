package it.trapanimafia.quotidiano.sportelli;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.economy.Wallet;
import it.trapanimafia.quotidiano.Dati;

import java.util.List;
import java.util.Set;

/**
 * What the CAF works out for somebody (phase 32 [AD-13]): the figure that says how well off a household is, on which the reduced bills depend, and the yearly return, that gives back a part of what has gone in doctors and in interest. The
 * rules are the simple part of the real ones, the figures are in {@code sportelli.json} with their source. Pure.
 *
 * @param isee     the figure, in cents; -1 when there is none
 * @param fino     the last day it is good
 * @param pronto   the day it is ready, -1 when nobody is working on it; {@code atteso} what it will say
 * @param rimborso what is to come back with the return, and on which day; {@code anno} the last year it was done
 */
public record Conti(long isee, long fino, long pronto, long atteso, long rimborso, long quando, long anno) {
	public static final Codec<Conti> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.optionalFieldOf("isee", -1L).forGetter(Conti::isee), Codec.LONG.optionalFieldOf("fino", -1L).forGetter(Conti::fino),
			Codec.LONG.optionalFieldOf("pronto", -1L).forGetter(Conti::pronto), Codec.LONG.optionalFieldOf("atteso", -1L).forGetter(Conti::atteso), Codec.LONG.optionalFieldOf("rimborso", 0L).forGetter(Conti::rimborso),
			Codec.LONG.optionalFieldOf("quando", -1L).forGetter(Conti::quando), Codec.LONG.optionalFieldOf("anno", -1L).forGetter(Conti::anno)).apply(i, Conti::new));
	public static final Conti NIENTE = new Conti(-1, -1, -1, -1, 0, -1, -1);
	/** What is not earned: one's own money that goes from a pocket to the other, what is lent, what is given back. */
	private static final Set<String> NON_REDDITO = Set.of("savings", "withdrawal", "deposit", "advance", "casa_caparra_resa", "casa_deposito", "euro_cauzione_resa", "capannone_cauzione", "home_sale", "prestito_reso", "borseggio_reso", "corriere_reso", "gift",
			"dichiarazione", "admin", "podere_caparra", "consegna_rimborso", "assicurazione", "mutuo_fondo", "casa_fondo", "podere_venduto", "inheritance", "eredita", "usura");
	private static final Set<String> SALUTE = Set.of("farmacia", "ricetta", "ticket", "ticket_ps", "ticket_visita", "visita_privata");

	/** The reason of a movement, without what comes before it. */
	private static String causale(Wallet.Transaction t) {
		return t.reason().substring(t.reason().lastIndexOf('.') + 1);
	}

	/** What has been earned since a tick, in cents. */
	static long reddito(List<Wallet.Transaction> ledger, long since) {
		return ledger.stream().filter(t -> t.gameTime() >= since && t.amount() > 0 && !NON_REDDITO.contains(causale(t))).mapToLong(Wallet.Transaction::amount).sum();
	}

	/** What has gone in doctors and medicines since a tick; what has gone in instalments. */
	static long salute(List<Wallet.Transaction> ledger, long since) {
		return -ledger.stream().filter(t -> t.gameTime() >= since && t.amount() < 0 && SALUTE.contains(causale(t))).mapToLong(Wallet.Transaction::amount).sum();
	}

	static long rate(List<Wallet.Transaction> ledger, long since) {
		return -ledger.stream().filter(t -> t.gameTime() >= since && t.amount() < 0 && causale(t).equals("mortgage")).mapToLong(Wallet.Transaction::amount).sum();
	}

	/**
	 * The figure of a household.
	 *
	 * @param income  what it has earned in the year; {@code money} what it has put by; {@code house} what the home is worth, {@code others} the other properties
	 */
	static long calcola(long income, long money, long house, long others, int people) {
		double share = Dati.numero("sportelli", "isee", "patrimonio");
		double all = income + share * Math.max(0, money - Dati.numero("sportelli", "isee", "franchigia_mobiliare")) + share * (Math.max(0, house - Dati.numero("sportelli", "isee", "franchigia_casa")) * 2 / 3 + others);
		double scale = new double[] {1, 1.57, 2.04, 2.46, 2.85}[Math.clamp(people - 1, 0, 4)];
		return Math.round(all / scale);
	}

	/** Whether a figure gives the reduced bills. */
	static boolean basso(long isee) {
		return isee >= 0 && isee <= (long) Dati.numero("sportelli", "isee", "soglia");
	}

	/** By how many hundredths the bills are less today. */
	int sconto(long day) {
		return day <= fino && basso(isee) ? Dati.intero("sportelli", "isee", "sconto") : 0;
	}

	/** What the return gives back: nineteen hundredths of the doctors over what one keeps, and of the interest in the instalments. */
	static long detrazione(long health, long instalments) {
		double back = Dati.numero("sportelli", "dichiarazione", "salute") / 100 * Math.max(0, health - Dati.numero("sportelli", "dichiarazione", "franchigia"));
		back += Dati.numero("sportelli", "dichiarazione", "mutuo") / 100 * instalments * Dati.numero("sportelli", "dichiarazione", "interessi") / 100;
		return Math.round(back);
	}

	/** Whether returns are made in these days: from April to September. */
	static boolean stagione(long day) {
		int m = Tempo.mese(day);
		return m >= Dati.intero("sportelli", "dichiarazione", "dal_mese") && m <= Dati.intero("sportelli", "dichiarazione", "al_mese");
	}

	static long annoDi(long day) {
		return Math.floorDiv(day, (long) CityCalendar.CYCLE);
	}

	Conti chiede(long day, long figure) {
		return new Conti(isee, fino, Carte.lavorativo(day, Dati.intero("sportelli", "isee", "attesa")), figure, rimborso, quando, anno);
	}

	Conti arriva(long day) {
		return new Conti(atteso, day + Dati.intero("sportelli", "isee", "dura"), -1, -1, rimborso, quando, anno);
	}

	Conti dichiara(long day, long back) {
		return new Conti(isee, fino, pronto, atteso, back, back <= 0 ? -1 : Carte.lavorativo(day, Dati.intero("sportelli", "dichiarazione", "attesa")), annoDi(day));
	}

	Conti rimborsato() {
		return new Conti(isee, fino, pronto, atteso, 0, -1, anno);
	}
}
