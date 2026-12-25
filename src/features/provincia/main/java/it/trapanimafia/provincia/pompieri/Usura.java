package it.trapanimafia.provincia.pompieri;

import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.provincia.Piazze;
import it.trapanimafia.vehicles.VehicleType;

import java.util.List;

/**
 * How much the pumper of a station has been used (phase 26 [VF-41]): the kilometres of its calls, the hours of its pump, the mud and the soot on it. When it is time it goes to the workshop for a day, and is as good
 * as new; who leaves it for later may be left on the road. The figures are of the game. Saved as its fields. Pure.
 */
public final class Usura {
	/** After how many kilometres, how many hours of the pump, how many days at the most it is serviced. */
	static final int CHILOMETRI = 900, ORE = 30, GIORNI = 56;
	/** From how much the board says so, from how much it may stop on the road, how dirty it is worth a wash; of a hundred. */
	public static final int AVVISA = 60, RISCHIO = 85, SPORCO = 30;
	/** No more than so many days are looked back at. */
	private static final int INDIETRO = 28;

	public double km, ore;
	public int sporco;
	/** The last day that was counted, that of the last service, the day somebody has asked for it, or -1. */
	public long giorno = -1, tagliando = -1, chiesto = -1;

	/** How far it is from new, of a hundred: a hundred is the day it goes in. */
	public int percento(long day) {
		double time = tagliando < 0 ? 0 : (day - tagliando) / (double) GIORNI;
		return (int) Math.round(Math.min(150, 100 * Math.max(time, km / CHILOMETRI + ore / ORE)));
	}

	/** The days since go by: the calls of each, the rain that washes a little. @return the day it was in the workshop last, among these, or -1 */
	public long avanza(Sedi.Sede s, long day) {
		if (giorno < 0) { // as one finds it: not new, not old
			giorno = day - 1 - Math.floorMod(s.id().hashCode(), 9);
			tagliando = giorno;
		}
		long in = -1;
		for (long d = Math.max(giorno + 1, day - INDIETRO); d <= day; d++) {
			if (chiesto == d || percento(d) >= 100) {
				tagliato(d);
				in = d;
				continue;
			}
			for (Comuni.Profilo c : Sedi.zona(s)) {
				int[] at = Piazze.centro(c.id());
				for (Uscite.Uscita u : Uscite.del(d, c)) {
					if (u.caso().mezzi.contains(VehicleType.AUTOPOMPA)) {
						guida(2 * s.km(at[0], at[1]) * 1.3);
						lavora(u.caso());
					}
				}
			}
			if (Tempo.di(d).pioggia() > 2) {
				sporco = Math.max(0, sporco - 12);
			}
		}
		giorno = Math.max(giorno, day);
		return in;
	}

	/** So many kilometres more. */
	public void guida(double more) {
		km += Math.max(0, more);
		sporco = (int) Math.min(100, sporco + Math.max(0, more) * 0.12);
	}

	/** A call: the pump runs where something burns, the mud is where there is no road. */
	public void lavora(Caso what) {
		ore += what.fuoco() ? 0.6 : 0.1;
		sporco = Math.min(100, sporco + (what.fuoco() ? 14 : what.dove == Caso.Dove.CAMPO || what.dove == Caso.Dove.STRADA ? 9 : 3));
	}

	/** The day in the workshop. */
	public void tagliato(long day) {
		km = ore = 0;
		tagliando = day;
		chiesto = -1;
	}

	/** It is clean: what is clean lasts a little longer. */
	public void lavato() {
		sporco = 0;
		km *= 0.97;
	}

	/** Whether it may leave somebody on the road today: only when it should have gone in. */
	public boolean rischia(long day) {
		return percento(day) >= RISCHIO;
	}

	// ------------------------------------------------------------------ the wash

	/** The four sides of a truck, and what is done to each, one after the other. */
	public enum Lato {
		MUSO, DESTRA, CODA, SINISTRA
	}

	public static final List<String> GESTI = List.of("insapona", "spazzola", "sciacqua");

	/** A wash that is going on: how far each side is. */
	public static final class Lavaggio {
		final int[] fatti = new int[Lato.values().length];

		/** Another thing is done to a side. @return which, by its place in {@link #GESTI}, or -1 when that side is clean already */
		public int tocca(Lato side) {
			return fatti[side.ordinal()] >= GESTI.size() ? -1 : fatti[side.ordinal()]++;
		}

		public boolean pulito() {
			for (int n : fatti) {
				if (n < GESTI.size()) {
					return false;
				}
			}
			return true;
		}

		public int quanti() {
			int sum = 0;
			for (int n : fatti) {
				sum += n;
			}
			return sum;
		}
	}
}
