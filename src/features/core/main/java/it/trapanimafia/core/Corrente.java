package it.trapanimafia.core;

/**
 * Whether there is no electricity at a place (phase 32 [AD-3]): asked by what works with it, the lights at the crossings, the lifts, the lamps of the houses, the freezers of who sells ice cream; answered by who keeps the lamp posts of
 * the town. A fault of the network, never anybody's doing.
 */
public final class Corrente {
	@FunctionalInterface
	public interface Buio {
		boolean di(double x, double z, long day, double hour);
	}

	public static volatile Buio buio = (x, z, day, hour) -> false;

	private Corrente() {
	}

	public static boolean manca(double x, double z, long day, double hour) {
		return buio.di(x, z, day, hour);
	}
}
