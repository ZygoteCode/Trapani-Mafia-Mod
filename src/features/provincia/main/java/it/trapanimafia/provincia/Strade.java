package it.trapanimafia.provincia;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Mappa;
import it.trapanimafia.core.provincia.Tempo;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SplittableRandom;

/**
 * The bulletin of the roads of the province (phase 20 [PV-7]): which stretches are closed or open one way at a time, why, until when, and the date that slips.
 * With heavy rain the roads flood in the plain and slide in the hills; the surface wears down day by day and only the works of the Consorzio put it right. What is
 * closed makes the coaches and the trips go round. All of these cases are invented, on the real network. Pure.
 */
public final class Strade {
	public enum Causa {
		FRANA, ALLAGAMENTO, CEDIMENTO, LAVORI
	}

	/** A stretch that is not as it should be. Mutable, saved as it is. */
	public static final class Chiusura {
		/** The stretch, by its id in {@link Tratte}. */
		public String tratta = "";
		public Causa causa = Causa.LAVORI;
		/** Closed altogether, or one way at a time. */
		public boolean chiusa;
		/** From when, until when they say, until when it really is; how many times the date has slipped. */
		public long dal, previsto, fine;
		public int rinvii;
	}

	/** How many stretches at most are out of order at once. */
	static final int MANY = 8;
	/** What one way at a time costs, in minutes. */
	static final int ALTERNATO = 4;
	/** Under this the surface has holes. */
	public static final int BUCHE = 30;

	private Strade() {
	}

	/** The surface of the provincial roads when the game begins: from good to very worn, the worse the heavier the problem of the comune. */
	static void inizia(StatoProvincia s) {
		SplittableRandom rng = new SplittableRandom(0x57ADEL);
		for (Tratte.Tratta t : Tratte.all()) {
			if (t.provinciale()) {
				s.fondo.put(t.id(), Math.clamp(78 - 9 * Comuni.of(t.comune()).problema(Comuni.Problema.STRADE) + rng.nextInt(-22, 19), 18, 95));
			}
		}
	}

	/** A day more on the roads. */
	static void avanza(StatoProvincia s, long day) {
		SplittableRandom rng = new SplittableRandom(day * 0x94D049BB133111EBL ^ 0x57ADEL);
		// what is over opens again; what was promised for today and is not ready slips
		for (Chiusura c : List.copyOf(s.chiusure)) {
			if (c.fine <= day) {
				s.chiusure.remove(c);
				Tratte.Tratta t = Tratte.of(c.tratta);
				if (c.causa == Causa.LAVORI && t.provinciale()) {
					s.fondo.put(c.tratta, 90 + rng.nextInt(8));
				}
				s.fatto(day, t.comune(), "strada_riaperta", t.strada(), t.da(), t.a());
			} else if (c.previsto <= day) {
				c.rinvii++;
				c.previsto = Math.min(c.fine, day + rng.nextInt(4, 11));
				Tratte.Tratta t = Tratte.of(c.tratta);
				s.fatto(day, t.comune(), "strada_rinvio", t.strada(), t.da(), t.a(), String.valueOf(c.previsto - day));
			}
		}
		Tempo.Giorno w = Tempo.di(day);
		// the surface: a little worse every week, more with the rain
		if (CityCalendar.weekday(day) == 0 || w.pioggia() >= 20) {
			for (Map.Entry<String, Integer> e : s.fondo.entrySet()) {
				if (rng.nextInt(100) < 45) {
					e.setValue(Math.max(5, e.getValue() - 1));
				}
			}
		}
		if (w.pioggia() >= 18) {
			int n = w.pioggia() >= 45 ? 3 : w.pioggia() >= 30 ? 2 : 1;
			for (int i = 0; i < n; i++) {
				List<Tratte.Tratta> all = Tratte.all();
				Tratte.Tratta t = all.get(rng.nextInt(all.size()));
				boolean hill = Comuni.of(t.comune()).quota() >= 180;
				if (hill && rng.nextInt(3) > 0) {
					close(s, day, t, Causa.FRANA, rng.nextInt(10, 26), rng.nextInt(0, 19), rng.nextBoolean());
				} else if (!hill) {
					close(s, day, t, Causa.ALLAGAMENTO, 1, rng.nextInt(0, 2), true);
				}
			}
		}
		// a worn road gives way
		if (rng.nextInt(100) < 5) {
			Tratte.Tratta t = peggiore(s, rng.nextInt(12));
			if (t != null && s.fondo.get(t.id()) < BUCHE) {
				close(s, day, t, Causa.CEDIMENTO, rng.nextInt(6, 15), rng.nextInt(0, 9), rng.nextInt(3) == 0);
			}
		}
	}

	/** Works the Consorzio has decided: one way at a time, seldom closed, a week every two kilometres and then what comes on top. */
	static boolean lavori(StatoProvincia s, long day, Tratte.Tratta t) {
		SplittableRandom rng = new SplittableRandom(day * 31 ^ t.id().hashCode());
		return close(s, day, t, Causa.LAVORI, 5 + t.metri() / 350, rng.nextInt(10) < 6 ? rng.nextInt(3, 15) : 0, rng.nextInt(5) == 0);
	}

	/** Puts a stretch out of order, unless it is already or there are too many, or a town would be cut off: then it opens one way at a time. */
	private static boolean close(StatoProvincia s, long day, Tratte.Tratta t, Causa why, int days, int late, boolean shut) {
		if (s.chiusure.size() >= MANY || s.chiusure.stream().anyMatch(c -> c.tratta.equals(t.id()))) {
			return false;
		}
		Chiusura c = new Chiusura();
		c.tratta = t.id();
		c.causa = why;
		c.dal = day;
		c.previsto = day + days;
		c.fine = day + days + late;
		c.chiusa = shut;
		s.chiusure.add(c);
		if (shut && isola(s)) {
			c.chiusa = false;
		}
		s.fatto(day, t.comune(), c.chiusa ? "strada_chiusa" : "strada_alternata", t.strada(), t.da(), t.a(), why.name().toLowerCase(java.util.Locale.ROOT), String.valueOf(days));
		return true;
	}

	/** The pieces of the map that are closed now. */
	public static Set<Integer> chiuse(StatoProvincia s) {
		Set<Integer> out = new HashSet<>();
		for (Chiusura c : s.chiusure) {
			if (c.chiusa) {
				out.addAll(Tratte.of(c.tratta).archi());
			}
		}
		return out;
	}

	/** Whether some town of the mainland is cut off from Trapani, or gets there in more than twice the time. */
	static boolean isola(StatoProvincia s) {
		Mappa.Albero now = Mappa.get().albero(Comuni.of("trapani"), chiuse(s));
		for (Comuni.Profilo c : Comuni.all()) {
			if (c.isola() || c.id().equals("trapani")) {
				continue;
			}
			Mappa.Via v = now.via(c);
			if (v == null || v.minuti() > 2 * diSolito().via(c).minuti()) {
				return true;
			}
		}
		return false;
	}

	private static volatile Mappa.Albero usual;

	/** The ways from Trapani when everything is open. */
	static Mappa.Albero diSolito() {
		Mappa.Albero a = usual;
		return a != null ? a : (usual = Mappa.get().albero(Comuni.of("trapani"), Set.of()));
	}

	/** How many minutes more than usual it takes from Trapani to a comune today, and the stretch to blame (null when none is on the way). */
	public record Ritardo(int minuti, Tratte.Tratta colpa) {
	}

	public static Ritardo ritardo(StatoProvincia s, Comuni.Profilo c) {
		if (s.chiusure.isEmpty() || c.isola() || c.id().equals("trapani")) {
			return new Ritardo(0, null);
		}
		return ritardo(s, c, Mappa.get().albero(Comuni.of("trapani"), chiuse(s)));
	}

	/** The same, with the ways of today already worked out ({@link Mappa#albero} without the closed stretches): for who asks for many comuni. */
	public static Ritardo ritardo(StatoProvincia s, Comuni.Profilo c, Mappa.Albero today) {
		if (c.isola() || c.id().equals("trapani")) {
			return new Ritardo(0, null);
		}
		Mappa.Via usual = diSolito().via(c), now = today.via(c);
		double more = now.minuti() - usual.minuti();
		Tratte.Tratta why = null;
		for (Chiusura x : s.chiusure) {
			Tratte.Tratta t = Tratte.of(x.tratta);
			if (x.chiusa && usual.strade().stream().anyMatch(t.archi()::contains)) {
				why = t;
			} else if (!x.chiusa && now.strade().stream().anyMatch(t.archi()::contains)) {
				more += ALTERNATO;
				why = why == null ? t : why;
			}
		}
		return new Ritardo((int) Math.round(more), why);
	}

	/** One of the most worn provincial stretches that nobody is working on: the worst, or the k-th worst. */
	static Tratte.Tratta peggiore(StatoProvincia s, int k) {
		List<Map.Entry<String, Integer>> worn = new ArrayList<>(s.fondo.entrySet());
		worn.removeIf(e -> s.chiusure.stream().anyMatch(c -> c.tratta.equals(e.getKey())));
		worn.sort(Map.Entry.<String, Integer>comparingByValue().thenComparing(Map.Entry.comparingByKey()));
		return k < worn.size() ? Tratte.of(worn.get(k).getKey()) : null;
	}

	/** The mean surface of the provincial roads of a comune, 0 to 100; 60 where there is none. */
	public static double fondo(StatoProvincia s, String comune) {
		int n = 0, sum = 0;
		for (Map.Entry<String, Integer> e : s.fondo.entrySet()) {
			if (Tratte.of(e.getKey()).comune().equals(comune)) {
				sum += e.getValue();
				n++;
			}
		}
		return n == 0 ? 60 : (double) sum / n;
	}
}
