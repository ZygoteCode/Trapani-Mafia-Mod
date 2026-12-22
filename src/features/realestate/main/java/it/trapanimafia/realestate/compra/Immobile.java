package it.trapanimafia.realestate.compra;

import it.trapanimafia.world.gen.CityHash;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.SplittableRandom;

/**
 * A home for sale as it really is (phase 21 [CI-1, CI-2]): what the advertisement says, who sells and why, and what is not written there. Always the same for the same home and the same three
 * months of the game. Whoever buys finds out the rest by going to see it and by asking for the papers ({@link Documento}). Pure.
 */
public record Immobile(String key, int metri, int piano, int anno, Stato stato, char classe, Venditore venditore, String agenzia, long prezzo, long minimo, int giorni, Set<Difetto> difetti, Raggiro raggiro) {
	public enum Stato {
		DA_RISTRUTTURARE(0.62), ABITABILE(0.86), BUONO(1), RISTRUTTURATO(1.2);

		final double worth;

		Stato(double worth) {
			this.worth = worth;
		}
	}

	/** Why somebody sells: that is how far they come down. */
	public enum Venditore {
		EREDITA(0.84), TRASFERIMENTO(0.88), BISOGNO(0.86), INVESTITORE(0.93), AFFEZIONATO(0.97);

		final double least;

		Venditore(double least) {
			this.least = least;
		}
	}

	/** What is wrong with a home, and who finds it out. */
	public enum Difetto {
		/** Seen by who goes and looks. */
		UMIDITA(null, 0.05), IMPIANTO(null, 0.06), RUMORE(null, 0.03),
		/** A mortgage of the seller's that is still open: it has to be paid off before the deed. */
		IPOTECA(Documento.ISPEZIONE, 0.05),
		/** The veranda that is on no plan: it can be put right, by paying. */
		VERANDA(Documento.URBANISTICA, 0.07),
		/** A whole floor built without a permit: nobody can put it right, and no notary signs. */
		SOPRAELEVAZIONE(Documento.URBANISTICA, 0);

		/** The paper that shows it; null for what one sees. */
		public final Documento carta;
		/** How much less one may ask for it, of the price. */
		public final double sconto;

		Difetto(Documento paper, double less) {
			carta = paper;
			sconto = less;
		}
	}

	/** The papers one asks for before signing: what they cost in cents, how many days they take. */
	public enum Documento {
		VISURA(600, 1), ISPEZIONE(700, 1), URBANISTICA(1_500, 2);

		public final long costo;
		public final int giorni;

		Documento(long cost, int days) {
			costo = cost;
			giorni = days;
		}
	}

	/**
	 * What an advertisement may hide, as the police and the consumers' associations describe it, seen from the side of who looks for a home. Each has something one can notice at once and
	 * something that finds it out.
	 */
	public enum Raggiro {
		NESSUNO(null),
		/** There is no such home for sale: the owner is abroad, nobody can visit, a deposit is wanted at once. */
		FANTASMA(null),
		/** Who sells is not the owner. */
		FALSO_PROPRIETARIO(Documento.VISURA),
		/** It has been promised to somebody else already. */
		DOPPIA_VENDITA(Documento.ISPEZIONE);

		/** The paper that finds it out; the phantom is found out by asking for a visit. */
		public final Documento carta;

		Raggiro(Documento paper) {
			carta = paper;
		}
	}

	/** The agencies of the game: all invented. The last sells by itself. */
	static final List<String> AGENZIE = List.of("Agenzia Immobiliare Drepanon", "Case e Scirocco", "Quattro Mura e un Limone", "Il Portone Socchiuso", "Terzo Piano Senza Ascensore", "");
	/** How long a sheet stays as it is, in days. */
	public static final int DURATA = 7;

	/** The home behind an advertisement: {@code base} what it would be worth in good order. */
	public static Immobile di(String key, int metres, long base, int levels, boolean historic, long day) {
		SplittableRandom rng = new SplittableRandom(CityHash.mix(key.hashCode() * 0x9E3779B97F4A7C15L ^ Math.floorDiv(day, (long) DURATA) * 7919L));
		int year = historic ? 1780 + rng.nextInt(140) : 1948 + rng.nextInt(66);
		int state = rng.nextInt(100);
		Stato stato = state < 22 ? Stato.DA_RISTRUTTURARE : state < 58 ? Stato.ABITABILE : state < 86 ? Stato.BUONO : Stato.RISTRUTTURATO;
		int letter = Math.clamp((historic ? 6 : year < 1976 ? 6 : year < 1995 ? 5 : year < 2008 ? 3 : 1) - (stato == Stato.RISTRUTTURATO ? 3 : stato == Stato.BUONO ? 1 : 0) + rng.nextInt(2), 0, 6);
		Venditore who = Venditore.values()[rng.nextInt(Venditore.values().length)];
		Set<Difetto> wrong = EnumSet.noneOf(Difetto.class);
		if (rng.nextInt(100) < (stato == Stato.DA_RISTRUTTURARE ? 70 : stato == Stato.ABITABILE ? 40 : 14)) {
			wrong.add(Difetto.UMIDITA);
		}
		if (year < 1990 && stato != Stato.RISTRUTTURATO && rng.nextInt(100) < 46) {
			wrong.add(Difetto.IMPIANTO);
		}
		if (rng.nextInt(100) < 18) {
			wrong.add(Difetto.RUMORE);
		}
		if (rng.nextInt(100) < 15) {
			wrong.add(Difetto.IPOTECA);
		}
		int built = rng.nextInt(100);
		if (built < 13) {
			wrong.add(Difetto.VERANDA);
		} else if (built < 16) {
			wrong.add(Difetto.SOPRAELEVAZIONE);
		}
		int trick = rng.nextInt(100);
		Raggiro raggiro = trick < 5 ? Raggiro.FANTASMA : trick < 9 ? Raggiro.FALSO_PROPRIETARIO : trick < 13 ? Raggiro.DOPPIA_VENDITA : Raggiro.NESSUNO;
		double k = stato.worth * (1.09 - 0.03 * letter) * (0.95 + rng.nextInt(16) / 100.0);
		if (raggiro == Raggiro.FANTASMA) {
			k = 0.42; // too good to be true
		} else if (raggiro != Raggiro.NESSUNO) {
			k *= 0.8;
		}
		long price = Math.round(base * k / 1_000) * 1_000;
		String agency = raggiro != Raggiro.NESSUNO ? "" : AGENZIE.get(rng.nextInt(AGENZIE.size()));
		return new Immobile(key, metres, rng.nextInt(Math.max(1, levels)), year, stato, (char) ('A' + letter), who, agency, Math.max(20_000, price), Math.max(20_000, Math.round(price * who.least / 1_000) * 1_000), 1 + rng.nextInt(90), Set.copyOf(wrong), raggiro);
	}

	/** What makes one think twice, already in the advertisement: at least two things for every trick, seldom one for a home that is as it should be. */
	public List<String> segnali() {
		List<String> out = new ArrayList<>();
		if (raggiro == Raggiro.FANTASMA) {
			out.addAll(List.of("prezzo_troppo_basso", "proprietario_all_estero", "niente_visite"));
		}
		if (raggiro == Raggiro.FALSO_PROPRIETARIO) {
			out.addAll(List.of("ha_fretta", "documenti_dopo"));
		}
		if (raggiro == Raggiro.DOPPIA_VENDITA) {
			out.addAll(List.of("ha_fretta", "meglio_non_trascrivere"));
		}
		return out;
	}

	/** What comes to light with a visit. */
	public List<Difetto> visibili() {
		return difetti.stream().filter(d -> d.carta == null).sorted().toList();
	}

	/** What a paper shows. */
	public List<Difetto> mostra(Documento paper) {
		return difetti.stream().filter(d -> d.carta == paper).sorted().toList();
	}

	/** What it costs to put the veranda right: a fee and the surveyor. */
	public long sanatoria() {
		return Math.max(15_000, prezzo * 6 / 100);
	}

	/** What the surveyor of the bank says it is worth: sometimes less than what is asked. */
	public long perizia() {
		double k = 0.93 + Math.floorMod(CityHash.mix(key.hashCode() ^ 0x9E21L), 11L) / 100.0;
		for (Difetto d : difetti) {
			k -= d.sconto * 0.7;
		}
		return Math.round(prezzo * k / 1_000) * 1_000;
	}
}
