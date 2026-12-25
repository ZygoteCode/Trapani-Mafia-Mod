package it.trapanimafia.provincia.politica;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.Giro;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.provincia.politica.Temi.Peso;
import it.trapanimafia.provincia.politica.Temi.Tema;
import it.trapanimafia.world.gen.CityHash;

import java.util.List;
import java.util.Locale;
import java.util.TreeSet;

/**
 * The part of the budget that is decided in the square (phase 24 [PE-38]): once a year, on a Saturday, three small things on a sheet and a cardboard box; what wins is there the week after and stays for
 * a year. And the ideas of the young, once a year too, for the council to choose from [PE-37]. Saved with the province, as its fields. Pure.
 */
public final class Partecipato {
	/** The Saturday of the year one votes on, and the hours; the day the thing is there. */
	public static final int GIORNO = 19, POSA = 24;
	public static final double DALLE = 9.5, ALLE = 19;
	/** The Monday of July the young meet; from what age to what age one sits there. */
	public static final int CONSULTA = 14, DA = 14, A = 22;

	/** The things: the theme each answers and the piece that is put in the square. */
	public enum Cosa {
		PANCHINA(Tema.PANCHINE, "panchina_pietra"), FONTANELLA(Tema.ACQUA, "fontanella"), CANESTRO(Tema.SPORT, "canestro"), LIBRI(Tema.ASILO, "casetta_libri"), RASTRELLIERA(Tema.AUTOBUS, "rastrelliera"),
		AIUOLA(Tema.ERBACCE, "aiuola_quartiere");

		public final Tema per;
		public final String pezzo;

		Cosa(Tema per, String piece) {
			this.per = per;
			this.pezzo = piece;
		}

		public String key() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	/** The ideas of the young: how many texts there are; how many are on the table each year. */
	public static final int IDEE = 9, SUL_TAVOLO = 3;

	/** The votes of the players on the day, as "player/thing"; what won last, by number, -1 for nothing yet, and the day it was voted; how many voted for each of the three. */
	public TreeSet<String> voti = new TreeSet<>();
	public int vinto = -1;
	public long votato = -1_000;
	public int[] conto = {};
	/** The idea the players have stood up for, "player/idea"; the last one the council has taken, -1 for none. */
	public TreeSet<String> sostegni = new TreeSet<>();
	public int idea = -1;

	/** Whether one votes on a day. */
	public static boolean oggi(long day) {
		return CityCalendar.cycleDay(day) == GIORNO;
	}

	/** The three things on the sheet of a year. */
	public static List<Cosa> proposte(Comuni.Profilo c, long day) {
		long year = Math.floorDiv(day, (long) CityCalendar.CYCLE);
		return List.of(0, 1, 2).stream().map(k -> Cosa.values()[Giro.di(c.istat().hashCode(), year * 3 + k, Cosa.values().length)]).toList();
	}

	/** The three ideas of the young of a year. */
	public static List<Integer> idee(Comuni.Profilo c, long day) {
		long year = Math.floorDiv(day, (long) CityCalendar.CYCLE);
		return List.of(0, 1, 2).stream().map(k -> Giro.di(c.istat().hashCode() * 7L, year * 3 + k, IDEE)).toList();
	}

	/** Counts the box: some hundreds of the town by what their quarters talk about, and the players who have voted. */
	public void conta(Comuni.Profilo c, List<Peso> themes, long day) {
		List<Cosa> all = proposte(c, day);
		conto = new int[all.size()];
		int people = 40 + c.abitanti() / 180;
		for (int n = 0; n < people; n++) {
			long h = CityHash.mix(c.istat().hashCode() * 17L + day * 31L + n * 7_919L);
			int best = 0;
			double most = -1;
			for (int k = 0; k < conto.length; k++) {
				Tema t = all.get(k).per;
				double w = Math.floorMod(h >>> k * 9, 100L) / 45.0 + themes.stream().filter(q -> q.tema() == t).mapToInt(Peso::peso).sum() * 0.28;
				if (w > most) {
					most = w;
					best = k;
				}
			}
			conto[best]++;
		}
		for (String v : voti) {
			int k = v.charAt(v.length() - 1) - '0';
			if (k >= 0 && k < conto.length) {
				conto[k] += Math.max(1, people / 25); // one who comes has told others
			}
		}
		int won = 0;
		for (int k = 1; k < conto.length; k++) {
			won = conto[k] > conto[won] ? k : won;
		}
		vinto = all.get(won).ordinal();
		votato = day;
		voti.clear();
	}

	/** What stands in the square now, or null: from some days after the vote, for a year. */
	public Cosa posata(long day) {
		return vinto < 0 || day < votato + POSA - GIORNO || day > votato + CityCalendar.CYCLE + POSA - GIORNO ? null : Cosa.values()[vinto];
	}
}
