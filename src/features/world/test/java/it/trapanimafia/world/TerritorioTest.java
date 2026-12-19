package it.trapanimafia.world;

import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.city.Polygon2;
import it.trapanimafia.world.route.RouteFinder;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Phase 8, the territory checked (docs/ROADMAP.md): how much of the comune of Trapani the generated region covers, and whether the roads one drives on hold
 * together, piece by piece. Writes reports/copertura-territorio.md.
 */
class TerritorioTest {
	/** South-east of this corner the comune is the exclave of Fulgatore (the seventh ring of its outline in OpenStreetMap). */
	private static final int EXCLAVE_X = 7_500, EXCLAVE_Z = 6_250;

	@Test
	void theComuneIsThereAndItsRoadsHoldTogether() throws Exception {
		CityData data = CityRepository.get().data();
		Polygon2 comune = data.comune();
		assertNotNull(comune, "the outline of the comune");
		// the territory: the share of the comune's area inside the region, sampled every 25 blocks
		// the main body of the comune, and the exclave of Fulgatore in the interior, far to the east of the region
		long inside = 0, covered = 0, exclave = 0;
		for (int x = comune.minX / 10; x <= comune.maxX / 10; x += 25) {
			for (int z = comune.minZ / 10; z <= comune.maxZ / 10; z += 25) {
				if (comune.containsBlock(x, z)) {
					if (x > EXCLAVE_X && z > EXCLAVE_Z) {
						exclave++;
						continue;
					}
					inside++;
					covered += data.inRegion(x, z) ? 1 : 0;
				}
			}
		}
		double area = inside * 625 / 1e6, share = covered * 100.0 / inside, away = exclave * 625 / 1e6;
		int buildings = 0, out = 0;
		for (Building b : data.buildings()) {
			double[] c = b.shape().centroid();
			int x = (int) Math.floor(c[0] / 10), z = (int) Math.floor(c[1] / 10);
			if (comune.containsBlock(x, z)) {
				buildings++;
				out += data.inRegion(x, z) ? 0 : 1;
			}
		}
		// the roads one drives on: pieces joined at their ends and where they cross
		List<Road> roads = new ArrayList<>();
		for (Road r : data.roads()) {
			if (RouteFinder.drivable(r) && r.line().size() > 1) {
				roads.add(r);
			}
		}
		int n = roads.size();
		int[] parent = new int[n];
		for (int i = 0; i < n; i++) {
			parent[i] = i;
		}
		Map<Long, Integer> ends = new HashMap<>();
		for (int i = 0; i < n; i++) {
			Road r = roads.get(i);
			for (int k = 0; k < r.line().size(); k++) {
				long key = (long) Math.round(r.line().x(k) / 10.0) << 32 | Math.round(r.line().z(k) / 10.0) & 0xFFFFFFFFL;
				Integer other = ends.putIfAbsent(key, i);
				if (other != null) {
					join(parent, i, other);
				}
			}
		}
		Map<Integer, Double> length = new HashMap<>();
		double total = 0, inComune = 0;
		for (int i = 0; i < n; i++) {
			Road r = roads.get(i);
			boolean ours = comune.containsBlock(r.line().x(0) / 10, r.line().z(0) / 10);
			double len = r.line().lengthMetres();
			if (ours) {
				length.merge(find(parent, i), len, Double::sum);
				inComune += len;
			}
			total += len;
		}
		double biggest = length.values().stream().mapToDouble(Double::doubleValue).max().orElse(0);
		long islands = length.values().stream().filter(v -> v > 50 && v < biggest).count();
		double joined = biggest * 100 / inComune;
		String report = String.format(Locale.ITALIAN, """
				# Copertura del territorio e strade percorribili

				Scritto da `TerritorioTest` (fase 8 della roadmap) dai dati della città che il mod porta con sé.

				## Il territorio
				- Il corpo principale del comune di Trapani, nel contorno di OpenStreetMap: circa %.1f km² (campionati ogni 25 blocchi), coperto dalla regione generata per il %.1f%%.
				- L'exclave di Fulgatore, nell'interno a est: circa %.1f km², fuori dalla regione. È nella fase 12 (studi/TRAPANI.md, idea 21).
				- Edifici dentro il comune: %d, di cui %d fuori dalla regione.

				## Le strade che si guidano
				- Strade percorribili in auto in tutta la regione: %d pezzi, %.0f km; dentro il comune %.0f km.
				- Unite in un'unica rete: %.1f%% dei chilometri del comune; pezzi staccati più lunghi di 50 m: %d.
				""", area, share, away, buildings, out, n, total / 1000, inComune / 1000, joined, islands);
		Files.createDirectories(Path.of("reports"));
		Files.writeString(Path.of("reports/copertura-territorio.md"), report);
		System.out.println(report);
		assertTrue(share > 95, "the region covers " + share + "% of the main body of the comune");
		assertTrue(joined > 90, "the drivable roads of the comune in one net: " + joined + "%");
	}

	private static int find(int[] parent, int i) {
		while (parent[i] != i) {
			parent[i] = parent[parent[i]];
			i = parent[i];
		}
		return i;
	}

	private static void join(int[] parent, int a, int b) {
		parent[find(parent, a)] = find(parent, b);
	}
}
