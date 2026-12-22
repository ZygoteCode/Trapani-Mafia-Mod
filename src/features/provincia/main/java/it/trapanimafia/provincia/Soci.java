package it.trapanimafia.provincia;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.residents.gen.NameBank;
import it.trapanimafia.world.gen.CityHash;

import java.util.List;
import java.util.SplittableRandom;

/** The associations of the towns, as facts (phase 20 [PV-26]): what they are called, who presides, when they need somebody. All invented; the same in every world and on both sides. Pure. */
public final class Soci {
	/** Who presides over one, by name. */
	public record Presidente(String nome, boolean donna, int eta) {
	}

	private static final List<String> BANDE = List.of("Fiati di Ponente", "Ottoni e Scirocco", "Il Passo Lento", "Le Note del Venerdì", "Clarinetti in Salita", "La Marcia Storta", "Tromba e Tramontana", "I Piatti di Casa", "Il Quarto Bemolle", "Gli Ottavi di Rocca", "Il Tamburo Buono", "La Banda del Balcone",
			"Cinque Trombe e un Cane", "Il Fiato Corto", "Le Pause Lunghe", "Il Maestrale Intonato", "La Grancassa Gentile", "Il Trombone in Ritardo", "I Leggii al Vento", "La Prima Fila", "Il Do di Pancia", "Le Chiavi di Sol e Mare", "Il Ritornello", "La Coda del Corteo", "Il Bis");
	private static final List<String> PROLOCO = List.of("Quattro Sedie", "La Chiave del Paese", "Due Passi", "Il Muretto", "La Porta Accanto", "Terza Fontana", "Il Cortile", "Sotto l'Orologio", "La Panca Verde", "Il Balcone di Fronte", "La Strada Larga", "L'Ora del Fresco", "La Piazza Piccola",
			"Il Filo della Luce", "La Scala Bianca", "Casa Aperta", "Il Pozzo", "La Curva Buona", "Tre Lampioni", "Il Vicolo Lungo", "La Tovaglia Stesa", "Il Campanello", "La Buona Sera", "Il Gradino", "La Sedia in Più");

	private Soci() {
	}

	/** The name of one; for who carries the vara, that of the patron. */
	public static String nome(String comune, Associazioni.Tipo what) {
		int n = Comuni.IDS.indexOf(comune);
		return switch (what) {
			case PROLOCO -> "Pro Loco «" + PROLOCO.get(n % PROLOCO.size()) + "»";
			case BANDA -> "Banda «" + BANDE.get(n % BANDE.size()) + "»";
			case PORTATORI -> "Portatori · " + Comuni.of(comune).patrono().nome();
			case SQUADRA -> Torneo.squadra(comune);
		};
	}

	public static Presidente presidente(String comune, Associazioni.Tipo what) {
		SplittableRandom rng = new SplittableRandom(CityHash.mix(comune.hashCode() * 31L + what.ordinal() * 7919L));
		boolean female = rng.nextInt(100) < 42;
		int age = 34 + rng.nextInt(42);
		return new Presidente(NameBank.firstName(female, age, rng) + " " + NameBank.surname(rng), female, age);
	}

	/** Whether it needs its people on a day: the Pro Loco for the food feast, the band on Sundays, the bearers for the patron, the team when it plays at home. */
	public static boolean impegno(String comune, Associazioni.Tipo what, long day) {
		return switch (what) {
			case PROLOCO -> Sagre.di(comune) != null && Sagre.di(comune).on(day);
			case BANDA -> CityCalendar.weekday(day) == 6 && !CityCalendar.solemn(day);
			case PORTATORI -> CityCalendar.cycleDay(day) == Comuni.of(comune).patrono().ciclo();
			case SQUADRA -> {
				Torneo.Gara g = Torneo.oggi(comune, day);
				yield g != null && g.casa().equals(comune);
			}
		};
	}

	/** The next day, from one on, on which it does; -1 when it is not known yet. */
	public static long prossimo(String comune, Associazioni.Tipo what, long day) {
		for (long d = day; d < day + 2L * CityCalendar.CYCLE; d++) {
			if (impegno(comune, what, d)) {
				return d;
			}
		}
		return -1;
	}

	/** How one is called after so many times: 0 a new member, 1 known, 2 one of them, 3 a pillar of it. */
	public static int grado(int times) {
		return times >= 8 ? 3 : times >= 4 ? 2 : times >= 1 ? 1 : 0;
	}
}
