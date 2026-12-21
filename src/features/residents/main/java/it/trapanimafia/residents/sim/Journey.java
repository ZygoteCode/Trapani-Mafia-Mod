package it.trapanimafia.residents.sim;

import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.route.StreetGraph;

import java.util.concurrent.Executor;

/**
 * A walk nobody sees (NC-22): from where to where, when it began and when it ends on the city's clock. Wherever one asks for who is
 * walking, they are at a point of the way between the two; the streets they go along are worked out only when somebody is near
 * enough to meet them. On the clock of the city, where a day is twenty minutes, half a kilometre is a quarter of an hour.
 */
public final class Journey {
	/** Ticks for each metre, and the least and the most a walk takes: farther off one takes the bus or the car. */
	private static final double PACE = 0.55;
	private static final int LEAST = 60, MOST = 900;
	/** Nearer than this one is already there. */
	private static final double NEAR = 14;

	public final double fromX, fromZ, toX, toZ;
	public final long start, end;
	private volatile StreetGraph.Path path;
	private volatile boolean asked;

	private Journey(double fromX, double fromZ, double toX, double toZ, long start, long end) {
		this.fromX = fromX;
		this.fromZ = fromZ;
		this.toX = toX;
		this.toZ = toZ;
		this.start = start;
		this.end = end;
	}

	/** The walk that begins now, or null when it is a matter of some steps. */
	public static Journey of(double fromX, double fromZ, double toX, double toZ, long clock) {
		double d = Math.hypot(toX - fromX, toZ - fromZ);
		return d < NEAR ? null : new Journey(fromX, fromZ, toX, toZ, clock, clock + Math.clamp(Math.round(d * 1.25 * PACE), LEAST, MOST));
	}

	public boolean going(long clock) {
		return clock >= start && clock < end;
	}

	/** Where one is at a moment, {x, z}: along the streets when they are known, else on the straight line. */
	public double[] at(long clock) {
		double share = Math.clamp((clock - start) / (double) (end - start), 0, 1);
		StreetGraph.Path p = path;
		if (p == null || p.size() < 2) {
			return new double[] {fromX + (toX - fromX) * share, fromZ + (toZ - fromZ) * share};
		}
		double left = 0;
		for (int i = 1; i < p.size(); i++) {
			left += Math.hypot(p.x()[i] - p.x()[i - 1], p.z()[i] - p.z()[i - 1]);
		}
		left *= share;
		for (int i = 1; i < p.size(); i++) {
			double leg = Math.hypot(p.x()[i] - p.x()[i - 1], p.z()[i] - p.z()[i - 1]);
			if (left <= leg && leg > 0) {
				double f = left / leg;
				return new double[] {p.x()[i - 1] + (p.x()[i] - p.x()[i - 1]) * f, p.z()[i - 1] + (p.z()[i] - p.z()[i - 1]) * f};
			}
			left -= leg;
		}
		return new double[] {toX, toZ};
	}

	/** Whether the streets are known. */
	public boolean known() {
		return path != null;
	}

	/** Works out the streets, aside; once. */
	public void lookUp(Executor aside) {
		CityRepository.Loaded city = CityRepository.at((int) Math.floor((fromX + toX) / 2), (int) Math.floor((fromZ + toZ) / 2));
		if (asked || city == null) {
			return;
		}
		asked = true;
		aside.execute(() -> path = StreetGraph.of(city.data(), city.index()).walk(fromX, fromZ, toX, toZ));
	}

	/** Whether the straight line between the two places comes within some blocks of a point. */
	public boolean passes(double x, double z, double within) {
		double dx = toX - fromX, dz = toZ - fromZ, l = dx * dx + dz * dz;
		double t = l == 0 ? 0 : Math.clamp(((x - fromX) * dx + (z - fromZ) * dz) / l, 0, 1);
		return Math.hypot(fromX + dx * t - x, fromZ + dz * t - z) <= within;
	}
}
