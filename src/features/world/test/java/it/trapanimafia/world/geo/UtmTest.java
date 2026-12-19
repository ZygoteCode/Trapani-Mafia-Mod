package it.trapanimafia.world.geo;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Reference values computed with PROJ 9.5.1 (pyproj, EPSG:4326 -> EPSG:32633), see docs/TESTING.md.
 */
class UtmTest {
	private static final double[][] REFERENCE = {
			// lat, lon, easting, northing
			{38.017720, 12.513183, 281699.9565, 4210699.9516},
			{38.0190, 12.4935, 279975.6880, 4210888.4121},
			{38.0371, 12.5872, 288254.1618, 4212679.4407},
			{38.0, 15.0, 500000.0000, 4205815.0199},
			{37.85, 12.75, 302041.6277, 4191558.1054},
	};

	@Test
	void forwardMatchesProjWithinOneMillimetre() {
		for (double[] r : REFERENCE) {
			double[] en = Utm.forward(r[0], r[1], 33);
			assertEquals(r[2], en[0], 0.001, "easting for " + r[0] + "," + r[1]);
			assertEquals(r[3], en[1], 0.001, "northing for " + r[0] + "," + r[1]);
		}
	}

	@Test
	void inverseRoundTripsBelowOneCentimetre() {
		for (double[] r : REFERENCE) {
			double[] ll = Utm.inverse(r[2], r[3], 33);
			// 1e-7 degrees ~ 1 cm
			assertEquals(r[0], ll[0], 1e-7);
			assertEquals(r[1], ll[1], 1e-7);
		}
	}

	@Test
	void gridOriginIsTheDocumentedUtmPoint() {
		double[] ll = TrapaniGrid.toLatLon(0, 0);
		double[] en = Utm.forward(ll[0], ll[1], 33);
		assertEquals(TrapaniGrid.ORIGIN_EASTING, en[0], 0.001);
		assertEquals(TrapaniGrid.ORIGIN_NORTHING, en[1], 0.001);
	}

	@Test
	void blockAxesPointEastAndSouth() {
		double[] torreDiLigny = TrapaniGrid.toBlock(38.0190, 12.4935);
		// Torre di Ligny is west (x < 0) and slightly north (z < 0) of the origin
		assertEquals(279975.6880 - TrapaniGrid.ORIGIN_EASTING, torreDiLigny[0], 0.001);
		assertEquals(TrapaniGrid.ORIGIN_NORTHING - 4210888.4121, torreDiLigny[1], 0.001);
	}
}
