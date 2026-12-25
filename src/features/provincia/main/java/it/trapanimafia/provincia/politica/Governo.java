package it.trapanimafia.provincia.politica;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Comuni.Problema;
import it.trapanimafia.provincia.Opere;
import it.trapanimafia.provincia.StatoProvincia;
import it.trapanimafia.world.gen.CityHash;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A comune in the hands of a player (phase 24 [PE-22 to PE-34]): the people of the giunta, the budget the council has to pass, the ordinances, the letters of every morning, the envelopes of a tender, and
 * the notice board where all of it is written. Every power has its price: what goes to the roads does not go to the water. Who gives in to somebody's advice is found out, and the Prefect sends the
 * inspectors. Saved with the province, as its fields. Pure.
 */
public final class Governo {
	/** What the budget is shared among: the five problems and the feasts; twelve parts, two each when nobody chooses. */
	public static final int VOCI = Problema.values().length + 1, PARTI = 12, MASSIMO = 6;
	/** What a part of the budget and a point of a good member of the giunta move, in points of the index a problem tends to. */
	private static final double PARTE = 3.2, BRAVO = 1.4;
	/** How long an ordinance holds, how many at once; how long the notices hang. */
	public static final int ORDINANZA = 7, INSIEME = 2, AFFISSO = 15;
	/** The money the mayor can spend on what comes up, in thousands: at the beginning, and what each month adds. */
	private static final int CASSA = 60, MESE = 45;
	/** After how many days the inspectors come, and how long they read. */
	private static final int ACCESSO = 3, ISPEZIONE = 6;

	/** The ordinances: what each moves in a day, and what people think of it. */
	public enum Ordinanza {
		TURNI_ACQUA(Problema.ACQUA, 0.55, -0.22), TERRENI_PULITI(Problema.INCENDI, 0.6, -0.12), CENTRO_A_PIEDI(Problema.TURISMO, 0.45, -0.1), LOCALI_ENTRO_LUNA(Problema.SPOPOLAMENTO, 0.2, 0.1), MERCATO_SERALE(Problema.SPOPOLAMENTO, 0.35, 0.18),
		TIR_FUORI(Problema.STRADE, 0.5, -0.08), FONTANELLE(Problema.ACQUA, -0.25, 0.32), AUTOBUS_GRATIS(Problema.STRADE, 0.2, 0.3);

		public final Problema dove;
		public final double quanto, gente;

		Ordinanza(Problema dove, double quanto, double gente) {
			this.dove = dove;
			this.quanto = quanto;
			this.gente = gente;
		}

		/** What a day of it costs, in thousands. */
		public int costo() {
			return this == AUTOBUS_GRATIS ? 3 : this == FONTANELLE || this == MERCATO_SERALE ? 1 : 0;
		}

		public String key() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	/** Who could look after a problem: how good they are at it and how far one can count on them in the council, from 1 to 5. */
	public record Assessore(Problema per, int numero, String nome, boolean donna, int bravura, int fedelta) {
	}

	/** What an answer to a letter does: to a problem, to what people think, to the money; {@code ombra} whether it is a favour that should not be done. */
	record Effetto(Problema dove, double quanto, double gente, int spesa, boolean ombra) {
		static Effetto di(Problema p, double by, double people, int cost) {
			return new Effetto(p, by, people, cost, false);
		}
	}

	/** The letters of the morning, each with its answers. */
	static final Effetto[][] LETTERE = {
			{Effetto.di(Problema.STRADE, 1, 1, 8), Effetto.di(null, 0, -1, 0), Effetto.di(Problema.TURISMO, 0.5, 0, 0)},
			{Effetto.di(Problema.STRADE, -0.5, 2, 0), Effetto.di(null, 0, -2, 0)},
			{Effetto.di(Problema.TURISMO, 1, -1, 0), Effetto.di(Problema.TURISMO, -0.5, 0.6, 0), Effetto.di(Problema.TURISMO, 0.3, 0.3, 2)},
			{Effetto.di(Problema.SPOPOLAMENTO, 1.6, 2, 15), Effetto.di(Problema.SPOPOLAMENTO, -0.5, -2, 0)},
			{Effetto.di(null, 0, 1, 0), new Effetto(null, 0, -3, 0, true)},
			{Effetto.di(Problema.ACQUA, 1.6, 1, 6), Effetto.di(Problema.ACQUA, 0.5, -1, 0)},
			{Effetto.di(Problema.TURISMO, 1.2, -0.6, 10), Effetto.di(null, 0, 0.5, 0)},
			{Effetto.di(null, 0, 2, 9), Effetto.di(null, 0, -1, 0)},
			{Effetto.di(Problema.STRADE, -1, 2.4, 12), Effetto.di(null, 0, -1.5, 0), Effetto.di(null, 0, 1, 4)},
			{Effetto.di(Problema.TURISMO, 1, 0.8, 7), Effetto.di(Problema.TURISMO, 0.3, 0, 0)},
			{Effetto.di(Problema.INCENDI, 2, 0.4, 8), Effetto.di(Problema.INCENDI, 0.8, -0.8, 0)},
			{Effetto.di(Problema.SPOPOLAMENTO, 2, 1.2, 14), Effetto.di(null, 0, -1, 0)},
			// a clerk who has seen something [PE-34]: who looks after them, who sends it on, who would rather not have known
			{Effetto.di(null, 0, 1.8, 0), Effetto.di(null, 0, 2.4, 0), new Effetto(null, 0, -2.5, 0, true)},
			{Effetto.di(Problema.STRADE, 1.2, 1.4, 11), Effetto.di(null, 0, -0.8, 0)},
			{Effetto.di(Problema.SPOPOLAMENTO, 1.4, 1.2, 6), Effetto.di(Problema.SPOPOLAMENTO, 0.4, -0.4, 0), Effetto.di(null, 0, -1.4, 0)},
			{Effetto.di(Problema.TURISMO, 0.8, 0.6, 5), Effetto.di(null, 0, 0.8, 0)},
			{Effetto.di(null, 0, 1.4, 3), Effetto.di(null, 0, -1.6, 0)},
			{Effetto.di(Problema.ACQUA, 1.4, 0.6, 9), Effetto.di(Problema.ACQUA, -0.4, -0.6, 0)},
			{Effetto.di(Problema.STRADE, 0.8, -1, 0), Effetto.di(Problema.STRADE, -0.6, 1.2, 0), Effetto.di(null, 0, 0.6, 2)},
			{Effetto.di(null, 0, 1.6, 4), Effetto.di(null, 0, 0.2, 0)},
			{Effetto.di(Problema.INCENDI, 1.2, 0.5, 6), Effetto.di(Problema.INCENDI, -0.4, -0.4, 0)},
			{Effetto.di(Problema.SPOPOLAMENTO, 0.8, 1.8, 8), Effetto.di(null, 0, -0.6, 0)},
			{Effetto.di(null, 0, 1.2, 0), new Effetto(null, 0, 0.6, 0, true)},
			{Effetto.di(Problema.TURISMO, 1.2, 0.4, 7), Effetto.di(Problema.TURISMO, -0.4, 0.8, 0)}};

	/** An envelope of a tender: the price in thousands, the quality from 1 to 5, the days they say. */
	public record Busta(int prezzo, int qualita, int giorni) {
		/** What a commission would give it: quality first, then the price. */
		public double punti() {
			return qualita * 12 + (400 - prezzo) / 10.0 - giorni / 6.0;
		}
	}

	/** A notice: the number of the year, the day, what, and the word that goes in it. */
	public record Atto(int numero, long giorno, String tipo, String dato) {
	}

	/** The budget proposed and the one that holds, in the order of the problems and then the feasts; whether the council still has to vote on it, how many times it has said no. */
	public int[] proposta = pari(), vigente = pari();
	public boolean daVotare;
	public int bocciato;
	/** Who looks after each problem, by number; -1 where nobody has been chosen yet. */
	public int[] giunta = {-1, -1, -1, -1, -1};
	public Map<String, Long> ordinanze = new LinkedHashMap<>();
	public int cassa = CASSA;
	/** The letter on the table and the day it came; -1 for none. */
	public int lettera = -1;
	public long posta = NIENTE;
	/** Long ago: not the least number there is, that a subtraction turns into the greatest [NC3-302]. */
	public static final long NIENTE = -1_000;
	/** How many letters have come since the first day. */
	public int arrivate;
	/** How the mayor votes in the assembly of the Consorzio: 0 case by case, 1 always yes, 2 only for their own zone [PE-39]. */
	public int assemblea;
	/** Which envelope won the tender of this work (-1 not yet); the shadow of favours done; the day the inspectors come, or come back with their report. */
	public int busta = -1, qualita, ombre;
	public long accesso = Long.MIN_VALUE;
	public boolean ispettori;
	public List<Atto> albo = new ArrayList<>();
	public int numero;

	private static int[] pari() {
		int[] out = new int[VOCI];
		Arrays.fill(out, PARTI / VOCI);
		return out;
	}

	public void atto(long day, String what, String word) {
		albo.addFirst(new Atto(++numero, day, what, word));
	}

	// ------------------------------------------------------------------ the giunta and the budget

	/** The three who could look after a problem: one very good and of their own mind, one faithful who learns, one in between. */
	public static List<Assessore> candidati(Comuni.Profilo c, int term, Problema p) {
		List<Assessore> out = new ArrayList<>();
		int turn = (int) Math.floorMod(CityHash.mix(c.istat().hashCode() * 31L + term * 7L + p.ordinal()), 3L);
		int[][] kinds = {{5, 2}, {2, 5}, {3, 4}};
		for (int k = 0; k < 3; k++) {
			java.util.SplittableRandom rng = new java.util.SplittableRandom(CityHash.mix(c.istat().hashCode() * 101L + term * 13L + p.ordinal() * 3L + k));
			boolean woman = (k + p.ordinal() + turn) % 2 == 0;
			String name;
			do {
				name = it.trapanimafia.residents.gen.NameBank.firstName(woman, 48, rng) + " " + it.trapanimafia.residents.gen.NameBank.surname(rng);
			} while (it.trapanimafia.core.NomiBloccati.contains(name) || it.trapanimafia.provincia.Amministrazione.vera(name));
			int[] kind = kinds[(k + turn) % 3];
			out.add(new Assessore(p, k, name, woman, kind[0], kind[1]));
		}
		return List.copyOf(out);
	}

	/** Who has been chosen for a problem, or null. */
	public Assessore assessore(Comuni.Profilo c, int term, Problema p) {
		int k = giunta[p.ordinal()];
		return k < 0 ? null : candidati(c, term, p).get(k);
	}

	/** Neither women nor men under two in five, once they are all chosen. */
	public boolean equilibrata(Comuni.Profilo c, int term) {
		int women = 0;
		for (Problema p : Problema.values()) {
			Assessore a = assessore(c, term, p);
			if (a == null) {
				return false;
			}
			women += a.donna ? 1 : 0;
		}
		return women >= 2 && women <= 3;
	}

	/** Moves a part of the proposed budget from one thing to another. @return whether it could be done */
	public boolean sposta(int from, int to) {
		if (from == to || from < 0 || to < 0 || from >= VOCI || to >= VOCI || proposta[from] == 0 || proposta[to] == MASSIMO) {
			return false;
		}
		proposta[from]--;
		proposta[to]++;
		daVotare = !Arrays.equals(proposta, vigente);
		return true;
	}

	/** How sure one is of the council, in hundredths: what people think of the mayor, and how faithful the giunta is. */
	public int maggioranza(Comuni.Profilo c, int term, double esteem) {
		double faith = 0;
		for (Problema p : Problema.values()) {
			Assessore a = assessore(c, term, p);
			faith += a == null ? 2.5 : a.fedelta;
		}
		return (int) Math.clamp(38 + esteem * 0.42 + (faith / Problema.values().length - 3) * 14, 10, 97);
	}

	/** What a problem tends to with this budget and these people, besides what it would do alone. */
	public double spinta(Comuni.Profilo c, int term, Problema p) {
		Assessore a = assessore(c, term, p);
		return (vigente[p.ordinal()] - 2) * PARTE + (a == null ? -4 : (a.bravura - 2.5) * BRAVO);
	}

	// ------------------------------------------------------------------ the letters, the tender

	/** Answers the letter of the morning. @return the effect, or null when it cannot be done: nobody wrote, or there is not the money */
	Effetto risponde(int which) {
		if (lettera < 0 || which < 0 || which >= LETTERE[lettera].length || LETTERE[lettera][which].spesa > cassa) {
			return null;
		}
		Effetto e = LETTERE[lettera][which];
		cassa -= e.spesa;
		ombre += e.ombra ? 1 : 0;
		lettera = -1;
		return e;
	}

	/** The three envelopes of the work of a comune: one is good, one is cheap, and one is neither. */
	public static List<Busta> buste(Comuni.Profilo c, Opere.Opera work) {
		long h = CityHash.mix(c.istat().hashCode() * 53L + work.tipo.ordinal() * 11L + work.fino);
		List<Busta> out = new ArrayList<>(List.of(new Busta(300 + (int) Math.floorMod(h, 40L), 5, 60), new Busta(220 + (int) Math.floorMod(h >>> 7, 30L), 3, 70), new Busta(290 + (int) Math.floorMod(h >>> 13, 40L), 1, 45)));
		java.util.Collections.rotate(out, (int) Math.floorMod(h >>> 20, 3L));
		return List.copyOf(out);
	}

	/** Which envelope somebody, whom nobody had asked, says is the right one: the worst. */
	public static int consigliata(List<Busta> envelopes) {
		int worst = 0;
		for (int i = 1; i < envelopes.size(); i++) {
			worst = envelopes.get(i).punti() < envelopes.get(worst).punti() ? i : worst;
		}
		return worst;
	}

	/** Gives the work to an envelope. */
	void assegna(int which, List<Busta> envelopes, long day) {
		busta = which;
		qualita = envelopes.get(which).qualita();
		atto(day, "gara", String.valueOf(which + 1));
	}

	// ------------------------------------------------------------------ day by day

	/** One day more in the town of a player. */
	static void avanza(StatoProvincia s, Comuni.Profilo c, StatoProvincia.Paese p, long day) {
		Governo g = p.giocatore.governo;
		int term = p.mandato;
		g.albo.removeIf(a -> a.giorno <= day - AFFISSO);
		if (CityCalendar.cycleDay(day) == 0) {
			g.cassa += MESE;
		}
		for (Map.Entry<String, Long> e : new ArrayList<>(g.ordinanze.entrySet())) {
			Ordinanza o = Ordinanza.valueOf(e.getKey());
			if (day >= e.getValue() || g.cassa < o.costo()) {
				g.ordinanze.remove(e.getKey());
				g.atto(day, "ordinanza_fine", o.key());
				continue;
			}
			g.cassa -= o.costo();
			s.muovi(c.id(), o.dove, o.quanto);
			p.consenso = Math.clamp(p.consenso + o.gente, 5, 95);
		}
		// the feasts are remembered longer than the pipes; and what one has done yesterday is already taken for granted
		p.consenso = Math.clamp(p.consenso + (45 - p.consenso) * 0.03 + (g.vigente[VOCI - 1] - 2) * 0.09 - (g.bocciato > 1 ? 0.25 : 0), 5, 95);
		for (Problema q : p.giocatore.promesse) { // what was promised is what is looked at
			p.consenso = Math.clamp(p.consenso + Math.clamp((p.indice(q) - p.giocatore.partenza.getOrDefault(q, 50.0)) / 10, -0.6, 1) * 0.28, 5, 95);
		}
		if (g.lettera >= 0 && day - g.posta >= 3) { // nobody has answered: the deputy does what costs nothing, and people notice
			g.lettera = -1;
			p.consenso = Math.max(5, p.consenso - 1.2);
			g.atto(day, "vicesindaco", "");
		}
		if (g.lettera < 0 && day - g.posta >= 2) {
			g.lettera = it.trapanimafia.core.Giro.di(c.istat().hashCode() * 31L + term, g.arrivate++, LETTERE.length); // each once before any comes back
			g.posta = day;
		}
		if (p.opera.fase == Opere.Fase.PROGETTO) {
			g.busta = -1;
		} else if (p.opera.fase == Opere.Fase.GARA && g.busta < 0 && day >= p.opera.fino - 1) { // the commission does not wait for ever
			List<Busta> all = buste(c, p.opera);
			int best = 0;
			for (int i = 1; i < all.size(); i++) {
				best = all.get(i).punti() > all.get(best).punti() ? i : best;
			}
			g.assegna(best, all, day);
		}
		prefettura(s, c, p, g, day);
	}

	/** The council on the budget, on the day it sits. @return whether it passed; null when there was nothing to vote on */
	static Boolean consiglio(Comuni.Profilo c, StatoProvincia.Paese p, long day) {
		Governo g = p.giocatore.governo;
		if (!g.daVotare) {
			return null;
		}
		boolean yes = Math.floorMod(CityHash.mix(day * 97 + c.istat().hashCode() * 3L), 100L) < g.maggioranza(c, p.mandato, p.consenso);
		if (yes) {
			g.vigente = g.proposta.clone();
			g.daVotare = false;
			g.bocciato = 0;
		} else {
			g.bocciato++;
			p.consenso = Math.max(5, p.consenso - 1.5);
		}
		g.atto(day, yes ? "bilancio_si" : "bilancio_no", "");
		return yes;
	}

	private static void prefettura(StatoProvincia s, Comuni.Profilo c, StatoProvincia.Paese p, Governo g, long day) {
		if (g.ombre >= 2 && g.accesso == Long.MIN_VALUE) {
			g.accesso = day + ACCESSO;
		}
		if (g.accesso == Long.MIN_VALUE || day < g.accesso) {
			return;
		}
		if (!g.ispettori) {
			g.ispettori = true;
			g.accesso = day + ISPEZIONE;
			g.atto(day, "accesso", "");
			s.nota(day, c.id(), "accesso_atti");
			return;
		}
		// the report is as it is: the council goes home, and with it the mayor
		s.nota(day, c.id(), "comune_sciolto", p.giocatore.nome);
		p.esclusi.put(p.giocatore.chi, day + 2L * it.trapanimafia.provincia.Elezioni.OGNI * CityCalendar.CYCLE);
		p.giocatore = null;
		p.commissariato = true;
		p.consenso = 40;
	}
}
