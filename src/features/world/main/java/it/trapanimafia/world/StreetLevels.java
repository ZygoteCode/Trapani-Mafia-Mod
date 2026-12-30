package it.trapanimafia.world;

import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums;
import it.trapanimafia.world.city.CityEnums.RoadKind;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.city.Polyline2;
import it.trapanimafia.world.geo.TrapaniGrid;

/**
 * The level of the open ground of the city on the real terrain (NC-9, on top of TF-16). A street is cut into the
 * hillside as in a real town: level across its width and following the terrain along its axis; a pavement takes the
 * level of the carriageway beside it; the rest of the open land follows the terrain column by column; over the water
 * piers, decks and bridges keep the level of the first cities.
 * <p>
 * A column belongs to a road as {@code CityChunkBuilder} draws it: the busiest road whose axis is within its half width
 * (at least a metre), or else, for the pavement of a carriageway or the verge of a lane, the nearest road within 2.6 m
 * of its edge. Ties are broken by
 * the road and segment numbers, never by the order of the search, so the generator (which looks at a whole chunk) and
 * the features (which look at one column) always find the same level.
 */
public final class StreetLevels {
	/**
	 * How far a road reaches beyond its half width with its pavement (or, for a lane, the verge up to the facades), in
	 * decimetres: the open ground there takes the level of the road, so a door opening onto it is level with the street.
	 */
	public static final double PAVEMENT_DM = 26.0;
	/** Blocks around a column within which every road that can claim it lies (the widest road and its pavement). */
	public static final int SEARCH = 32;

	private StreetLevels() {
	}

	/** Precedence where two roads overlap: the busier one is drawn and sets the level. */
	public static int rank(RoadKind k) {
		return switch (k) {
			case MOTORWAY, TRUNK -> 9;
			case PRIMARY -> 8;
			case SECONDARY -> 7;
			case TERTIARY -> 6;
			case UNCLASSIFIED, RESIDENTIAL, LIVING_STREET -> 5;
			case SERVICE -> 4;
			case PEDESTRIAN -> 3;
			case RAIL -> 2;
			case PIER, BREAKWATER -> 1;
			default -> 0;
		};
	}

	/** How far from a loose end of a street for those on foot its paving gives way to the lane it comes out on, in decimetres. */
	private static final double GIVES_WAY = 60;
	/** The ends of the streets for those on foot at which no other of them goes on: twice the number of the road, and one more for its last point. */
	private static final Derivato<java.util.BitSet> LOOSE = new Derivato<>((data, index) -> {
		java.util.Map<Long, Integer> met = new java.util.HashMap<>();
		for (Road r : data.roads()) {
			if (r.kind() == RoadKind.PEDESTRIAN) {
				java.util.Set<Long> own = new java.util.HashSet<>();
				for (int s = 0; s < r.line().size(); s++) {
					own.add(((long) r.line().x(s) << 32) ^ (r.line().z(s) & 0xFFFFFFFFL));
				}
				own.forEach(p -> met.merge(p, 1, Integer::sum));
			}
		}
		java.util.BitSet out = new java.util.BitSet();
		for (int k = 0; k < data.roads().size(); k++) {
			Polyline2 l = data.roads().get(k).line();
			if (data.roads().get(k).kind() == RoadKind.PEDESTRIAN) {
				out.set(2 * k, met.get(((long) l.x(0) << 32) ^ (l.z(0) & 0xFFFFFFFFL)) < 2);
				out.set(2 * k + 1, met.get(((long) l.x(l.size() - 1) << 32) ^ (l.z(l.size() - 1) & 0xFFFFFFFFL)) < 2);
			}
		}
		return out;
	});

	/**
	 * Which of two streets has a point that is on both, the higher: that of {@link #rank}, twice; but the paving of a street for those on foot runs on whole over the lanes that cross
	 * it, as the slabs of the Corso do in the old town, and only the busier streets cut it. Where it ends, it gives way.
	 *
	 * @param qx the point of its axis nearest to the column, in decimetres
	 */
	public static int precedence(CityData data, int road, double qx, double qz) {
		Road rd = data.roads().get(road);
		if (rd.kind() != RoadKind.PEDESTRIAN) {
			return 2 * rank(rd.kind());
		}
		java.util.BitSet loose = LOOSE.of(data);
		Polyline2 l = rd.line();
		boolean end = loose.get(2 * road) && Math.hypot(qx - l.x(0), qz - l.z(0)) < GIVES_WAY || loose.get(2 * road + 1) && Math.hypot(qx - l.x(l.size() - 1), qz - l.z(l.size() - 1)) < GIVES_WAY;
		return end ? 2 * rank(RoadKind.PEDESTRIAN) : 2 * rank(RoadKind.RESIDENTIAL) + 1;
	}

	/** Half the width of a road in decimetres, at least a metre. */
	public static double halfWidthDm(Road rd) {
		return Math.max(10.0, rd.widthDm() / 2.0);
	}

	/** Whether the road has a carriageway with pavements beside it. */
	public static boolean carriageway(Road rd) {
		return rd.kind().carriesCars() && rd.kind() != RoadKind.TRACK;
	}

	/**
	 * How far from its axis a road claims columns, in decimetres: its width and, beyond it, the pavement of a
	 * carriageway or the verge of a lane, which take its level (NC-10: in the steep lanes of Erice the facades stand a
	 * little back from the narrow way of OSM, and their doors must be level with it); -1 when it claims none.
	 */
	public static double reachDm(Road rd) {
		if (rd.hasFlag(CityEnums.FLAG_TUNNEL) || rd.layer() < 0 && !rd.hasFlag(CityEnums.FLAG_PASSAGE)) {
			return -1;
		}
		return halfWidthDm(rd) + PAVEMENT_DM;
	}

	/** The choice for a column no road is near to. Never weighed against a road. */
	public static final Pick NONE = new Pick();

	/** The choice being made for one column: the road it lies on, or the carriageway its pavement belongs to. */
	public static final class Pick {
		int road = -1;
		int rank = -1;
		int segment = -1;
		double distance = Double.MAX_VALUE;
		double px;
		double pz;
		int side = -1;
		int sideSegment = -1;
		double edge = Double.MAX_VALUE;
		double spx;
		double spz;

		/** The road the column lies on, or -1. */
		public int road() {
			return road;
		}

		/** The road whose pavement or verge the column is, or -1. */
		public int pavementOf() {
			return side;
		}
	}

	/**
	 * Weighs segment {@code s} (from point s - 1 to point s) of road {@code r} for column (x, z). Bridges count only
	 * over the water: on land the road below keeps the ground.
	 */
	public static void consider(CityData data, int r, int s, int x, int z, boolean land, Pick pick) {
		Road rd = data.roads().get(r);
		double reach = reachDm(rd);
		if (reach < 0) {
			return;
		}
		if (land && (rd.hasFlag(CityEnums.FLAG_BRIDGE) || rd.layer() > 0)) {
			return;
		}
		Polyline2 l = rd.line();
		double ax = l.x(s - 1), az = l.z(s - 1), bx = l.x(s), bz = l.z(s);
		double cx = x * 10.0 + 5, cz = z * 10.0 + 5;
		double dx = bx - ax, dz = bz - az;
		double len2 = dx * dx + dz * dz;
		double t = len2 == 0 ? 0 : ((cx - ax) * dx + (cz - az) * dz) / len2;
		t = Math.max(0, Math.min(1, t));
		double qx = ax + t * dx, qz = az + t * dz;
		double ox = qx - cx, oz = qz - cz;
		double d = Math.sqrt(ox * ox + oz * oz); // as Polygon2.segmentDistance, which draws the roads
		double hw = halfWidthDm(rd);
		if (d <= hw) {
			int rank = precedence(data, r, qx, qz);
			if (rank > pick.rank || (rank == pick.rank && (d < pick.distance
					|| (d == pick.distance && (r < pick.road || (r == pick.road && s < pick.segment)))))) {
				pick.road = r;
				pick.rank = rank;
				pick.segment = s;
				pick.distance = d;
				pick.px = qx;
				pick.pz = qz;
			}
		} else if (d <= reach) {
			double edge = d - hw;
			if (edge < pick.edge || (edge == pick.edge && (r < pick.side || (r == pick.side && s < pick.sideSegment)))) {
				pick.side = r;
				pick.sideSegment = s;
				pick.edge = edge;
				pick.spx = qx;
				pick.spz = qz;
			}
		}
	}

	/**
	 * The ground block of the column the pick was made for: the paving of the sea walls ({@link WallWalk}), the promenade
	 * ({@link Lungomare}), its road's axis, its carriageway's, or the terrain.
	 */
	public static int level(CityData data, Pick pick, int x, int z, boolean land) {
		int level = alone(data, pick, x, z, land);
		// the railway by Milo has a level of its own, and the ground beside it makes way
		return land && it.trapanimafia.world.live.treno.LineaMilo.vicina(x, z, x, z)
				? it.trapanimafia.world.live.treno.LineaMilo.livello(x, z, level, pick.road >= 0 && data.roads().get(pick.road).kind() != RoadKind.RAIL) : level;
	}

	private static int alone(CityData data, Pick pick, int x, int z, boolean land) {
		WallWalk walls = WallWalk.of(data);
		int raised = walls == null ? Integer.MIN_VALUE : walls.block(x, z);
		if (raised != Integer.MIN_VALUE) {
			return raised;
		}
		Lungomare.Place sea = pick.road >= 0 ? null : Lungomare.of(data).at(x, z);
		if (sea != null && sea.part() != Lungomare.Part.ROCKS) {
			return sea.level(); // the pavement of the promenade and the wall that holds it up, over the water too
		}
		if (!land) {
			return TrapaniGrid.GROUND_Y;
		}
		if (sea != null && !Beaches.sand(data, x, z)) {
			// the boulders under the wall: the laser has seen them and the street as one slope
			return Math.max(TrapaniGrid.SEA_SURFACE_Y, Math.min(CityTerrain.terrainY(x, z), sea.level() - (sea.out() < 4 ? 2 : 3)));
		}
		if (walls != null && walls.shore(x, z)) {
			return CityTerrain.terrainY(x, z); // the beach below does not go up with the pavement of the promenade
		}
		if (pick.road >= 0) {
			return axis(data, pick.road, pick.segment, pick.px, pick.pz);
		}
		int yard = Spianate.y(x, z);
		if (yard != Integer.MIN_VALUE) {
			return yard;
		}
		int quarry = it.trapanimafia.world.gen.Cave.y(data, x, z);
		if (quarry != Integer.MIN_VALUE) {
			return quarry;
		}
		if (pick.side >= 0) {
			return axis(data, pick.side, pick.sideSegment, pick.spx, pick.spz);
		}
		// the wet sand of a beach is level with the water; behind the walls there are no pits
		int behind = walls == null ? Integer.MIN_VALUE : walls.behind(x, z);
		return behind != Integer.MIN_VALUE ? behind : Beaches.wet(data, x, z) ? TrapaniGrid.SEA_SURFACE_Y : CityTerrain.terrainY(x, z);
	}

	/** The level of a street at a point of its axis: the terrain there, without the false humps in the town ({@link Livellamento}). */
	private static int axis(CityData data, int road, int segment, double px, double pz) {
		int level = Livellamento.of(data).level(data, road, segment, px, pz);
		return level == Integer.MIN_VALUE ? CityTerrain.terrainAt(px / 10.0, pz / 10.0) : level;
	}

	/** Weighs every road near column (x, z), as the features need it (the generator weighs a whole chunk at once). */
	public static Pick pick(CityData data, CityIndex index, int x, int z, boolean land) {
		Pick pick = new Pick();
		double cx = x * 10.0 + 5, cz = z * 10.0 + 5;
		for (int r : index.roads(x - SEARCH, z - SEARCH, x + SEARCH, z + SEARCH)) {
			Road rd = data.roads().get(r);
			double reach = reachDm(rd);
			Polyline2 l = rd.line();
			if (reach < 0 || cx < l.minX - reach || cx > l.maxX + reach || cz < l.minZ - reach || cz > l.maxZ + reach) {
				continue;
			}
			for (int s = 1; s < l.size(); s++) {
				consider(data, r, s, x, z, land, pick);
			}
		}
		return pick;
	}

	/** The ground block of open (unbuilt) column (x, z). */
	public static int at(CityData data, CityIndex index, int x, int z, boolean land) {
		return level(data, land ? pick(data, index, x, z, true) : NONE, x, z, land);
	}
}
