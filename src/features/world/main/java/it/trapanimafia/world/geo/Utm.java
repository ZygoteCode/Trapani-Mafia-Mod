package it.trapanimafia.world.geo;

/**
 * WGS84 &lt;-&gt; UTM (northern hemisphere, EPSG:326zz) using the Krüger series to 4th order in n.
 * Accuracy is well below one millimetre inside a zone, far beyond the 1 m block grid.
 * <p>
 * Pure Java: shared by the offline importer and the mod runtime.
 */
public final class Utm {
	private static final double A_AXIS = 6378137.0;
	private static final double FLATTENING = 1.0 / 298.257223563;
	private static final double K0 = 0.9996;
	private static final double FALSE_EASTING = 500000.0;

	private static final double N = FLATTENING / (2.0 - FLATTENING);
	private static final double RECTIFYING_RADIUS;
	private static final double ECC;
	private static final double[] ALPHA;
	private static final double[] BETA;
	private static final double[] DELTA;

	static {
		double n2 = N * N;
		double n3 = n2 * N;
		double n4 = n3 * N;
		RECTIFYING_RADIUS = A_AXIS / (1.0 + N) * (1.0 + n2 / 4.0 + n4 / 64.0);
		ECC = 2.0 * Math.sqrt(N) / (1.0 + N);
		ALPHA = new double[]{
				N / 2.0 - 2.0 / 3.0 * n2 + 5.0 / 16.0 * n3 + 41.0 / 180.0 * n4,
				13.0 / 48.0 * n2 - 3.0 / 5.0 * n3 + 557.0 / 1440.0 * n4,
				61.0 / 240.0 * n3 - 103.0 / 140.0 * n4,
				49561.0 / 161280.0 * n4
		};
		BETA = new double[]{
				N / 2.0 - 2.0 / 3.0 * n2 + 37.0 / 96.0 * n3 - 1.0 / 360.0 * n4,
				1.0 / 48.0 * n2 + 1.0 / 15.0 * n3 - 437.0 / 1440.0 * n4,
				17.0 / 480.0 * n3 - 37.0 / 840.0 * n4,
				4397.0 / 161280.0 * n4
		};
		DELTA = new double[]{
				2.0 * N - 2.0 / 3.0 * n2 - 2.0 * n3 + 116.0 / 45.0 * n4,
				7.0 / 3.0 * n2 - 8.0 / 5.0 * n3 - 227.0 / 45.0 * n4,
				56.0 / 15.0 * n3 - 136.0 / 35.0 * n4,
				4279.0 / 630.0 * n4
		};
	}

	private Utm() {
	}

	private static double centralMeridian(int zone) {
		return Math.toRadians(-183.0 + 6.0 * zone);
	}

	/** @return {easting, northing} in metres. */
	public static double[] forward(double latDeg, double lonDeg, int zone) {
		double phi = Math.toRadians(latDeg);
		double lambda = Math.toRadians(lonDeg) - centralMeridian(zone);
		double sinPhi = Math.sin(phi);
		double t = Math.sinh(atanh(sinPhi) - ECC * atanh(ECC * sinPhi));
		double xiP = Math.atan2(t, Math.cos(lambda));
		double etaP = atanh(Math.sin(lambda) / Math.sqrt(1.0 + t * t));
		double xi = xiP;
		double eta = etaP;
		for (int j = 1; j <= 4; j++) {
			xi += ALPHA[j - 1] * Math.sin(2 * j * xiP) * Math.cosh(2 * j * etaP);
			eta += ALPHA[j - 1] * Math.cos(2 * j * xiP) * Math.sinh(2 * j * etaP);
		}
		return new double[]{FALSE_EASTING + K0 * RECTIFYING_RADIUS * eta, K0 * RECTIFYING_RADIUS * xi};
	}

	/** @return {latitude, longitude} in degrees. */
	public static double[] inverse(double easting, double northing, int zone) {
		double xi = northing / (K0 * RECTIFYING_RADIUS);
		double eta = (easting - FALSE_EASTING) / (K0 * RECTIFYING_RADIUS);
		double xiP = xi;
		double etaP = eta;
		for (int j = 1; j <= 4; j++) {
			xiP -= BETA[j - 1] * Math.sin(2 * j * xi) * Math.cosh(2 * j * eta);
			etaP -= BETA[j - 1] * Math.cos(2 * j * xi) * Math.sinh(2 * j * eta);
		}
		double chi = Math.asin(Math.sin(xiP) / Math.cosh(etaP));
		double phi = chi;
		for (int j = 1; j <= 4; j++) {
			phi += DELTA[j - 1] * Math.sin(2 * j * chi);
		}
		double lambda = centralMeridian(zone) + Math.atan2(Math.sinh(etaP), Math.cos(xiP));
		return new double[]{Math.toDegrees(phi), Math.toDegrees(lambda)};
	}

	private static double atanh(double x) {
		return 0.5 * Math.log((1.0 + x) / (1.0 - x));
	}
}
