package it.trapanimafia.world;

import com.google.gson.GsonBuilder;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums;
import it.trapanimafia.world.city.CityEnums.HeightSource;
import it.trapanimafia.world.city.CityEnums.Landmark;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.city.CityFeatures.Tree;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** What the data of the city know of the real one, for the report of tools/fedelta.py [TF-26]. */
class FedeltaTest {
	private static String parte(long n, long of) {
		return String.format(java.util.Locale.ITALIAN, "%,d (%.0f%%)", n, 100.0 * n / Math.max(1, of));
	}

	@Test
	void whatIsKnown() throws Exception {
		CityData d = CityRepository.get().data();
		List<List<String>> rows = new ArrayList<>();
		Map<HeightSource, Integer> by = new EnumMap<>(HeightSource.class);
		int landmarks = 0, here = 0, own = 0;
		for (Building b : d.buildings()) {
			by.merge(b.heightSource(), 1, Integer::sum);
			landmarks += b.landmark() != Landmark.NONE ? 1 : 0;
			here += (b.flags() & CityEnums.FLAG_IN_COMUNE) != 0 ? 1 : 0;
			own += b.fromMap() ? 0 : 1;
		}
		int all = d.buildings().size();
		rows.add(List.of("Edifici nella regione della città", String.format(java.util.Locale.ITALIAN, "%,d", all)));
		rows.add(List.of("di cui nel comune di Trapani", parte(here, all)));
		rows.add(List.of("con il contorno di OpenStreetMap", parte(own, all)));
		rows.add(List.of("altezza misurata dal laser", parte(by.getOrDefault(HeightSource.LASER, 0), all)));
		rows.add(List.of("altezza dalla carta tecnica 1:2000", parte(by.getOrDefault(HeightSource.MAP, 0), all)));
		rows.add(List.of("altezza scritta su OpenStreetMap", parte(by.getOrDefault(HeightSource.TAG_HEIGHT, 0) + by.getOrDefault(HeightSource.TAG_LEVELS, 0), all)));
		rows.add(List.of("altezza dedotta dai vicini", parte(all - by.getOrDefault(HeightSource.LASER, 0) - by.getOrDefault(HeightSource.MAP, 0) - by.getOrDefault(HeightSource.TAG_HEIGHT, 0) - by.getOrDefault(HeightSource.TAG_LEVELS, 0) - by.getOrDefault(HeightSource.LANDMARK, 0), all)));
		rows.add(List.of("monumenti riconosciuti e fatti a mano", String.valueOf(landmarks)));
		double metres = 0, wide = 0;
		int named = 0;
		for (Road r : d.roads()) {
			double l = 0;
			for (int k = 1; k < r.line().size(); k++) {
				l += Math.hypot(r.line().x(k) - r.line().x(k - 1), r.line().z(k) - r.line().z(k - 1)) / 10.0;
			}
			metres += l;
			wide += r.widthDm() > 0 ? l : 0;
			String name = d.string(r.name());
			named += name != null && !name.isEmpty() ? 1 : 0;
		}
		rows.add(List.of("chilometri di vie", String.format(java.util.Locale.ITALIAN, "%.0f", metres / 1000)));
		rows.add(List.of("tratti di via con il loro nome", parte(named, d.roads().size())));
		Map<Integer, Integer> trees = new TreeMap<>();
		for (Tree t : d.trees()) {
			trees.merge(t.species(), 1, Integer::sum);
		}
		rows.add(List.of("alberi al loro posto, dalla mappa", String.format(java.util.Locale.ITALIAN, "%,d di %d specie", d.trees().size(), trees.size())));
		rows.add(List.of("luoghi con un nome (negozi, uffici, chiese)", String.format(java.util.Locale.ITALIAN, "%,d", d.pois().size())));
		Map<String, Object> out = new LinkedHashMap<>();
		out.put("versione", Rifinitura.VERSIONE);
		out.put("righe", rows);
		Map<String, Integer> ground = new TreeMap<>(); // how high the ground is under each monument: the laser counts from there
		for (Building b : d.buildings()) {
			if (b.landmark() != Landmark.NONE) {
				int[] y = new int[25];
				for (int k = 0; k < 25; k++) {
					y[k] = CityTerrain.groundY((int) (b.shape().minX / 10.0 + (b.shape().maxX - b.shape().minX) / 40.0 * (k % 5)), (int) (b.shape().minZ / 10.0 + (b.shape().maxZ - b.shape().minZ) / 40.0 * (k / 5)));
				}
				java.util.Arrays.sort(y);
				ground.put(String.valueOf(b.osmRef()), y[12]);
			}
		}
		out.put("terra", ground);
		Files.createDirectories(Path.of("build/fedelta"));
		Files.writeString(Path.of("build/fedelta/numeri.json"), new GsonBuilder().disableHtmlEscaping().setPrettyPrinting().create().toJson(out));
		rows.forEach(r -> System.out.println("  " + r));
		assertTrue(by.getOrDefault(HeightSource.LASER, 0) + by.getOrDefault(HeightSource.MAP, 0) > all * 0.6, "most heights are measured: " + by);
	}
}
