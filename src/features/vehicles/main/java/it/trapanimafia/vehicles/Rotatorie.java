package it.trapanimafia.vehicles;

import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.city.Polyline2;
import net.minecraft.server.level.ServerLevel;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The roundabouts of the town (phase 19 [UL-15]): the map has no tag for them, so they are the roads that close on themselves, small, one-way and for
 * cars. Who is about to enter gives way to whoever is already going round; who goes round does not stop for who comes from the right. Found once from the
 * map; the geometry is pure.
 */
final class Rotatorie {
	/** A roundabout: its middle, its radius, its road. */
	record Anello(double x, double z, double radius, int road) {
	}

	/** How big a ring may be to be a roundabout, how far before it one gives way. */
	static final double LARGEST = 70, BEFORE = 8, INSIDE = 1.5;


	private Rotatorie() {
	}

	/** The roundabouts of a map. */
	static List<Anello> find(CityData data) {
		List<Anello> out = new ArrayList<>();
		for (int k = 0; k < data.roads().size(); k++) {
			Road r = data.roads().get(k);
			Polyline2 l = r.line();
			if (l.size() < 4 || !r.kind().carriesCars() || (r.flags() & CityEnums.FLAG_ONEWAY) == 0
					|| Math.hypot(l.x(0) - l.x(l.size() - 1), l.z(0) - l.z(l.size() - 1)) > 15) {
				continue;
			}
			double sx = 0, sz = 0;
			for (int i = 0; i < l.size() - 1; i++) {
				sx += l.x(i);
				sz += l.z(i);
			}
			double cx = sx / (l.size() - 1) / 10.0, cz = sz / (l.size() - 1) / 10.0, radius = 0;
			for (int i = 0; i < l.size(); i++) {
				radius = Math.max(radius, Math.hypot(l.x(i) / 10.0 - cx, l.z(i) / 10.0 - cz));
			}
			if (radius * 2 <= LARGEST) {
				out.add(new Anello(cx, cz, radius, k));
			}
		}
		return out;
	}

	/** The roundabouts of a dataset, by their road. */
	private static final it.trapanimafia.world.Derivato<Map<Integer, Anello>> RINGS = new it.trapanimafia.world.Derivato<>((data, index) -> {
		Map<Integer, Anello> m = new HashMap<>();
		find(data).forEach(a -> m.put(a.road(), a));
		return m;
	});

	/** Whether a road of a dataset is a roundabout. */
	static boolean ring(CityData data, int road) {
		return RINGS.of(data).containsKey(road);
	}

	/** Whether one at a place going a way is about to enter a roundabout: just outside it, heading for it. Pure. */
	static boolean entering(Anello a, double x, double z, double fx, double fz) {
		double d = Math.hypot(x - a.x(), z - a.z());
		return d > a.radius() + 0.5 && d < a.radius() + BEFORE && (a.x() - x) * fx + (a.z() - z) * fz > 0;
	}

	/** Whether a place is on the ring of a roundabout. Pure. */
	static boolean on(Anello a, double x, double z) {
		double d = Math.hypot(x - a.x(), z - a.z());
		return d >= a.radius() - 3 && d <= a.radius() + INSIDE;
	}

	/** Whether a vehicle about to enter a roundabout must wait: somebody is going round it. */
	static boolean mustYield(ServerLevel city, VehicleEntity e, double fx, double fz) {
		CityRepository.Loaded here = CityRepository.at(e.getBlockX(), e.getBlockZ());
		if (here == null) {
			return false;
		}
		for (Anello a : RINGS.of(here.data()).values()) {
			if (Math.abs(a.x() - e.getX()) > a.radius() + BEFORE || Math.abs(a.z() - e.getZ()) > a.radius() + BEFORE || !entering(a, e.getX(), e.getZ(), fx, fz)) {
				continue;
			}
			for (VehicleEntity o : city.getEntitiesOfClass(VehicleEntity.class, e.getBoundingBox().inflate(a.radius() + BEFORE), v -> v != e && !v.isParked())) {
				if (on(a, o.getX(), o.getZ()) && Math.hypot(o.getX() - o.xo, o.getZ() - o.zo) >= 0.03) {
					return true;
				}
			}
		}
		return false;
	}
}
