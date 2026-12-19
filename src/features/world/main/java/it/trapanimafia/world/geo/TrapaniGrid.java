package it.trapanimafia.world.geo;

/**
 * The fixed, documented mapping between the real world and the block grid of the
 * {@code trapani_mafia:trapani} dimension (see docs/CITY_GENERATION.md).
 * <ul>
 *   <li>Source CRS: WGS84 (EPSG:4326), as published by OpenStreetMap.</li>
 *   <li>Metric CRS: UTM zone 33 North (EPSG:32633).</li>
 *   <li>Scale: 1 metre = 1 block. Block X grows east, block Z grows south (Minecraft north is -Z).</li>
 *   <li>Origin: block (0, 0) = UTM 33N E 281700 m, N 4210700 m (historic centre of Trapani).</li>
 * </ul>
 * UTM grid north differs from true north by about -1.5 degrees at Trapani and the zone scale factor is
 * about 1.0002 here: both are documented and intentionally not corrected so that any GIS can verify positions.
 */
public final class TrapaniGrid {
	public static final int UTM_ZONE = 33;
	public static final double ORIGIN_EASTING = 281700.0;
	public static final double ORIGIN_NORTHING = 4210700.0;

	/** Y of the top block of streets and squares. Players walk at {@code GROUND_Y + 1}. */
	public static final int GROUND_Y = 64;
	/** Y of the top water block of the sea. */
	public static final int SEA_SURFACE_Y = 62;
	/** Y of the sea bed top block. */
	public static final int SEA_BED_Y = 50;

	private TrapaniGrid() {
	}

	/** @return {x, z} block coordinates (fractional) for a WGS84 position. */
	public static double[] toBlock(double latDeg, double lonDeg) {
		double[] en = Utm.forward(latDeg, lonDeg, UTM_ZONE);
		return new double[]{en[0] - ORIGIN_EASTING, ORIGIN_NORTHING - en[1]};
	}

	/** @return {lat, lon} in degrees for a (fractional) block position. */
	public static double[] toLatLon(double x, double z) {
		return Utm.inverse(x + ORIGIN_EASTING, ORIGIN_NORTHING - z, UTM_ZONE);
	}
}
