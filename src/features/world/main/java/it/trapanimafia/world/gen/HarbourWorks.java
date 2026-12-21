package it.trapanimafia.world.gen;

import it.trapanimafia.world.Derivato;
import it.trapanimafia.world.TerrainModel;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums.RoadKind;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.city.Polyline2;
import it.trapanimafia.world.geo.TrapaniGrid;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * The pontoons of the harbour (TF-21): the piers OSM draws in the marinas and before the boatyards are rows of floating
 * boards three metres wide, half a metre over the water, held by piles every eight metres and joined to the quay by a
 * gangway; the moles of the fishing harbour and of the Colombaia are masonry instead. And where the harbour is, for what
 * lies on its quays.
 * <p>
 * Pure function of the dataset and of the terrain.
 */
public final class HarbourWorks {
	/** Half the width of a pontoon, how far from its axis the piles and the boats are, in blocks. */
	private static final double HALF = 1.5, PILE = 1.95;
	public static final double BERTH = 3.2;
	private static final int PILES_APART = 8;
	/** A pier longer than this is a mole, in metres. */
	private static final double LONGEST = 130;
	/** The outline of the small floating dock, which OSM has as a pier: drawn by the port (gen/monument). */
	public static final long SMALL_DOCK = 682369766L;

	private static final Derivato<HarbourWorks> KEPT = new Derivato<>((data, index) -> new HarbourWorks(data));

	/** How high the floor is in a column, in half blocks over the first block out of the water. */
	private final Map<Long, Integer> floors = new HashMap<>();
	private final Set<Long> piles = new HashSet<>();
	/** The columns of the moles, in the small ports of the province. */
	private final Set<Long> moles = new HashSet<>();

	public static HarbourWorks of(CityData data) {
		return KEPT.of(data);
	}

	private HarbourWorks(CityData data) {
		for (Road r : data.roads()) {
			if (floating(r)) {
				pontoon(data, r.line());
			} else if (r.kind() == RoadKind.PIER && Porti.at((r.line().minX + r.line().maxX) / 20, (r.line().minZ + r.line().maxZ) / 20) != null) {
				Polyline2 l = r.line();
				for (int z = Math.floorDiv(l.minZ, 10) - 4; z <= Math.floorDiv(l.maxZ, 10) + 4; z++) {
					for (int x = Math.floorDiv(l.minX, 10) - 4; x <= Math.floorDiv(l.maxX, 10) + 4; x++) {
						if (l.distance(x * 10 + 5, z * 10 + 5) <= r.widthDm() / 2.0 + 4) {
							moles.add(key(x, z));
						}
					}
				}
			}
		}
		piles.removeAll(floors.keySet());
	}

	/** The harbour, from the mouth under the Colombaia to the fishermen's quays, with the small one of the trawlers on the point. */
	public static boolean harbour(int x, int z) {
		return trapani(x, z) || Porti.at(x, z) != null;
	}

	/** The harbour of the city, without the small ports of the province. */
	public static boolean trapani(int x, int z) {
		return x > -1240 && x < 800 && z > 290 && z < 960 || x > -1480 && x <= -1200 && z > 190 && z < 520;
	}

	/** The quays where the fishermen leave their gear: the trawlers' one on the point and the ones of the boatyards. */
	public static boolean fishermen(int x, int z) {
		return trapani(x, z) ? x < -1200 || x > 270 && z < 530 : Porti.reti(x, z);
	}

	/** Whether a pier of OSM is a floating pontoon of the harbour. */
	public static boolean floating(Road r) {
		Polyline2 l = r.line();
		if (r.kind() != RoadKind.PIER || r.osmRef() == SMALL_DOCK || l.lengthMetres() >= LONGEST) {
			return false;
		}
		if (l.minX > -12400 && l.maxX < 8000 && l.minZ > 2900 && l.maxZ < 5300) {
			return true;
		}
		Porti.Porto port = Porti.at((l.minX + l.maxX) / 20, (l.minZ + l.maxZ) / 20);
		return port != null && port.pontili();
	}

	private static long key(int x, int z) {
		return (long) x << 32 | z & 0xFFFFFFFFL;
	}

	private void pontoon(CityData data, Polyline2 line) {
		for (int z = Math.floorDiv(line.minZ, 10) - 3; z <= Math.floorDiv(line.maxZ, 10) + 3; z++) {
			for (int x = Math.floorDiv(line.minX, 10) - 3; x <= Math.floorDiv(line.maxX, 10) + 3; x++) {
				if (line.distance(x * 10 + 5, z * 10 + 5) <= HALF * 10 && !data.landMask().isLand(x, z)) {
					floors.merge(key(x, z), gangway(data, x, z), Math::max);
				}
			}
		}
		double walked = 0, next = PILES_APART / 2.0;
		int side = 1;
		for (int s = 1; s < line.size(); s++) {
			double ax = line.x(s - 1) / 10.0, az = line.z(s - 1) / 10.0, dx = line.x(s) / 10.0 - ax, dz = line.z(s) / 10.0 - az, length = Math.hypot(dx, dz);
			for (; next <= walked + length; next += PILES_APART, side = -side) {
				double t = (next - walked) / length;
				int x = (int) Math.floor(ax + dx * t - dz / length * PILE * side), z = (int) Math.floor(az + dz * t + dx / length * PILE * side);
				if (!data.landMask().isLand(x, z)) {
					piles.add(key(x, z));
				}
			}
			walked += length;
		}
	}

	/** Half a block over the water; near the quay half a block more for each metre, up to its paving. */
	private static int gangway(CityData data, int x, int z) {
		int floor = 1;
		for (int oz = -4; oz <= 4; oz++) {
			for (int ox = -4; ox <= 4; ox++) {
				if (data.landMask().isLand(x + ox, z + oz)) {
					int paving = 2 * (TerrainModel.groundBlock(x + ox + 0.5, z + oz + 0.5) - TrapaniGrid.SEA_SURFACE_Y);
					floor = Math.max(floor, Math.min(paving, 6) - Math.max(Math.abs(ox), Math.abs(oz)));
				}
			}
		}
		return floor;
	}

	/** The floor of the pontoon in column (x, z), in half blocks over the first block out of the water; 0 where there is none. */
	public int floor(int x, int z) {
		return floors.getOrDefault(key(x, z), 0);
	}

	/** Whether column (x, z) is on a mole of masonry. */
	public boolean mole(int x, int z) {
		return moles.contains(key(x, z));
	}

	/** Whether a mooring pile stands in column (x, z). */
	public boolean pile(int x, int z) {
		return piles.contains(key(x, z));
	}
}
