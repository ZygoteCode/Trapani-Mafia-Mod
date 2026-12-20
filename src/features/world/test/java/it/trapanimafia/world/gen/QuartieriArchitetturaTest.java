package it.trapanimafia.world.gen;

import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityDataIO;
import it.trapanimafia.world.city.CityEnums;
import it.trapanimafia.world.city.CityEnums.Epoch;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Lot;
import it.trapanimafia.world.city.Polygon2;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The looks of the quarters of phase 19 [UL-37]: the profiles read and plausible, on the houses of the data and on the fronts drawn. */
class QuartieriArchitetturaTest {
	private static CityData data;

	@BeforeAll
	static void load() throws Exception {
		try (InputStream in = QuartieriArchitetturaTest.class.getResourceAsStream("/data/trapani_mafia/city/trapani_city.tpcd")) {
			assertNotNull(in, "bundled city data missing");
			data = CityDataIO.read(in);
		}
	}

	private static Building block(long ref, Epoch epoch, int x, int z) {
		int[] xs = {x * 10, (x + 24) * 10, (x + 24) * 10, x * 10}, zs = {z * 10, z * 10, (z + 10) * 10, (z + 10) * 10};
		Lot lot = new Lot(xs[0], zs[0], x + 11, z + 9, -1, -1, 0, 7, true, 160);
		return new Building(ref, CityEnums.BuildingKind.APARTMENTS, new Polygon2(new int[][] {xs}, new int[][] {zs}), 16, 5, CityEnums.RoofShape.FLAT,
				CityEnums.HeightSource.LASER, -1, -1, -1, CityEnums.Landmark.NONE, 0, List.of(lot), epoch);
	}

	private static int count(Building b, String piece) {
		int found = 0;
		for (Fronts.Front f : Fronts.of(b, (x, z) -> !b.shape().containsBlock(x, z)).all) {
			Facades.Sheet s = Facades.of(b, f, false);
			for (String[] column : s.out) {
				for (String cell : column) {
					found += cell != null && cell.contains(piece) ? 1 : 0;
				}
			}
		}
		return found;
	}

	@Test
	void theProfilesAreReadAndPlausible() {
		assertEquals(4, ProfiliQuartiere.PROFILI.size());
		for (ProfiliQuartiere.Profilo p : ProfiliQuartiere.PROFILI) {
			assertTrue(p.x0() < p.x1() && p.z0() < p.z1() && p.x1() - p.x0() <= 1500 && p.z1() - p.z0() <= 1500, "bounds: " + p.id());
			assertTrue(!p.traits().isEmpty() && p.traits().values().stream().allMatch(v -> v > 0 && v <= 1), "shares: " + p.id());
			assertTrue(p.source().startsWith("https://") && !p.historyIt().isBlank() && !p.historyEn().isBlank(), "history and source: " + p.id());
			for (ProfiliQuartiere.Profilo q : ProfiliQuartiere.PROFILI) {
				boolean overlap = p != q && p.x0() < q.x1() && q.x0() < p.x1() && p.z0() < q.z1() && q.z0() < p.z1();
				assertTrue(!overlap, p.id() + " and " + q.id() + " overlap");
			}
		}
		assertNull(ProfiliQuartiere.at(0, 0), "the old town has none of these");
	}

	@Test
	void eachQuarterHasTheHousesOfItsEpoch() {
		Map<String, Map<Epoch, Integer>> seen = new java.util.HashMap<>();
		for (Building b : data.buildings()) {
			ProfiliQuartiere.Profilo p = ProfiliQuartiere.of(b);
			if (p != null) {
				seen.computeIfAbsent(p.id(), k -> new EnumMap<>(Epoch.class)).merge(b.epoch(), 1, Integer::sum);
			}
		}
		Map<String, List<Epoch>> expected = Map.of("cappuccinelli", List.of(Epoch.COUNCIL), "fontanelle_sud", List.of(Epoch.COUNCIL), "casa_santa", List.of(Epoch.POSTWAR),
				"villa_rosina", List.of(Epoch.VILLAGE, Epoch.POSTWAR));
		for (var e : expected.entrySet()) {
			Map<Epoch, Integer> counts = seen.get(e.getKey());
			assertNotNull(counts, "houses in " + e.getKey());
			int all = counts.values().stream().mapToInt(Integer::intValue).sum(), mine = e.getValue().stream().mapToInt(x -> counts.getOrDefault(x, 0)).sum();
			assertTrue(all >= 40, e.getKey() + " has houses: " + counts);
			assertTrue(mine >= all * 0.6, e.getKey() + " is mostly " + e.getValue() + ": " + counts);
		}
	}

	@Test
	void theFrontsShowTheirQuarter() {
		int porticoes = 0, verandas = 0, elsewhere = 0, blocks = 40;
		for (int k = 0; k < blocks; k++) {
			porticoes += count(block(9000 + k, Epoch.COUNCIL, 1400 + k * 5, -1300), "pilastro_portico") > 0 ? 1 : 0;
			verandas += count(block(9100 + k, Epoch.COUNCIL, 2200 + k * 5, 600), "veranda_") > 0 ? 1 : 0;
			elsewhere += count(block(9200 + k, Epoch.COUNCIL, 600 + k * 5, 2000), "pilastro_portico") + count(block(9300 + k, Epoch.COUNCIL, 600 + k * 5, 2000), "veranda_");
		}
		assertTrue(porticoes >= blocks / 4 && porticoes < blocks, "porticoes at Cappuccinelli on some blocks: " + porticoes);
		assertTrue(verandas >= blocks / 6 && verandas < blocks, "verandas at Fontanelle Sud on some blocks: " + verandas);
		assertEquals(0, elsewhere, "neither where the quarters have no such profile");
	}

	@Test
	void theRealBlocksOfTheQuartersShowThem() {
		it.trapanimafia.world.CityIndex index = new it.trapanimafia.world.CityIndex(data);
		Map<String, Integer> found = new java.util.TreeMap<>();
		StringBuilder why = new StringBuilder();
		for (Building b : data.buildings()) {
			ProfiliQuartiere.Profilo p = ProfiliQuartiere.of(b);
			if (p == null || b.epoch() != Epoch.COUNCIL || !Facades.grammar(b.kind())) {
				continue;
			}
			for (Fronts.Front f : Fronts.of(b, (x, z) -> !it.trapanimafia.world.CityTerrain.built(data, index, x, z)).all) {
				Facades.Sheet s = Facades.of(b, f, false);
				int pillars = 0, verandas = 0;
				for (String[] column : s.out) {
					for (String cell : column) {
						pillars += cell != null && cell.contains("pilastro_portico") ? 1 : 0;
						verandas += cell != null && cell.contains("veranda_") ? 1 : 0;
					}
				}
				found.merge(p.id() + ".fronti", 1, Integer::sum);
				found.merge(p.id() + ".porta", f.door >= 0 ? 1 : 0, Integer::sum);
				found.merge(p.id() + ".pilastri", pillars, Integer::sum);
				found.merge(p.id() + ".verande", verandas, Integer::sum);
				if (p.id().equals("cappuccinelli") && f.door >= 0 && why.length() < 600) {
					why.append(b.osmRef()).append(" n=").append(f.length()).append(" door=").append(f.door).append(" levels=").append(b.lotLevels(f.lot)).append(" portici=")
							.append(ProfiliQuartiere.has(b, ProfiliQuartiere.Tratto.PORTICI, 61L + f.lot * 7L + f.side.ordinal())).append("; ");
				}
			}
		}
		assertTrue(found.getOrDefault("cappuccinelli.pilastri", 0) > 0, "pillars at Cappuccinelli: " + found + " " + why);
		assertTrue(found.getOrDefault("fontanelle_sud.verande", 0) > 0, "verandas at Fontanelle Sud: " + found);
	}

	@Test
	void villaRosinaGrewAStoreyAtATime() {
		int houses = 0, waiting = 0;
		for (Building b : data.buildings()) {
			ProfiliQuartiere.Profilo p = ProfiliQuartiere.of(b);
			if (p == null || !p.id().equals("villa_rosina") || b.levels() < 2 || b.roof() != CityEnums.RoofShape.FLAT || !Facades.grammar(b.kind())
					|| b.epoch() != Epoch.VILLAGE && b.epoch() != Epoch.POSTWAR) {
				continue;
			}
			houses++;
			waiting += ProfiliQuartiere.unfinished(b, 0) ? 1 : 0;
		}
		assertTrue(houses >= 100, "houses of two storeys or more: " + houses);
		double share = waiting / (double) houses;
		assertTrue(share > 0.15 && share < 0.45, "the bars waiting on a terrace in a quarter of them or so: " + share);
	}
}
