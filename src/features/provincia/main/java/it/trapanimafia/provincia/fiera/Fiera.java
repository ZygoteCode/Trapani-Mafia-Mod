package it.trapanimafia.provincia.fiera;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.provincia.Sagre;
import it.trapanimafia.provincia.Tabella;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.Mercati;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * The fair of the oil and of the wine (phase 25 [IT-54]): one Saturday of autumn, every year in another town, on its market place. Who makes wine, who makes oil, who puts the land into jars; the people of the
 * town who go round and taste; towards evening a jury. The prizes are diplomas, and being known: never money. The fair, its day and who shows there are of the game. Pure.
 */
public final class Fiera {
	/** From when to when; when the jury speaks; how many stands at the most. */
	public static final double APRE = 10, CHIUDE = 20, GIURIA = 18.5;
	static final int STAND = 14;
	/** What is shown: wine, oil, everything else. */
	public static final List<String> GENERI = List.of("vino", "olio", "terra");
	private static final int SABATO = 5;
	private static final String ID = SetUps.FAR + "fiera/";

	/** One who shows: which stand, what, how the jury marks them this year. */
	public record Espositore(int posto, String genere, int punti) {
	}

	/** A line of the list of a year: the place, who (a stand, or -1 for who reads), how many marks. */
	public record Riga(int posto, int chi, int punti) {
	}

	private Fiera() {
	}

	static int ciclo() {
		return Tabella.intero("fiera.ciclo");
	}

	public static boolean oggi(long day) {
		return CityCalendar.cycleDay(day) == ciclo();
	}

	/** The day of the fair, from one on. */
	public static long prossima(long day) {
		return day + Math.floorMod((long) ciclo() - CityCalendar.cycleDay(day), (long) CityCalendar.CYCLE);
	}

	/** The towns that can hold it: a market place large enough, free on a Saturday, no other feast that evening. */
	static List<String> comuni() {
		return Mercati.tutti().stream().filter(m -> m.banchi().size() >= 8 && m.giorno() != SABATO && Comuni.of(m.comune()).patrono().ciclo() != ciclo())
				.filter(m -> Sagre.di(m.comune()) == null || Sagre.di(m.comune()).ciclo() != ciclo()).map(Mercati.Mercato::comune).sorted().toList();
	}

	/** Where it is, the year of a day; every town once, before one comes again. Null without markets. */
	public static String comune(long day) {
		List<String> all = comuni();
		if (all.isEmpty()) {
			return null;
		}
		int n = all.size(), step = 1;
		for (int k = n / 2; k > 1; k--) { // a step that goes round them all
			if (java.math.BigInteger.valueOf(k).gcd(java.math.BigInteger.valueOf(n)).intValue() == 1) {
				step = k;
				break;
			}
		}
		return all.get((int) Math.floorMod(Math.floorDiv(day, (long) CityCalendar.CYCLE) * step + 3, (long) n));
	}

	/** Who shows this year, stand by stand, but for those kept by who plays. */
	static List<Espositore> espositori(long day, int from, int to) {
		long year = Math.floorDiv(day, (long) CityCalendar.CYCLE);
		List<Espositore> out = new ArrayList<>();
		for (int k = from; k < to; k++) {
			long h = CityHash.mix(year * 131L + k * 7_919L);
			// most are good, a few very good
			int marks = 58 + (int) (Math.floorMod(h >>> 8, 20L) + Math.floorMod(h >>> 20, 18L));
			out.add(new Espositore(k, GENERI.get(k % GENERI.size()), marks));
		}
		return out;
	}

	/** The list of the jury for one kind of thing; mine is the mark of who reads, or 0 when they do not show. The first place is one. */
	static List<Riga> classifica(List<Espositore> all, String kind, int mine) {
		List<int[]> marks = new ArrayList<>();
		all.stream().filter(e -> e.genere.equals(kind)).forEach(e -> marks.add(new int[] {e.posto, e.punti}));
		if (mine > 0) {
			marks.add(new int[] {-1, mine});
		}
		marks.sort(Comparator.comparingInt((int[] m) -> -m[1]).thenComparingInt(m -> m[0]));
		List<Riga> out = new ArrayList<>();
		for (int[] m : marks) {
			out.add(new Riga(out.size() + 1, m[0], m[1]));
		}
		return out;
	}

	/** How the jury marks who plays: how good the wine or the oil is; for the rest, how many different things there are. One does not taste an empty table. */
	static int punti(String kind, int shown, double best, int kinds) {
		if (shown < Tabella.intero("fiera.mostra")) {
			return 0;
		}
		return kind.equals("terra") ? Math.min(96, 56 + 5 * kinds) : (int) Math.round(Math.clamp(best > 0 ? best : 50, 30, 98));
	}

	/** How much better known one is for a place. */
	static int fama(int place) {
		return place == 1 ? 14 : place <= 3 ? 9 : 4;
	}

	/** The stands: those of the market of the town. */
	public static List<int[]> posti(String town) {
		List<int[]> all = Mercati.di(town).banchi();
		return all.subList(0, Math.min(STAND, all.size()));
	}

	/** What stands there on the day of the fair: the stands, a banner at each end of the lane. */
	public static List<SetUps.SetUp> allestimenti(String town, List<String> kinds) {
		List<SetUps.SetUp> out = new ArrayList<>();
		List<int[]> all = posti(town);
		int x0 = Integer.MAX_VALUE, z0 = Integer.MAX_VALUE, x1 = Integer.MIN_VALUE, z1 = Integer.MIN_VALUE;
		for (int k = 0; k < all.size(); k++) {
			int[] at = all.get(k);
			String piece = "stand_fiera_" + kinds.get(k);
			out.add(new SetUps.SetUp(ID + k, at[0], at[2], APRE - 1.5, CHIUDE + 0.7, () -> new Pieces().add(piece, at[0], at[1] + 1, at[2], at[3]).blocks()));
			x0 = Math.min(x0, at[0]);
			x1 = Math.max(x1, at[0]);
			z0 = Math.min(z0, at[2]);
			z1 = Math.max(z1, at[2]);
		}
		boolean northSouth = all.getFirst()[3] % 2 == 1;
		int y = all.getFirst()[1] + 1, cx = (x0 + x1) / 2, cz = (z0 + z1) / 2;
		for (int end = 0; end < 2; end++) {
			int out0 = 3; // beyond the last stand
			int x = northSouth ? cx - 1 : end == 0 ? x0 - out0 : x1 + out0, z = northSouth ? end == 0 ? z0 - out0 : z1 + out0 : cz - 1, turn = northSouth ? 0 : 1;
			out.add(new SetUps.SetUp(ID + "striscione" + end, x, z, APRE - 1.5, CHIUDE + 0.7, () -> new Pieces().add("striscione_fiera", x, y, z, turn).blocks()).vicino(2));
		}
		return out;
	}
}
