package it.trapanimafia.provincia.pompieri;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.provincia.pompieri.Rapporto.Natura;
import it.trapanimafia.provincia.pompieri.Uscite.Uscita;

import java.util.EnumMap;
import java.util.Map;

/**
 * The 4th of December of the fire brigade (phase 26 [VF-43]), after the programme of the real one: the mass in the Cathedral of San Lorenzo, with the sailors of the harbour office who have the same patron; at half past eleven the laurel
 * wreath to the stone of the fallen in the yard of Milo, and the silence; the figures of the year read in the hall; then one eats together. Nothing of the rite is shown, and nobody jokes. An hour of the game is less than a minute, so that
 * each part lasts longer than the clock says. Pure.
 */
public final class SantaBarbara {
	/** The parts of the morning. */
	public enum Momento {
		NIENTE,
		/** Before the church, in two rows; inside; out again. */
		SAGRATO, MESSA, USCITA,
		/** In the yard: the wreath waits for who carries it; the silence; the figures; the table. */
		CORONA, SILENZIO, BILANCIO, PRANZO
	}

	/** When each part of the morning begins; the last figure is when it is over. */
	static final double SAGRATO = 9.2, MESSA = 9.9, USCITA = 10.7, CORONA = 11.2, POSA = 12.4, BILANCIO = 13.2, PRANZO = 14.4, FINE = 15.8;
	/** For how many days the wreath stays by the stone. */
	static final int RESTA = 3;
	/** Where the wreath waits, where it is laid: beside the stone, that one reads. */
	static final int[] ATTESA = {5727, 812}, POSATA = {5732, 810}, STELE = {5734, 809};

	private SantaBarbara() {
	}

	public static boolean giorno(long day) {
		return CityCalendar.cycleDay(day) == CityCalendar.SANTA_BARBARA_DAY;
	}

	/** What there is at an hour; the silence begins when the wreath has been laid, and that is for who plays: here it is when it would begin by itself. */
	public static Momento momento(long day, double hour) {
		return !giorno(day) || hour < SAGRATO || hour >= FINE ? Momento.NIENTE : hour < MESSA ? Momento.SAGRATO : hour < USCITA ? Momento.MESSA : hour < CORONA ? Momento.USCITA : hour < POSA ? Momento.CORONA : hour < BILANCIO ? Momento.SILENZIO
				: hour < PRANZO ? Momento.BILANCIO : Momento.PRANZO;
	}

	/** Whether the wreath is by the stone because of a day gone by: on the days after. */
	static boolean resta(long day) {
		int c = CityCalendar.cycleDay(day);
		return c > CityCalendar.SANTA_BARBARA_DAY && c < CityCalendar.SANTA_BARBARA_DAY + RESTA;
	}

	/** Where the k-th of the crew stands in the yard: two rows that look at the stone; who commands is before them. */
	static int[] schiera(int k) {
		return k == 0 ? new int[] {5737, 811} : new int[] {5728 + (k - 1) % 5 * 2, 813 + (k - 1) / 5 * 2};
	}

	/** The families and those who are retired, behind them. */
	static int[] famiglie(int k) {
		return new int[] {5729 + k, 817};
	}

	/** Before a church, by the way its door looks: two rows on the two sides of the door. */
	static int[] sagrato(int[] yard, int way, int k) {
		int dx = way == 1 ? 1 : way == 3 ? -1 : 0, dz = way == 2 ? 1 : way == 0 ? -1 : 0, side = k % 2 == 0 ? 1 : -1, along = 2 + k / 2;
		return new int[] {yard[0] + dx * 2 + (dz == 0 ? 0 : side * along), yard[1] + dz * 2 + (dx == 0 ? 0 : side * along)};
	}

	/** The figures of a year: how many calls, of what kind. */
	public record Bilancio(int chiamate, Map<Natura, Integer> per, int bambini, int animali) {
		public int di(Natura n) {
			return per.getOrDefault(n, 0);
		}
	}

	/** Those of a year up to a day, that is not in it: all the calls there have been in all the towns, those of the players among them. */
	public static Bilancio bilancio(long day) {
		Map<Natura, Integer> per = new EnumMap<>(Natura.class);
		int all = 0, children = 0, animals = 0;
		for (long d = Math.max(0, day - CityCalendar.cycleDay(day)); d < day; d++) {
			for (Comuni.Profilo c : Comuni.all()) {
				for (Uscita u : Uscite.del(d, c)) {
					all++;
					per.merge(Rapporto.natura(u.caso()), 1, Integer::sum);
					children += u.caso() == Caso.CHIUSA ? 1 : 0;
					animals += u.caso().animale() ? 1 : 0;
				}
			}
		}
		return new Bilancio(all, per, children, animals);
	}
}
