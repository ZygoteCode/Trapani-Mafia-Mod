package it.trapanimafia.provincia;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Comuni.Problema;
import it.trapanimafia.world.gen.CityHash;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;
import java.util.TreeMap;

/**
 * The houses for one euro (phase 20 [PV-17]): where too many windows are shut the comune gives away some of its oldest houses for a symbolic price, to whoever leaves a deposit, brings
 * a project within a year and finishes the works within three (a year is a cycle of the calendar); who does not, gives it back. Salemi and Calatafimi Segesta really did it. New
 * people take them, and so may a player; each house finished is a shut window less, some more children at school, a reason to stay. Prices and times are the game's own. Pure.
 */
public final class Rinascita {
	/** How far a house is: to be taken, the project, the rubble carried away, the roof, the pipes and the wires, the plaster and the windows, lived in. */
	public enum Fase {
		LIBERA(0, 0), PROGETTO(3, 9_000), SGOMBERO(1, 7_000), TETTO(3, 29_000), IMPIANTI(2, 19_000), FINITURE(2, 15_000), FINITA(0, 0);

		/** How many days it takes once it is paid for, and how much, in cents, for a house of a hundred and ten square metres. */
		public final int giorni, centesimi;

		Fase(int giorni, int centesimi) {
			this.giorni = giorni;
			this.centesimi = centesimi;
		}

		public Fase poi() {
			return values()[ordinal() + 1];
		}

		/** Whether there is a scaffolding before the house, and whether the work is under way on it. */
		public boolean cantiere() {
			return this == TETTO || this == IMPIANTI || this == FINITURE;
		}
	}

	/** One of the houses. Mutable, saved as it is. */
	public static final class Casa {
		/** Which of the old houses of the town it is (CaseAntiche). */
		public int quale;
		public Fase fase = Fase.LIBERA;
		/** Who has it: the player, or {@link #NUOVI} for who comes from elsewhere; and their name, or which of those stories. */
		public String chi = "", nome = "";
		/** Since when it is so far; until when what has been paid for goes on, or null while it waits for somebody to pay. */
		public long dal;
		public Long fino;
		/** Within when it must be finished, or null while nobody has it. */
		public Long scadenza;
		/** The colour of the plaster, among those the town allows, and how many buckets of rubble have been carried out by hand. */
		public int colore = -1, carriole;
		/** Whether the neighbours have been to dinner, and of which stage who has it has been told last. */
		public boolean cena;
		public int detto;
		/** Whether the deed has been signed before the notary: until then the house is only promised, and no work can be ordered ([CI-45]). */
		public boolean atto;

		public boolean nuovi() {
			return chi.equals(NUOVI);
		}

		public boolean di(String who) {
			return chi.equals(who);
		}
	}

	/** Mutable, saved as it is. */
	public static final class Dati {
		/** The houses still to be taken, those being mended, those of the players. */
		public TreeMap<String, List<Casa>> paesi = new TreeMap<>();
		/** How many of the old houses of a comune have been put out so far: those that are not in the list any more have new people in them. */
		public TreeMap<String, Integer> uscite = new TreeMap<>();
		/** The day of the last call of a comune. */
		public TreeMap<String, Long> bandi = new TreeMap<>();

		/** How many houses of a comune somebody lives in again. */
		public int finite(String comune) {
			int n = uscite.getOrDefault(comune, 0);
			for (Casa c : paesi.getOrDefault(comune, List.of())) {
				n -= c.fase == Fase.FINITA ? 0 : 1;
			}
			return n;
		}
	}

	public static final String NUOVI = "nuovi";
	/** Who comes to live in them: how many people, by story (texts {@code trapani_mafia.rinascita.chi.<k>}). */
	static final int[] CHI = {2, 4, 1, 2, 2, 3, 1, 5, 2, 3};
	/** What it costs to take one, in cents, and the deposit, that comes back at the end. */
	public static final int PREZZO = 100, CAUZIONE = 50_000;
	/** What the notary and the taxes on the deed cost, in cents: whoever buys pays them, as in the real calls; the figure is the game's. */
	public static final int ATTO = 30_000;
	/** Within how many days the project, and within how many the end of the works. */
	public static final int PROGETTO_ENTRO = CityCalendar.CYCLE, LAVORI_ENTRO = 3 * CityCalendar.CYCLE;
	/** How many heaps of rubble there are at most in a house. */
	public static final int CARRIOLE = 10;
	/** How many old houses of a town are looked for on the map, and how many a call puts out. */
	public static final int VECCHIE = 12, BANDO = 4;
	/** The colours of the plaster a town allows. */
	public static final int COLORI = 6;

	private Rinascita() {
	}

	/** One of the houses put out by a comune, by its number; null for one that has new people in it already, or that has not been put out. */
	public static Casa casa(StatoProvincia s, String comune, int quale) {
		for (Casa h : s.rinascita.paesi.getOrDefault(comune, List.of())) {
			if (h.quale == quale) {
				return h;
			}
		}
		return null;
	}

	/** How far one of the old houses of a comune is, by its number; null when the comune has not put it out yet. */
	public static Fase fase(StatoProvincia s, String comune, int quale) {
		Casa h = casa(s, comune, quale);
		return h != null ? h.fase : quale < s.rinascita.uscite.getOrDefault(comune, 0) ? Fase.FINITA : null;
	}

	/** The towns that do it: those that lose the most people and have an old centre to save; not the three of the Belice that were built again from nothing after 1968. */
	public static boolean adatto(Comuni.Profilo c) {
		return c.problema(Problema.SPOPOLAMENTO) >= 2 && !NUOVI_PAESI.contains(c.id());
	}

	private static final List<String> NUOVI_PAESI = List.of("gibellina", "poggioreale", "salaparuta");

	/** What a stage of the works costs, by the size of the house. */
	public static long costo(Fase f, int squareMetres) {
		return Math.round(f.centesimi * Math.clamp(squareMetres / 110.0, 0.6, 1.5) / 100.0) * 100;
	}

	static void avanza(StatoProvincia s, long day) {
		for (Comuni.Profilo c : Comuni.all()) {
			if (!adatto(c)) {
				continue;
			}
			SplittableRandom rng = new SplittableRandom(CityHash.mix(day * 0xBF58476D1CE4E5B9L ^ c.id().hashCode() * 0x1E0L));
			List<Casa> all = s.rinascita.paesi.computeIfAbsent(c.id(), k -> new ArrayList<>());
			bando(s, c, all, rng, day);
			for (Casa h : List.copyOf(all)) {
				if (h.fase == Fase.LIBERA) {
					// who comes from elsewhere: more of them where somebody has already come
					if (rng.nextInt(1000) < 7 + 2 * s.rinascita.finite(c.id())) {
						int who = rng.nextInt(CHI.length);
						prende(h, NUOVI, String.valueOf(who), day);
						s.fatto(day, c.id(), "euro_presa", String.valueOf(who));
					}
					continue;
				}
				if (h.fase == Fase.FINITA) {
					continue;
				}
				if (h.fino != null && day >= h.fino) {
					passa(s, c, h, day);
					if (h.fase == Fase.FINITA && h.nuovi()) {
						all.remove(h); // from now on it is a house like the others
					}
				} else if (h.nuovi() && h.fino == null && rng.nextInt(100) < 45) {
					h.fino = day + h.fase.giorni; // they pay as they can
				}
				if (!h.nuovi() && scaduta(h, day)) {
					s.fatto(day, c.id(), "euro_persa");
					libera(h, day);
				}
			}
		}
	}

	/** A call: when the town is losing people and there is no house left of the last one. */
	private static void bando(StatoProvincia s, Comuni.Profilo c, List<Casa> all, SplittableRandom rng, long day) {
		boolean left = all.stream().anyMatch(h -> h.fase == Fase.LIBERA);
		int out = s.rinascita.uscite.getOrDefault(c.id(), 0);
		if (left || out + BANDO > VECCHIE || day - s.rinascita.bandi.getOrDefault(c.id(), Long.MIN_VALUE / 2) < CityCalendar.CYCLE || s.paesi.get(c.id()).indice(Problema.SPOPOLAMENTO) > 62 || rng.nextInt(100) >= 9) {
			return;
		}
		for (int k = 0; k < BANDO; k++) {
			Casa h = new Casa();
			h.quale = out + k;
			h.dal = day;
			all.add(h);
		}
		s.rinascita.uscite.put(c.id(), out + BANDO);
		s.rinascita.bandi.put(c.id(), day);
		s.fatto(day, c.id(), "euro_bando", String.valueOf(BANDO));
	}

	/** Somebody takes a house. */
	static void prende(Casa h, String who, String name, long day) {
		h.chi = who;
		h.nome = name;
		h.fase = Fase.PROGETTO;
		h.dal = day;
		h.fino = null;
		h.scadenza = day + LAVORI_ENTRO;
		h.carriole = 0;
		h.colore = -1;
		h.cena = false;
		h.atto = false;
		h.detto = Fase.PROGETTO.ordinal();
	}

	/** Whether the deed is still to be signed: only then nothing can be ordered; who comes from elsewhere sees to it alone. */
	public static boolean mancaAtto(Casa h) {
		return h.fase == Fase.PROGETTO && !h.atto && h.fino == null && !h.nuovi();
	}

	private static void libera(Casa h, long day) {
		h.chi = "";
		h.nome = "";
		h.fase = Fase.LIBERA;
		h.dal = day;
		h.fino = null;
		h.scadenza = null;
	}

	/** Whether the comune takes a house back: no project within the year, or the works not finished within three. */
	static boolean scaduta(Casa h, long day) {
		return h.fase != Fase.LIBERA && h.fase != Fase.FINITA && (day > h.scadenza || h.fase == Fase.PROGETTO && h.fino == null && day > h.dal + PROGETTO_ENTRO);
	}

	/** What was being done is done: the next thing waits, or the house is finished. */
	static void passa(StatoProvincia s, Comuni.Profilo c, Casa h, long day) {
		h.fase = h.fase.poi();
		h.dal = day;
		h.fino = null;
		if (h.fase != Fase.FINITA) {
			return;
		}
		Demografia.Vita v = Demografia.di(s, c.id());
		int people = h.nuovi() ? CHI[Integer.parseInt(h.nome)] : 1;
		v.abitanti += people;
		v.arrivati += people;
		s.paesi.get(c.id()).sposta(Problema.SPOPOLAMENTO, 2.5);
		if (h.nuovi()) {
			s.fatto(day, c.id(), "euro_finita", h.nome);
		}
	}

	/** Pays for what comes next. @return false when it is already going on, or there is nothing to do */
	static boolean paga(Casa h, long day) {
		if (h.fase == Fase.LIBERA || h.fase == Fase.FINITA || h.fino != null) {
			return false;
		}
		h.fino = day + h.fase.giorni;
		return true;
	}

	/** Some buckets of rubble end up in the skip; the last ones when nothing is left in the house. @return whether the house is clear */
	static boolean scarica(StatoProvincia s, Comuni.Profilo c, Casa h, int buckets, boolean last, long day) {
		if (h.fase != Fase.SGOMBERO || h.fino != null) {
			return false;
		}
		h.carriole += buckets;
		if (last) {
			passa(s, c, h, day);
			return true;
		}
		return false;
	}

	/** Gives a house back to the town, before it is finished. */
	static void rinuncia(Casa h, long day) {
		libera(h, day);
	}

	/** The house somebody is mending, or null: one at a time. */
	public static Casa inCorso(StatoProvincia s, String who) {
		for (List<Casa> all : s.rinascita.paesi.values()) {
			for (Casa h : all) {
				if (h.di(who) && h.fase != Fase.FINITA) {
					return h;
				}
			}
		}
		return null;
	}
}
