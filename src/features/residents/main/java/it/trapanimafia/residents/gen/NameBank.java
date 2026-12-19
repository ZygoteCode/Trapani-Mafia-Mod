package it.trapanimafia.residents.gen;

import it.trapanimafia.residents.model.Profession;

import java.util.SplittableRandom;

/**
 * Name pools for generated citizens. First names follow generational fashions in western Sicily;
 * surnames are common in the Trapani area. Surnames notably tied to real organised-crime figures,
 * magistrates, victims or well-known public people were deliberately left out, so that no generated
 * citizen evokes a real person (see docs/NPC_SIMULATION.md).
 */
public final class NameBank {
	private static final String[] MALE_OLD = {"Gaspare", "Baldassare", "Vito", "Salvatore", "Giuseppe", "Antonino", "Leonardo",
			"Ignazio", "Vincenzo", "Francesco", "Pietro", "Rosario", "Michele", "Girolamo", "Alberto", "Nicolò", "Andrea",
			"Giovanni", "Mario", "Filippo", "Benedetto", "Gioacchino", "Domenico", "Carmelo"};
	private static final String[] FEMALE_OLD = {"Rosaria", "Giuseppa", "Vita", "Antonina", "Maria", "Caterina", "Francesca",
			"Rosalia", "Concetta", "Carmela", "Anna", "Giovanna", "Angela", "Gaspara", "Leonarda", "Vincenza", "Grazia", "Lucia",
			"Margherita", "Nicolina", "Benedetta", "Teresa", "Pietra", "Ninfa"};
	private static final String[] MALE_ADULT = {"Giuseppe", "Salvatore", "Antonio", "Francesco", "Vincenzo", "Vito", "Gaspare",
			"Marco", "Fabio", "Massimo", "Roberto", "Daniele", "Andrea", "Fabrizio", "Davide", "Alessandro", "Giovanni",
			"Leonardo", "Paolo", "Stefano", "Gianluca", "Maurizio", "Dario", "Ignazio", "Baldo", "Nicola"};
	private static final String[] FEMALE_ADULT = {"Maria", "Anna", "Giovanna", "Francesca", "Rosalba", "Antonella", "Valentina",
			"Daniela", "Laura", "Simona", "Silvia", "Barbara", "Monica", "Sabrina", "Vita", "Rossella", "Federica", "Elena", "Paola",
			"Manuela", "Giuseppina", "Caterina", "Loredana", "Tiziana"};
	private static final String[] MALE_YOUNG = {"Alessandro", "Lorenzo", "Matteo", "Gabriele", "Giuseppe", "Francesco", "Mattia",
			"Andrea", "Leonardo", "Christian", "Gaspare", "Vito", "Samuele", "Riccardo", "Simone", "Federico", "Tommaso",
			"Salvatore", "Antonino", "Pietro", "Emanuele", "Davide", "Nicolò", "Giorgio"};
	private static final String[] FEMALE_YOUNG = {"Giulia", "Martina", "Sofia", "Chiara", "Aurora", "Alessia", "Sara", "Giorgia",
			"Federica", "Ludovica", "Noemi", "Rebecca", "Francesca", "Vittoria", "Ginevra", "Asia", "Gaia", "Marta", "Ilenia",
			"Roberta", "Miriam", "Rosaria", "Vita", "Elisa"};
	private static final String[] SURNAMES = {"Adragna", "Aiello", "Alestra", "Amodeo", "Angileri", "Augugliaro", "Barbera",
			"Barraco", "Bertolino", "Bianco", "Bica", "Bonfiglio", "Bongiorno", "Bosco", "Burgarella", "Butera", "Calamia",
			"Campo", "Canino", "Caradonna", "Carollo", "Castiglione", "Catalano", "Cerniglia", "Ciaravino", "Cipponeri", "Corso",
			"Costa", "Culcasi", "D'Angelo", "D'Amico", "Di Bella", "Di Girolamo", "Di Marco", "Di Stefano", "Ditta", "Errante",
			"Fazio", "Fiorino", "Fodale", "Gandolfo", "Garaffa", "Genna", "Giacalone", "Giliberti", "Giurlanda", "Grammatico",
			"Guaiana", "Guarano", "La Commare", "La Grassa", "La Porta", "Lombardo", "Lucido", "Maltese", "Mannina", "Manzo",
			"Marino", "Martinico", "Mazzara", "Milazzo", "Minaudo", "Noto", "Occhipinti", "Orlando", "Pace", "Pappalardo",
			"Parrinello", "Peralta", "Piazza", "Pipitone", "Poma", "Pollina", "Pugliese", "Randazzo", "Rizzo", "Romano",
			"Ruggirello", "Russo", "Salerno", "Sammartano", "Sanfilippo", "Scalabrino", "Schifano", "Sciacca", "Scuderi",
			"Sparla", "Stabile", "Tilotta", "Todaro", "Torrente", "Valenti", "Vento", "Venza", "Vultaggio", "Zinna"};
	/** Sicilian "ingiurie" (nicknames). Common descriptive forms; regional spelling varies. */
	private static final String[] NICK_GENERIC = {"'u Biondu", "'u Russu", "'u Siccu", "'u Longu", "'u Nicu", "'u Baruni",
			"'u Picciriddu", "'u Grossu"};
	private static final String[] NICK_GENERIC_F = {"'a Bionda", "'a Russa", "'a Sicca", "'a Nica", "'a Baronessa"};

	private NameBank() {
	}

	/** Every first name of the pools, for the tests. */
	static java.util.Set<String> firstNames() {
		java.util.Set<String> out = new java.util.TreeSet<>();
		for (String[] pool : new String[][]{MALE_OLD, FEMALE_OLD, MALE_ADULT, FEMALE_ADULT, MALE_YOUNG, FEMALE_YOUNG}) {
			out.addAll(java.util.List.of(pool));
		}
		return out;
	}

	public static String firstName(boolean female, int age, SplittableRandom rng) {
		String[] pool = age >= 65 ? (female ? FEMALE_OLD : MALE_OLD) : age >= 30 ? (female ? FEMALE_ADULT : MALE_ADULT)
				: (female ? FEMALE_YOUNG : MALE_YOUNG);
		return pool[rng.nextInt(pool.length)];
	}

	public static String surname(SplittableRandom rng) {
		return SURNAMES[rng.nextInt(SURNAMES.length)];
	}

	/** About a quarter of adults carry an ingiuria, often from their trade. */
	public static String nickname(Profession job, boolean female, int age, SplittableRandom rng) {
		if (age < 16 || rng.nextInt(4) != 0) {
			return "";
		}
		String trade = switch (job) {
			case PESCATORE, PESCIVENDOLO -> female ? "'a Pisciara" : "'u Pisciaru";
			case PARRUCCHIERE -> female ? "" : "'u Varveri";
			case PANETTIERE -> female ? "'a Furnara" : "'u Furnaru";
			case MACELLAIO -> "'u Chianchieri";
			case COMMERCIANTE, TABACCAIO -> female ? "'a Putiara" : "'u Putiaru";
			case INSEGNANTE -> female ? "'a Prufissurissa" : "'u Prufissuri";
			case MEDICO, FARMACISTA -> female ? "'a Dutturissa" : "'u Dutturi";
			case MURATORE -> "'u Muraturi";
			case PORTUALE, GUARDIA_COSTIERA -> female ? "" : "'u Marinaru";
			default -> "";
		};
		if (!trade.isEmpty() && rng.nextInt(3) != 0) {
			return trade;
		}
		String[] pool = female ? NICK_GENERIC_F : NICK_GENERIC;
		return pool[rng.nextInt(pool.length)];
	}
}
