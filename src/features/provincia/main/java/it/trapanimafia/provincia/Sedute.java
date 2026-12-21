package it.trapanimafia.provincia;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Comuni.Problema;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.SplittableRandom;

/**
 * The council of a comune in session (phase 20 [PV-32]): one Thursday in four (Friday when that is a feast), from half past six in the evening, with what weighs on the town first and, always,
 * something nobody had asked for. Without half of the councillors it does not begin. The majority mostly votes together, the opposition by turns; what passes helps the
 * problem it is about. The streaming on the phone follows it as it goes. Pure.
 */
public final class Sedute {
	/** The day of the week, when it begins, how long each point takes, in hours. */
	public static final int GIORNO = 3;
	public static final double INIZIO = 18.5, PUNTO = 0.35;
	/** The points nobody had asked for, by number. */
	static final int CURIOSITA = 10;
	/** The things said in the room, by number, for each side. */
	static final int VOCI = 8;

	/**
	 * A point of the order of the day.
	 *
	 * @param tipo  a problem («acqua»), «bilancio», or «curiosita.n»
	 * @param pro   who speaks for it, and {@code contro} against, by their place in the council; the words by number
	 */
	public record Punto(String tipo, int si, int no, int astenuti, int pro, int contro, int vocePro, int voceContro) {
		public boolean passa() {
			return si > no;
		}
	}

	/** A session: the day, how many came, the points; none when there were too few. */
	public record Seduta(long giorno, int presenti, List<Punto> punti) {
		public boolean valida() {
			return !punti.isEmpty();
		}
	}

	private Sedute() {
	}

	/** The days of its week a council may sit on, the first that is neither solemn nor the feast of the patron: Thursday, or the nearest. */
	private static final int[] GIORNI = {GIORNO, 4, 5, 2, 1, 0};

	/** Whether the council of a comune sits on a day: once every four weeks, always on a day of the same week. */
	public static boolean oggi(Comuni.Profilo c, long day) {
		long week = Math.floorDiv(day, 7L);
		if (Math.floorMod(week, 4L) != Comuni.IDS.indexOf(c.id()) % 4) {
			return false;
		}
		for (int d : GIORNI) {
			long at = week * 7 + d;
			if (!CityCalendar.solemn(at) && CityCalendar.cycleDay(at) != c.patrono().ciclo()) {
				return day == at;
			}
		}
		return false;
	}

	/** The next day it sits, from a day on. */
	public static long prossima(Comuni.Profilo c, long day) {
		while (!oggi(c, day)) {
			day++;
		}
		return day;
	}

	/** How many points of a session of today have been voted at an hour. */
	public static int votati(Seduta q, double hour) {
		return Math.clamp((int) Math.floor((hour - INIZIO) / PUNTO), 0, q.punti().size());
	}

	static void avanza(StatoProvincia s, long day) {
		for (Comuni.Profilo c : Comuni.all()) {
			if (!oggi(c, day)) {
				continue;
			}
			StatoProvincia.Paese p = s.paesi.get(c.id());
			Seduta q = seduta(s, c, day);
			p.seduta = q;
			if (!q.valida()) {
				s.fatto(day, c.id(), "seduta_deserta", String.valueOf(q.presenti()), String.valueOf(c.consiglieri()));
				continue;
			}
			for (Punto t : q.punti()) {
				if (t.passa()) {
					for (Problema b : Problema.values()) {
						if (b.name().equalsIgnoreCase(t.tipo())) {
							p.sposta(b, 2.5);
						}
					}
				}
			}
			Punto last = q.punti().getLast();
			s.fatto(day, c.id(), last.passa() ? "seduta_si" : "seduta_no", last.tipo().substring(last.tipo().indexOf('.') + 1), String.valueOf(last.si()), String.valueOf(last.no()));
		}
	}

	/** The session of a comune on a day it sits. */
	static Seduta seduta(StatoProvincia s, Comuni.Profilo c, long day) {
		SplittableRandom rng = Amministrazione.rng(c, 31_000 + day);
		StatoProvincia.Paese p = s.paesi.get(c.id());
		Amministrazione a = Amministrazione.di(c, p);
		int seats = c.consiglieri(), most = a.maggioranza();
		// who comes: the majority nearly all, the opposition when it feels like it; the less they are loved the fewer come
		List<Integer> here = new ArrayList<>();
		for (int k = 0; k < seats; k++) {
			boolean majority = a.consiglio().get(k).lista() == a.listaSindaco();
			if (a.consiglio().get(k).presidente() || rng.nextInt(100) < (majority ? 62 + p.consenso * 0.42 : 74)) {
				here.add(k);
			}
		}
		if (here.size() * 2 < seats || rng.nextInt(100) < 6) {
			return new Seduta(day, Math.min(here.size(), (seats - 1) / 2), List.of());
		}
		List<String> order = new ArrayList<>();
		List.of(Problema.values()).stream().sorted(Comparator.comparingDouble(p::indice)).limit(2).forEach(q -> order.add(q.name().toLowerCase(java.util.Locale.ROOT)));
		if (rng.nextInt(3) == 0) {
			order.add("bilancio");
		}
		order.add("curiosita." + rng.nextInt(CURIOSITA));
		List<Integer> with = here.stream().filter(k -> a.consiglio().get(k).lista() == a.listaSindaco()).toList(), against = here.stream().filter(k -> a.consiglio().get(k).lista() != a.listaSindaco()).toList();
		List<Punto> out = new ArrayList<>();
		for (String what : order) {
			boolean odd = what.startsWith("curiosita");
			int yes = 0, no = 0, none = 0;
			for (int k : here) {
				boolean majority = a.consiglio().get(k).lista() == a.listaSindaco();
				int roll = rng.nextInt(100), for_ = odd ? 50 : majority ? 90 : what.equals("bilancio") ? 12 : 42;
				if (roll < for_) {
					yes++;
				} else if (roll < for_ + (100 - for_) * 2 / 3) {
					no++;
				} else {
					none++;
				}
			}
			out.add(new Punto(what, yes, no, none, with.isEmpty() ? here.getFirst() : with.get(rng.nextInt(with.size())), against.isEmpty() ? here.getLast() : against.get(rng.nextInt(against.size())), rng.nextInt(VOCI), rng.nextInt(VOCI)));
		}
		return new Seduta(day, here.size(), List.copyOf(out));
	}
}
