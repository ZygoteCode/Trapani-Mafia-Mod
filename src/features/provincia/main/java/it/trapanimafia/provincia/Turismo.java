package it.trapanimafia.provincia;

import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Comuni.Problema;
import it.trapanimafia.core.provincia.Folla;
import it.trapanimafia.core.provincia.Marine;
import it.trapanimafia.core.provincia.Tempo;

import java.util.TreeMap;

/**
 * What the crowd of the summer does to a comune, and what who governs does about it (phase 20 [PV-18]): on the first day the car parks are full the mayor sets up a shuttle from a car park
 * outside the town, or counts the places on the beach, or both, or waits for September; in the autumn everything is put away. The crowd itself is {@link Folla}. Pure.
 */
public final class Turismo {
	/** What a mayor may do: a shuttle, a beach with so many places and no more. */
	public static final String NAVETTA = "navetta", CHIUSO = "chiuso";

	public static final class Dati {
		/** By comune: what is on this season, one or two of the measures with a blank between them; empty when it has been decided to do nothing. */
		public TreeMap<String, String> misure = new TreeMap<>();
	}

	private Turismo() {
	}

	private static boolean in(StatoProvincia s, String comune, String what) {
		return s.turismo.misure.getOrDefault(comune, "").contains(what);
	}

	/** Whether the shuttle of a comune runs. */
	public static boolean navetta(StatoProvincia s, String comune) {
		return in(s, comune, NAVETTA);
	}

	/** Whether the places on the beach of a comune are counted and there are none left: from ten to five on the days the town is full. */
	public static boolean finiti(StatoProvincia s, Comuni.Profilo c, long day, double hour) {
		return in(s, c.id(), CHIUSO) && Folla.di(c, day) >= Folla.PIENO && hour >= 10 && hour < 17;
	}

	/** What the crowd of a day takes from how the problem stands, and what the measures give back. */
	static double peso(StatoProvincia s, Comuni.Profilo c, long day) {
		String what = s.turismo.misure.getOrDefault(c.id(), "");
		return 8 - Math.max(0, Folla.di(c, day) - 40) * 0.42 + (what.isEmpty() ? 0 : what.contains(" ") ? 11 : 7);
	}

	/** What a mayor decides on the first full day. */
	static String decide(Comuni.Profilo c, Amministrazione.Stile way, double index) {
		if (Marine.di(c.id()) == null || c.id().equals("erice")) { // no sand of its own: Erice is a mountain, and its beach is that of the city
			return "";
		}
		boolean besieged = Folla.culmine(c) >= 110;
		boolean shuttle = besieged || way.forte == Problema.TURISMO || index < 40;
		boolean counted = besieged && way.debole != Problema.TURISMO || way.forte == Problema.TURISMO && index < 45;
		return shuttle && counted ? NAVETTA + " " + CHIUSO : shuttle ? NAVETTA : counted ? CHIUSO : "";
	}

	static void avanza(StatoProvincia s, long day) {
		int month = Tempo.mese(day);
		for (Comuni.Profilo c : Comuni.all()) {
			if (!Folla.meta(c) || c.id().equals("trapani")) {
				continue;
			}
			String now = s.turismo.misure.get(c.id());
			int crowd = Folla.di(c, day);
			if (month >= 10 || month <= 4) {
				if (now != null) {
					s.turismo.misure.remove(c.id());
					if (!now.isEmpty()) {
						s.fatto(day, c.id(), "turismo_fine");
					}
				}
			} else if (crowd >= Folla.PIENO) {
				if (now == null) {
					StatoProvincia.Paese p = s.paesi.get(c.id());
					String what = decide(c, Elezioni.candidato(c, p.nascita, p.candidato).stile(), p.indice(Problema.TURISMO));
					s.turismo.misure.put(c.id(), what);
					s.fatto(day, c.id(), what.isEmpty() ? "turismo_attesa" : what.contains(" ") ? "turismo_misure" : "turismo_" + what);
				} else if (crowd >= 100) {
					s.fatto(day, c.id(), "turismo_pieno", String.valueOf(Folla.coda(c, day, 10.5)));
				}
			}
		}
	}
}
