package it.trapanimafia.world.signals;

import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.city.CityFeatures.Road;

import java.util.ArrayList;
import java.util.List;

/**
 * Zebra crossings at the real positions of OpenStreetMap ({@code highway=crossing} nodes on carriageways): white
 * stripes one block wide, parallel to the street, alternating with the asphalt across its whole width. Pure function
 * of the dataset, unit-tested; the generator paints them.
 */
public final class Crossings {
	/** Half the length of the stripes along the street, in blocks. */
	public static final double HALF_LENGTH = 1.6;

	public record Crossing(double x, double z, double axisX, double axisZ, double halfWidth) {
	}

	private static volatile CityData cachedFor;
	private static volatile List<Crossing> cached = List.of();

	private Crossings() {
	}

	public static List<Crossing> of(CityData data, CityIndex index) {
		if (cachedFor != data) {
			synchronized (Crossings.class) {
				if (cachedFor != data) {
					cached = List.copyOf(plan(data, index));
					cachedFor = data;
				}
			}
		}
		return cached;
	}

	public static List<Crossing> plan(CityData data, CityIndex index) {
		List<Crossing> out = new ArrayList<>();
		for (Poi p : data.pois()) {
			if (p.kind() != PoiKind.CROSSING) {
				continue;
			}
			double x = p.xDm() / 10.0, z = p.zDm() / 10.0;
			Road road = SignalPlan.nearestCarRoad(data, index, x, z);
			if (road == null || SignalPlan.distanceSq(road.line(), x, z) > 2.0 * 2.0) {
				continue; // a crossing of footways or a node off the carriageway: nothing to paint
			}
			double[] axis = SignalPlan.tangent(road.line(), x, z);
			out.add(new Crossing(x, z, axis[0], axis[1], Math.max(1.5, road.widthDm() / 20.0)));
		}
		return out;
	}

	/** Whether a block column is a white stripe of the crossing. */
	public static boolean stripe(Crossing c, int x, int z) {
		double px = x + 0.5 - c.x(), pz = z + 0.5 - c.z();
		double along = px * c.axisX() + pz * c.axisZ();
		double lateral = -px * c.axisZ() + pz * c.axisX();
		if (Math.abs(along) > HALF_LENGTH || Math.abs(lateral) > c.halfWidth() - 0.4) {
			return false;
		}
		return Math.floorMod((int) Math.floor(lateral + 0.5), 2) == 0;
	}

	/** Whether the stripes of a crossing can reach the block window [x0, x1] x [z0, z1]. */
	public static boolean touches(Crossing c, int x0, int z0, int x1, int z1) {
		double r = c.halfWidth() + HALF_LENGTH + 1;
		return c.x() + r >= x0 && c.x() - r <= x1 + 1 && c.z() + r >= z0 && c.z() - r <= z1 + 1;
	}
}
