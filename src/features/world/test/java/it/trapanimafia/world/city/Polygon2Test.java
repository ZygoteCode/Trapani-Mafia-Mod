package it.trapanimafia.world.city;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Polygon2Test {
	/** 20 x 20 m block with a 6 x 6 m courtyard in the middle (decimetres). */
	private static Polygon2 palazzoWithCourtyard() {
		return new Polygon2(
				new int[][]{{0, 200, 200, 0}, {70, 130, 130, 70}},
				new int[][]{{0, 0, 200, 200}, {70, 70, 130, 130}});
	}

	@Test
	void courtyardIsAHole() {
		Polygon2 p = palazzoWithCourtyard();
		assertTrue(p.containsBlock(1, 1));
		assertTrue(p.containsBlock(18, 18));
		assertFalse(p.containsBlock(10, 10), "courtyard column must be outside");
		assertFalse(p.containsBlock(25, 5));
		assertEquals(400 - 36, p.areaSquareMetres(), 1e-6);
	}

	@Test
	void crossingsDelimitSpans() {
		Polygon2 p = palazzoWithCourtyard();
		double[][] holder = {new double[2]};
		int n = p.crossings(105, holder);
		assertEquals(4, n);
		assertEquals(0, holder[0][0], 1e-9);
		assertEquals(70, holder[0][1], 1e-9);
		assertEquals(130, holder[0][2], 1e-9);
		assertEquals(200, holder[0][3], 1e-9);
	}

	@Test
	void distanceToEdgeIsMetricInDecimetres() {
		Polygon2 p = palazzoWithCourtyard();
		assertEquals(25, p.distanceToEdge(25, 100), 1e-9);
		assertEquals(5, p.distanceToEdge(65, 100), 1e-9);
	}

	@Test
	void centroidOfSquare() {
		Polygon2 square = new Polygon2(new int[][]{{0, 100, 100, 0}}, new int[][]{{0, 0, 100, 100}});
		double[] c = square.centroid();
		assertEquals(50, c[0], 1e-9);
		assertEquals(50, c[1], 1e-9);
	}
}
