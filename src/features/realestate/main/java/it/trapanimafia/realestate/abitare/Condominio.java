package it.trapanimafia.realestate.abitare;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.realestate.abitare.Abitazione.Bolletta;
import it.trapanimafia.realestate.abitare.Abitazione.Fatto;
import it.trapanimafia.world.gen.CityHash;

import java.util.ArrayList;
import java.util.List;

/**
 * The building as a condominium (phase 21 [CI-19, CI-20, CI-21]): how many homes, whose thousandths, who manages it, what is paid for the stairs and the lift, and once a cycle the meeting, in the
 * evening before the front door. The majorities are those of article 1136 of the civil code on the second call, which is the one people go to. Everybody in it is invented. Pure.
 */
public final class Condominio {
	/** Over how many owners the law wants a manager. */
	public static final int AMMINISTRATORE_OLTRE = 8;
	/** Every how many days the fee, and what it is for a thousandth, in cents. */
	static final int QUOTA_OGNI = 14;
	static final double AL_MILLESIMO = 21;
	/** What the order of the court costs who does not pay, in cents: of the game. */
	static final long DECRETO = 8_000;
	/** From what hour to what hour one meets, and how many days before the letter comes. */
	public static final double DALLE = 18.5, ALLE = 20.5;
	public static final int AVVISO = 4;

	/** What may be on the agenda; what it costs the whole building for each home, in cents, and with which majority it passes. */
	public enum Punto {
		LUCI_SCALE(2_200, 334), PULIZIA(1_800, 334), PORTONE(9_500, 334), TETTO(38_000, 500), FACCIATA(46_000, 500), ASCENSORE(42_000, 500), TELECAMERE(6_500, 500), CORTILE(7_500, 667);

		public final long aCasa;
		/** The thousandths it takes, besides the majority of who is there: a third, a half for the big repairs, two thirds for what is new. */
		public final int soglia;

		Punto(long each, int thousandths) {
			aCasa = each;
			soglia = thousandths;
		}

		public String key() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	/**
	 * How things stand between somebody and their building.
	 *
	 * @param voto  what has been said at the meeting to come: 1 yes, 2 no, 3 whatever the manager says, 0 nothing yet
	 * @param stima what the neighbours think, from 0 to 100
	 * @param fatti the works the building has approved, by a bit for each
	 */
	public record Conto(int voto, int stima, int fatti, long ultima) {
		static final Codec<Conto> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.optionalFieldOf("voto", 0).forGetter(Conto::voto), Codec.INT.optionalFieldOf("stima", 50).forGetter(Conto::stima),
				Codec.INT.optionalFieldOf("fatti", 0).forGetter(Conto::fatti), Codec.LONG.optionalFieldOf("ultima", -1L).forGetter(Conto::ultima)).apply(i, Conto::new));
		static final Conto NUOVO = new Conto(0, 50, 0, -1);

		public Conto vota(int v) {
			return new Conto(v, stima, fatti, ultima);
		}

		public Conto stimaPiu(int d) {
			return new Conto(voto, Math.clamp(stima + d, 0, 100), fatti, ultima);
		}
	}

	record Passo(Conto conto, List<Bolletta> bollette, List<Fatto> fatti) {
	}

	/** One of the others: a number for the name, the thousandths, whether they come, how they think of spending. */
	public record Condomino(int chi, int millesimi, boolean viene, boolean dicesi) {
	}

	/** How a vote went. */
	public record Esito(boolean passa, int si, int no, int millesimiSi, int presenti, int soglia) {
	}

	private Condominio() {
	}

	/** The building of a home: its key without the number of the lot. */
	public static String palazzo(String key) {
		return key.substring(0, key.lastIndexOf('/'));
	}

	private static long tiro(String building, long day, int salt, long of) {
		return Math.floorMod(CityHash.mix(building.hashCode() * 0x5DEECE66DL ^ day * 7_907L ^ salt * 104_729L), of);
	}

	/** The thousandths of a home among as many others: about its share, never nothing. */
	public static int millesimi(int metres, int units, String key) {
		if (units <= 1) {
			return 1000;
		}
		double share = 1000.0 / units * (0.8 + tiro(key, 0, 9, 41) / 100.0);
		return Math.clamp(Math.round(share), 1, 1000 - (units - 1));
	}

	public static boolean amministrato(int units) {
		return units > AMMINISTRATORE_OLTRE;
	}

	/** The day of the cycle a building meets: never on a Friday, a Saturday or a Sunday. */
	static int giornoAssemblea(String building) {
		return 7 * (int) tiro(building, 0, 2, 4) + (int) tiro(building, 0, 3, 4);
	}

	public static boolean assemblea(String key, long day) {
		return CityCalendar.cycleDay(day) == giornoAssemblea(palazzo(key));
	}

	/** The next meeting from a day on. */
	public static long prossima(String key, long day) {
		long d = day;
		while (!assemblea(key, d)) {
			d++;
		}
		return d;
	}

	/** What is on the agenda of a meeting: not what has been done already. */
	public static Punto ordine(String key, long day, int done) {
		int n = Punto.values().length, first = (int) tiro(palazzo(key), day, 4, n);
		for (int k = 0; k < n; k++) {
			Punto p = Punto.values()[(first + k) % n];
			if ((done >> p.ordinal() & 1) == 0) {
				return p;
			}
		}
		return Punto.PULIZIA;
	}

	/** The others of the building, for a meeting. Their thousandths and those of the home make a thousand. */
	public static List<Condomino> altri(String key, int mine, int units, long day) {
		List<Condomino> out = new ArrayList<>();
		int left = 1000 - mine;
		for (int k = 0; k < units - 1; k++) {
			int rest = units - 1 - k, share = rest == 1 ? left : Math.clamp(Math.round(left / (double) rest * (0.75 + tiro(palazzo(key), k, 5, 51) / 100.0)), 1, left - (rest - 1));
			left -= share;
			out.add(new Condomino((int) tiro(palazzo(key), k, 6, 1_000_000), share, tiro(palazzo(key), day * 64 + k, 7, 100) < 68, tiro(palazzo(key), k, 8, 100) < 54));
		}
		return out;
	}

	/** How a point of the agenda goes: who is there votes, who thinks well of the player listens to them. */
	public static Esito vota(List<Condomino> others, int mine, int vote, int esteem, Punto what) {
		int yes = 0, no = 0, thousandths = 0, here = 0;
		for (Condomino c : others) {
			if (!c.viene) {
				continue;
			}
			here += c.millesimi;
			// what everybody needs is voted by more; one in ten changes their mind for whom they esteem, the more the better
			boolean says = c.chi % 100 < (c.dicesi ? 78 : 30) + (what.soglia == 334 ? 14 : what == Punto.TETTO ? 12 : 0);
			if (vote == 1 || vote == 2) {
				if (c.chi / 100 % 100 < (esteem - 40) / 2) {
					says = vote == 1;
				}
			}
			yes += says ? 1 : 0;
			no += says ? 0 : 1;
			thousandths += says ? c.millesimi : 0;
		}
		if (vote > 0) {
			boolean says = vote != 2;
			here += mine;
			yes += says ? 1 : 0;
			no += says ? 0 : 1;
			thousandths += says ? mine : 0;
		}
		return new Esito(yes > no && thousandths >= what.soglia, yes, no, thousandths, here, what.soglia);
	}

	/** What a home pays of an expense, by its thousandths. */
	public static long parte(long whole, int thousandths) {
		return Math.round(whole * thousandths / 1000.0 / 10) * 10;
	}

	/** Whether somebody of the building is behind with the fees in a cycle: then the others pay a little more, until it is settled (phase 21 [CI-22]). */
	static boolean moroso(String key, int units, long day) {
		return units >= 6 && tiro(palazzo(key), Math.floorDiv(day, (long) CityCalendar.CYCLE), 12, 100) < 24;
	}

	static Passo giorno(Abitazione a, String key, long day) {
		Conto c = a.condominio();
		List<Bolletta> bills = new ArrayList<>();
		List<Fatto> out = new ArrayList<>();
		if (Math.floorMod(day, (long) QUOTA_OGNI) == tiro(palazzo(key), 0, 1, QUOTA_OGNI)) {
			boolean short_ = moroso(key, a.unita(), day);
			long fee = Math.round(AL_MILLESIMO * (short_ ? 1.15 : 1) * Math.min(a.millesimi(), 250) / 10) * 10;
			if (short_ && !moroso(key, a.unita(), day - QUOTA_OGNI)) {
				out.add(Fatto.di("fondo_corto"));
			}
			bills.add(new Bolletta("condominio", Math.max(600, fee), day + 7, false));
			out.add(Fatto.di("quota_condominio", Math.max(600, fee)));
		}
		if (assemblea(key, day + AVVISO)) {
			c = c.vota(0);
			out.add(Fatto.di("convocazione", ordine(key, day + AVVISO, c.fatti).key(), day + AVVISO));
		}
		if (assemblea(key, day - 1) && c.ultima < day - 1 && day - 1 > 0) { // the evening before: this is how it went
			Punto what = ordine(key, day - 1, c.fatti);
			Esito e = vota(altri(key, a.millesimi(), a.unita(), day - 1), a.millesimi(), c.voto, c.stima, what);
			long part = parte(what.aCasa * a.unita(), a.millesimi());
			out.add(Fatto.di(e.passa ? "verbale_si" : "verbale_no", what.key(), e.si, e.no, e.millesimiSi));
			if (e.passa) {
				bills.add(new Bolletta("straordinaria", part, day + 14, false));
			}
			c = new Conto(0, Math.clamp(c.stima + (c.voto == 0 ? -3 : 2), 0, 100), e.passa ? c.fatti | 1 << what.ordinal() : c.fatti, day - 1);
		}
		// who does not pay gets a letter, then an order of the court, with its costs
		for (Bolletta b : a.bollette()) {
			if (b.voce().equals("condominio") && day == b.scade() + 15) {
				out.add(Fatto.di("diffida"));
			} else if (b.voce().equals("condominio") && day == b.scade() + 30) {
				bills.add(new Bolletta("decreto", DECRETO, day + 7, false));
				out.add(Fatto.di("decreto", DECRETO));
				c = c.stimaPiu(-8);
			}
		}
		// who does not pay the fees is talked about on the stairs
		if (a.bollette().stream().anyMatch(b -> b.voce().equals("condominio") && day > b.scade() + 5)) {
			c = c.stimaPiu(-1);
		}
		return new Passo(c, bills, out);
	}
}
