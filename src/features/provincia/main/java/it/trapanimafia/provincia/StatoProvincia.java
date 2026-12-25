package it.trapanimafia.provincia;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Comuni.Problema;
import it.trapanimafia.core.provincia.Tempo;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;
import java.util.TreeMap;

/**
 * How the province is today (phase 20 [PV-43]): the twenty-five comuni each with who runs it and how its problems stand, the roads, the Consorzio, and what has
 * happened in the last days. It lives a day at a time, also where nobody is looking; the phone, the papers and the coaches read it. Saved and sent as text.
 * Pure: no registry, no game.
 */
public final class StatoProvincia {
	/** A comune as it is today. */
	public static final class Paese {
		/** How many times it has voted in the game; at which of them the mayor was first chosen, and which candidate they were; whether it is their second time. */
		public int mandato, nascita, candidato;
		public boolean secondo;
		/** Whether the mayor in office runs at the election under way: only for a second time, and only with some esteem left. */
		public boolean corre;
		/** The shares of the lists at the last first round, in thousandths; the ones of the runoff, empty without one; how many voted. */
		public int[] quote = {}, ballottaggio = {};
		/** The shares the seats of the council that sits now were given by: those of the vote it was born from, until another takes its place. */
		public int[] seggi = {};
		/** The outcome of the vote of today, worked out in the morning, so that the night of the count and the day after tell the same one: its shares, how many voted, the day. */
		public int[] notte = {};
		public int notteAffluenza;
		public long notteDi = Long.MIN_VALUE;
		public int affluenza;
		/** The day of the last first round, and the day a runoff is waited for. */
		public long voto = Long.MIN_VALUE, attesa = Long.MIN_VALUE;
		/** The players who run at the next election; those who stood at the last one, by the place of their list; the one who governs, or null (phase 24). */
		public List<it.trapanimafia.provincia.politica.Corsa> corse = new ArrayList<>(), insediate = new ArrayList<>();
		public it.trapanimafia.provincia.politica.Corsa giocatore;
		/** Whether three commissioners govern since the council was dissolved; until when who has governed badly cannot stand again; the petition people are signing, or null. */
		public boolean commissariato;
		public Map<String, Long> esclusi = new LinkedHashMap<>();
		public it.trapanimafia.provincia.politica.Petizione petizione;
		/** The players who stand for the council, and those who sit there since the last vote; the papers asked for; the committees of the quarters; what is decided in the square (phase 24). */
		public List<it.trapanimafia.provincia.politica.Aspirante> aspiranti = new ArrayList<>(), eletti = new ArrayList<>();
		public List<it.trapanimafia.provincia.politica.Accesso> accessi = new ArrayList<>();
		public List<it.trapanimafia.provincia.politica.Comitato> comitati = new ArrayList<>();
		public it.trapanimafia.provincia.politica.Partecipato partecipato = new it.trapanimafia.provincia.politica.Partecipato();
		/** The post of the fire brigade: what the town has, what it has asked for (phase 26 [VF-33]). */
		public it.trapanimafia.provincia.pompieri.Presidi.Dati presidio = new it.trapanimafia.provincia.pompieri.Presidi.Dati();
		/** The last day the opposition of a player has asked something in the council. */
		public long interrogazione = -100;
		/** What people think of the mayor, 0 to 100. */
		public double consenso = 55;
		/** The last session of the council, the public work of the town, how clean the streets are (0 to 100) and for how many days the rubbish lorries do not come. */
		public Sedute.Seduta seduta;
		public Opere.Opera opera = new Opere.Opera();
		public double decoro = 72;
		/** The shops that have joined the committee of the free shops, -1 before they have been counted; the days of what has been reported in the last year [MP 5, 6]. */
		public int liberi = -1;
		public List<Long> denunce = new ArrayList<>();
		public int rifiuti;
		/** How each problem stands, in the order of {@link Problema}: 100 no problem at all, 0 the worst. */
		public double[] indici = {60, 60, 60, 60, 60};

		public double indice(Problema p) {
			return indici[p.ordinal()];
		}

		void sposta(Problema p, double by) {
			indici[p.ordinal()] = Math.clamp(indici[p.ordinal()] + by, 3, 98);
		}
	}

	/** Something that happened: the day, where, what, and the words that go in its text. */
	public record Fatto(long giorno, String comune, String tipo, List<String> dati) {
	}

	/** For how many days what happened is kept. */
	public static final int MEMORIA = 14;
	private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();

	/** The last day lived. */
	public long giorno = Long.MIN_VALUE;
	public Map<String, Paese> paesi = new LinkedHashMap<>();
	public List<Strade.Chiusura> chiusure = new ArrayList<>();
	/** The surface of the provincial stretches, 0 to 100. */
	public TreeMap<String, Integer> fondo = new TreeMap<>();
	public Consorzio.Dati consorzio = new Consorzio.Dati();
	/** The water: the reservoir, the wells, the plants, the turns and the burst mains. */
	public Acquedotto.Dati acqua = new Acquedotto.Dati();
	/** The railway by Milo. */
	public Milo.Dati milo = new Milo.Dati();
	/** Who lives in each comune, their school, their doctor; and the houses for one euro. */
	public Demografia.Dati demografia = new Demografia.Dati();
	public Rinascita.Dati rinascita = new Rinascita.Dati();
	/** For how many days the shops of the islands still have goods. */
	public TreeMap<String, Integer> scorte = new TreeMap<>();
	/** By island: the last day its shelves were without bread. */
	public TreeMap<String, Long> pane = new TreeMap<>();
	/** What the towns by the sea do about the crowd of this summer. */
	public Turismo.Dati turismo = new Turismo.Dati();
	/** The votes that come from outside: a referendum, the Region (phase 24 [PE-40]). */
	public it.trapanimafia.provincia.politica.VotoEsterno.Dati fuori = new it.trapanimafia.provincia.politica.VotoEsterno.Dati();
	/** The latest first. */
	public List<Fatto> fatti = new ArrayList<>();

	public StatoProvincia() {
	}

	/** The province when a world meets it: it has already lived a cycle. */
	public static StatoProvincia nuovo(long day) {
		StatoProvincia s = new StatoProvincia();
		for (Comuni.Profilo c : Comuni.all()) {
			SplittableRandom rng = Amministrazione.rng(c, 5);
			Paese p = new Paese();
			p.candidato = rng.nextInt(Amministrazione.quanteListe(c));
			p.secondo = rng.nextInt(100) < 35;
			p.quote = Elezioni.iniziali(c, p.candidato);
			p.seggi = p.quote;
			p.affluenza = 58 + rng.nextInt(9);
			p.consenso = 42 + rng.nextInt(27);
			for (Problema q : Problema.values()) {
				p.indici[q.ordinal()] = Math.clamp(76 - 12 * c.problema(q) + rng.nextInt(-9, 10), 8, 96);
			}
			s.paesi.put(c.id(), p);
		}
		Strade.inizia(s);
		s.giorno = day - CityCalendar.CYCLE - 1;
		Demografia.inizia(s);
		s.fino(day);
		return s;
	}

	/** Lives until a day, included; at most four cycles at once: who comes back after a year finds the last months. */
	public void fino(long day) {
		if (day - giorno > 4L * CityCalendar.CYCLE) {
			giorno = day - 4L * CityCalendar.CYCLE;
		}
		while (giorno < day) {
			giorno++;
			avanza(giorno);
		}
	}

	/** Something that happened in the world and not in the numbers: a fire, for who has a package of its own. */
	public void nota(long day, String comune, String tipo, String... dati) {
		fatto(day, comune, tipo, dati);
	}

	/** Moves how a problem of a comune stands. */
	public void muovi(String comune, Problema p, double by) {
		paesi.get(comune).sposta(p, by);
	}

	void fatto(long day, String comune, String tipo, String... dati) {
		fatti.addFirst(new Fatto(day, comune, tipo, List.of(dati)));
	}

	private void avanza(long day) {
		fatti.removeIf(f -> f.giorno() <= day - MEMORIA);
		Consorzio.avanza(this, day);
		Strade.avanza(this, day);
		Milo.avanza(this, day);
		Mari.avanza(this, day);
		Opere.avanza(this, day);
		Sedute.avanza(this, day);
		Acquedotto.avanza(this, day);
		Demografia.avanza(this, day);
		Anticorpi.avanza(this, day);
		Rinascita.avanza(this, day);
		Turismo.avanza(this, day);
		it.trapanimafia.provincia.pompieri.Presidi.avanza(this, day);
		if (it.trapanimafia.world.live.Flotta.fermo(day) != it.trapanimafia.world.live.Flotta.fermo(day - 1)) {
			fatto(day, "mazara_del_vallo", it.trapanimafia.world.live.Flotta.fermo(day) ? "raccolto_fermo" : "raccolto_fermo_fine");
		}
		int played = Torneo.turno(day - 1); // the matches of yesterday that are talked about: the derbies, and who goes on
		for (Torneo.Gara g : played < 0 ? List.<Torneo.Gara>of() : Torneo.turno(Torneo.stagione(day - 1), played)) {
			if (played >= 5 || g.derby()) {
				fatto(day, g.casa(), played == 6 ? "sport_finale" : played == 5 ? "sport_semifinale" : "sport_derby", Torneo.squadra(g.casa()), Torneo.squadra(g.ospiti()), String.valueOf(g.golCasa()), String.valueOf(g.golOspiti()), Torneo.squadra(Torneo.vince(g)));
			}
		}
		for (Filiera f : Filiera.tutte()) { // the harvests that begin and end, said by the comune that has the most of it
			if (f.raccolta()[1] - f.raccolta()[0] < 11 && f.raccoglie(day) != f.raccoglie(day - 1)) {
				String first = f.comuni().entrySet().stream().max(Map.Entry.comparingByValue()).orElseThrow().getKey();
				double year = f.annata(day);
				fatto(day, first, f.raccoglie(day) ? "raccolto_comincia" : "raccolto_finisce", f.id(), year > 1.08 ? "buona" : year < 0.92 ? "magra" : "giusta");
			}
		}
		SplittableRandom rng = new SplittableRandom(day * 0xBF58476D1CE4E5B9L ^ 0x9A35EL);
		Tempo.Stagione season = Tempo.stagione(day);
		Tempo.Giorno w = Tempo.di(day);
		for (Comuni.Profilo c : Comuni.all()) {
			Paese p = paesi.get(c.id());
			Amministrazione.Stile way = Elezioni.sindaco(c, p).stile();
			double mood = 0, weights = 0;
			for (Problema q : Problema.values()) {
				double goal = 76 - 12 * c.problema(q) + Amministrazione.spinta(way, q) * 1.5 + season(q, c, season);
				if (q == Problema.STRADE) {
					goal = goal * 0.4 + Strade.fondo(this, c.id()) * 0.6;
				}
				if (q == Problema.SPOPOLAMENTO) {
					goal += Demografia.spinta(this, c);
				}
				if (q == Problema.TURISMO) {
					goal += Turismo.peso(this, c, day);
				}
				if (q == Problema.ACQUA) {
					// what reaches the taps, and what who governs does about it
					goal = acqua.pressione.get(c.id()) + Amministrazione.spinta(way, q) * 0.8;
				}
				if (p.giocatore != null) {
					goal += p.giocatore.governo.spinta(c, p.mandato, q);
				}
				p.sposta(q, (goal - p.indice(q)) * (q == Problema.ACQUA ? 0.3 : 0.05) + rng.nextDouble(-0.8, 0.8));
				double heavy = 0.4 + c.problema(q);
				mood += p.indice(q) * heavy;
				weights += heavy;
			}
			if (w.pioggia() >= 10) {
				p.sposta(Problema.INCENDI, 4);
			}
			p.consenso = Math.clamp(p.consenso + (mood / weights - 50) * 0.02 - 0.05 + rng.nextDouble(-0.9, 0.9), 8, 92);
			if (p.giocatore != null) {
				it.trapanimafia.provincia.politica.Mandati.avanza(this, c, p, day);
			}
			it.trapanimafia.provincia.politica.Mandati.petizione(this, c, p, day);
			it.trapanimafia.provincia.politica.Vicinato.avanza(this, c, p, way, day);
			vota(c, p, day);
		}
		it.trapanimafia.provincia.politica.Vicinato.fuori(this, day);
	}

	/** What the season does to a problem: the drought and the fires of the summer, the crowds of August. */
	private static double season(Problema q, Comuni.Profilo c, Tempo.Stagione s) {
		boolean summer = s == Tempo.Stagione.ESTATE;
		return switch (q) {
			case ACQUA -> 0; // the reservoir says it (Acquedotto)
			case INCENDI -> summer ? -7 * c.problema(q) : 9;
			case TURISMO -> 0; // the crowd of the day says it (Turismo)
			case STRADE -> s == Tempo.Stagione.INVERNO ? -4 : 0;
			case SPOPOLAMENTO -> summer ? 8 : -2;
		};
	}

	private void vota(Comuni.Profilo c, Paese p, long day) {
		if (Elezioni.prossima(c, day) - day == Elezioni.CAMPAGNA) {
			p.corre = p.giocatore == null && !p.commissariato && !p.secondo && p.consenso >= 35;
			// the lists close: who has not enough signatures, or has not written down what they promise, is out
			for (it.trapanimafia.provincia.politica.Corsa k : p.corse) {
				k.ammessa = k.completa() && k.firme >= it.trapanimafia.provincia.politica.Regole.get().firme(c);
				fatto(day, c.id(), k.ammessa ? "lista_ammessa" : "lista_esclusa", k.nome, k.lista().nome());
			}
			p.corse.removeIf(k -> !k.ammessa);
			fatto(day, c.id(), "campagna", String.valueOf(Elezioni.candidati(c, p).size()));
		}
		if (p.attesa == day || Elezioni.prossima(c, day) == day) {
			Elezioni.Turno t = esito(c, p, day);
			p.notte = t.quote();
			p.notteAffluenza = t.affluenza();
			p.notteDi = day;
		}
		if (Elezioni.prossima(c, day) - day == 1 || p.attesa == day + 1) { // the day one is quiet, the paper says how the campaign has gone
			for (it.trapanimafia.provincia.politica.Corsa k : Elezioni.ammesse(p)) {
				String[] how = k.giudizio(it.trapanimafia.provincia.politica.Regole.get().firme(c));
				if (!k.decaduta) {
					fatto(day, c.id(), "giudizio_campagna", k.nome, how[0], how[1]);
				}
			}
		}
		long urne = day - 1; // one votes until the evening: they are counted in the night, and the town knows in the morning
		if (p.attesa == urne) {
			Elezioni.Turno t = esito(c, p, urne);
			p.ballottaggio = t.quote();
			p.affluenza = t.affluenza();
			p.attesa = Long.MIN_VALUE;
			insedia(c, p, Elezioni.primoArrivato(t.quote()), day, true, t.quote()[Elezioni.primoArrivato(t.quote())]);
		} else if (Elezioni.prossima(c, urne) == urne && p.voto != urne) {
			Elezioni.Turno t = esito(c, p, urne);
			int first = Elezioni.primoArrivato(t.quote());
			p.quote = t.quote();
			p.ballottaggio = new int[0];
			p.affluenza = t.affluenza();
			p.voto = urne;
			if (t.quote()[first] >= Elezioni.SOGLIA) {
				insedia(c, p, first, day, false, t.quote()[first]);
			} else {
				p.attesa = Elezioni.ballottaggio(urne);
				int second = first == 0 ? 1 : 0;
				for (int i = 0; i < t.quote().length; i++) {
					second = i != first && t.quote()[i] > t.quote()[second] ? i : second;
				}
				List<Elezioni.Candidato> run = Elezioni.candidati(c, p);
				fatto(day, c.id(), "ballottaggio", run.get(first).persona().intero(), String.valueOf(t.quote()[first]), run.get(second).persona().intero(), String.valueOf(t.quote()[second]));
			}
		}
	}

	/** How the vote of a day goes: always the same, once it has been worked out. */
	public static Elezioni.Turno esito(Comuni.Profilo c, Paese p, long day) {
		return p.notteDi == day ? new Elezioni.Turno(p.notte, p.notteAffluenza) : p.attesa == day ? Elezioni.secondo(c, p, p.quote, day) : Elezioni.primo(c, p, day);
	}

	private void insedia(Comuni.Profilo c, Paese p, int won, long day, boolean runoff, int share) {
		List<Elezioni.Candidato> run = Elezioni.candidati(c, p);
		if (won >= run.size()) { // a world where somebody had been taken off the list: the first of those who are there
			won = 0;
			for (int i = 1; i < run.size() && i < p.quote.length; i++) {
				won = p.quote[i] > p.quote[won] ? i : won;
			}
		}
		Elezioni.Candidato k = run.get(won);
		List<it.trapanimafia.provincia.politica.Corsa> stood = Elezioni.ammesse(p);
		int own = won - Amministrazione.quanteListe(c);
		p.mandato++;
		p.insediate = new ArrayList<>(stood);
		p.seggi = p.quote.length > run.size() ? java.util.Arrays.copyOf(p.quote, run.size()) : p.quote;
		p.corse.clear();
		int[] seats = Elezioni.seggi(c.consiglieri(), won, p.seggi);
		p.eletti = new ArrayList<>();
		for (it.trapanimafia.provincia.politica.Aspirante a : p.aspiranti) { // the seats go to the lists, and in a list by the names written
			boolean in = a.entra(c, p.mandato, seats) && !(a.lista == won && seats[won] - 1 <= a.posto(c, p.mandato));
			fatto(day, c.id(), in ? "consigliere_si" : "consigliere_no", a.nome, String.valueOf(a.preferenze));
			if (in) {
				p.eletti.add(a);
			}
		}
		p.aspiranti = new ArrayList<>();
		it.trapanimafia.provincia.politica.Corsa before = p.giocatore;
		p.giocatore = own >= 0 ? stood.get(own) : null;
		p.commissariato = false;
		p.petizione = null;
		if (own >= 0) {
			boolean again = before != null && before.chi.equals(p.giocatore.chi);
			p.giocatore.mandati = again ? before.mandati + 1 : 1;
			p.giocatore.governo = new it.trapanimafia.provincia.politica.Governo();
			p.giocatore.governo.atto(day, "insediamento", p.giocatore.nome);
			for (Problema q : Problema.values()) {
				p.giocatore.partenza.put(q, p.indice(q));
			}
			p.candidato = won;
			p.secondo = p.giocatore.mandati >= it.trapanimafia.provincia.politica.Regole.get().mandati();
			p.consenso = again ? Math.min(80, p.consenso + 4) : 60;
		} else if (k.uscente()) {
			p.secondo = true;
			p.consenso = Math.min(80, p.consenso + 4);
		} else {
			p.nascita = p.mandato;
			p.candidato = won;
			p.secondo = false;
			p.consenso = 60;
			if (consorzio.presidente.equals(c.id())) {
				// who presides over the Consorzio is a mayor: another is chosen at the next vote
				consorzio.eletto = day - (long) Consorzio.OGNI * CityCalendar.CYCLE;
			}
		}
		p.corre = false;
		fatto(day, c.id(), k.uscente() ? "rieletto" : "eletto", k.persona().intero(), String.valueOf(share), runoff ? "1" : "0", String.valueOf(p.affluenza), k.persona().donna() ? "1" : "0");
	}

	/** Whether a comune is in campaign: the week before the first round and the one before the runoff. */
	public boolean campagna(Comuni.Profilo c, long day) {
		return paesi.get(c.id()).attesa >= day || Elezioni.prossima(c, day) - day <= Elezioni.CAMPAGNA;
	}

	/** What weighs most on a comune now: the problem with the lowest index, or null when none is under forty-five. */
	public Problema guaio(String comune) {
		Paese p = paesi.get(comune);
		Problema worst = null;
		for (Problema q : Problema.values()) {
			if (p.indice(q) < 45 && (worst == null || p.indice(q) < p.indice(worst))) {
				worst = q;
			}
		}
		return worst;
	}

	public String scrivi() {
		return GSON.toJson(this);
	}

	/** The same for the screens of the players: without what nobody may know yet, how the vote of tonight goes and what a candidate has answered to whom [NC3-319]. */
	public String scriviPerTutti() {
		com.google.gson.JsonObject all = GSON.toJsonTree(this).getAsJsonObject();
		all.getAsJsonObject("paesi").entrySet().forEach(e -> {
			com.google.gson.JsonObject p = e.getValue().getAsJsonObject();
			p.remove("notte");
			p.remove("notteDi");
			p.remove("notteAffluenza");
			for (String list : new String[] {"aspiranti", "eletti"}) {
				if (p.has(list) && p.get(list).isJsonArray()) {
					p.getAsJsonArray(list).forEach(k -> k.getAsJsonObject().remove("chiesti"));
				}
			}
			if (p.has("partecipato")) {
				p.getAsJsonObject("partecipato").remove("voti"); // the box is opened in the evening
			}
			for (String list : new String[] {"corse", "insediate"}) {
				if (p.has(list) && p.get(list).isJsonArray()) {
					p.getAsJsonArray(list).forEach(k -> riserva(k.getAsJsonObject()));
				}
			}
			if (p.has("giocatore") && p.get("giocatore").isJsonObject()) {
				riserva(p.getAsJsonObject("giocatore"));
			}
		});
		all.remove("fuori"); // who has voted, and what: nobody's business
		if (all.has("consorzio")) {
			all.getAsJsonObject("consorzio").remove("preferenze");
		}
		return GSON.toJson(all);
	}

	private static void riserva(com.google.gson.JsonObject corsa) {
		corsa.remove("offerta");
		corsa.remove("offerto");
		corsa.remove("chiesti"); // who has been asked, by name: nobody else's business, and long
	}

	/** Reads what {@link #scrivi} wrote; null when it cannot be read or is not of these comuni: then one begins again. */
	public static StatoProvincia leggi(String text) {
		try {
			StatoProvincia s = GSON.fromJson(text, StatoProvincia.class);
			if (s != null && s.paesi != null) { // a world begun before the players could stand
				s.paesi.values().forEach(p -> {
					p.esclusi = p.esclusi == null ? new LinkedHashMap<>() : p.esclusi;
					if (p.giocatore != null && p.giocatore.governo == null) {
						p.giocatore.governo = new it.trapanimafia.provincia.politica.Governo();
					}
					if (p.giocatore != null && p.giocatore.governo.posta == Long.MIN_VALUE) {
						p.giocatore.governo.posta = it.trapanimafia.provincia.politica.Governo.NIENTE;
					}
					p.seggi = p.seggi == null || p.seggi.length == 0 ? p.quote : p.seggi;
					p.corse = p.corse == null ? new ArrayList<>() : p.corse;
					p.insediate = p.insediate == null ? new ArrayList<>() : p.insediate;
					p.aspiranti = p.aspiranti == null ? new ArrayList<>() : p.aspiranti;
					p.eletti = p.eletti == null ? new ArrayList<>() : p.eletti;
					p.accessi = p.accessi == null ? new ArrayList<>() : p.accessi;
					p.comitati = p.comitati == null ? new ArrayList<>() : p.comitati;
					p.partecipato = p.partecipato == null ? new it.trapanimafia.provincia.politica.Partecipato() : p.partecipato;
				});
			}
			if (s == null || s.paesi == null || s.giorno == Long.MIN_VALUE) {
				return null;
			}
			if (!s.paesi.keySet().equals(new java.util.LinkedHashSet<>(Comuni.IDS))) { // a town more, or one less, than when it was written: the others stay as they are
				if (s.paesi.keySet().stream().noneMatch(Comuni.IDS::contains)) {
					return null;
				}
				Map<String, Paese> fresh = nuovo(s.giorno).paesi, all = new LinkedHashMap<>();
				for (String id : Comuni.IDS) {
					all.put(id, s.paesi.getOrDefault(id, fresh.get(id)));
				}
				s.paesi.clear();
				s.paesi.putAll(all);
			}
			s.chiusure.removeIf(c -> Tratte.of(c.tratta) == null);
			s.fondo.keySet().removeIf(id -> Tratte.of(id) == null);
			if (!s.demografia.paesi.keySet().equals(s.paesi.keySet())) { // a world begun before the towns had their people
				s.demografia.paesi.clear();
				Demografia.inizia(s);
			}
			return s;
		} catch (RuntimeException e) {
			it.trapanimafia.TrapaniMafiaMod.LOGGER.error("Lo stato della provincia non si legge", e);
			return null;
		}
	}
}
