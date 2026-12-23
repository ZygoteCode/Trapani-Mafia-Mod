package it.trapanimafia.provincia;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Comuni.Problema;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.SplittableRandom;

/**
 * The elections of the comuni (phase 20 [PV-11]), with the rule of Sicily: with forty per cent of the votes one is mayor at the first round, otherwise the two
 * ahead run again. Every five cycles, five comuni a cycle, on a Sunday of June, and the runoff on the Sunday after; where that Sunday is the feast of the patron
 * the vote moves to the autumn. A week of campaign before. Who governs well is chosen again, once. Nobody buys votes: the game has no way to. Pure.
 */
public final class Elezioni {
	/** Every how many cycles a comune votes, and how many days the campaign lasts. */
	public static final int OGNI = 5, CAMPAGNA = 7;
	/** The share that makes a mayor at the first round, in thousandths. */
	public static final int SOGLIA = it.trapanimafia.provincia.politica.Regole.get().soglia();
	/** The Sundays one votes on, first round and runoff: June, or the autumn where the patron is on one of the first. */
	private static final int[][] DOMENICHE = {{13, 20}, {20, 27}};

	/** Who runs for mayor: the person, the way, the list, the two or three things promised, the first being what they are good at. */
	public record Candidato(int indice, Amministrazione.Persona persona, Amministrazione.Stile stile, int lista, List<Problema> programma, boolean uscente) {
	}

	/** The outcome of a round: the shares in thousandths in the order of the candidates, how many voted in hundredths. */
	public record Turno(int[] quote, int affluenza) {
	}

	private Elezioni() {
	}

	/** The candidate with a number at an election of a comune: always the same person. The number is also the one of the list. */
	public static Candidato candidato(Comuni.Profilo c, int elezione, int indice) {
		SplittableRandom rng = Amministrazione.rng(c, 100L * elezione + 10 + indice);
		Amministrazione.Stile way = Amministrazione.stile(c, rng);
		List<Problema> says = new ArrayList<>(List.of(way.forte));
		// the heaviest problem of the comune is on most lips
		Problema heavy = pesante(c);
		if (!says.contains(heavy) && rng.nextInt(100) < 70) {
			says.add(heavy);
		}
		while (says.size() < 3) {
			Problema p = Problema.values()[rng.nextInt(Problema.values().length)];
			if (!says.contains(p) && p != way.debole) {
				says.add(p);
			}
		}
		return new Candidato(indice, Amministrazione.persona(rng, way.from, way.to), way, indice, List.copyOf(says), false);
	}

	static Problema pesante(Comuni.Profilo c) {
		Problema best = Problema.ACQUA;
		for (Problema p : Problema.values()) {
			if (c.problema(p) > c.problema(best)) {
				best = p;
			}
		}
		return best;
	}

	/** Who governs a comune now: one of its lists, or a player who has won (phase 24). */
	public static Candidato sindaco(Comuni.Profilo c, StatoProvincia.Paese p) {
		if (p.commissariato) { // the council has been dissolved: three people sent by the State, until the next vote
			Candidato before = candidato(c, p.nascita, Math.min(p.candidato, Amministrazione.quanteListe(c) - 1));
			return new Candidato(before.indice(), new Amministrazione.Persona("Commissione straordinaria", "", false, 58), Amministrazione.Stile.IMPIEGATO, before.lista(), before.programma(), false);
		}
		if (p.giocatore != null) {
			return new Candidato(p.candidato, p.giocatore.persona(), p.giocatore.stile(), p.candidato, List.copyOf(p.giocatore.promesse), true);
		}
		return candidato(c, p.nascita, p.candidato);
	}

	/** The players who are on the ballot of the next election, in the order they come after the lists of the comune. */
	public static List<it.trapanimafia.provincia.politica.Corsa> ammesse(StatoProvincia.Paese p) {
		return p.corse.stream().filter(k -> k.ammessa).toList();
	}

	/** Who runs at the next election: the lists of the comune, the mayor in office for theirs when they run again (known when the campaign begins). */
	public static List<Candidato> candidati(Comuni.Profilo c, StatoProvincia.Paese p) {
		List<Candidato> out = new ArrayList<>();
		for (int i = 0; i < Amministrazione.quanteListe(c); i++) {
			out.add(candidato(c, p.mandato + 1, i));
		}
		if (p.corre && p.giocatore == null) {
			Candidato now = candidato(c, p.nascita, p.candidato);
			out.set(now.lista(), new Candidato(now.lista(), now.persona(), now.stile(), now.lista(), now.programma(), true));
		}
		for (it.trapanimafia.provincia.politica.Corsa k : ammesse(p)) {
			out.add(new Candidato(out.size(), k.persona(), k.stile(), out.size(), List.copyOf(k.promesse), p.giocatore != null && p.giocatore.chi.equals(k.chi)));
		}
		return List.copyOf(out);
	}

	/** The list of a candidate of the next election: of the comune, or a player's own. */
	public static Amministrazione.Lista lista(Comuni.Profilo c, StatoProvincia.Paese p, Candidato k) {
		int own = Amministrazione.quanteListe(c);
		return k.lista() < own ? Amministrazione.liste(c).get(k.lista()) : ammesse(p).get(k.lista() - own).lista();
	}

	private static int[] domeniche(Comuni.Profilo c) {
		int feast = c.patrono().ciclo();
		return feast == DOMENICHE[0][0] || feast == DOMENICHE[0][1] ? DOMENICHE[1] : DOMENICHE[0];
	}

	/** The cycle of the five a comune votes in: five comuni each. */
	static int turno(Comuni.Profilo c) {
		return (Comuni.IDS.indexOf(c.id()) * 2 + 1) % OGNI; // the capital in the second cycle of a world: one has the time to know people
	}

	/** The day of the first round of the next election, from a day on (today included). */
	public static long prossima(Comuni.Profilo c, long day) {
		long cycle = Math.floorDiv(day, (long) CityCalendar.CYCLE);
		while (true) {
			long first = cycle * CityCalendar.CYCLE + domeniche(c)[0];
			if (Math.floorMod(cycle, (long) OGNI) == turno(c) && first >= day) {
				return first;
			}
			cycle++;
		}
	}

	/** Days between the first round and the runoff. */
	public static final int BALLOTTAGGIO = 7;

	/** The day of the runoff an ended first round leads to. */
	public static long ballottaggio(long primo) {
		return primo + BALLOTTAGGIO;
	}

	/**
	 * The first round. What people think of the mayor in office, what each promises against what the comune needs, and what nobody can foresee.
	 */
	public static Turno primo(Comuni.Profilo c, StatoProvincia.Paese p, long day) {
		SplittableRandom rng = Amministrazione.rng(c, 9_000 + day);
		List<Candidato> run = candidati(c, p);
		double[] w = new double[run.size()];
		double total = 0;
		for (int i = 0; i < w.length; i++) {
			Candidato k = run.get(i);
			int own = i - Amministrazione.quanteListe(c);
			double luck = rng.nextDouble();
			// of a player one knows what they have done; of the others, only how it went
			w[i] = own >= 0 ? 0.32 + ammesse(p).get(own).forza(it.trapanimafia.provincia.politica.Regole.get().firme(c)) / 100 * 1.75 + luck * 0.12 : 0.55 + luck * 0.7;
			for (int s = 0; s < k.programma().size(); s++) {
				w[i] += c.problema(k.programma().get(s)) * (s == 0 ? 0.10 : 0.05);
				if (own >= 0 && p.indice(k.programma().get(s)) < 45) {
					w[i] += 0.04; // it hurts today
				}
			}
			if (k.uscente() && own < 0) {
				w[i] *= 0.45 + p.consenso / 62;
			}
			w[i] *= own >= 0 && ammesse(p).get(own).decaduta ? 0 : w[i];
			total += w[i];
		}
		return new Turno(shares(w, total), affluenza(c, rng, 0));
	}

	/** The runoff between the two ahead: the shares of the two, in thousandths, in the order of all the candidates (0 for who is out). */
	public static Turno secondo(Comuni.Profilo c, int[] primo, long day) {
		return secondo(c, null, primo, day);
	}

	/** The same with the players of the comune: what they have done since the first round, and who has sided with them. */
	public static Turno secondo(Comuni.Profilo c, StatoProvincia.Paese p, int[] primo, long day) {
		SplittableRandom rng = Amministrazione.rng(c, 19_000 + day);
		int[] two = ballottano(c, p, primo);
		int a = two[0], b = two[1];
		double[] w = new double[primo.length];
		w[a] = primo[a] * spinta(c, p, a);
		w[b] = primo[b] * spinta(c, p, b);
		for (int i = 0; i < primo.length; i++) {
			if (i != a && i != b) {
				// who is out goes one way or the other, a third stay at home
				double share = rng.nextDouble();
				share = sta(c, p, a, i) ? 0.75 + share / 4 : sta(c, p, b, i) ? share / 4 : share;
				w[a] += primo[i] * 0.66 * share;
				w[b] += primo[i] * 0.66 * (1 - share);
			}
		}
		return new Turno(shares(w, w[a] + w[b]), affluenza(c, rng, 9));
	}

	/** The two of a runoff, the first ahead: who has been found out in between is out, and the next one takes the place. The lists of the town are always at least two. */
	public static int[] ballottano(Comuni.Profilo c, StatoProvincia.Paese p, int[] primo) {
		int a = -1, b = -1;
		for (int i = 0; i < primo.length; i++) {
			it.trapanimafia.provincia.politica.Corsa k = corsa(c, p, i);
			if (k != null && k.decaduta) {
				continue;
			}
			if (a < 0 || primo[i] > primo[a]) {
				b = a;
				a = i;
			} else if (b < 0 || primo[i] > primo[b]) {
				b = i;
			}
		}
		return new int[] {a, b};
	}

	private static it.trapanimafia.provincia.politica.Corsa corsa(Comuni.Profilo c, StatoProvincia.Paese p, int who) {
		int own = who - Amministrazione.quanteListe(c);
		List<it.trapanimafia.provincia.politica.Corsa> all = p == null ? List.of() : ammesse(p);
		return own < 0 || own >= all.size() ? null : all.get(own);
	}

	/** What the campaign of a player moves before a runoff. */
	private static double spinta(Comuni.Profilo c, StatoProvincia.Paese p, int who) {
		it.trapanimafia.provincia.politica.Corsa k = corsa(c, p, who);
		return k == null ? 1 : 0.88 + k.forza(it.trapanimafia.provincia.politica.Regole.get().firme(c)) / 100 * 0.35;
	}

	private static boolean sta(Comuni.Profilo c, StatoProvincia.Paese p, int who, int other) {
		it.trapanimafia.provincia.politica.Corsa k = corsa(c, p, who);
		return k != null && k.alleati.contains(other);
	}

	/** Who is ahead. */
	public static int primoArrivato(int[] quote) {
		int best = 0;
		for (int i = 1; i < quote.length; i++) {
			best = quote[i] > quote[best] ? i : best;
		}
		return best;
	}

	private static int[] shares(double[] w, double total) {
		int[] out = new int[w.length];
		int sum = 0, best = 0;
		for (int i = 0; i < w.length; i++) {
			out[i] = (int) Math.floor(w[i] / total * 1000);
			sum += out[i];
			best = w[i] > w[best] ? i : best;
		}
		out[best] += 1000 - sum;
		return out;
	}

	/** How many go and vote, in hundredths: fewer where many live away and still have their name on the lists. */
	private static int affluenza(Comuni.Profilo c, SplittableRandom rng, int less) {
		return Math.max(35, 63 - c.problema(Problema.SPOPOLAMENTO) * 4 + rng.nextInt(-4, 7) - less);
	}

	/** The seats: six in ten to the list of the mayor, the others shared by their votes (highest averages). */
	public static int[] seggi(int totale, int vincitore, int[] quote) {
		int[] out = new int[quote.length];
		out[vincitore] = (int) Math.ceil(totale * 0.6);
		for (int left = totale - out[vincitore]; left > 0; left--) {
			int best = -1;
			for (int i = 0; i < quote.length; i++) {
				if (i != vincitore && (best < 0 || quote[i] * (out[best] + 1L) > quote[best] * (out[i] + 1L))) {
					best = i;
				}
			}
			out[best]++;
		}
		return out;
	}

	/** Shares for who has never voted yet in the game: the ones of the first round of the election that would have made this mayor. */
	static int[] iniziali(Comuni.Profilo c, int vincitore) {
		SplittableRandom rng = Amministrazione.rng(c, 77);
		double[] w = new double[Amministrazione.quanteListe(c)];
		Arrays.setAll(w, i -> 0.6 + rng.nextDouble() + (i == vincitore ? 1.1 : 0));
		return shares(w, Arrays.stream(w).sum());
	}
}
