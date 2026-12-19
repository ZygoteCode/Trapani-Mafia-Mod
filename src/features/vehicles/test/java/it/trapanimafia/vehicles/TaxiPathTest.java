package it.trapanimafia.vehicles;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TaxiPathTest {
	@Test
	void joints_of_the_map_disappear_but_corners_stay() {
		List<double[]> path = new ArrayList<>();
		// a slightly wobbly straight street, vertices every 5 blocks, plus a joint 1 block from the previous vertex
		for (int i = 0; i <= 20; i++) {
			path.add(new double[]{i * 5, (i % 2) * 0.6});
			if (i == 7) {
				path.add(new double[]{i * 5 + 1, 0.3});
			}
		}
		// then a right-angle turn
		for (int i = 1; i <= 10; i++) {
			path.add(new double[]{100, i * 5.0});
		}
		List<double[]> out = PathDriver.simplify(path);
		assertEquals(3, out.size(), "start, corner, end");
		assertEquals(100, out.get(1)[0], 1e-9);
		assertEquals(0, out.get(1)[1], 1e-9);
		// every original point stays within 1.5 blocks of the simplified path: the taxi does not cut through buildings
		for (double[] p : path) {
			double best = Double.MAX_VALUE;
			for (int i = 1; i < out.size(); i++) {
				best = Math.min(best, distance(out.get(i - 1), out.get(i), p));
			}
			assertTrue(best <= 1.5 + 1e-9, "point off the simplified path by " + best);
		}
	}

	@Test
	void shortPathsAreLeftAlone() {
		List<double[]> two = List.of(new double[]{0, 0}, new double[]{10, 0});
		assertEquals(two, PathDriver.simplify(two));
	}

	private static double distance(double[] a, double[] b, double[] p) {
		double dx = b[0] - a[0], dz = b[1] - a[1], len2 = dx * dx + dz * dz;
		double t = len2 == 0 ? 0 : Math.clamp(((p[0] - a[0]) * dx + (p[1] - a[1]) * dz) / len2, 0.0, 1.0);
		return Math.hypot(a[0] + t * dx - p[0], a[1] + t * dz - p[1]);
	}
}
