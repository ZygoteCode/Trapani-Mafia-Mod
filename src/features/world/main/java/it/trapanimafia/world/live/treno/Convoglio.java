package it.trapanimafia.world.live.treno;

/** A train somewhere on a line, for who draws it and who hears it. */
public interface Convoglio {
	long run();

	/** The middle of a car, 0 the front one, {x, y, z, yaw, pitch}. */
	double[] car(int k);

	/** In blocks a tick. */
	double speed();

	/** How much of it one sees, less than 1 where the haze takes it. */
	float fade();
}
