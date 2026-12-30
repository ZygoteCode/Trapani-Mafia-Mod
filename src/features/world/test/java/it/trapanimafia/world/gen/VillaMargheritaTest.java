package it.trapanimafia.world.gen;

import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.TreeKind;
import it.trapanimafia.world.city.CityDataIO;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The garden of the Villa Margherita (TF-19) on the real map; its ground and its furniture are also written to build/villa.csv. */
class VillaMargheritaTest {
	private static CityData data;
	private static VillaMargherita villa;

	@BeforeAll
	static void load() throws Exception {
		try (InputStream in = VillaMargheritaTest.class.getResourceAsStream("/data/trapani_mafia/city/trapani_city.tpcd")) {
			assertNotNull(in, "bundled city data missing");
			data = CityDataIO.read(in);
		}
		villa = VillaMargherita.of(data);
		assertNotNull(villa, "the garden is in the data");
		List<String> rows = new ArrayList<>();
		for (int z = villa.minZ() - 3; z <= villa.maxZ() + 3; z++) {
			for (int x = villa.minX() - 3; x <= villa.maxX() + 3; x++) {
				rows.add(x + ";" + z + ";" + (villa.gate(x, z) == 2 ? "PILLAR" : villa.gate(x, z) == 1 ? "GATE" : villa.ground(x, z).name()));
			}
		}
		villa.pieces().forEach(p -> rows.add(p.x() + ";" + p.z() + ";" + p.id()));
		villa.palms().forEach(p -> rows.add(p[0] + ";" + p[1] + ";palma"));
		Files.createDirectories(Path.of("build"));
		Files.write(Path.of("build/villa.csv"), rows);
	}

	private static long count(String id) {
		return villa.pieces().stream().filter(p -> p.id().equals(id)).count();
	}

	@Test
	void whatIsNoBedIsAvenue() {
		int beds = 0, avenues = 0;
		for (int z = villa.minZ(); z <= villa.maxZ(); z++) {
			for (int x = villa.minX(); x <= villa.maxX(); x++) {
				switch (villa.ground(x, z)) {
					case BED -> beds++;
					case AVENUE -> avenues++;
					default -> {
					}
				}
			}
		}
		assertTrue(beds > 7000 && avenues > 7000, "beds " + beds + ", avenues " + avenues);
		assertEquals(VillaMargherita.Ground.AVENUE, villa.ground(242, -16), "the Viale delle Palme");
		assertEquals(VillaMargherita.Ground.OUTSIDE, villa.ground(180, 0));
	}

	@Test
	void theFourGatesAreOpenBetweenTheirPillars() {
		assertEquals(4, villa.gates().size(), "gates: " + villa.gates().stream().map(g -> Math.round(g[0]) + "," + Math.round(g[1])).toList());
		Set<Long> pillars = new HashSet<>();
		int open = 0;
		for (int z = villa.minZ() - 2; z <= villa.maxZ() + 2; z++) {
			for (int x = villa.minX() - 2; x <= villa.maxX() + 2; x++) {
				if (villa.gate(x, z) == 2) {
					pillars.add(((long) x << 32) | (z & 0xFFFFFFFFL));
				}
				open += villa.gate(x, z) == 1 ? 1 : 0;
			}
		}
		assertEquals(8, pillars.size(), "two pillars to a gate");
		assertTrue(open >= 4 * 6, "the openings: " + open);
	}

	@Test
	void theFurnitureStandsOnThePavingAndLooksAtTheAvenue() {
		assertTrue(count("lampione_storico") >= 20, "lamps: " + count("lampione_storico"));
		assertTrue(count("panchina_villa") >= 14, "benches: " + count("panchina_villa"));
		assertTrue(count("busto_pietra") >= 6, "busts: " + count("busto_pietra"));
		Set<Long> taken = new HashSet<>();
		for (VillaMargherita.Piece p : villa.pieces()) {
			assertEquals(VillaMargherita.Ground.AVENUE, villa.ground(p.x(), p.z()), p + " stands in a bed");
			assertTrue(taken.add(((long) p.x() << 32) | (p.z() & 0xFFFFFFFFL)), p + " stands on another piece");
			assertTrue(!villa.hedge(p.x(), p.z()), p + " stands in a hedge: in the game there is only the hedge");
		}
		assertTrue(villa.palms().size() >= 16, "palms of the avenue: " + villa.palms().size());
		villa.palms().forEach(p -> assertEquals(VillaMargherita.Ground.BED, villa.ground(p[0], p[1])));
	}

	/** In the game there were three palms along the avenue of the palms: the trees of the map stood in their place, whatever they were. */
	@Test
	void theAvenueOfThePalmsHasThem() {
		CityIndex index = new CityIndex(data);
		int palms = 0, others = 0;
		java.util.Map<String, Integer> said = new java.util.TreeMap<>();
		for (int[] p : villa.palms()) {
			boolean mapped = false, palm = false;
			for (int t : index.trees(p[0] - 5, p[1] - 5, p[0] + 5, p[1] + 5)) {
				var tree = data.trees().get(t);
				if (Math.abs(tree.blockX() - p[0]) <= 5 && Math.abs(tree.blockZ() - p[1]) <= 5) {
					mapped = true;
					String species = data.string(tree.species());
					said.merge(String.valueOf(species), 1, Integer::sum);
					palm |= species == null || TreeKind.of(species, false, true).name().contains("PHOENIX") || TreeKind.of(species, false, true) == TreeKind.WASHINGTONIA;
				}
			}
			palms += !mapped || palm ? 1 : 0;
			others += mapped && !palm ? 1 : 0;
		}
		System.out.println("viale delle palme: " + palms + " palme, " + others + " altri alberi; la mappa dice " + said);
		assertTrue(palms >= 12, palms + " palms, " + others + " other trees: " + said);
	}

	@Test
	void theParrotsAreInsideTheCages() {
		List<int[]> birds = VillaBirds.spots(data, new CityIndex(data));
		assertTrue(birds.size() >= 4 && birds.size() <= 24, "parrots: " + birds.size());
		for (int[] b : birds) {
			assertTrue(b[0] > 262 && b[0] < 281 && b[1] > 124 && b[1] < 142, "a parrot at " + b[0] + "," + b[1]);
		}
	}
}
