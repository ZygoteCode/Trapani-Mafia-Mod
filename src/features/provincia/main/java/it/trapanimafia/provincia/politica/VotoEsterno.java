package it.trapanimafia.provincia.politica;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.Giro;
import it.trapanimafia.world.gen.CityHash;

import java.util.List;
import java.util.TreeSet;

/**
 * The votes that come from outside (phase 24 [PE-40]): every two years or so, on a Saturday of December because on Sunday it is Christmas, the whole province goes back to its schools: a referendum that counts only if more than half vote, and
 * mostly does not; or the vote for the Region, with lists that are nobody's. The questions are of the game, about nothing that is in any real law. Pure.
 */
public final class VotoEsterno {
	/** The Saturday of the year, and every how many years; how many questions there are. */
	public static final int GIORNO = 26, OGNI = 2, QUESITI = 10;
	/** The lists of the Region, invented. */
	public static final List<String> LISTE = List.of("Continente Interno", "Isola Ferma", "Vento di Sopra", "Tutti a Tavola", "Il Pontile");

	public enum Tipo {
		REFERENDUM, REGIONE;

		public String key() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	/** Who has voted, by the identity of the game, and what, "player/answer": it is forgotten as soon as it has been counted. */
	public static final class Dati {
		public long giorno = -1_000;
		public TreeSet<String> voti = new TreeSet<>();
	}

	/** What came out: how many voted, in thousandths; the shares, of yes and no or of the lists. */
	public record Esito(Tipo tipo, int quesito, int affluenza, int[] quote) {
		/** A referendum counts when more than half have voted. */
		public boolean valido() {
			return tipo == Tipo.REGIONE || affluenza > 500;
		}

		public boolean vinceSi() {
			return tipo == Tipo.REFERENDUM && quote[0] > quote[1];
		}

		public int primo() {
			int best = 0;
			for (int k = 1; k < quote.length; k++) {
				best = quote[k] > quote[best] ? k : best;
			}
			return best;
		}
	}

	private VotoEsterno() {
	}

	/** Whether there is one on a day: not in the first year of a world. */
	public static boolean oggi(long day) {
		long year = Math.floorDiv(day, (long) CityCalendar.CYCLE);
		return CityCalendar.cycleDay(day) == GIORNO && year > 0 && Math.floorMod(year, (long) OGNI) == 1 && !CityCalendar.solemn(day);
	}

	public static Tipo tipo(long day) {
		return Math.floorMod(Math.floorDiv(day, (long) CityCalendar.CYCLE * OGNI), 3L) == 2 ? Tipo.REGIONE : Tipo.REFERENDUM;
	}

	/** The question on the ballot. */
	public static int quesito(long day) {
		return Giro.di(0x40, Math.floorDiv(day, (long) CityCalendar.CYCLE * OGNI), QUESITI);
	}

	/** The outcome of a day: always the same, moved a little by the players. */
	public static Esito esito(long day, Dati d) {
		long h = CityHash.mix(day * 0x9E37L + 11);
		Tipo what = tipo(day);
		int turnout = what == Tipo.REGIONE ? 420 + (int) Math.floorMod(h, 160L) : 270 + (int) Math.floorMod(h, 300L);
		int[] votes = new int[what == Tipo.REGIONE ? LISTE.size() : 2];
		int sum = 0;
		for (int k = 0; k < votes.length; k++) {
			votes[k] = 200 + (int) Math.floorMod(CityHash.mix(h + k * 977L), 420L);
			for (String v : d == null || d.giorno != day ? List.<String>of() : List.copyOf(d.voti)) {
				votes[k] += v.endsWith("/" + k) ? 3 : 0;
			}
			sum += votes[k];
		}
		int[] shares = new int[votes.length];
		int left = 1000, best = 0;
		for (int k = 0; k < votes.length; k++) {
			shares[k] = votes[k] * 1000 / sum;
			left -= shares[k];
			best = votes[k] > votes[best] ? k : best;
		}
		shares[best] += left;
		return new Esito(what, quesito(day), turnout + (d == null || d.giorno != day ? 0 : Math.min(9, d.voti.size() * 2)), shares);
	}
}
