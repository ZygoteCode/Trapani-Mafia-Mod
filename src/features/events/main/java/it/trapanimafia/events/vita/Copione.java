package it.trapanimafia.events.vita;

import java.util.List;

/**
 * A little conversation of the groups of the phone (leftover of the fourth phase): who says each line, by a letter (the mother, the father, a brother or a sister; the three neighbours), and who
 * replies to each of the answers one can give. The words are in the lang files: {@code trapani_mafia.gruppi.<kind>.<name>.<line>}, {@code r} the answers, {@code e} the replies.
 *
 * @param giorno the weekday it happens on, or -1
 */
record Copione(String gruppo, String nome, String voci, String repliche, int giorno, double dalle, double alle) {
	static final List<Copione> TUTTI = List.of(
			new Copione("famiglia", "pranzo", "MFPM", "MM", 6, 8.5, 11),
			new Copione("famiglia", "foto", "PFPM", "PP", -1, 18.5, 21),
			new Copione("famiglia", "internet", "MFMP", "PM", -1, 16, 20),
			new Copione("famiglia", "panni", "MPMF", "MM", -1, 9, 12),
			new Copione("famiglia", "catena", "MFPM", "MM", -1, 10, 19),
			new Copione("famiglia", "banca", "PFPMP", "PP", -1, 10, 18),
			new Copione("famiglia", "zii", "MFMP", "MM", 4, 17, 20),
			new Copione("famiglia", "melanzane", "MPMP", "MM", 3, 8, 11),
			new Copione("famiglia", "gatto", "FMPM", "PM", -1, 18, 21.5),
			new Copione("famiglia", "notte", "PMPF", "MM", -1, 21, 22.5),
			new Copione("famiglia", "scirocco", "MPFP", "MM", -1, 11, 16),
			new Copione("famiglia", "foto_antica", "MFMP", "MM", 1, 17, 21),
			new Copione("condominio", "ascensore", "123", "13", -1, 8, 12),
			new Copione("condominio", "lenzuola", "121", "12", -1, 9, 13),
			new Copione("condominio", "pacco", "31231", "32", -1, 12, 18),
			new Copione("condominio", "riunione", "123", "13", -1, 17, 20),
			new Copione("condominio", "trapano", "2121", "21", -1, 14, 16),
			new Copione("condominio", "gatto_portone", "323", "32", -1, 18, 21),
			new Copione("condominio", "luce", "121", "31", -1, 19, 22),
			new Copione("condominio", "sarde", "21213", "11", -1, 18.5, 20.5),
			new Copione("condominio", "auguri", "3123", "32", -1, 9, 12),
			new Copione("condominio", "cassetta", "132", "13", -1, 10, 17));

	String chiave(String what) {
		return "trapani_mafia.gruppi." + gruppo + "." + nome + "." + what;
	}

	static Copione di(String group, String name) {
		for (Copione c : TUTTI) {
			if (c.gruppo.equals(group) && c.nome.equals(name)) {
				return c;
			}
		}
		return null;
	}

	/** Those of a group that fit a day of the week. */
	static List<Copione> di(String group, int weekday) {
		return TUTTI.stream().filter(c -> c.gruppo.equals(group) && (c.giorno < 0 || c.giorno == weekday)).toList();
	}
}
