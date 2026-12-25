package it.trapanimafia.world.gen;

import it.trapanimafia.arredi.GameBlocks;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityEnums.BuildingKind;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.gen.Camposanto.Cosa;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The cemeteries of the city and of the towns (phase 19 [UL-32]): each has its gate, one can walk from it to the avenue and among the tombs, and nothing stands on what the map has there. */
class CamposantoTest {
	private record Uno(String town, CityRepository.Loaded city, Camposanto c) {
	}

	private static final List<Uno> ALL = new ArrayList<>();

	@BeforeAll
	static void load() throws Exception {
		GameBlocks.containers();
		Set<Object> seen = new HashSet<>();
		for (int z = -8_000; z < 150_000; z += 2_000) {
			for (int x = -66_000; x < 60_000; x += 2_000) {
				CityRepository.Loaded city = CityRepository.at(x, z);
				if (city == null || !seen.add(System.identityHashCode(city.data()))) {
					continue;
				}
				for (Camposanto c : Camposanto.of(city.data(), city.index())) {
					Comuni.Profilo town = Comuni.at((c.minX() + c.maxX()) / 2.0, (c.minZ() + c.maxZ()) / 2.0);
					if (town != null && city.data().inRegion((c.minX() + c.maxX()) / 2, (c.minZ() + c.maxZ()) / 2) && seen.add(c.minX() * 100_003L + c.minZ())) {
						ALL.add(new Uno(town.id(), city, c));
					}
				}
			}
		}
	}

	private static boolean walkable(Cosa c) {
		return c == Cosa.PRATO || c == Cosa.GHIAIA || c == Cosa.VIALE || c == Cosa.VARCO;
	}

	@Test
	void everyOneHasItsGateAndCanBeWalked() {
		assertTrue(ALL.size() >= 28, "cemeteries of the province: " + ALL.size());
		int withTombs = 0;
		double reached = 0;
		for (Uno u : ALL) {
			Camposanto c = u.c;
			int[] g = c.cancello();
			Map<Cosa, Integer> n = c.conto();
			System.out.println("camposanto: " + u.town + " " + c.minX() + "," + c.minZ() + " " + (c.maxX() - c.minX()) + "x" + (c.maxZ() - c.minZ()) + " cancello " + (g == null ? "-" : g[0] + "," + g[1] + " verso " + g[2] + "," + g[3]) + " viale " + c.viale() + " " + n);
			assertNotNull(g, "no gate: " + u.town + " " + c.minX() + "," + c.minZ());
			// from the gate one gets to most of the open ground
			ArrayDeque<int[]> todo = new ArrayDeque<>();
			Set<Long> seen = new HashSet<>();
			for (int s = 0; s <= 6 && todo.isEmpty(); s++) {
				int x = g[0] + g[2] * s, z = g[1] + g[3] * s;
				if (walkable(c.cosa(x, z)) || !built(u.city, x, z) && road(u.city, x, z)) {
					todo.add(new int[] {x, z});
					seen.add((long) x << 32 | z & 0xFFFFFFFFL);
				}
			}
			assertTrue(!todo.isEmpty(), "the gate opens on a wall: " + u.town + " " + g[0] + "," + g[1]);
			while (!todo.isEmpty()) {
				int[] at = todo.poll();
				for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
					int x = at[0] + d[0], z = at[1] + d[1];
					boolean street = c.cosa(x, z) == Cosa.FUORI && x > c.minX() && x < c.maxX() && z > c.minZ() && z < c.maxZ() && !built(u.city, x, z) && road(u.city, x, z);
					if ((walkable(c.cosa(x, z)) || street) && seen.add((long) x << 32 | z & 0xFFFFFFFFL)) {
						todo.add(new int[] {x, z});
					}
				}
			}
			int open = n.getOrDefault(Cosa.PRATO, 0) + n.getOrDefault(Cosa.GHIAIA, 0) + n.getOrDefault(Cosa.VIALE, 0);
			reached += seen.size() / (double) open;
			assertTrue(seen.size() > open * 0.3, u.town + ": from the gate one gets to " + seen.size() + " of " + open);
			withTombs += n.getOrDefault(Cosa.TESTA, 0) > 20 ? 1 : 0;
			assertEquals(n.getOrDefault(Cosa.TESTA, 0), n.getOrDefault(Cosa.PIEDE, 0), "every tomb has both its ends");
		}
		assertTrue(reached / ALL.size() > 0.8, "on the whole one gets nearly everywhere: " + reached / ALL.size());
		assertTrue(withTombs >= ALL.size() - 5, "tombs in " + withTombs + " of " + ALL.size());
	}

	private static boolean road(CityRepository.Loaded city, int x, int z) {
		for (int r : city.index().roads(x - 6, z - 6, x + 6, z + 6)) {
			var line = city.data().roads().get(r).line();
			for (int s = 1; s < line.size(); s++) {
				if (it.trapanimafia.world.city.Polygon2.segmentDistance(x + 0.5, z + 0.5, line.x(s - 1) / 10.0, line.z(s - 1) / 10.0, line.x(s) / 10.0, line.z(s) / 10.0) <= city.data().roads().get(r).widthDm() / 20.0 + 0.4) {
					return true;
				}
			}
		}
		return false;
	}

	private static boolean built(CityRepository.Loaded city, int x, int z) {
		return it.trapanimafia.world.CityTerrain.built(city.data(), city.index(), x, z);
	}

	/** Nothing of ours is on a building of the map, and the buildings there are of the cemetery: nobody lives in them. */
	@Test
	void whatTheMapHasStays() {
		int graves = 0;
		for (Uno u : ALL) {
			for (int b : u.city.index().buildings(u.c.minX(), u.c.minZ(), u.c.maxX(), u.c.maxZ())) {
				Building bd = u.city.data().buildings().get(b);
				if (bd.kind() == BuildingKind.SEPOLTURA) {
					graves++;
					assertTrue(bd.lots().stream().noneMatch(l -> l.conPorta()), "no bell at the door of a chapel");
					assertEquals(null, Houses.of(u.city.data(), u.city.index(), b), "nor rooms");
				}
			}
			for (int z = u.c.minZ(); z <= u.c.maxZ(); z += 3) {
				for (int x = u.c.minX(); x <= u.c.maxX(); x += 3) {
					Cosa what = u.c.cosa(x, z);
					assertTrue(what == Cosa.FUORI || !built(u.city, x, z), u.town + ": " + what + " on a building at " + x + "," + z);
				}
			}
		}
		System.out.println("sepolture della carta: " + graves);
		assertTrue(graves > 600, "chapels and rows of niches of the map: " + graves);
	}
}
