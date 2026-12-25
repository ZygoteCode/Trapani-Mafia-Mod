package it.trapanimafia.events.chiesa;

import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.gen.CityHash;

import java.util.List;

/**
 * How hard it is for a family to get to the end of the month (phase 23 [CC-19]), from nothing to a hundred: what comes in for each of them, who lives alone at a great age, the children, the heating in
 * winter, and what falls on anybody for some weeks: a job that ends, an illness. It is of the families, never of a quarter, and nobody in the game reads it aloud. Pure.
 */
public final class Fragilita {
	/** From where on a family is one of those a parish looks after. */
	public static final int FRAGILE = 60;
	/** What a person needs in a month, in cents; how long a bad time lasts, in days, and how often it comes, in a hundred. */
	private static final double BISOGNO = 78_000;
	private static final int PERIODO = 14, DISGRAZIE = 6;

	private Fragilita() {
	}

	public static int indice(List<Resident> home, long day) {
		if (home.isEmpty()) {
			return 0;
		}
		double in = 0, heads = 0;
		int children = 0, old = 0;
		for (Resident r : home) {
			in += r.profession().monthlyIncomeCents();
			int age = r.identity().age();
			heads += heads == 0 ? 1 : age < 14 ? 0.35 : 0.55; // the first one costs more: the rent and the light are the same
			children += age < 18 ? 1 : 0;
			old += age >= 74 ? 1 : 0;
		}
		long house = home.getFirst().home().buildingRef() * 31 + home.getFirst().home().household() * 7_919L + home.getFirst().home().floor();
		double index = 61 - 33 * in / (heads * BISOGNO);
		index += home.size() == 1 && old == 1 ? 12 : 0;
		index += children >= 3 ? 9 : 0;
		int month = Tempo.mese(day);
		index += month == 12 || month <= 2 ? 6 : 0;
		index += Math.floorMod(CityHash.mix(house), 21L) - 10;
		index += disgrazia(house, day) ? 34 : 0;
		return (int) Math.clamp(Math.round(index), 0, 100);
	}

	/** Whether these are bad weeks for a home. */
	static boolean disgrazia(long house, long day) {
		return Math.floorMod(CityHash.mix(house ^ Math.floorDiv(day, PERIODO) * 104_729L), 100L) < DISGRAZIE;
	}
}
