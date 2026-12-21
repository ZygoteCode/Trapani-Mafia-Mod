package it.trapanimafia.world.route;

import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.TerrainModel;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums.RoadKind;

/**
 * The way without steps (phase 19 [UL-39]): on the network of those who walk, no steps and no slope steeper than eight in a hundred, the most a ramp may
 * have; measured on the ground of the terrain over at least eight metres, so that a little bump of the model does not close a street. What the walk costs
 * more than the usual one. Pure.
 */
public final class PercorsoAccessibile {
	public static final double MAX_SLOPE = 0.08, MIN_RUN = 8;

	/** A comparison: the usual way, the one without steps (null where there is none), how many steps the usual one takes, how many metres more. */
	public record Confronto(StreetGraph.Path usual, StreetGraph.Path level, int steps, double extra) {
	}

	private PercorsoAccessibile() {
	}

	/** The slope between two points of the ground, over at least eight metres. */
	public static double slope(double x0, double z0, double x1, double z1) {
		TerrainModel terrain = TerrainModel.get();
		if (terrain == null) {
			return 0;
		}
		return Math.abs(terrain.heightAt(x1, z1) - terrain.heightAt(x0, z0)) / Math.max(MIN_RUN, Math.hypot(x1 - x0, z1 - z0));
	}

	public static boolean steep(double x0, double z0, double x1, double z1) {
		return slope(x0, z0, x1, z1) > MAX_SLOPE;
	}

	/** How many legs of a way go along steps. */
	public static int steps(CityData data, StreetGraph.Path p) {
		int n = 0;
		for (int k = 0; k + 1 < p.size(); k++) {
			int w = p.way()[k];
			n += w >= 0 && data.roads().get(w).kind() == RoadKind.STEPS ? 1 : 0;
		}
		return n;
	}

	/**
	 * The steepest leg of a way along the streets: not the metres from a door to the street, nor the stretch of street from there to the first crossing and from
	 * the last crossing to the goal, which are where one stands and where one goes, whatever the ground there.
	 */
	public static double steepest(StreetGraph.Path p) {
		double most = 0;
		for (int k = 2; k + 3 < p.size(); k++) {
			if (p.way()[k] == StreetGraph.OFF) {
				continue;
			}
			most = Math.max(most, slope(p.x()[k], p.z()[k], p.x()[k + 1], p.z()[k + 1]));
		}
		return most;
	}

	/** The usual way and the one without steps between two places. */
	public static Confronto compare(CityData data, CityIndex index, double fx, double fz, double tx, double tz) {
		StreetGraph.Path usual = StreetGraph.of(data, index).walk(fx, fz, tx, tz);
		StreetGraph.Path level = StreetGraph.stepFree(data, index).walk(fx, fz, tx, tz);
		return new Confronto(usual, level, usual == null ? 0 : steps(data, usual), usual == null || level == null ? 0 : level.metres() - usual.metres());
	}
}
