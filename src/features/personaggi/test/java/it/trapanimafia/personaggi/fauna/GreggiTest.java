package it.trapanimafia.personaggi.fauna;

import com.google.gson.GsonBuilder;
import it.trapanimafia.personaggi.fauna.Greggi.Gregge;
import it.trapanimafia.world.CityRepository;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The flocks of the province (phase 20 [PV-38]): pastures on grass, a free way between the two, many across a road; the hours of the day. */
class GreggiTest {
	@org.junit.jupiter.api.BeforeAll
	static void blocks() throws Exception {
		it.trapanimafia.arredi.GameBlocks.containers(); // the pastures are read from what the generator would lay
	}

	@Test
	void thereAreFlocksInTheHills() {
		int all = 0, roads = 0, squares = 0;
		List<Gregge> found = new ArrayList<>();
		// round Salemi, Vita, Calatafimi and Gibellina
		for (int cx = 14; cx <= 23; cx++) {
			for (int cz = 8; cz <= 17; cz++) {
				squares++;
				Gregge g = Greggi.look(cx, cz);
				if (g.many() == 0) {
					continue;
				}
				all++;
				roads += g.road() ? 1 : 0;
				found.add(g);
				assertTrue(g.length() > 60 && g.length() < 150, "from a pasture to the other: " + g.length());
				assertTrue(g.many() >= 12 && g.many() <= 22);
				for (double t = 0; t <= 1; t += 0.05) {
					int x = (int) (g.ax() + (g.bx() - g.ax()) * t), z = (int) (g.az() + (g.bz() - g.az()) * t);
					CityRepository.Loaded data = CityRepository.at(x, z);
					assertTrue(data.data().landMask().isLand(x, z), "not in the water");
					assertEquals(0, data.index().buildings(x - 2, z - 2, x + 2, z + 2).length, "not through a house");
				}
			}
		}
		System.out.println("greggi: " + all + " in " + squares + " riquadri, " + roads + " attraversano una strada");
		found.stream().filter(Gregge::road).limit(8).forEach(g -> System.out.printf("gregge %.0f,%.0f -> %.0f,%.0f (%d)%n", g.ax(), g.az(), g.bx(), g.bz(), g.many()));
		assertTrue(all >= 12 && all < squares * 0.6, all + " flocks");
		assertTrue(roads >= 3, roads + " cross a road");
	}

	@Test
	void theirDay() {
		Gregge g = new Gregge(1, 0, 0, 110, 0, true, 14);
		assertEquals(0, Greggi.along(g, 8)[0]);
		assertEquals(0, Greggi.along(g, 8)[1], "grazing");
		assertTrue(Greggi.along(g, Greggi.FIRST + 1)[1] > 0, "on the way");
		assertTrue(Greggi.along(g, Greggi.FIRST + 1)[0] > 0.4 && Greggi.along(g, Greggi.FIRST + 1)[0] < 0.6);
		assertEquals(1, Greggi.along(g, 14)[0], "in the other pasture");
		assertTrue(Greggi.along(g, Greggi.SECOND + 0.5)[1] > 0);
		assertEquals(0, Greggi.along(g, 19)[0], "back");
		assertFalse(Greggi.OUT > Greggi.FIRST);
	}

	/** {@code TRAPANI_GREGGE="name:cx,cz@hour"}: a flock as it is at an hour, for the previews, into build/anteprime-gente/name-figure.json. */
	@Test
	void writesAFlockForThePreviews() throws Exception {
		String asked = System.getenv("TRAPANI_GREGGE");
		if (asked == null || asked.isBlank()) {
			return;
		}
		String[] n = asked.split("[:,@]");
		Gregge g = Greggi.look(Integer.parseInt(n[1]), Integer.parseInt(n[2]));
		double hour = Double.parseDouble(n[3]);
		double[] at = Greggi.along(g, hour);
		double x = g.ax() + (g.bx() - g.ax()) * at[0], z = g.az() + (g.bz() - g.az()) * at[0], l = g.length(), ux = (g.bx() - g.ax()) / l, uz = (g.bz() - g.az()) / l;
		List<Map<String, Object>> out = new ArrayList<>();
		for (int k = 0; k <= g.many(); k++) {
			boolean dog = k == g.many();
			int row = k / 4, h = it.trapanimafia.world.gen.CityHash.at((int) g.id() + k, (int) (g.id() >> 32), 0x6EC8);
			double side = dog ? 4.2 : (k % 4 - 1.5) * 1.15 + Math.sin(k * 2.1) * 0.35, ahead = dog ? 2 : 5 - row * 1.5 + Math.sin(k * 5.7) * 0.4;
			double px = x + ux * ahead - uz * side, pz = z + uz * ahead + ux * side;
			Map<String, Object> o = new LinkedHashMap<>();
			o.put("model", dog ? "fauna/cane_mannara" : "fauna/pecora");
			o.put("texture", dog ? "cane_mannara" : "pecora_" + h % 4);
			o.put("poses", at[1] > 0 ? List.of(List.of("riposo", k * 0.4), List.of("passi", k * 0.13 % 1)) : List.of(List.of(k % 5 == 0 ? "riposo" : "bruca", k * 0.4)));
			o.put("hide", k == 0 || dog ? List.of() : List.of("corno_destro", "corno_sinistro"));
			o.put("at", List.of(px, it.trapanimafia.world.CityTerrain.streetStandY(px, pz), pz));
			o.put("yaw", Math.toDegrees(Math.atan2(-ux, uz)) + Math.sin(k * 3.3) * 9);
			o.put("scale", k >= 1 && k <= 3 ? 0.58 : k == 0 ? 1.08 : 0.94);
			out.add(o);
		}
		Path to = Path.of(System.getProperty("user.dir"), "build", "anteprime-gente", n[0] + "-figure.json");
		Files.createDirectories(to.getParent());
		Files.writeString(to, new GsonBuilder().setPrettyPrinting().create().toJson(out));
		System.out.printf("gregge a %.0f,%.0f, verso %.2f,%.2f%n", x, z, ux, uz);
	}
}
