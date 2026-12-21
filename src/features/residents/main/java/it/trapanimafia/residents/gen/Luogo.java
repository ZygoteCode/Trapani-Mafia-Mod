package it.trapanimafia.residents.gen;

import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.world.city.CityEnums;

import java.util.Map;

/**
 * Where a census is made ({@link CensusGenerator}): which part of a dataset it takes, and how people live in each place of it. The city of Trapani is one, by its quarters;
 * the towns of the province are the others (phase 20 [PV-2, PV-43], {@link it.trapanimafia.residents.sim.Paesani}).
 */
public interface Luogo {
	/**
	 * How people live in a place.
	 *
	 * @param lived      of a hundred flats, how many somebody lives in all the year
	 * @param households of a hundred families: one person, a couple, a couple with children, one parent, three generations, an old couple
	 * @param work       how much easier than in the province it is to have a job
	 * @param trades     what they do who have no shop or office of the map to work in, with their weights
	 * @param old        whether its people are older than elsewhere
	 */
	record Vita(int lived, int[] households, double work, Map<Profession, Integer> trades, boolean old) {
	}

	/** Whether something of the map belongs to it, by its flags and where it is, in blocks. */
	boolean here(int flags, double x, double z);

	Vita life(int x, int z);

	/** Whether nobody may live in a house, by its number (LotLife.seme): an old one the town gives away (phase 20 [PV-17]). */
	default boolean vuota(long seme) {
		return false;
	}

	/** The middle of the town a place is in, {x, z}, where its people go of an evening; null where every quarter has its own. */
	default int[] heart(int x, int z) {
		return null;
	}

	/** The comune of Trapani, quarter by quarter. */
	Luogo TRAPANI = new Luogo() {
		@Override
		public boolean here(int flags, double x, double z) {
			return (flags & CityEnums.FLAG_IN_COMUNE) != 0;
		}

		@Override
		public Vita life(int x, int z) {
			return Quartiere.at(x, z).life;
		}
	};
}
