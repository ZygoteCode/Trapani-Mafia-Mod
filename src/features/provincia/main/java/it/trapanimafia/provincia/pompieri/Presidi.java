package it.trapanimafia.provincia.pompieri;

import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.provincia.Piazze;
import it.trapanimafia.provincia.StatoProvincia;
import it.trapanimafia.provincia.politica.Governo;
import it.trapanimafia.world.gen.CityHash;

import java.util.ArrayList;
import java.util.List;

/**
 * The posts of the fire brigade in the towns that are far from a station (phase 26 [VF-32, VF-33]): one pumper, five people, from June to September by day, as the real one of Custonaci has been since the summer of 2024; or all the year
 * round, where a mayor has asked for it, the Corps has said yes and there was the money. {@code data/trapani_mafia/pompieri/presidi.json} has a free yard for each town; where a post would really be nobody knows. Pure.
 */
public final class Presidi {
	public enum Stato {
		NIENTE, STAGIONALE, PERMANENTE;

		public String id() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	/** What a town has, and what it has asked for: saved with the province. */
	public static final class Dati {
		public int stato;
		/** Since when it has it; when it has asked, long ago for never; for what; how many times it has been told to wait. */
		public long dal = Governo.NIENTE, chiesto = Governo.NIENTE;
		public int per, rinvii;
	}

	/** From how many minutes of road on a town may ask; how many calls there must be in a year where the post would go; how many days the answer takes; how many it takes to ask again. */
	public static final int LONTANO = 13, CHIAMATE = 12, RISPOSTA = 9, RIPROVA = 7;
	/** The months of the summer post. */
	static final int GIUGNO = 6, SETTEMBRE = 9;
	private static final String CUSTONACI = "custonaci";
	private static List<Sedi.Sede> all;

	private Presidi() {
	}

	/** The yards where a post may be, one for each town without a station. */
	public static synchronized List<Sedi.Sede> tutti() {
		if (all == null) {
			all = Sedi.leggi("presidi.json");
		}
		return all;
	}

	/** That of a town, or null. */
	public static Sedi.Sede di(String town) {
		return tutti().stream().filter(s -> s.comune().equals(town)).findFirst().orElse(null);
	}

	/** Whether a station is one of these. */
	public static boolean presidio(Sedi.Sede s) {
		return s.id().startsWith("presidio_");
	}

	/** What a town has: Custonaci the post of the summer from the beginning. */
	public static Stato stato(StatoProvincia s, String town) {
		Dati d = s == null || s.paesi.get(town) == null ? null : s.paesi.get(town).presidio;
		int now = d == null ? 0 : d.stato;
		return Stato.values()[Math.clamp(town.equals(CUSTONACI) ? Math.max(1, now) : now, 0, 2)];
	}

	public static boolean estate(long day) {
		int m = Tempo.mese(day);
		return m >= GIUGNO && m <= SETTEMBRE;
	}

	/** Those on duty on a day. */
	public static List<Sedi.Sede> attivi(StatoProvincia s, long day) {
		List<Sedi.Sede> out = new ArrayList<>();
		for (Sedi.Sede p : tutti()) {
			Stato now = stato(s, p.comune());
			if (now == Stato.PERMANENTE || now == Stato.STAGIONALE && estate(day)) {
				out.add(p);
			}
		}
		return out;
	}

	/** After how many minutes the nearest station is in the square of a town, with those posts besides the nine. */
	public static int minuti(Comuni.Profilo c, List<Sedi.Sede> posts) {
		int[] at = Piazze.centro(c.id());
		return Sedi.minuti(Sedi.vicina(Sedi.con(posts), at[0], at[1]).km(at[0], at[1]));
	}

	/** Which one comes. */
	public static Sedi.Sede viene(Comuni.Profilo c, List<Sedi.Sede> posts) {
		int[] at = Piazze.centro(c.id());
		return Sedi.vicina(Sedi.con(posts), at[0], at[1]);
	}

	/** The towns a post would go to: those it is nearer to than any station. */
	static List<Comuni.Profilo> servirebbe(Sedi.Sede post) {
		List<Comuni.Profilo> out = new ArrayList<>();
		for (Comuni.Profilo c : Comuni.all()) {
			if (viene(c, List.of(post)) == post) {
				out.add(c);
			}
		}
		return out;
	}

	/** How many calls there have been in the last year where a post would go. */
	public static int chiamate(String town, long day) {
		Sedi.Sede post = di(town);
		int n = 0;
		for (Comuni.Profilo c : post == null ? List.<Comuni.Profilo>of() : servirebbe(post)) {
			for (long d = Math.max(0, day - 28); d < day; d++) {
				n += Uscite.del(d, c).size();
			}
		}
		return n;
	}

	/** What a town asks for next, or null when it has all there is. */
	public static Stato chiede(StatoProvincia s, String town) {
		return switch (stato(s, town)) {
			case NIENTE -> Stato.STAGIONALE;
			case STAGIONALE -> Stato.PERMANENTE;
			case PERMANENTE -> null;
		};
	}

	/** What it costs the town: the yard, the container, the electricity; in thousands. */
	public static int costo(Stato what) {
		return what == Stato.PERMANENTE ? 45 : 20;
	}

	/** Why a town cannot ask now, as the end of a key; null when it can. */
	public static String perche(StatoProvincia s, String town, int money, long day) {
		Stato next = chiede(s, town);
		Dati d = s.paesi.get(town).presidio;
		if (di(town) == null) {
			return "sede";
		}
		if (next == null) {
			return "tutto";
		}
		if (d.chiesto > Governo.NIENTE && day - d.chiesto < RISPOSTA) {
			return "chiesto";
		}
		if (d.chiesto > Governo.NIENTE && day - d.chiesto < RISPOSTA + RIPROVA) {
			return "presto";
		}
		if (minuti(Comuni.of(town), List.of()) < LONTANO) {
			return "vicina";
		}
		return money < costo(next) ? "cassa" : null;
	}

	/** The town asks: the money is put aside, and given back if the answer is no. */
	public static void domanda(StatoProvincia s, String town, long day) {
		Dati d = s.paesi.get(town).presidio;
		d.chiesto = day;
		d.per = chiede(s, town).ordinal();
	}

	/** Whether the Corps says yes: there must be enough calls; and the first time, one in four, they answer that there are no people and one talks of it again. */
	static boolean accolta(StatoProvincia s, String town, long day) {
		Dati d = s.paesi.get(town).presidio;
		boolean people = d.rinvii > 0 || Math.floorMod(CityHash.mix(town.hashCode() * 31L + d.chiesto), 4L) != 0;
		return chiamate(town, day) >= CHIAMATE && people;
	}

	/** A day more: the answers. */
	public static void avanza(StatoProvincia s, long day) {
		for (Comuni.Profilo c : Comuni.all()) {
			StatoProvincia.Paese p = s.paesi.get(c.id());
			Dati d = p.presidio;
			if (d.chiesto <= Governo.NIENTE || day - d.chiesto != RISPOSTA) {
				continue;
			}
			Stato what = Stato.values()[d.per];
			boolean yes = accolta(s, c.id(), day);
			if (yes) {
				d.stato = d.per;
				d.dal = day;
				d.rinvii = 0;
			} else {
				d.rinvii++;
				if (p.giocatore != null && p.giocatore.governo != null) {
					p.giocatore.governo.cassa += costo(what);
				}
			}
			s.nota(day, c.id(), yes ? "presidio_si" : "presidio_no", what.id());
			if (p.giocatore != null && p.giocatore.governo != null) {
				p.giocatore.governo.atto(day, yes ? "presidio_si" : "presidio_no", what.id());
			}
			if (yes) {
				p.consenso = Math.clamp(p.consenso + 4, 5, 95);
			}
		}
	}

	/** On which day, if any of the last ones, a post was opened: the day of the ribbon. */
	public static boolean inaugura(StatoProvincia s, String town, long day) {
		Dati d = s.paesi.get(town).presidio;
		return d.dal == day && d.stato > 0;
	}
}
