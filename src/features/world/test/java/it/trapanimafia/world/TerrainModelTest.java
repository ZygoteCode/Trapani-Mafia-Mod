package it.trapanimafia.world;

import it.trapanimafia.world.geo.TrapaniGrid;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The terrain built from the elevation data (tools/build_terrain.py) reads back with the heights of the real places:
 * the old town a few metres above the sea, the top of Monte Erice at about 750 m, the sea west of the peninsula below
 * zero, nothing outside the region.
 */
class TerrainModelTest {
	private static TerrainModel terrain;

	@BeforeAll
	static void load() throws IOException {
		try (InputStream in = Files.newInputStream(Path.of("src/features/world/main/resources/data/trapani_mafia/city/trapani_terrain.tpth"))) {
			terrain = TerrainModel.load(in);
		}
	}

	private static double at(double lat, double lon) {
		double[] b = TrapaniGrid.toBlock(lat, lon);
		return terrain.heightAt(b[0], b[1]);
	}

	@Test
	void theOldTownIsAFewMetresAboveTheSea() {
		double centre = terrain.heightAt(0, 0);
		assertTrue(centre > 2 && centre < 10, "the centre of the grid: " + centre + " m");
		// Piazza Vittorio Veneto, in the middle of the city: a few metres
		double piazza = at(38.0172, 12.5145);
		assertTrue(piazza > 0.5 && piazza < 15, "Piazza Vittorio Veneto: " + piazza + " m");
	}

	@Test
	void monteEriceRisesToAbout750Metres() {
		double top = at(38.0376, 12.5870);
		assertTrue(top > 700 && top < 790, "the top of Monte Erice: " + top + " m");
	}

	@Test
	void theSeaIsBelowZeroAndOutsideThereIsNothing() {
		double sea = at(38.02, 12.45);
		assertTrue(sea < 0, "the sea west of the peninsula: " + sea + " m");
		assertTrue(Double.isNaN(terrain.heightAt(-100000, 0)), "outside the region");
	}

	@Test
	void theHeightsAreSmoothBetweenCells() {
		double a = terrain.heightAt(500, 500), b = terrain.heightAt(501, 500);
		assertTrue(Math.abs(a - b) < 2, "one block apart on the plain: " + a + " and " + b);
	}
}
