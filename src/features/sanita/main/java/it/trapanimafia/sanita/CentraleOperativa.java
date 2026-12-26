package it.trapanimafia.sanita;

import java.util.Set;

/**
 * The operations centre of Palermo and Trapani (phase 27 [OS-3]): from how grave it is and from how far, which ambulance goes and with which code; with the two graver codes the lamps and the siren are on. When the nearest has no doctor on
 * board and it is a red code, the car of the doctor goes too, from the city. It says what it does and how long it takes, never a diagnosis. Pure.
 */
public final class CentraleOperativa {
	/** The colour a call is given on the telephone. */
	public enum Codice {
		BIANCO, VERDE, GIALLO, ROSSO;

		public boolean sirena() {
			return this == GIALLO || this == ROSSO;
		}

		public static Codice di(int livello) {
			return switch (livello) {
				case 1 -> ROSSO;
				case 2, 3 -> GIALLO;
				case 4 -> VERDE;
				default -> BIANCO;
			};
		}

		public String key() {
			return "trapani_mafia.sanita.codice." + name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	/**
	 * What the centre has decided.
	 *
	 * @param k          which ambulance of the post
	 * @param medico     whether a doctor is on board; {@code declassata} whether there should have been one
	 * @param automedica whether the car of the doctor goes too
	 * @param minuti     what the operator says; {@code secondi} how long one waits in the game before one sees it
	 */
	public record Assegnazione(Postazione da, int k, boolean medico, boolean declassata, boolean automedica, Codice codice, int minuti, int secondi) {
		public String mezzo() {
			return da.mezzo(k);
		}
	}

	/** How many kilometres farther an ambulance with who is needed may come from. */
	private static final double GIRO = 6, AUTO_MEDICA = 16;
	/** Where the car of the doctor waits: at the hospital of the city, in the day and in the evening. */
	static final String AUTO = "tp2", MEZZO_AUTO = "automedica";

	private CentraleOperativa() {
	}

	/** Which ambulance goes. @param fuori the names of those that are out. @return null when none is free: one waits */
	public static Assegnazione assegna(double x, double z, int livello, Set<String> fuori, long day, double hour) {
		Codice code = Codice.di(livello);
		boolean island = isola(x, z);
		Postazione best = null;
		int which = 0;
		double least = Double.MAX_VALUE;
		for (Postazione p : Postazione.tutte()) {
			if (p.isola() != island || island && p.km(x, z) > 45) {
				continue;
			}
			for (int k = 0; k < p.sigle().size(); k++) {
				if (fuori.contains(p.mezzo(k))) {
					continue;
				}
				boolean doctor = p.medico(k, day, hour);
				// for a light thing the ambulances with a doctor are left where they are, for a grave one those without come a little later
				double cost = p.km(x, z) + (code.sirena() == doctor ? 0 : code == Codice.ROSSO ? 1.5 : GIRO / 2);
				if (cost < least) {
					least = cost;
					best = p;
					which = k;
				}
			}
		}
		if (best == null) {
			return null;
		}
		boolean doctor = best.medico(which, day, hour);
		Postazione car = Postazione.di(AUTO);
		boolean both = code == Codice.ROSSO && !doctor && !island && car != null && car.km(x, z) < AUTO_MEDICA && !fuori.contains(MEZZO_AUTO) && hour >= 8 && hour < 23;
		double km = best.km(x, z);
		return new Assegnazione(best, which, doctor, best.declassata(which, day, hour), both, code, minuti(km, code), secondi(km));
	}

	/** Whether a place is on one of the islands; on a pier or in the water, where there is no comune, as the nearest post is. */
	static boolean isola(double x, double z) {
		it.trapanimafia.core.provincia.Comuni.Profilo c = it.trapanimafia.core.provincia.Comuni.at(x, z);
		return c != null ? c.zona().equals("isole") : Postazione.tutte().stream().min(java.util.Comparator.comparingDouble(p -> p.km(x, z))).map(Postazione::isola).orElse(false);
	}

	/** What the operator says: two minutes to set off, then the road, a third longer than the crow's way; with the siren on forty an hour in town and more than seventy outside. */
	public static int minuti(double km, Codice code) {
		double road = km * 1.35, town = Math.min(3, road), out = road - town;
		double slow = code.sirena() ? 1 : 1.35;
		return (int) Math.max(3, Math.round(2 + slow * (town * 1.5 + out * 0.82)));
	}

	/** How many seconds one waits before it is in sight: the minutes of the road go by faster than the others. */
	public static int secondi(double km) {
		return (int) Math.round(Math.min(58, 14 + km * 2.1));
	}
}
