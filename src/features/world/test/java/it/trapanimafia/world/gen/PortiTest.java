package it.trapanimafia.world.gen;

import com.google.gson.GsonBuilder;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.geo.TrapaniGrid;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The small ports of the province (phase 20 [PV-37]): boats along the quays, on the water, none across another; the trawlers of Mazara; quays and not meadows by the water. */
class PortiTest {
	private static Set<CityRepository.Loaded> datasets(Porti.Porto p) {
		Set<CityRepository.Loaded> out = new LinkedHashSet<>();
		for (int[] d : new int[][] {{0, 0}, {-1, -1}, {1, -1}, {-1, 1}, {1, 1}}) {
			CityRepository.Loaded l = CityRepository.at(p.x() + d[0] * p.raggio(), p.z() + d[1] * p.raggio());
			if (l != null) {
				out.add(l);
			}
		}
		return out;
	}

	@Test
	void everyPortHasItsBoats() {
		int trawlers = 0, all = 0;
		for (Porti.Porto p : Porti.all()) {
			assertNotNull(Comuni.of(p.comune()), p.id());
			int big = 0, small = 0;
			for (CityRepository.Loaded l : datasets(p)) {
				Porti.Barche b = Porti.barche(l.data(), l.index());
				big += (int) b.pescherecci().stream().filter(o -> Porti.at((int) o.x(), (int) o.z()) == p).count();
				small += (int) b.gozzi().stream().filter(o -> Porti.at((int) o.x(), (int) o.z()) == p).count();
				for (Porti.Ormeggio o : b.pescherecci()) {
					double rad = Math.toRadians(o.yaw());
					for (double a = -12; a <= 12; a += 1) {
						assertFalse(l.data().landMask().isLand((int) Math.floor(o.x() - Math.sin(rad) * a), (int) Math.floor(o.z() + Math.cos(rad) * a)), "a trawler aground at " + p.id());
					}
				}
				List<Porti.Ormeggio> boats = b.pescherecci();
				for (int i = 0; i < boats.size(); i++) {
					for (int j = 0; j < i; j++) {
						assertTrue(Math.hypot(boats.get(i).x() - boats.get(j).x(), boats.get(i).z() - boats.get(j).z()) > 6.5, "two trawlers in one at " + p.id());
					}
				}
				assertEquals(b.ponti().isEmpty(), boats.isEmpty());
			}
			System.out.println(p.id() + ": " + big + " pescherecci, " + small + " gozzi");
			assertTrue(big >= Math.min(1, p.pescherecci()) && big + small > 0, p.id() + " is empty");
			trawlers += big;
			all += small;
		}
		assertTrue(trawlers >= 40 && all > 150, trawlers + " trawlers, " + all + " gozzi");
	}

	private static List<Porti.Ormeggio> afloat(String town, long day, double hour) {
		List<Porti.Ormeggio> out = new ArrayList<>();
		for (var b : it.trapanimafia.world.live.mare.Uscite.barche(town)) {
			var s = it.trapanimafia.world.live.mare.Uscite.dove(b, it.trapanimafia.world.live.mare.Navigazione.clock(day, hour));
			if (s != null) {
				out.add(new Porti.Ormeggio(s.x(), s.z(), s.yaw(), b.posto().livrea()));
			}
		}
		return out;
	}

	/** {@code TRAPANI_PORTI="name:x0,z0,x1,z1[,day,hour];..."}: the boats there, the trawlers where they are at that moment or else all at their moorings, for the previews (figure= of tools/preview_strada.py), into build/anteprime-citta/name-barche.json. */
	@Test
	void writesTheBoatsForThePreviews() throws Exception {
		String asked = System.getenv("TRAPANI_PORTI");
		if (asked == null || asked.isBlank()) {
			return;
		}
		String[] colours = {"azzurro", "rosso", "verde", "giallo"};
		for (String one : asked.split(";")) {
			String[] n = one.split("[:,]");
			int x0 = Integer.parseInt(n[1]), z0 = Integer.parseInt(n[2]), x1 = Integer.parseInt(n[3]), z1 = Integer.parseInt(n[4]);
			CityRepository.Loaded l = CityRepository.over(x0, z0, x1, z1);
			List<Map<String, Object>> out = new ArrayList<>();
			for (Porti.Ormeggio o : n.length > 6 ? afloat(Porti.at((x0 + x1) / 2, (z0 + z1) / 2).comune(), Long.parseLong(n[5]), Double.parseDouble(n[6])) : Porti.barche(l.data(), l.index()).pescherecci()) {
				if (o.x() > x0 && o.x() < x1 && o.z() > z0 && o.z() < z1) {
					Map<String, Object> f = new LinkedHashMap<>();
					f.put("model", "navi/peschereccio");
					f.put("texture", "peschereccio" + (o.livrea() == 0 ? "" : "_" + o.livrea()));
					f.put("at", List.of(o.x(), TrapaniGrid.SEA_SURFACE_Y + 0.89, o.z()));
					f.put("yaw", o.yaw());
					f.put("scale", 2);
					out.add(f);
				}
			}
			for (int cx = x0 >> 4; cx <= x1 >> 4; cx++) {
				for (int cz = z0 >> 4; cz <= z1 >> 4; cz++) {
					for (double[] s : HarbourBoats.spots(l.data(), l.index(), cx << 4, cz << 4)) {
						int h = Math.floorMod(CityHash.at((int) Math.floor(s[0]), (int) Math.floor(s[1]), 77), 4);
						Map<String, Object> f = new LinkedHashMap<>();
						f.put("model", "arredi/gozzo");
						f.put("texture", "src/features/arredi/main/resources/assets/trapani_mafia/textures/entity/gozzo_" + colours[h] + ".png");
						f.put("at", List.of(s[0], TrapaniGrid.SEA_SURFACE_Y + 0.6, s[1]));
						f.put("yaw", s[2]);
						out.add(f);
					}
				}
			}
			Path to = Path.of(System.getProperty("user.dir"), "build", "anteprime-citta", n[0] + "-barche.json");
			Files.writeString(to, new GsonBuilder().setPrettyPrinting().create().toJson(out));
			System.out.println(out.size() + " barche in " + to);
		}
	}
}
