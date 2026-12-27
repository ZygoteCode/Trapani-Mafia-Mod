package it.trapanimafia.quotidiano.sportelli;

import it.trapanimafia.world.gen.CityHash;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * The queue of an office on one day (phase 32 [AD-8]): who comes, at what time, with how much to do; the windows, that call the next number as soon as they are free; the clerk who goes for a coffee and leaves a card on the glass. The
 * same day at the same office is always the same, but for the players in it. No number is ever skipped, unless who has it is not there when it is called. The clock is that of the town, in hours. Pure.
 */
public final class Fila {
	/** Who has not come when called is waited for so long; so long, at most, one stays at a window. Minutes. */
	static final double PAZIENZA = 7, MASSIMO = 16;
	private static final double PASSO = 1 / 60.0;

	/** Somebody with a number: {@code chi} is which of those who come today, or below nought a player. */
	public static final class Posto {
		public final int numero, chi;
		public final double da;
		double minuti;
		/** At which window, since when, until when; -1 while they wait. */
		int sportello = -1;
		double chiamato = -1, fino = -1;
		/** A player has turned up at the window they were called to. */
		boolean presente;

		Posto(int numero, int chi, double da, double minuti) {
			this.numero = numero;
			this.chi = chi;
			this.da = da;
			this.minuti = minuti;
		}

		public boolean giocatore() {
			return chi < 0;
		}

		public int sportello() {
			return sportello;
		}

		public double chiamato() {
			return chiamato;
		}
	}

	/**
	 * How an office works.
	 *
	 * @param sportelli the windows
	 * @param minuti    the shortest and the longest thing to do
	 * @param perOra    how many come in an hour
	 * @param caffe     when the first window goes for a coffee, and for how many minutes
	 */
	public record Regola(int sportelli, double[] minuti, double perOra, double[] caffe) {
	}

	private final long seme;
	private final double[] ore;
	private final Regola regola;
	private final Deque<Posto> attesa = new ArrayDeque<>();
	private final Posto[] occupati;
	private final boolean[] chiusi;
	private final List<double[]> arrivi = new ArrayList<>();
	private double adesso = -1;
	private int prossimo, ultimo, chiamato;

	/** @param ore from-to pairs, as {@code Orari} has them; {@code folla} how many more than usual come today */
	public Fila(long seme, double[] ore, Regola regola, double folla) {
		this.seme = seme;
		this.ore = ore;
		this.regola = regola;
		occupati = new Posto[regola.sportelli];
		chiusi = new boolean[regola.sportelli];
		for (int k = 0; k + 1 < ore.length; k += 2) {
			double from = ore[k], to = ore[k + 1], every = 1 / Math.max(0.1, regola.perOra * folla);
			// some are already before the door when it opens
			int early = (int) Math.min(6, Math.round(regola.perOra * folla / 5));
			for (int n = 0; n < early; n++) {
				arrivi.add(new double[] {from, durata(k * 97 + n)});
			}
			double at = from;
			for (int n = 0; ; n++) {
				double rush = at < from + 1.6 ? 0.75 : at > to - 1.4 ? 1.7 : 1;
				at += every * rush * (0.45 + 1.1 * caso(k * 1_009 + n));
				if (at >= to - ULTIMI) {
					break;
				}
				arrivi.add(new double[] {at, durata(k * 5_003 + n)});
			}
		}
	}

	/** So long before closing the machine gives no more numbers, in hours. */
	static final double ULTIMI = 0.5;

	private double caso(int salt) {
		return Math.floorMod(CityHash.mix(seme * 0x9E3779B97F4A7C15L + salt * 7_919L), 10_000L) / 10_000.0;
	}

	private double durata(int salt) {
		return regola.minuti[0] + (regola.minuti[1] - regola.minuti[0]) * caso(salt + 60_013);
	}

	/** Whether the door is open. */
	public boolean aperto(double hour) {
		return fino(hour) > 0;
	}

	/** At what hour what is open now closes; below nought when it is shut. */
	private double fino(double hour) {
		for (int k = 0; k + 1 < ore.length; k += 2) {
			if (hour >= ore[k] && hour < ore[k + 1]) {
				return ore[k + 1];
			}
		}
		return -1;
	}

	/** Whether the machine still gives numbers. */
	public boolean distribuisce(double hour) {
		double to = fino(hour);
		return to > 0 && hour < to - ULTIMI;
	}

	/** Whether a window has its card out: gone for a coffee. */
	public boolean caffe(int window, double hour) {
		return window == 0 && regola.sportelli > 1 && hour >= regola.caffe[0] && hour < regola.caffe[0] + regola.caffe[1] / 60;
	}

	/** Goes on to an hour of the same day: who comes, who has finished, who is called. */
	public void avanza(double hour) {
		if (adesso < 0) {
			adesso = ore.length == 0 ? hour : Math.min(hour, ore[0]);
		}
		while (adesso + PASSO <= hour) {
			adesso += PASSO;
			passo(adesso);
		}
	}

	private void passo(double t) {
		while (prossimo < arrivi.size() && arrivi.get(prossimo)[0] <= t) {
			attesa.addLast(new Posto(++ultimo, prossimo, arrivi.get(prossimo)[0], arrivi.get(prossimo)[1]));
			prossimo++;
		}
		for (int k = 0; k < occupati.length; k++) {
			Posto p = occupati[k];
			if (p != null && t >= p.fino) {
				occupati[k] = null;
				p = null;
			}
			// whoever is inside when it shuts is looked after all the same
			if (p == null && !chiusi[k] && !caffe(k, t) && !attesa.isEmpty() && (aperto(t) || t < dopo(t))) {
				Posto next = attesa.pollFirst();
				next.sportello = k;
				next.chiamato = t;
				next.fino = t + (next.giocatore() ? PAZIENZA : next.minuti) / 60;
				occupati[k] = next;
				chiamato = next.numero;
			}
		}
	}

	/** Until when those who were inside at the last closing are looked after. */
	private double dopo(double t) {
		double last = -1;
		for (int k = 0; k + 1 < ore.length; k += 2) {
			if (ore[k + 1] <= t) {
				last = ore[k + 1];
			}
		}
		return last < 0 ? -1 : last + 1.2;
	}

	/** A window that calls nobody any more today: somebody else has sat down behind it. */
	public void chiude(int window) {
		if (window >= 0 && window < chiusi.length) {
			chiusi[window] = true;
		}
	}

	// ------------------------------------------------------------------ the players

	/** A player takes a number; null when there are none left, or the office is shut, or they have one. */
	public Posto prende(int chi, double hour) {
		avanza(hour);
		if (chi >= 0 || !distribuisce(hour) || di(chi) != null) {
			return null;
		}
		Posto p = new Posto(++ultimo, chi, hour, 0);
		attesa.addLast(p);
		return p;
	}

	/** The number somebody has, waiting or at a window; null when they have none. */
	public Posto di(int chi) {
		for (Posto p : attesa) {
			if (p.chi == chi) {
				return p;
			}
		}
		for (Posto p : occupati) {
			if (p != null && p.chi == chi) {
				return p;
			}
		}
		return null;
	}

	/** A player who has been called has come to the window: it is theirs for a while. */
	public boolean presenta(int chi) {
		Posto p = di(chi);
		if (p == null || p.sportello < 0) {
			return false;
		}
		if (!p.presente) {
			p.presente = true;
			p.fino = Math.max(p.fino, adesso + MASSIMO / 60);
		}
		return true;
	}

	/** Somebody has finished, or goes away: with them goes the number. */
	public void lascia(int chi) {
		attesa.removeIf(p -> p.chi == chi);
		for (int k = 0; k < occupati.length; k++) {
			if (occupati[k] != null && occupati[k].chi == chi) {
				occupati[k] = null;
			}
		}
	}

	/** Lets the last who has come go before somebody: «only a question». The question lasts longer than thirty numbers. @return who has gone before, or null when there is nobody behind */
	public Posto faPassare(int chi) {
		Posto mine = di(chi), last = null;
		for (Posto p : attesa) {
			last = !p.giocatore() && mine != null && p.numero > mine.numero ? p : last;
		}
		if (last == null || mine.sportello >= 0) {
			return null;
		}
		attesa.remove(last);
		last.minuti = regola.minuti[1] * 1.5;
		attesa.addFirst(last);
		return last;
	}

	/** Two who wait change places: a player gives theirs to who has come later. */
	public boolean scambia(int chi, int with) {
		Posto a = di(chi), b = di(with);
		if (a == null || b == null || a.sportello >= 0 || b.sportello >= 0) {
			return false;
		}
		List<Posto> all = new ArrayList<>(attesa);
		int i = all.indexOf(a), j = all.indexOf(b);
		Posto mine = new Posto(b.numero, a.chi, a.da, a.minuti), theirs = new Posto(a.numero, b.chi, b.da, b.minuti);
		all.set(i, theirs);
		all.set(j, mine);
		attesa.clear();
		attesa.addAll(all);
		return true;
	}

	/** One tries to go in without waiting: before everybody, for a word. */
	public void davanti(int chi) {
		Posto mine = di(chi);
		if (mine != null && mine.sportello < 0) {
			attesa.remove(mine);
			attesa.addFirst(mine);
		}
	}

	/** One goes to the end, with a new number. */
	public Posto inFondo(int chi) {
		lascia(chi);
		Posto p = new Posto(++ultimo, chi, adesso, 0);
		attesa.addLast(p);
		return p;
	}

	// ------------------------------------------------------------------ what one sees

	/** How many are before somebody; -1 when they do not wait. */
	public int davantiA(int chi) {
		int n = 0;
		for (Posto p : attesa) {
			if (p.chi == chi) {
				return n;
			}
			n++;
		}
		return -1;
	}

	/** About how many minutes somebody still has to wait. */
	public int minuti(int chi) {
		double all = 0;
		for (Posto p : attesa) {
			if (p.chi == chi) {
				break;
			}
			all += p.giocatore() ? 5 : p.minuti;
		}
		int open = 0;
		for (int k = 0; k < occupati.length; k++) {
			open += chiusi[k] || caffe(k, adesso) ? 0 : 1;
			all += occupati[k] == null ? 0 : Math.max(0, occupati[k].fino - adesso) * 60;
		}
		return (int) Math.ceil(all / Math.max(1, open));
	}

	/** Who waits, the next one first. */
	public List<Posto> attesa() {
		return List.copyOf(attesa);
	}

	/** Who is at a window, or null. */
	public Posto allo(int window) {
		return occupati[window];
	}

	public int sportelli() {
		return occupati.length;
	}

	/** The last number called, the last one given. */
	public int chiamato() {
		return chiamato;
	}

	public int ultimo() {
		return ultimo;
	}

	/** How many come today, players apart. */
	int arrivi() {
		return arrivi.size();
	}

	/** What somebody has come for: always the same thing. */
	public int pratica(int chi, int many) {
		return (int) Math.floorMod(CityHash.mix(seme ^ chi * 31L + 17), (long) many);
	}
}
