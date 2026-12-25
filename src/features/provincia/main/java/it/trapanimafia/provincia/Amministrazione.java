package it.trapanimafia.provincia;

import it.trapanimafia.core.NomiBloccati;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Comuni.Problema;
import it.trapanimafia.core.provincia.NomiVeri;
import it.trapanimafia.residents.gen.NameBank;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

/**
 * Who runs a comune (phase 20 [PV-10]): the mayor with a way of their own, the giunta with what each looks after, the council with its civic lists, majority and
 * opposition. All invented: the same comune at the same election always gives the same people, no name is the one of a real administrator or of a boss, no list
 * recalls a real party. Pure.
 */
public record Amministrazione(Comuni.Profilo comune, Persona sindaco, Stile stile, int listaSindaco, List<Lista> liste, List<Assessore> giunta, List<Consigliere> consiglio) {
	/** What a mayor is like: the problem they work on best and the one they leave behind. */
	public enum Stile {
		COSTRUTTORE(Problema.STRADE, Problema.INCENDI, 42, 64),
		MAESTRA(Problema.SPOPOLAMENTO, Problema.TURISMO, 61, 72),
		LAUREATO(Problema.TURISMO, Problema.STRADE, 27, 36),
		MEDICO(Problema.ACQUA, Problema.STRADE, 48, 68),
		COOPERATORE(Problema.INCENDI, Problema.TURISMO, 38, 63),
		MARINAIO(Problema.TURISMO, Problema.INCENDI, 40, 66),
		IMPIEGATO(Problema.ACQUA, Problema.SPOPOLAMENTO, 58, 70),
		GEOMETRA(Problema.STRADE, Problema.SPOPOLAMENTO, 36, 60);

		public final Problema forte, debole;
		final int from, to;

		Stile(Problema forte, Problema debole, int from, int to) {
			this.forte = forte;
			this.debole = debole;
			this.from = from;
			this.to = to;
		}
	}

	/** What a member of the giunta looks after. */
	public enum Delega {
		LAVORI_PUBBLICI, BILANCIO, ACQUA, STRADE, AMBIENTE, SCUOLA, TURISMO, SOCIALE, CAMPAGNA_E_MARE, PROTEZIONE_CIVILE
	}

	public record Persona(String nome, String cognome, boolean donna, int eta) {
		public String intero() {
			return cognome.isEmpty() ? nome : nome + " " + cognome;
		}
	}

	/** A civic list: a name that is nobody's, a colour for the seats. */
	public record Lista(String nome, int colore) {
	}

	public record Assessore(Persona persona, List<Delega> deleghe) {
	}

	/** A member of the council: the list, by its place among those of the comune, and whether they preside over the council. */
	public record Consigliere(Persona persona, int lista, boolean presidente) {
	}

	/** Names for the civic lists: things of the place, nothing that recalls a party. */
	static final List<String> NOMI_LISTE = List.of("La Meridiana", "Pietra Chiara", "Il Carrubo", "Vento di Casa", "Campanile Aperto", "La Lampara", "Strada Maestra", "Il Cortile", "Portone Aperto", "Luce Accesa",
			"Sale e Sole", "Il Pozzo", "L'Arancio", "Rosa dei Venti", "Il Baglio", "Acqua Chiara", "La Terrazza", "Filo d'Erba", "Il Faro", "Il Melograno", "La Ginestra", "Passo dopo Passo", "Finestre Aperte",
			"La Bussola", "Il Ponte", "Pane e Olio", "Domani Mattina", "La Chiazza");
	private static final int[] COLORI = {0xFF2F6FA8, 0xFFC7862B, 0xFF3F8A5A, 0xFF8A4FA0, 0xFFB5493F, 0xFF4C9AA0};

	static SplittableRandom rng(Comuni.Profilo c, long what) {
		return new SplittableRandom(Long.parseLong(c.istat()) * 0x9E3779B97F4A7C15L ^ what * 0xBF58476D1CE4E5B9L ^ 0x51DACL);
	}

	/** Whether a name is that of somebody who really is in politics there. */
	public static boolean vera(String name) {
		return NomiVeri.vero(name);
	}

	/** A person who is nobody: drawn again until the name is neither the one of a boss nor of a real administrator. */
	static Persona persona(SplittableRandom rng, int from, int to) {
		boolean woman = rng.nextInt(100) < 45;
		int age = rng.nextInt(from, to + 1);
		while (true) {
			Persona p = new Persona(NameBank.firstName(woman, age, rng), NameBank.surname(rng), woman, age);
			if (!NomiBloccati.contains(p.intero()) && !NomiVeri.vero(p.intero())) {
				return p;
			}
		}
	}

	/** How many civic lists run in a comune. */
	public static int quanteListe(Comuni.Profilo c) {
		return c.abitanti() <= 3_000 ? 2 : c.abitanti() <= 10_000 ? 3 : c.abitanti() <= 30_000 ? 4 : 5;
	}

	/** The civic lists of a comune, always the same. */
	public static List<Lista> liste(Comuni.Profilo c) {
		SplittableRandom rng = rng(c, 1);
		List<String> names = new ArrayList<>(NOMI_LISTE);
		List<Lista> out = new ArrayList<>();
		int hue = rng.nextInt(COLORI.length);
		for (int i = 0; i < quanteListe(c); i++) {
			out.add(new Lista(names.remove(rng.nextInt(names.size())), COLORI[(hue + i) % COLORI.length]));
		}
		return List.copyOf(out);
	}

	/** The lists that sit in the council now: those of the comune and, after them, the ones the players stood with at the last vote (phase 24). */
	public static List<Lista> liste(Comuni.Profilo c, StatoProvincia.Paese p) {
		List<Lista> out = new ArrayList<>(liste(c));
		p.insediate.forEach(k -> out.add(k.lista()));
		return List.copyOf(out);
	}

	/** The way of a mayor: a sailor only where there is a port to come from. */
	static Stile stile(Comuni.Profilo c, SplittableRandom rng) {
		while (true) {
			Stile s = Stile.values()[rng.nextInt(Stile.values().length)];
			if (s != Stile.MARINAIO || c.costa() && c.filiere().contains("pesce")) {
				return s;
			}
		}
	}

	/** Who runs a comune now, from what its last election left. */
	public static Amministrazione di(Comuni.Profilo c, StatoProvincia.Paese p) {
		List<Lista> lists = liste(c, p);
		Elezioni.Candidato mayor = Elezioni.sindaco(c, p);
		SplittableRandom rng = rng(c, 1_000 + p.mandato);
		// the giunta: three to seven, neither women nor men under four in ten where they are more than three
		int n = c.abitanti() <= 3_000 ? 3 : c.abitanti() <= 10_000 ? 4 : c.abitanti() <= 30_000 ? 5 : 7;
		List<Persona> people = new ArrayList<>();
		int least = n > 3 ? (int) Math.ceil(n * 0.4) : 1;
		while (people.size() < n) {
			Persona q = persona(rng, 29, 68);
			long same = people.stream().filter(o -> o.donna() == q.donna()).count();
			if (same < n - least && !q.intero().equals(mayor.persona().intero())) {
				people.add(q);
			}
		}
		List<List<Delega>> looks = new ArrayList<>();
		people.forEach(q -> looks.add(new ArrayList<>()));
		int k = rng.nextInt(n);
		for (Delega d : Delega.values()) {
			looks.get(k++ % n).add(d);
		}
		List<Assessore> giunta = new ArrayList<>();
		for (int i = 0; i < n; i++) {
			giunta.add(new Assessore(people.get(i), List.copyOf(looks.get(i))));
		}
		int[] seats = Elezioni.seggi(c.consiglieri(), mayor.lista(), p.seggi);
		List<Consigliere> council = new ArrayList<>();
		boolean chair = false;
		for (int l = 0; l < seats.length; l++) {
			for (int s = 0; s < seats[l]; s++) {
				boolean first = !chair && l == mayor.lista();
				chair |= first;
				int own = l - liste(c).size();
				Persona who = persona(rng, 21, 74);
				// who stood and lost sits in the council with the first seat of their list
				int from = seats[l] - 1 - s, list = l; // who was chosen by name sits at the end of the bench of their list (phase 24 [PE-9])
				Persona named = first ? null : p.eletti.stream().filter(q -> q.lista == list).skip(from).findFirst().map(it.trapanimafia.provincia.politica.Aspirante::persona).orElse(null);
				council.add(new Consigliere(named != null ? named : s == 0 && own >= 0 && own < p.insediate.size() && l != mayor.lista() && !p.insediate.get(own).decaduta ? p.insediate.get(own).persona() : who, l, first));
			}
		}
		return new Amministrazione(c, mayor.persona(), mayor.stile(), mayor.lista(), lists, List.copyOf(giunta), List.copyOf(council));
	}

	/** The seats of the list of the mayor. */
	public int maggioranza() {
		return (int) consiglio.stream().filter(q -> q.lista() == listaSindaco).count();
	}

	/** Who in the giunta looks after something. */
	public Assessore perDelega(Delega d) {
		return giunta.stream().filter(a -> a.deleghe().contains(d)).findFirst().orElseThrow();
	}

	/** What a way of being mayor adds to a problem, in points a cycle: good at one, bad at another. */
	public static double spinta(Stile stile, Problema p) {
		return p == stile.forte ? 6 : p == stile.debole ? -4 : 0;
	}
}
