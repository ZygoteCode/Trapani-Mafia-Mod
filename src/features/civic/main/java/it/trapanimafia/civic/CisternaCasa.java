package it.trapanimafia.civic;

/**
 * The tank of a home (phase 19 [UL-6]); pure. Its size is that of the biggest tank by the door (half a cubic metre in the old blocks of flats that have
 * nothing better, one or two with the bigger tanks of the hardware shop); it fills from the mains when the quarter has water and empties with the use of who
 * lives there: about eight litres an hour each, five when the town is asked to save. With the autoclave the pressure is good even from an empty mains.
 */
final class CisternaCasa {
	/** The share of the tank of the old blocks of flats, where nothing better is by the door. */
	static final int OLD = TurniIdrici.NO_TANK;

	/** A tank: how many litres it holds and how many it has. */
	record Cisterna(int capacity, double level) {
		Cisterna {
			level = Math.clamp(level, 0, capacity);
		}

		/** How full it is, from 0 to 1. */
		double share() {
			return capacity == 0 ? 0 : level / capacity;
		}

		boolean empty() {
			return level < 1;
		}
	}

	private CisternaCasa() {
	}

	/** The capacity of a tank piece of the furniture, or 0 for a piece that is no tank. */
	static int capacity(String piece) {
		return TurniIdrici.TANKS.getOrDefault(piece, 0);
	}

	/** The tank after some hours: filled from the mains when the quarter has water (twice as fast with the autoclave), emptied by who lives there, more slowly when they save. */
	static Cisterna step(Cisterna c, int people, boolean water, boolean saving, boolean pump, double hours) {
		double use = people * (saving ? TurniIdrici.USE_SAVING : TurniIdrici.USE) * hours;
		double fill = water ? TurniIdrici.REFILL * (pump ? 2 : 1) * hours : 0;
		return new Cisterna(c.capacity(), c.level() + fill - use);
	}

	/** Whether the taps of the home give water: the mains, or the tank while it has some. */
	static boolean flows(Cisterna c, boolean water) {
		return water || !c.empty();
	}
}
