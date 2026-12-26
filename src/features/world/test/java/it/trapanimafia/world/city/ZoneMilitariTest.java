package it.trapanimafia.world.city;

import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityEnums.AreaKind;
import it.trapanimafia.world.city.CityEnums.BarrierKind;
import it.trapanimafia.world.city.CityEnums.BuildingKind;
import it.trapanimafia.world.city.CityFeatures.Area;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.city.ZoneMilitari.Cartello;
import it.trapanimafia.world.city.ZoneMilitari.Contorno;
import it.trapanimafia.world.city.ZoneMilitari.Zona;
import it.trapanimafia.world.gen.monument.Column;
import it.trapanimafia.world.gen.monument.ZonaMilitare;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The military zones (phase 28 [FA-2]): the outline of the public map and nothing else, the same invented yard behind each gate. */
class ZoneMilitariTest {
	/** One dataset for each zone: that of its gate, or of a point inside. */
	private static CityRepository.Loaded dove(Zona z) {
		int[] at = z.varco() != null ? z.varco() : switch (z.id()) {
			case "porto" -> new int[] {-1020, 180};
			case "stagnone" -> new int[] {-5800, 22_600};
			case "pantelleria_paese" -> new int[] {-55_120, 130_650};
			default -> new int[] {-53_650, 132_890};
		};
		return CityRepository.at(at[0], at[1]);
	}

	@Test
	void nothingOfTheMapIsLeftInside() {
		for (Zona z : ZoneMilitari.tutte()) {
			CityData d = dove(z).data();
			List<Contorno> mine = ZoneMilitari.contorni(d).stream().filter(c -> c.zona().equals(z)).toList();
			assertTrue(!mine.isEmpty(), z.id() + " is on the map");
			int gone = 0;
			for (Contorno c : mine) {
				for (Building b : d.buildings()) {
					double[] m = b.shape().centroid();
					if (c.forma().contains(m[0], m[1])) {
						assertEquals(BuildingKind.RUINS, b.kind());
						assertEquals(0, b.shape().areaSquareMetres(), 0.01);
						assertTrue(b.lots().stream().noneMatch(CityFeatures.Lot::conPorta), "a door in " + z.id());
						gone++;
					}
				}
				for (Road r : d.roads()) {
					boolean ours = r.osmRef() <= ZoneMilitari.VIALE && r.osmRef() > ZoneMilitari.VIALE - 100;
					if (!ours && !ZoneMilitari.pubblica(r) && r.widthDm() > 0) {
						int in = 0;
						for (int k = 0; k < r.line().size(); k++) {
							in += c.forma().contains(r.line().x(k), r.line().z(k)) ? 1 : 0;
						}
						assertTrue(in * 2 <= r.line().size(), "a way of the map inside " + z.id() + ": " + r.osmRef());
					}
				}
				for (Area a : d.areas()) {
					double[] m = a.shape().centroid();
					assertTrue(a.kind() == AreaKind.MILITARY || a.kind() == AreaKind.WATER || a.kind() == AreaKind.SALT_POND || a.shape().areaSquareMetres() >= 60_000 || !c.forma().contains(m[0], m[1]), "an area of the map inside " + z.id());
				}
				assertTrue(d.pois().stream().noneMatch(p -> c.forma().contains(p.xDm(), p.zDm()) && p.name() >= 0), "a place with a name inside " + z.id());
				assertTrue(d.barriers().stream().anyMatch(b -> b.kind() == BarrierKind.RECINTO && b.line().distance(c.forma().ringX(0)[0], c.forma().ringZ(0)[0]) < 1), "the fence of " + z.id());
			}
			System.out.println(z.id() + ": " + mine.size() + " contorni, " + gone + " edifici della mappa non costruiti");
		}
	}

	/** The gates are ours: level with the street, inside the outline, and far from wherever a way of the map goes in. */
	@Test
	void theGatesAreNotTheRealOnes() throws Exception {
		CityData raw;
		try (InputStream in = CityRepository.class.getResourceAsStream(CityRepository.RESOURCE)) {
			raw = CityDataIO.read(in, false);
		}
		for (Zona z : ZoneMilitari.aperte()) {
			CityRepository.Loaded l = dove(z);
			Contorno c = ZoneMilitari.contorni(l.data()).stream().filter(o -> o.zona().equals(z) && o.forma().contains(z.x(0, 8) * 10.0 + 5, z.z(0, 8) * 10.0 + 5)).findFirst().orElseThrow();
			assertTrue(c.forma().distanceToEdge(z.varco()[0] * 10.0 + 5, z.varco()[1] * 10.0 + 5) < 22, z.id() + ": the gate is on the fence");
			int out = 0, level = CityTerrain.streetY(z.varco()[0], z.varco()[1]), worst = 0;
			for (int u = -ZonaMilitare.LARGO; u <= ZonaMilitare.LARGO; u += 2) {
				for (int v = ZonaMilitare.INIZIO; v <= ZonaMilitare.FONDO; v += 3) {
					out += c.forma().containsBlock(z.x(u, v), z.z(u, v)) ? 0 : 1;
					worst = Math.max(worst, Math.abs(CityTerrain.terrainY(z.x(u, v), z.z(u, v)) - level));
				}
			}
			assertEquals(0, out, z.id() + ": the whole yard is inside");
			assertTrue(worst <= 2, z.id() + ": the ground is " + worst + " blocks off");
			assertTrue(l.data().roads().stream().anyMatch(r -> r.osmRef() == ZoneMilitari.VIALE - ZoneMilitari.tutte().indexOf(z)), z.id() + ": a lane goes in");
			if (l.data().city()) {
				double near = 999;
				for (Road r : raw.roads()) {
					for (int s = 1; s < r.line().size(); s++) {
						double ax = r.line().x(s - 1), az = r.line().z(s - 1), bx = r.line().x(s), bz = r.line().z(s);
						int n = (int) Math.max(1, Math.hypot(bx - ax, bz - az) / 10);
						boolean was = c.forma().contains(ax, az);
						for (int k = 1; k <= n; k++) {
							double x = ax + (bx - ax) * k / n, zz = az + (bz - az) * k / n;
							boolean in = c.forma().contains(x, zz);
							if (in != was) {
								near = Math.min(near, Math.hypot(x / 10 - z.varco()[0], zz / 10 - z.varco()[1]));
							}
							was = in;
						}
					}
				}
				assertTrue(near >= 40, z.id() + ": a real way in is " + Math.round(near) + " blocks from our gate");
			}
		}
	}

	/** Block for block the same yard, but for the way it is turned and the plaque of the regiment. */
	@Test
	void everyYardIsTheSameInvention() {
		List<Zona> all = ZoneMilitari.aperte().stream().filter(z -> z.tipo() != ZoneMilitari.Tipo.ADDESTRAMENTO).toList();
		assertTrue(all.size() >= 4);
		ZonaMilitare first = ZonaMilitare.di(all.getFirst());
		assertNotNull(first);
		Set<String> seen = new HashSet<>();
		for (Zona z : all) {
			ZonaMilitare yard = ZonaMilitare.di(z);
			assertNotNull(yard, z.id());
			for (int u = -ZonaMilitare.LARGO; u <= ZonaMilitare.LARGO; u++) {
				for (int v = ZonaMilitare.INIZIO; v <= ZonaMilitare.FONDO; v++) {
					Column a = first.plan(all.getFirst().x(u, v), all.getFirst().z(u, v), new Column()), b = yard.plan(z.x(u, v), z.z(u, v), new Column());
					for (int y = 0; y < 24; y++) {
						String one = nome(a.get(y)), two = nome(b.get(y));
						if (!one.contains("foglie") && !two.contains("foglie")) { // the needles of the pines are torn by place
							assertEquals(one, two, z.id() + " " + u + " " + y + " " + v);
						}
						seen.add(two);
					}
				}
			}
		}
		assertTrue(seen.contains("trapani_mafia:letto_castello") && seen.contains("trapani_mafia:banco_scuola") && seen.contains("trapani_mafia:tavolo_lungo"), "beds, desks, tables");
		for (String s : seen) {
			assertTrue(!s.contains("sagoma") && !s.contains("tnt") && !s.contains("polver") && !s.contains("muniz"), s);
		}
	}

	private static String nome(String state) {
		return state == null || state.contains("air") ? "" : state.replaceAll("\\[.*", "").replaceAll("minecraft:(poppy|azure_bluet)", "fiore");
	}

	@Test
	void theSignsAreOutsideAndNotOnTheGate() {
		for (Zona z : ZoneMilitari.tutte()) {
			CityData d = dove(z).data();
			List<Cartello> all = ZoneMilitari.cartelli(d);
			assertTrue(!all.isEmpty(), z.id());
			for (Cartello c : all) {
				assertTrue(ZoneMilitari.contorni(d).stream().noneMatch(o -> o.forma().containsBlock(c.x(), c.z())), "a sign inside at " + c);
				assertEquals(null, ZoneMilitari.varco(c.x(), c.z(), 9));
			}
		}
	}

	/** What the police, the Finanza and the bathing places of the map have is not a military zone. */
	@Test
	void theStationsStayWhatTheyAre() {
		CityData d = CityRepository.get().data();
		List<Area> others = new ArrayList<>(d.areas().stream().filter(a -> a.kind() == AreaKind.MILITARY && ZoneMilitari.conArea(a.osmRef()) == null).toList());
		assertTrue(others.size() >= 4, "the stations and the beaches: " + others.size());
	}
}
