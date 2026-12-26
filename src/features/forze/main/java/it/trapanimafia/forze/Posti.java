package it.trapanimafia.forze;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.residents.model.Gesto;

import java.util.ArrayList;
import java.util.List;

/**
 * A working day in the yard (phase 28 [FA-3, FA-6, FA-22]): who is where at every hour, counted from the one who commands. Flag at eight, then each at their work (a lesson, the workshop, the office, the gymnasium, the strip of sand, the drill), a
 * coffee at ten, two turns at table, the roll call at two, and home at half past four. The columns are those of {@link it.trapanimafia.world.gen.monument.ZonaMilitare}. An invention of the game. Pure.
 */
public final class Posti {
	public enum Cosa {
		SCHIERATO, COMANDO, UFFICIO, CATTEDRA, LEZIONE, OFFICINA, CUCINA, PALESTRA, PERCORSO, MARCIA, MENSA, PAUSA;

		public String key() {
			return "trapani_mafia.forze.cosa." + name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	/**
	 * A place in the yard.
	 *
	 * @param u     to the right of the gate
	 * @param piano 0 on the ground, 1 upstairs
	 * @param verso the way one looks: 0 in, 1 right, 2 towards the gate, 3 left
	 */
	public record Posto(int u, int piano, int v, int verso, Cosa cosa, boolean siede) {
	}

	/** The hours of a day of work. */
	static final double ENTRA = 7.5, SCHIERA = 7.85, ROMPE = 8.55, CAFFE = 10.2, RIPRENDE = 10.5, PRIMO = 12.5, SECONDO = 13.1, SPARECCHIA = 13.7, ADUNATA = 13.95, TORNA = 14.35, ESCE = 16.3;

	private static final int[][] BANCHI = new int[12][], TAVOLI = new int[12][];
	/** {u, v, the way}: at the benches of the shed, in the kitchen, on the mats, on the sand. */
	private static final int[][] OFFICINA = {{-27, 14, 3}, {-27, 24, 3}, {-26, 19, 3}, {-26, 29, 3}}, CUCINA = {{27, 17, 1}, {27, 15, 1}}, PALESTRA = {{22, 24, 1}, {26, 24, 3}, {23, 27, 1}, {26, 27, 1}, {24, 30, 2}, {27, 30, 3}},
			SABBIA = {{-25, 9, 2}, {-20, 9, 2}, {-17, 9, 2}, {-23, 7, 1}, {-13, 8, 3}},
			CHIACCHIERE = {{-3, 34, 1}, {-1, 34, 3}, {3, 34, 1}, {5, 34, 3}, {9, 35, 1}, {11, 35, 3}, {-5, 33, 1}, {-9, 35, 3}, {18, 20, 1}, {18, 22, 1}, {-18, 25, 3}, {-18, 15, 3}, {13, 33, 0}, {15, 34, 3}, {19, 28, 2}, {-15, 35, 1}, {-16, 34, 0}, {2, 36, 2}, {-2, 36, 2}, {17, 35, 3}, {-19, 34, 1}, {19, 34, 3}, {7, 36, 2},
					{-7, 36, 2}, {-11, 34, 1}, {18, 17, 0}, {-18, 20, 2}, {15, 36, 2}, {-14, 36, 2}, {18, 25, 0}, {-18, 30, 1}, {12, 36, 2}};

	static {
		for (int k = 0; k < 12; k++) {
			BANCHI[k] = new int[] {new int[] {-12, -10, -8}[k % 3], new int[] {41, 44, 39, 46}[k / 3], 3};
			TAVOLI[k] = k < 4 ? new int[] {22 + k, 13, 0} : k < 8 ? new int[] {18 + k, 17, 2} : new int[] {14 + k, 18, 0};
		}
	}

	private Posti() {
	}

	/** Where the one with the number {@code k} of {@code n} is, or null when they are not in: 0 commands. */
	public static Posto di(int k, int n, long day, double hour) {
		if (k < 0 || k >= n || !Orario.feriale(day) || hour < ENTRA + (k * 7 % 6) * 0.05 || hour >= ESCE + (k * 5 % 6) * 0.05) {
			return null;
		}
		if (hour >= SCHIERA && hour < ROMPE || hour >= ADUNATA && hour < TORNA) {
			return schierato(k);
		}
		if (hour < SCHIERA || hour >= CAFFE && hour < RIPRENDE && k > 2 || hour >= SPARECCHIA && hour < ADUNATA) {
			return pausa(k);
		}
		boolean cooks = k == 5 || k == 6;
		if (hour >= PRIMO && hour < SPARECCHIA && !cooks) {
			// two turns of twelve: whoever is not at table is outside with the others
			int turn = hour < SECONDO ? 0 : 1, seat = k / 2 - (k > 6 ? 1 : 0);
			return k % 2 == turn && seat < TAVOLI.length ? new Posto(TAVOLI[seat][0], 0, TAVOLI[seat][1], TAVOLI[seat][2], Cosa.MENSA, true) : pausa(k);
		}
		return lavoro(k, n, day, hour);
	}

	/** In ranks before the flag, looking at it; who commands on their own before them. */
	private static Posto schierato(int k) {
		return k == 0 ? new Posto(0, 0, 26, 0, Cosa.SCHIERATO, false) : new Posto(-9 + 2 * ((k - 1) % 10), 0, 23 - 2 * ((k - 1) / 10), 0, Cosa.SCHIERATO, false);
	}

	private static Posto pausa(int k) {
		int[] at = CHIACCHIERE[k % CHIACCHIERE.length];
		return new Posto(at[0], 0, at[1], at[2], Cosa.PAUSA, false);
	}

	private static Posto lavoro(int k, int n, long day, double hour) {
		switch (k) {
			case 0 -> {
				return new Posto(9, 1, 39, 0, Cosa.COMANDO, true);
			}
			case 1 -> {
				return new Posto(11, 0, 43, 3, Cosa.UFFICIO, true);
			}
			case 2 -> {
				return new Posto(-14, 0, 41, 1, Cosa.CATTEDRA, false);
			}
			case 3, 4 -> {
				int[] at = OFFICINA[k - 3 + (hour > 12 ? 2 : 0)];
				return new Posto(at[0], 0, at[1], at[2], Cosa.OFFICINA, false);
			}
			case 5, 6 -> {
				int[] at = CUCINA[k - 5];
				return new Posto(at[0], 0, at[1], at[2], Cosa.CUCINA, false);
			}
			default -> {
			}
		}
		int group = gruppo(k, day, hour), before = 0;
		for (int j = 7; j < k; j++) {
			before += gruppo(j, day, hour) == group ? 1 : 0;
		}
		int[][] places = group == 0 ? BANCHI : group == 1 ? PALESTRA : group == 2 ? SABBIA : null;
		if (places != null && before < places.length) {
			int[] at = places[before];
			return new Posto(at[0], 0, at[1], at[2], group == 0 ? Cosa.LEZIONE : group == 1 ? Cosa.PALESTRA : Cosa.PERCORSO, group == 0);
		}
		// two files that march up and down the ground: one length every eighth of an hour
		double way = (hour * 8) % 2, along = way < 1 ? way : 2 - way;
		return new Posto(-12 + (int) Math.round(18 * along) - (before / 2) * 2 * (way < 1 ? 1 : -1), 0, 17 + before % 2 * 2 + (places == null ? 0 : 5), way < 1 ? 1 : 3, Cosa.MARCIA, false);
	}

	/** Which of the four things somebody without a trade of their own does in these two hours: 0 a lesson, 1 the gymnasium, 2 the sand, 3 the drill. */
	private static int gruppo(int k, long day, double hour) {
		int slot = hour < CAFFE ? 0 : hour < PRIMO ? 1 : 2;
		return (int) Math.floorMod(k + slot + day, 4L);
	}

	/** What the hands do there. */
	public static Gesto gesto(Posto p, long day, double hour) {
		return switch (p.cosa) {
			case SCHIERATO -> hour >= 8 && hour < 8 + Orario.SALE ? Gesto.SALUTO_MILITARE : Gesto.SULL_ATTENTI;
			case COMANDO, UFFICIO -> Gesto.SCRIVE;
			case CATTEDRA -> Gesto.CHIACCHIERA;
			case LEZIONE -> Gesto.SCRIVE;
			case OFFICINA, CUCINA -> Gesto.LAVORA_AL_BANCO;
			case PALESTRA, PERCORSO -> Gesto.GINNASTICA;
			case MARCIA -> null;
			case MENSA -> Gesto.MANGIA;
			case PAUSA -> CityCalendar.weekday(day) == 4 ? Gesto.CHIACCHIERA : Gesto.BRACCIA_CONSERTE;
		};
	}

	/** What is on the head: the fez in ranks and out of doors for a bersagliere, nothing at a table or on a mat. */
	public static Accessorio testa(Posto p, boolean air, boolean fez) {
		return switch (p.cosa) {
			case SCHIERATO, MARCIA, PAUSA, OFFICINA -> air ? Accessorio.BUSTINA_AVIERE : fez && p.cosa != Cosa.OFFICINA ? Accessorio.FEZ_BERSAGLIERE : Accessorio.BERRETTO_MIMETICO;
			default -> null;
		};
	}

	/** Everybody who is in at an hour. */
	public static List<Posto> tutti(int n, long day, double hour) {
		List<Posto> out = new ArrayList<>();
		for (int k = 0; k < n; k++) {
			Posto p = di(k, n, day, hour);
			if (p != null) {
				out.add(p);
			}
		}
		return out;
	}
}
