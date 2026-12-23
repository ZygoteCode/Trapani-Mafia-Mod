package it.trapanimafia.provincia;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Comuni.Problema;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

/**
 * The public work of a town (phase 20 [PV-41]) and how clean its streets are [PV-33]. A square, a school roof, a sports ground: drawn, put out to tender, begun, stopped
 * for a reason that sounds good, begun again, tested, inaugurated with the ribbon; months longer than they had said. The bins are emptied by an invented firm that now
 * and then stops: the bags stay in the street until it goes round again. Pure.
 */
public final class Opere {
	public enum Fase {
		PROGETTO, GARA, LAVORI, FERMA, COLLAUDO, FINITA
	}

	/** What a town may build, what it is good for, and where: anywhere, by the sea, on a hill. */
	public enum Tipo {
		PIAZZA(Problema.SPOPOLAMENTO, 0), CAMPETTO(Problema.SPOPOLAMENTO, 0), SCUOLA(Problema.SPOPOLAMENTO, 0), DEPURATORE(Problema.ACQUA, 0), SERBATOIO(Problema.ACQUA, 0), LUNGOMARE(Problema.TURISMO, 1),
		PARCHEGGIO(Problema.TURISMO, 0), BELVEDERE(Problema.TURISMO, 2), BIBLIOTECA(Problema.SPOPOLAMENTO, 0), CIRCONVALLAZIONE(Problema.STRADE, 0), VASCA_ANTINCENDIO(Problema.INCENDI, 2);

		public final Problema giova;
		private final int dove;

		Tipo(Problema giova, int dove) {
			this.giova = giova;
			this.dove = dove;
		}

		boolean qui(Comuni.Profilo c) {
			return dove == 0 || dove == 1 && c.costa() || dove == 2 && c.quota() >= 180;
		}
	}

	/** The work of a town. Mutable, saved as it is. */
	public static final class Opera {
		public Tipo tipo = Tipo.PIAZZA;
		public Fase fase = Fase.FINITA;
		/** How far it is, 0 to 1000, and the day this phase ends (or the next one begins). */
		public double fatto;
		public long fino = Long.MIN_VALUE;
		/** Why it stands still, by number; how many times it has. */
		public int perche, fermate;
	}

	/** The reasons a site stops, and the ones the lorries of the rubbish do not come. */
	static final int PERCHE = 6, SCUSE = 4;

	private Opere() {
	}

	static void avanza(StatoProvincia s, long day) {
		for (Comuni.Profilo c : Comuni.all()) {
			SplittableRandom rng = Amministrazione.rng(c, 47_000 + day);
			opera(s, c, day, rng);
			decoro(s, c, day, rng);
		}
	}

	/** How often a site stops, in hundredths a day: with a player as mayor it depends on the envelope that won. */
	private static int intoppi(Comuni.Profilo c, StatoProvincia.Paese p) {
		var g = p.giocatore == null ? null : p.giocatore.governo;
		if (g == null || g.busta < 0) {
			return 5;
		}
		return g.qualita >= 5 ? 2 : g.qualita >= 3 ? 5 : 12;
	}

	private static void opera(StatoProvincia s, Comuni.Profilo c, long day, SplittableRandom rng) {
		StatoProvincia.Paese p = s.paesi.get(c.id());
		Opera o = p.opera;
		boolean builder = Elezioni.sindaco(c, p).stile() == Amministrazione.Stile.COSTRUTTORE;
		switch (o.fase) {
			case FINITA -> {
				if (o.fino == Long.MIN_VALUE) { // when the game begins the towns are not all at the same point
					o.fino = day + rng.nextInt(1, 40);
				} else if (day >= o.fino) {
					List<Tipo> fit = new ArrayList<>(List.of(Tipo.values()));
					Tipo before = o.tipo;
					fit.removeIf(t -> !t.qui(c) || t == before);
					o.tipo = fit.get(rng.nextInt(fit.size()));
					o.fase = Fase.PROGETTO;
					o.fatto = 0;
					o.fermate = 0;
					o.fino = day + rng.nextInt(8, 20);
				}
			}
			case PROGETTO -> {
				if (day >= o.fino) {
					o.fase = Fase.GARA;
					o.fino = day + rng.nextInt(7, 16);
					s.fatto(day, c.id(), "opera_gara", tipo(o));
				}
			}
			case GARA -> {
				if (day >= o.fino) {
					o.fase = Fase.LAVORI;
					s.fatto(day, c.id(), "opera_lavori", tipo(o));
				}
			}
			case LAVORI -> {
				if (CityCalendar.weekday(day) < 5) {
					o.fatto = Math.min(1000, o.fatto + 1000.0 / (builder ? 34 : 46) * (0.6 + rng.nextDouble() * 0.8));
				}
				if (o.fatto >= 1000) {
					o.fase = Fase.COLLAUDO;
					o.fino = day + 4 + Math.floorMod(5 - CityCalendar.weekday(day + 4), 7);
				} else if (o.fermate < 3 && o.fatto > 120 && rng.nextInt(100) < intoppi(c, p)) {
					o.fase = Fase.FERMA;
					o.fermate++;
					o.perche = rng.nextInt(PERCHE);
					o.fino = day + rng.nextInt(6, 22);
					s.fatto(day, c.id(), "opera_ferma", tipo(o), String.valueOf(o.perche));
				}
			}
			case FERMA -> {
				if (day >= o.fino) {
					o.fase = Fase.LAVORI;
				}
			}
			case COLLAUDO -> {
				if (day >= o.fino) {
					o.fase = Fase.FINITA;
					o.fino = day + rng.nextInt(18, 60);
					p.sposta(o.tipo.giova, 9);
					p.consenso = Math.min(92, p.consenso + 5);
					s.fatto(day, c.id(), "opera_inaugurata", tipo(o));
				}
			}
		}
	}

	private static String tipo(Opera o) {
		return o.tipo.name().toLowerCase(java.util.Locale.ROOT);
	}

	/** The bags in the street: when the firm stops they grow, when it goes round again they shrink. */
	private static void decoro(StatoProvincia s, Comuni.Profilo c, long day, SplittableRandom rng) {
		StatoProvincia.Paese p = s.paesi.get(c.id());
		if (p.rifiuti > 0) {
			p.rifiuti--;
			p.decoro = Math.max(4, p.decoro - 7);
			if (p.rifiuti == 0) {
				s.fatto(day, c.id(), "rifiuti_ripresi");
			}
		} else {
			p.decoro = Math.min(96, p.decoro + (74 - p.decoro) * 0.08 + rng.nextDouble(-1.2, 1.2));
			if (rng.nextInt(1000) < 11) {
				p.rifiuti = rng.nextInt(2, 7);
				s.fatto(day, c.id(), "rifiuti_fermi", String.valueOf(rng.nextInt(SCUSE)));
			}
		}
	}
}
