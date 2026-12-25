package it.trapanimafia.world.city;

import it.trapanimafia.world.city.CityEnums.AreaKind;
import it.trapanimafia.world.city.CityEnums.BarrierKind;
import it.trapanimafia.world.city.CityEnums.BuildingKind;
import it.trapanimafia.world.city.CityEnums.Epoch;
import it.trapanimafia.world.city.CityEnums.HeightSource;
import it.trapanimafia.world.city.CityEnums.Landmark;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityEnums.RoadKind;
import it.trapanimafia.world.city.CityEnums.RoofShape;
import it.trapanimafia.world.city.CityEnums.Surface;

/**
 * Immutable feature records of the city dataset. String fields are indices into
 * {@link CityData#strings()} ({@code -1} = absent). Geometry is in decimetres of the block grid.
 */
public final class CityFeatures {
	private CityFeatures() {
	}

	/**
	 * @param osmRef   OSM reference: positive way id, or negative relation id; from {@link #MAP_REF} on one of another source,
	 *                 for the houses OSM has not
	 * @param height   total height in blocks above {@code TrapaniGrid.GROUND_Y}
	 * @param levels   number of above-ground floors
	 * @param epoch    when it was built, as its zone and its height tell
	 * @param lots     subdivision of the footprint into street-facing units (at least one)
	 */
	public record Building(long osmRef, BuildingKind kind, Polygon2 shape, int height, int levels, RoofShape roof,
						   HeightSource heightSource, int name, int street, int houseNumber, Landmark landmark,
						   int flags, java.util.List<Lot> lots, Epoch epoch) {
		/** The references from here on are units of the 1:2000 technical map of the Region, and from the second outlines recognised by Microsoft. */
		public static final long MAP_REF = 1_000_000_000_000_000L, RECOGNISED_REF = 2_000_000_000_000_000L;
		/** From here on the houses of the country, from the technical map 1:10.000. */
		public static final long DRAWN_REF = 3_000_000_000_000_000L;

		/** A building of the data made before the epochs (format 4): the old town or the new one. */
		public Building(long osmRef, BuildingKind kind, Polygon2 shape, int height, int levels, RoofShape roof, HeightSource heightSource,
						int name, int street, int houseNumber, Landmark landmark, int flags, java.util.List<Lot> lots) {
			this(osmRef, kind, shape, height, levels, roof, heightSource, name, street, houseNumber, landmark, flags, lots,
					(flags & CityEnums.FLAG_HISTORIC_CENTRE) != 0 ? Epoch.BAROQUE : Epoch.POSTWAR);
		}

		public Building withLots(java.util.List<Lot> lots) {
			return new Building(osmRef, kind, shape, height, levels, roof, heightSource, name, street, houseNumber, landmark, flags, lots, epoch);
		}

		/** Whether it comes from the technical map of the Region and not from OSM. */
		public boolean fromMap() {
			return osmRef >= MAP_REF;
		}

		/** The first of its lots one can walk into, or null: some are walled up ({@link Porte}). */
		public Lot ingresso() {
			for (Lot l : lots) {
				if (l.conPorta()) {
					return l;
				}
			}
			return null;
		}

		/** How high the lot is, in blocks from the street to its terrace or its eaves: measured, or the building's with its difference. */
		public int lotHeight(int lot) {
			Lot l = lot >= 0 && lot < lots.size() ? lots.get(lot) : null;
			if (l != null && l.heightDm() > 0) {
				return Math.max(3, (l.heightDm() + 5) / 10);
			}
			return Math.max(3, height + (l == null ? 0 : l.levelsDelta() * 4));
		}

		/**
		 * The epoch of one lot: a block of flats where there was a palazzo, a low house left among the blocks of flats. Nobody
		 * built six storeys before the war, nor three metres of them in the fifties.
		 */
		public Epoch lotEpoch(int lot) {
			CaseViste.Casa seen = CaseViste.of(osmRef);
			if (seen != null && seen.epoch() != null) {
				return seen.epoch();
			}
			int high = lotHeight(lot);
			return switch (epoch) {
				case MEDIEVAL, BAROQUE -> high >= 21 ? Epoch.POSTWAR : epoch;
				case NINETEENTH, TWENTIETH -> high >= 16 ? Epoch.POSTWAR : epoch;
				case POSTWAR -> high <= 8 ? Epoch.VILLAGE : epoch;
				case VILLAGE, COUNTRY -> high >= 12 ? Epoch.POSTWAR : epoch;
				default -> epoch;
			};
		}

		/** The storeys of the lot. */
		public int lotLevels(int lot) {
			int delta = lot >= 0 && lot < lots.size() ? lots.get(lot).levelsDelta() : 0;
			return Math.max(1, Math.min(levels + delta, lotHeight(lot) / Storeys.LOWEST));
		}

		public boolean hasFlag(int flag) {
			return (flags & flag) != 0;
		}

		/** Index of the lot owning the block column (nearest lot seed). */
		public int lotAt(int x, int z) {
			if (lots.size() <= 1) {
				return 0;
			}
			double px = x * 10.0 + 5.0, pz = z * 10.0 + 5.0;
			int best = 0;
			double bestD = Double.MAX_VALUE;
			for (int i = 0; i < lots.size(); i++) {
				Lot l = lots.get(i);
				double dx = l.seedXDm() - px, dz = l.seedZDm() - pz;
				double d = dx * dx + dz * dz;
				if (d < bestD) {
					bestD = d;
					best = i;
				}
			}
			return best;
		}
	}

	/**
	 * A street-facing unit of a building (a "palazzina" inside an OSM block polygon).
	 *
	 * @param seedXDm      Voronoi seed of the lot (decimetres)
	 * @param doorX        block column of the front door (on the building outline)
	 * @param street       facing street name (string index, -1 if none)
	 * @param houseNumber  house number (string index): from OSM when tagged, otherwise synthetic
	 * @param levelsDelta  storey difference from the building's base height (skyline variety)
	 * @param style        palette selector
	 * @param synthetic    true when the house number was generated (not from OSM)
	 * @param heightDm     how high its terrace or its eaves are over the street, measured (TF-15), in decimetres; 0 where nobody has
	 */
	public record Lot(int seedXDm, int seedZDm, int doorX, int doorZ, int street, int houseNumber, int levelsDelta,
					  int style, boolean synthetic, int heightDm) {
		/** Whether it gives on a street, a square or a yard one can come into: what does not has no door and nobody at home. */
		public boolean conPorta() {
			return doorX != Integer.MIN_VALUE;
		}

		/** A lot nobody has measured. */
		public Lot(int seedXDm, int seedZDm, int doorX, int doorZ, int street, int houseNumber, int levelsDelta, int style, boolean synthetic) {
			this(seedXDm, seedZDm, doorX, doorZ, street, houseNumber, levelsDelta, style, synthetic, 0);
		}
	}

	public record Road(long osmRef, RoadKind kind, Polyline2 line, int widthDm, Surface surface, int name,
					   int layer, int flags) {
		public boolean hasFlag(int flag) {
			return (flags & flag) != 0;
		}
	}

	public record Area(long osmRef, AreaKind kind, Polygon2 shape, int name, int flags) {
	}

	/** @param building index of the containing building, or -1 */
	public record Poi(long osmRef, PoiKind kind, int xDm, int zDm, int name, int building, int street,
					  int houseNumber, int flags) {
		public int blockX() {
			return Math.floorDiv(xDm, 10);
		}

		public int blockZ() {
			return Math.floorDiv(zDm, 10);
		}
	}

	public record Barrier(long osmRef, BarrierKind kind, Polyline2 line, int height, int flags) {
	}

	/**
	 * A real bus line (OSM {@code type=route + route=bus}): its number and name (string indices) and its stops in the
	 * order the bus serves them, as a polyline of stop positions (decimetres).
	 */
	public record BusLine(long osmRef, int ref, int name, Polyline2 stops) {
	}

	/**
	 * Something small that stands in the streets in OpenStreetMap: a drinking fountain, a road sign, a letter box (format 6).
	 *
	 * @param what string index of what it is, one of the words of {@code Fixtures} in the importer
	 * @param note string index of what else the map says: the number on a sign, the name of a town, the way it looks; -1 for nothing
	 */
	public record Fixture(long osmRef, int what, int xDm, int zDm, int note, int flags) {
		public int blockX() {
			return Math.floorDiv(xDm, 10);
		}

		public int blockZ() {
			return Math.floorDiv(zDm, 10);
		}
	}

	/**
	 * A tree mapped in OpenStreetMap (natural=tree, or a point of a natural=tree_row), TF-13.
	 *
	 * @param species  string index of its species, genus or taxon as OSM gives it (Latin or Italian), or of its leaf
	 *                 type; -1 when OSM says nothing ({@link TreeKind#of(String)} makes a shape of it)
	 * @param heightDm its height from OSM in decimetres, 0 when not given
	 * @param flags    {@link #ROW} for a tree of a row
	 */
	public record Tree(long osmRef, int xDm, int zDm, int species, int heightDm, int flags) {
		/** A tree of a row (natural=tree_row), placed every seven metres along it. */
		public static final int ROW = 1;

		public int blockX() {
			return Math.floorDiv(xDm, 10);
		}

		public int blockZ() {
			return Math.floorDiv(zDm, 10);
		}
	}
}
