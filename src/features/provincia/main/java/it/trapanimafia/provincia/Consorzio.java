package it.trapanimafia.provincia;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Comuni.Problema;
import it.trapanimafia.core.provincia.Mappa;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.SplittableRandom;

/**
 * The Libero Consorzio Comunale of Trapani (phase 20 [PV-12]): the assembly of the twenty-five mayors, the president and the twelve councillors, chosen by who
 * sits in the councils with a vote that weighs by the size of the comune, the money for roads, schools and environment, a decision every Wednesday. The
 * president is one of the invented mayors; the roads it decides to put right are those of the bulletin (Strade). Pure.
 */
public final class Consorzio {
	/** Every how many cycles one votes, on which day (the end of April), and the members of the council. */
	public static final int OGNI = 4, GIORNO = 10, CONSIGLIERI = 12;
	/** The day of the week of the assembly: Wednesday. */
	public static final int ASSEMBLEA = 2;
	/** The lists of its council, invented. */
	public static final List<String> LISTE = List.of("Costa e Isole", "Colline e Valli", "Strade Comuni");
	/** The brackets of inhabitants the vote weighs by: up to 3,000, 5,000, 10,000, 30,000, 100,000. */
	private static final int[] FASCE = {3_000, 5_000, 10_000, 30_000, 100_000};
	/** No bracket weighs more than this, in hundredths. */
	private static final double CAP = 35;
	/** A metre of road done again, in euro. */
	static final int METRO = 190;

	/** What the Consorzio spends on. */
	public enum Voce {
		STRADE, SCUOLE, AMBIENTE
	}

	/** Something the assembly has voted. Mutable, saved as it is. */
	public static final class Delibera {
		public long giorno;
		public Voce voce = Voce.STRADE;
		/** What it is about: the stretch of road, or the number of the work, and the comune it is in. */
		public String oggetto = "", comune = "";
		/** In thousands of euro. */
		public int costo;
		/** Mayors for, against and absent; how many inhabitants, in thousandths, those for stand for. */
		public int si, no, assenti, popolazione;
		public boolean passa;
	}

	/** What is saved of the Consorzio. */
	public static final class Dati {
		/** The comune whose mayor presides, since when, with what share of the weighted votes, in thousandths. */
		public String presidente = "";
		public long eletto = Long.MIN_VALUE;
		public int voti;
		public int[] seggi = {4, 4, 4};
		/** The money of each item, in thousands of euro. */
		public int[] casse = {2_600, 1_100, 700};
		public List<Delibera> delibere = new ArrayList<>();
		/** Whom the players who sit in a council, or govern, mean to vote for: their identity, and the comune whose mayor it is (phase 24 [PE-39]). */
		public Map<String, String> preferenze = new java.util.TreeMap<>();
		/** What a player who presides puts first, by the number of the item; -1 for nobody has said. */
		public int priorita = -1;
	}

	private Consorzio() {
	}

	static int fascia(Comuni.Profilo c) {
		int k = 0;
		while (c.abitanti() > FASCE[k]) {
			k++;
		}
		return k;
	}

	/** Who votes in a comune: the mayor and the councillors. */
	static int elettori(Comuni.Profilo c) {
		return c.consiglieri() + 1;
	}

	/**
	 * What the vote of one elector of each comune weighs: the share of the province that lives in the comuni of its bracket, not over thirty-five in a hundred (the rest goes to
	 * the other brackets), over how many vote in them, times a thousand.
	 */
	public static Map<String, Integer> pesi() {
		double total = Comuni.all().stream().mapToInt(Comuni.Profilo::abitanti).sum();
		double[] people = new double[FASCE.length], share = new double[FASCE.length];
		int[] voters = new int[FASCE.length];
		for (Comuni.Profilo c : Comuni.all()) {
			people[fascia(c)] += c.abitanti();
			voters[fascia(c)] += elettori(c);
		}
		boolean[] full = new boolean[FASCE.length];
		for (int i = 0; i < share.length; i++) {
			share[i] = people[i] / total * 100;
		}
		for (int round = 0; round < FASCE.length; round++) {
			double over = 0, rest = 0;
			for (int i = 0; i < share.length; i++) {
				if (share[i] > CAP) {
					over += share[i] - CAP;
					share[i] = CAP;
					full[i] = true;
				}
			}
			for (int i = 0; i < share.length; i++) {
				rest += full[i] ? 0 : people[i];
			}
			if (over < 1e-9 || rest == 0) {
				break;
			}
			for (int i = 0; i < share.length; i++) {
				share[i] += full[i] ? 0 : over * people[i] / rest;
			}
		}
		Map<String, Integer> out = new LinkedHashMap<>();
		for (Comuni.Profilo c : Comuni.all()) {
			int k = fascia(c);
			out.put(c.id(), (int) Math.floor(share[k] / voters[k] * 1000));
		}
		return out;
	}

	/** Who may preside: the mayors of the two larger comuni people are happiest with, and one of a small comune. */
	static List<String> candidati(StatoProvincia s) {
		Comparator<Comuni.Profilo> liked = Comparator.comparingDouble((Comuni.Profilo c) -> -s.paesi.get(c.id()).consenso).thenComparing(Comuni.Profilo::id);
		List<Comuni.Profilo> large = Comuni.all().stream().filter(c -> c.abitanti() > 25_000).sorted(liked).toList(), small = Comuni.all().stream().filter(c -> c.abitanti() <= 25_000).sorted(liked).toList();
		return List.of(large.get(0).id(), large.get(1).id(), small.getFirst().id());
	}

	/** The vote of the second level: every elector chooses by nearness, by who runs their own comune, and as they please; the votes weigh. */
	static void elezione(StatoProvincia s, long day) {
		SplittableRandom rng = new SplittableRandom(day * 0x9E3779B97F4A7C15L ^ 0xC0750L);
		List<String> run = candidati(s);
		Map<String, Integer> weights = pesi();
		double[] votes = new double[run.size()];
		double[] lists = new double[LISTE.size()];
		Mappa map = Mappa.get();
		for (Comuni.Profilo c : Comuni.all()) {
			Amministrazione a = Amministrazione.di(c, s.paesi.get(c.id()));
			for (int e = 0; e < elettori(c); e++) {
				boolean friend = e == 0 || a.consiglio().get(e - 1).lista() == a.listaSindaco();
				int best = 0;
				double most = -1;
				for (int k = 0; k < run.size(); k++) {
					Comuni.Profilo o = Comuni.of(run.get(k));
					double w = rng.nextDouble() * 1.4 + s.paesi.get(o.id()).consenso / 200 + (o.zona().equals(c.zona()) ? 0.6 : 0) + (map.vicini(c.istat()).contains(o.istat()) ? 0.3 : 0);
					if (o == c) {
						w = friend ? 9 : 0.1;
					}
					if (w > most) {
						most = w;
						best = k;
					}
				}
				String player = elettore(s.paesi.get(c.id()), e);
				if (player != null && run.contains(s.consorzio.preferenze.getOrDefault(player, ""))) { // a player votes as they have said, and it weighs as that of the others
					best = run.indexOf(s.consorzio.preferenze.get(player));
				}
				votes[best] += weights.get(c.id());
				// the list: the coast, the hills or neither
				boolean hills = c.zona().equals("belice") || c.zona().equals("golfo");
				int roll = rng.nextInt(100);
				lists[roll < 55 ? c.zona().equals("citta") ? 2 : hills ? 1 : 0 : roll < 88 ? 2 : hills ? 0 : 1] += weights.get(c.id());
			}
		}
		int won = 0;
		double all = 0;
		for (int k = 0; k < votes.length; k++) {
			won = votes[k] > votes[won] ? k : won;
			all += votes[k];
		}
		Dati d = s.consorzio;
		d.presidente = run.get(won);
		d.eletto = day;
		d.voti = (int) Math.round(votes[won] / all * 1000);
		d.seggi = new int[LISTE.size()];
		for (int n = 0; n < CONSIGLIERI; n++) {
			int best = 0;
			for (int l = 1; l < lists.length; l++) {
				best = lists[l] / (d.seggi[l] + 1) > lists[best] / (d.seggi[best] + 1) ? l : best;
			}
			d.seggi[best]++;
		}
	}

	/** Which player an elector of a comune is, or null: the mayor is the first, then those of the council. */
	private static String elettore(StatoProvincia.Paese p, int e) {
		if (e == 0) {
			return p.giocatore == null ? null : p.giocatore.chi;
		}
		int k = e - 1;
		return k < p.eletti.size() ? p.eletti.get(k).chi : null;
	}

	/** Who runs to preside, for who votes: the comuni of the three mayors. */
	public static List<String> inCorsa(StatoProvincia s) {
		return candidati(s);
	}

	/** How the money of a cycle is shared, in hundredths: roads first, more or less by what the president cares for. */
	static int[] riparto(Amministrazione president) {
		return switch (president.stile().forte) {
			case STRADE -> new int[] {64, 22, 14};
			case SPOPOLAMENTO -> new int[] {44, 40, 16};
			case INCENDI, ACQUA -> new int[] {48, 22, 30};
			case TURISMO -> new int[] {54, 20, 26};
		};
	}

	/** The shares when a player presides and has said what comes first. */
	private static final int[][] PRIORITA = {{66, 20, 14}, {38, 46, 16}, {40, 18, 42}};

	/** The next day the president is chosen, from a day on: every four cycles, or the first April after one has lost their own comune. */
	public static long prossima(StatoProvincia s, long day) {
		long cycle = Math.floorDiv(day, (long) CityCalendar.CYCLE);
		while (true) {
			long at = cycle * CityCalendar.CYCLE + GIORNO;
			if (at >= day && (s.consorzio.presidente.isEmpty() || at >= s.consorzio.eletto + (long) (OGNI - 1) * CityCalendar.CYCLE + CityCalendar.CYCLE / 2)) {
				return at;
			}
			cycle++;
		}
	}

	static void avanza(StatoProvincia s, long day) {
		Dati d = s.consorzio;
		if (d.eletto == Long.MIN_VALUE || prossima(s, day) == day) {
			elezione(s, day);
			d.preferenze.clear();
			d.priorita = -1;
			s.fatto(day, d.presidente, "consorzio_eletto", String.valueOf(d.voti));
		}
		// the money of the year
		if (Math.floorMod(day, (long) CityCalendar.CYCLE) == 0 && !d.presidente.isEmpty()) {
			Comuni.Profilo c = Comuni.of(d.presidente);
			int[] share = d.priorita >= 0 && s.paesi.get(c.id()).giocatore != null ? PRIORITA[d.priorita] : riparto(Amministrazione.di(c, s.paesi.get(c.id())));
			int money = 4_600 + (int) Math.floorMod(day * 7_919, 900L);
			for (int i = 0; i < 3; i++) {
				d.casse[i] = Math.min(9_000, d.casse[i] + money * share[i] / 100);
			}
		}
		if (CityCalendar.weekday(day) == ASSEMBLEA && !CityCalendar.solemn(day)) {
			assemblea(s, day);
		}
	}

	/** The assembly: a work proposed where the need and the money are, the vote of the mayors, and the work begins. */
	private static void assemblea(StatoProvincia s, long day) {
		SplittableRandom rng = new SplittableRandom(day * 0xD6E8FEB86659FD93L ^ 0xA55EL);
		Dati d = s.consorzio;
		Delibera q = new Delibera();
		q.giorno = day;
		int turn = (int) Math.floorMod(Math.floorDiv(day, 7L), 5L);
		q.voce = turn == 1 ? Voce.SCUOLE : turn == 3 ? Voce.AMBIENTE : Voce.STRADE;
		Tratte.Tratta road = null;
		if (q.voce == Voce.STRADE) {
			road = Strade.peggiore(s, rng.nextInt(4));
			if (road == null) {
				return;
			}
			q.oggetto = road.id();
			q.comune = road.comune();
			q.costo = road.metri() * METRO / 1000;
		} else {
			List<Comuni.Profilo> where = Comuni.all().stream().filter(c -> q.voce == Voce.AMBIENTE || c.abitanti() > 7_000).toList();
			q.comune = where.get(rng.nextInt(where.size())).id();
			q.oggetto = String.valueOf(rng.nextInt(LAVORI));
			q.costo = q.voce == Voce.SCUOLE ? rng.nextInt(12, 60) * 10 : rng.nextInt(5, 26) * 10;
		}
		vota(s, q, rng);
		boolean money = d.casse[q.voce.ordinal()] >= q.costo;
		if (q.passa && !money) {
			q.passa = false;
			s.fatto(day, q.comune, "delibera_senza_soldi", q.voce.name().toLowerCase(Locale.ROOT), q.oggetto, String.valueOf(q.costo));
		} else {
			if (q.passa && road != null && !Strade.lavori(s, day, road)) {
				return; // too many works open: it goes to the next sitting
			}
			if (q.passa) {
				d.casse[q.voce.ordinal()] -= q.costo;
				Problema helped = q.voce == Voce.SCUOLE ? Problema.SPOPOLAMENTO : q.voce == Voce.AMBIENTE ? Problema.INCENDI : Problema.STRADE;
				s.paesi.get(q.comune).sposta(helped, 5);
			}
			s.fatto(day, q.comune, q.passa ? "delibera_si" : "delibera_no", q.voce.name().toLowerCase(Locale.ROOT), q.oggetto, String.valueOf(q.costo), String.valueOf(q.si), String.valueOf(q.no));
		}
		d.delibere.addFirst(q);
		while (d.delibere.size() > 8) {
			d.delibere.removeLast();
		}
	}

	/** How many kinds of works for the schools and for the environment there are texts for. */
	static final int LAVORI = 4;

	/** The mayors vote: for their own zone gladly, for the others by turns; it takes a third of the comuni and more than half of the inhabitants. */
	static void vota(StatoProvincia s, Delibera q, SplittableRandom rng) {
		Comuni.Profilo where = Comuni.of(q.comune);
		long people = 0, all = 0;
		for (Comuni.Profilo c : Comuni.all()) {
			all += c.abitanti();
			boolean own = c == where, near = c.zona().equals(where.zona()), friends = c.id().equals(s.consorzio.presidente);
			var mayor = s.paesi.get(c.id()).giocatore;
			if (mayor != null && mayor.governo != null && mayor.governo.assemblea > 0) { // a player who has said how they vote
				if (mayor.governo.assemblea == 1 || own || near) {
					q.si++;
					people += c.abitanti();
				} else {
					q.no++;
				}
				continue;
			}
			if (!own && !friends && rng.nextInt(100) < (c.isola() ? 40 : 14)) {
				q.assenti++;
			} else if (own || friends || rng.nextInt(100) < (near ? 88 : 61)) {
				q.si++;
				people += c.abitanti();
			} else {
				q.no++;
			}
		}
		q.popolazione = (int) (people * 1000 / all);
		q.passa = q.si * 3 >= Comuni.IDS.size() && people * 2 > all;
	}
}
