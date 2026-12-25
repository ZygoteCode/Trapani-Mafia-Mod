package it.trapanimafia.world.live.treno;

import it.trapanimafia.world.CityTerrain;

/**
 * The railway from Trapani towards Marsala and Castelvetrano (phase 9 [18]), as OpenStreetMap has it: from the end of the tracks at the station of Trapani, through the
 * new town and the plain of the salt pans, to Paceco and on towards Marsala, eleven kilometres to the edge of the map. One track: the trains cross at Paceco, where there
 * are two. Pure, as the cableway is: where a train is follows from the clock.
 */
public final class Ferrovia {
	/** The line, point by point from the station of Trapani. */
	private static final double[][] POINTS = {
			{624.2, 78.3}, {654, 74.8}, {668.5, 73}, {694.2, 69.4}, {706.7, 67}, {721.9, 63.4}, {738, 58.8}, {797.8, 41}, {816.1, 35.1}, {824.3, 32.2}, {833.2, 28.8},
			{847.4, 23.2}, {863, 16.8}, {881.6, 10}, {917.8, -2.4}, {959.1, -11.2}, {1024.9, -24}, {1113.7, -41}, {1258.7, -68.4}, {1280.9, -72.1}, {1307.1, -75.6},
			{1331.4, -77.4}, {1348.7, -78.4}, {1367.2, -78.7}, {1390.7, -78.1}, {1411.7, -76.5}, {1442.7, -73.2}, {1471, -68.4}, {1490.7, -64.4}, {1515.5, -58}, {1537.7, -50.8},
			{1560.3, -42.8}, {1588.5, -31.5}, {1610.1, -21.2}, {1629, -11}, {1649, 0.2}, {1666.1, 11.2}, {1694.4, 30.8}, {1719, 50.4}, {1735.4, 64.8}, {1768.9, 97.1},
			{1784.8, 114.4}, {1800.8, 133.7}, {1820.7, 160.3}, {1845.3, 198.3}, {1856.6, 219.3}, {1871.4, 250.5}, {1923.2, 374.2}, {2235.6, 1126.9}, {2284.7, 1234},
			{2360.8, 1413.3}, {2717.5, 2270.3}, {2731.5, 2300.6}, {2748.4, 2334.7}, {2767.4, 2369.6}, {2784, 2398.1}, {2799.2, 2421.9}, {2831.2, 2468.9}, {2856.3, 2505.5},
			{2872.4, 2530.6}, {2892.1, 2565.5}, {2904.5, 2586.8}, {2926.8, 2623.3}, {2936.9, 2638}, {2949.6, 2655.9}, {2969.6, 2681.9}, {2983.8, 2698.8}, {3000.8, 2718},
			{3024.9, 2744.3}, {3053.2, 2776.7}, {3075.2, 2803.7}, {3105.9, 2843.5}, {3119.2, 2861.5}, {3152.3, 2907.3}, {3225.8, 3008}, {3238.3, 3025.6}, {3250.8, 3043.5},
			{3263.6, 3063.1}, {3284.3, 3096.1}, {3291.7, 3108.7}, {3307.8, 3138}, {3322.6, 3173.1}, {3331.4, 3201.8}, {3339.2, 3238.5}, {3341.9, 3277.5}, {3341.7, 3307.7},
			{3338.8, 3335.7}, {3333.5, 3366.9}, {3318, 3417.3}, {3298.9, 3464.6}, {3279.8, 3500.5}, {3253.6, 3535.3}, {3219.9, 3570.9}, {3173.7, 3605.5}, {3110.9, 3651.3},
			{3000.2, 3731.7}, {2890.8, 3811.7}, {2776.4, 3894}, {2720, 3935.3}, {2626.2, 4003.5}, {2533.4, 4068.8}, {2424.7, 4147.6}, {2317.4, 4223.9}, {2208.6, 4303},
			{2120.1, 4367.8}, {2035.1, 4430.4}, {1991.4, 4465.7}, {1936.9, 4517.5}, {1903.2, 4552.8}, {1862.1, 4601.7}, {1826.7, 4652.4}, {1791.1, 4708.9}, {1733.3, 4813.2},
			{1668.8, 4934.8}, {1633.2, 4994.6}, {1602.2, 5039.6}, {1556.2, 5098.4}, {1515.7, 5145.7}, {1443.6, 5214.8}, {1374.8, 5271.7}, {1355.5, 5287.8}, {1275.2, 5355.6},
			{1185, 5430}, {1086.5, 5516.2}, {782.6, 5770.8}, {250.8, 6220}, {212, 6255.4}, {173.5, 6288.5}, {60.2, 6380.1}, {-59, 6484.1}, {-156.7, 6564.5}, {-193.4, 6595},
			{-451.5, 6813.7}, {-479.8, 6837.6}, {-505.4, 6860.7}, {-521.6, 6877.4}, {-547.2, 6906.8}, {-575.5, 6948.3}, {-600.2, 6993.3}, {-617.7, 7028.5}, {-677.4, 7146.4},
			{-711.7, 7220.2}, {-721.5, 7246.5}, {-726.7, 7267.2}, {-731.3, 7289.3}, {-733.6, 7312}, {-734.3, 7337.4}, {-733.4, 7361.3}, {-731.2, 7385.7}, {-726, 7416.9},
			{-710, 7495.9}, {-705.2, 7525.8}, {-702.3, 7553}, {-701, 7588.3}, {-702.2, 7620.1}, {-705.1, 7649.4}};
	/** How far along the line each point is. */
	private static final double[] ALONG = new double[POINTS.length];
	public static final double LENGTH;
	/** Where the front of a train stops at the platforms of Trapani and of Paceco; where it goes into the haze, towards Marsala. */
	public static final double TRAPANI = 64, PACECO = 4500, FAR = 2 * PACECO - TRAPANI;

	static {
		double gone = 0;
		for (int i = 1; i < POINTS.length; i++) {
			gone += Math.hypot(POINTS[i][0] - POINTS[i - 1][0], POINTS[i][1] - POINTS[i - 1][1]);
			ALONG[i] = gone;
		}
		LENGTH = gone;
	}

	/** The height of the top of the rails, a sample every two blocks, smoothed: made the first time it is asked for. */
	private static volatile double[] rails;

	private Ferrovia() {
	}

	/** The point of the line so far from the station of Trapani, {x, z}, and which way it goes there, {dx, dz}. */
	public static double[] at(double s) {
		s = Math.clamp(s, 0, LENGTH);
		int low = 0, high = POINTS.length - 2;
		while (low < high) {
			int mid = (low + high + 1) >>> 1;
			if (ALONG[mid] <= s) {
				low = mid;
			} else {
				high = mid - 1;
			}
		}
		double[] a = POINTS[low], b = POINTS[low + 1];
		double leg = ALONG[low + 1] - ALONG[low], f = leg == 0 ? 0 : (s - ALONG[low]) / leg;
		return new double[] {a[0] + (b[0] - a[0]) * f, a[1] + (b[1] - a[1]) * f, (b[0] - a[0]) / Math.max(leg, 1e-6), (b[1] - a[1]) / Math.max(leg, 1e-6)};
	}

	/** How far along the line a place beside it is; not a number when it is farther than so much. */
	public static double lungo(double x, double z, double far) {
		double best = far, at = Double.NaN;
		for (int k = 1; k < POINTS.length; k++) {
			double[] a = POINTS[k - 1], b = POINTS[k];
			if (x < Math.min(a[0], b[0]) - far || x > Math.max(a[0], b[0]) + far || z < Math.min(a[1], b[1]) - far || z > Math.max(a[1], b[1]) + far) {
				continue;
			}
			double dx = b[0] - a[0], dz = b[1] - a[1], t = Math.clamp(((x - a[0]) * dx + (z - a[1]) * dz) / Math.max(1e-6, dx * dx + dz * dz), 0, 1), d = Math.hypot(x - a[0] - dx * t, z - a[1] - dz * t);
			if (d < best) {
				best = d;
				at = ALONG[k - 1] + (ALONG[k] - ALONG[k - 1]) * t;
			}
		}
		return at;
	}

	/** Whether a place is on this track, whose rails are drawn by the screen (BinariRenderer) and not laid as blocks. */
	public static boolean binario(double x, double z) {
		for (int k = 1; k < POINTS.length; k++) {
			double[] a = POINTS[k - 1], b = POINTS[k];
			if (x < Math.min(a[0], b[0]) - 2 || x > Math.max(a[0], b[0]) + 2 || z < Math.min(a[1], b[1]) - 2 || z > Math.max(a[1], b[1]) + 2) {
				continue;
			}
			double dx = b[0] - a[0], dz = b[1] - a[1], t = Math.clamp(((x - a[0]) * dx + (z - a[1]) * dz) / Math.max(1e-6, dx * dx + dz * dz), 0, 1);
			if (Math.hypot(x - a[0] - dx * t, z - a[1] - dz * t) < 1.6) {
				return true;
			}
		}
		return false;
	}

	/** The top of the rails so far along the line: the street level the generator gave them, without its steps. */
	public static double railY(double s) {
		double[] r = rails;
		if (r == null) {
			r = profile();
		}
		double i = Math.clamp(s / 2, 0, r.length - 1.001);
		int k = (int) i;
		return r[k] + (r[k + 1] - r[k]) * (i - k);
	}

	private static synchronized double[] profile() {
		if (rails != null) {
			return rails;
		}
		int n = (int) Math.ceil(LENGTH / 2) + 2;
		double[] raw = new double[n], out = new double[n];
		for (int k = 0; k < n; k++) {
			double[] p = at(k * 2);
			raw[k] = CityTerrain.streetY((int) Math.floor(p[0]), (int) Math.floor(p[1])) + TreniMilo.ROTAIA;
		}
		for (int k = 0; k < n; k++) {
			double sum = 0;
			int count = 0;
			for (int j = Math.max(0, k - 5); j <= Math.min(n - 1, k + 5); j++) {
				sum += raw[j];
				count++;
			}
			out[k] = sum / count;
		}
		rails = out;
		return out;
	}
}
