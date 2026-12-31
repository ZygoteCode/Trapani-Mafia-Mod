package it.trapanimafia.provincia;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.HolyWeek;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.world.gen.CityHash;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * The tournament of the towns (phase 20 [PV-28]): twenty-four teams, all invented, in four groups of neighbours; everybody meets everybody, the first of each group plays the semifinals, and
 * the final is in June. From October to June, so that a season is over in a year of the game. The same results in every world and on both sides. Pure.
 */
public final class Torneo {
	/** The groups, neighbours with neighbours: that is where the derbies come from. */
	static final List<List<String>> GIRONI = List.of(List.of("erice", "valderice", "paceco", "misiliscemi", "custonaci", "san_vito_lo_capo"), List.of("marsala", "petrosino", "mazara_del_vallo", "campobello_di_mazara", "castelvetrano", "favignana"),
			List.of("alcamo", "castellammare_del_golfo", "calatafimi_segesta", "buseto_palizzolo", "vita", "salemi"), List.of("partanna", "santa_ninfa", "gibellina", "salaparuta", "poggioreale", "pantelleria"));
	/** The names of the teams: no real club, no brand. */
	private static final Map<String, String> SQUADRE = Map.ofEntries(Map.entry("erice", "Nebbia Ericina"), Map.entry("valderice", "Baglio Valderice"), Map.entry("paceco", "Unione Aglio Rosso"), Map.entry("misiliscemi", "Otto Borghi"), Map.entry("custonaci", "Marmo Fermo"),
			Map.entry("san_vito_lo_capo", "Scirocco Vitese"), Map.entry("marsala", "Stella dello Stagnone"), Map.entry("petrosino", "Zibibbo Petrosino"), Map.entry("mazara_del_vallo", "Porto Canale"), Map.entry("campobello_di_mazara", "Tufo Campobello"), Map.entry("castelvetrano", "Pane Nero"),
			Map.entry("favignana", "Tonnara Azzurra"), Map.entry("alcamo", "Melone d'Inverno"), Map.entry("castellammare_del_golfo", "Vela del Golfo"), Map.entry("calatafimi_segesta", "Colonna Dorica"), Map.entry("buseto_palizzolo", "Bosco Buseto"), Map.entry("vita", "Vigna Vita"),
			Map.entry("salemi", "Rocca Normanna"), Map.entry("partanna", "Nocellara Partanna"), Map.entry("santa_ninfa", "Grotte Santa Ninfa"), Map.entry("gibellina", "Aratro Gibellina"), Map.entry("salaparuta", "Botte Salaparuta"), Map.entry("poggioreale", "Doppio Poggioreale"), Map.entry("pantelleria", "Vento Perpetuo"));
	/** The first season there has been: the one that is under way when a world begins, in January; who arrives finds a tournament, and not a page of noughts (phase 33). */
	static final int PRIMA = -1;
	/** The days of the season, counted from the first of October (day 20 of the cycle): five rounds, the semifinals, the final. */
	private static final int[] GIORNATE = {20, 23, 27, 30, 34, 38, 41};
	/** The kick-off, the interval and the final whistle, in hours. */
	public static final double INIZIO = 15.5, INTERVALLO = 16.3, RIPRESA = 16.55, FINE = 17.35;

	/**
	 * A match.
	 *
	 * @param turno 0 to 4 the rounds, 5 the semifinals, 6 the final
	 */
	public record Gara(long giorno, int turno, String casa, String ospiti, int golCasa, int golOspiti) {
		public boolean gioca(String comune) {
			return casa.equals(comune) || ospiti.equals(comune);
		}

		/** The minutes, from 1 to 90, in which each side scores, in order; those of the visitors less than nothing. */
		public List<Integer> reti() {
			List<Integer> out = new ArrayList<>();
			for (int k = 0; k < golCasa + golOspiti; k++) {
				int minute = 2 + (int) Math.floorMod(CityHash.mix(giorno * 977 + casa.hashCode() * 31L + k * 7919L), 88L);
				out.add(k < golCasa ? minute : -minute);
			}
			out.sort(Comparator.comparingInt(Math::abs));
			return out;
		}

		/** The score at an hour of the day of the match. */
		public int[] punteggio(double hour) {
			double minute = hour < INIZIO ? 0 : hour < INTERVALLO ? (hour - INIZIO) / (INTERVALLO - INIZIO) * 45 : hour < RIPRESA ? 45 : 45 + (hour - RIPRESA) / (FINE - RIPRESA) * 45;
			int[] out = new int[2];
			for (int r : reti()) {
				if (Math.abs(r) <= minute) {
					out[r > 0 ? 0 : 1]++;
				}
			}
			return out;
		}

		/** Whether they are neighbours, and it is more than a match. */
		public boolean derby() {
			int[] a = Piazze.centro(casa), b = Piazze.centro(ospiti);
			return Math.hypot(a[0] - b[0], a[1] - b[1]) < 9_500;
		}
	}

	/** A row of a table: the town, points, played, goals for and against. */
	public record Riga(String comune, int punti, int giocate, int fatti, int subiti) {
	}

	private Torneo() {
	}

	public static String squadra(String comune) {
		return SQUADRE.getOrDefault(comune, comune);
	}

	/** The season a day belongs to: from the first round on, until the next one begins. */
	public static long stagione(long day) {
		return Math.floorDiv(day - GIORNATE[0], (long) CityCalendar.CYCLE);
	}

	private static long giorno(long season, int turn) {
		long day = season * CityCalendar.CYCLE + GIORNATE[turn];
		return HolyWeek.of(day) == HolyWeek.Phase.EASTER || HolyWeek.of(day) == HolyWeek.Phase.GOOD_FRIDAY ? day + 1 : day;
	}

	/** How good a team is in a season, from 0 to 1: the large towns have more to choose from, but not every year. */
	private static double forza(String comune, long season) {
		double people = Math.log10(Math.max(1_000, Comuni.of(comune).abitanti())) - 3;
		return 0.22 * people / 1.9 + 0.78 * Math.floorMod(CityHash.mix(season * 0x51EDL + comune.hashCode()), 1000L) / 1000.0;
	}

	private static int gol(long h, double expected) {
		double p = Math.exp(-expected), sum = p, roll = Math.floorMod(h ^ h >>> 21, 10_000L) / 10_000.0;
		int n = 0;
		while (roll > sum && n < 6) {
			n++;
			p *= expected / n;
			sum += p;
		}
		return n;
	}

	private static Gara gara(long season, int turn, String home, String away) {
		double a = forza(home, season), b = forza(away, season);
		long h = CityHash.mix(season * 131 + turn * 7919L + home.hashCode() * 31L + away.hashCode());
		int x = gol(h, 0.55 + 1.9 * a + 0.3), y = gol(CityHash.mix(h), 0.45 + 1.9 * b);
		if (turn > 4 && x == y) { // somebody has to go on: extra time
			if (a + Math.floorMod(h, 40L) / 100.0 > b + 0.2) {
				x++;
			} else {
				y++;
			}
		}
		return new Gara(giorno(season, turn), turn, home, away, x, y);
	}

	/** The matches of a round of a season. */
	public static List<Gara> turno(long season, int turn) {
		List<Gara> out = new ArrayList<>();
		if (season < PRIMA) {
			return out;
		}
		if (turn < 5) {
			for (List<String> group : GIRONI) {
				// the circle: the first stays, the others go round
				for (int k = 0; k < 3; k++) {
					int a = k == 0 ? 0 : 1 + (turn + k - 1) % 5, b = 1 + (turn + 5 - k - 1 + (k == 0 ? 0 : 0)) % 5;
					String one = group.get(a), two = group.get(b);
					boolean home = Math.floorMod(turn + k + season, 2L) == 0;
					out.add(gara(season, turn, home ? one : two, home ? two : one));
				}
			}
			return out;
		}
		if (turn == 5) {
			List<String> first = new ArrayList<>();
			for (int g = 0; g < 4; g++) {
				first.add(classifica(season, g, 5).getFirst().comune);
			}
			out.add(gara(season, 5, first.get(0), first.get(2)));
			out.add(gara(season, 5, first.get(1), first.get(3)));
			return out;
		}
		List<Gara> semi = turno(season, 5);
		out.add(gara(season, 6, vince(semi.get(0)), vince(semi.get(1))));
		return out;
	}

	public static String vince(Gara g) {
		return g.golCasa > g.golOspiti ? g.casa : g.ospiti;
	}

	/** The table of a group after so many rounds: points, then goal difference, goals, and the alphabet. */
	public static List<Riga> classifica(long season, int group, int rounds) {
		List<Riga> out = new ArrayList<>();
		for (String c : GIRONI.get(group)) {
			int points = 0, played = 0, made = 0, let = 0;
			for (int t = 0; t < Math.min(5, rounds); t++) {
				for (Gara g : turno(season, t)) {
					if (g.gioca(c)) {
						int us = g.casa.equals(c) ? g.golCasa : g.golOspiti, them = g.casa.equals(c) ? g.golOspiti : g.golCasa;
						points += us > them ? 3 : us == them ? 1 : 0;
						played++;
						made += us;
						let += them;
					}
				}
			}
			out.add(new Riga(c, points, played, made, let));
		}
		out.sort(Comparator.comparingInt((Riga r) -> -r.punti).thenComparingInt(r -> r.subiti - r.fatti).thenComparingInt(r -> -r.fatti).thenComparing(Riga::comune));
		return out;
	}

	/** The round played on a day, or -1. */
	public static int turno(long day) {
		long season = stagione(day);
		for (int t = 0; season >= PRIMA && t < GIORNATE.length; t++) {
			if (giorno(season, t) == day) {
				return t;
			}
		}
		return -1;
	}

	/** How many rounds of the season are over at a moment. */
	public static int giocati(long day, double hour) {
		long season = stagione(day);
		int n = 0;
		for (int t = 0; season >= PRIMA && t < GIORNATE.length; t++) {
			long d = giorno(season, t);
			n += d < day || d == day && hour >= FINE ? 1 : 0;
		}
		return n;
	}

	/** The next round from a moment on: its day, or -1 when the season is over. */
	public static int prossimo(long day, double hour) {
		int n = giocati(day, hour);
		return n >= GIORNATE.length ? -1 : n;
	}

	public static long quando(long season, int turn) {
		return giorno(season, turn);
	}

	/** The match of a town on a day, or null. */
	public static Gara oggi(String comune, long day) {
		int t = turno(day);
		return t < 0 ? null : turno(stagione(day), t).stream().filter(g -> g.gioca(comune)).findFirst().orElse(null);
	}

	/** The group of a town, or -1. */
	public static int girone(String comune) {
		for (int g = 0; g < GIRONI.size(); g++) {
			if (GIRONI.get(g).contains(comune)) {
				return g;
			}
		}
		return -1;
	}
}
