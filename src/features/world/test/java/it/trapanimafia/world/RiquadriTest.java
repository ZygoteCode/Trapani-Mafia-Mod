package it.trapanimafia.world;

import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Mappa;
import it.trapanimafia.world.city.CityEnums.AreaKind;
import it.trapanimafia.world.city.CityEnums.BuildingKind;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.gen.Abitato;
import it.trapanimafia.world.gen.Stili;
import it.trapanimafia.world.gen.Suolo;
import it.trapanimafia.world.signals.StreetThings;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The province in squares (phase 20 [PV-2, PV-3, PV-4, PV-44]): every town has its houses, its streets and its gates; the ground goes on from one dataset to the next. */
class RiquadriTest {
	private static CityRepository.Loaded of(Comuni.Profilo town) {
		Mappa.Confini c = Mappa.get().confini(town.istat());
		return CityRepository.at(c.x(), c.z());
	}

	@Test
	void everyTownIsBuilt() {
		StringBuilder out = new StringBuilder();
		long houses = 0;
		Set<CityRepository.Loaded> seen = new HashSet<>();
		Map<String, Integer> gates = new HashMap<>();
		for (Comuni.Profilo town : Comuni.all()) {
			Mappa.Confini c = Mappa.get().confini(town.istat());
			CityRepository.Loaded here = of(town);
			assertNotNull(here, town.nome());
			int near = 0, lots = 0, doors = 0;
			for (int b : here.index().buildings(c.x() - 400, c.z() - 400, c.x() + 400, c.z() + 400)) {
				Building bd = here.data().buildings().get(b);
				near++;
				lots += bd.lots().size();
				doors += (int) bd.lots().stream().filter(l -> l.doorX() != Integer.MIN_VALUE).count();
			}
			assertTrue(near >= 60, town.nome() + ": " + near + " buildings round its middle");
			assertTrue(doors >= lots * 0.8, town.nome() + ": " + doors + " doors for " + lots + " lots");
			assertTrue(here.index().roads(c.x() - 400, c.z() - 400, c.x() + 400, c.z() + 400).length >= 20, town.nome() + ": streets");
			assertTrue(CityTerrain.land(here, c.x(), c.z()) || town.costa(), town.nome() + " in the water");
			double metres = TerrainModel.get().heightAt(c.x(), c.z());
			assertTrue(Math.abs(metres - town.quota()) < 90, town.nome() + ": " + Math.round(metres) + " m instead of " + town.quota());
			if (!here.data().city() && seen.add(here)) {
				houses += here.data().buildings().size();
				for (StreetThings.Porta p : StreetThings.gates(here.data())) {
					gates.merge(p.comune(), 1, Integer::sum);
				}
			}
			out.append(town.nome()).append(' ').append(near).append(" edifici, ").append(lots).append(" lotti, ").append(Math.round(metres)).append(" m; ");
		}
		System.out.println("paesi: " + out);
		System.out.println("porte: " + gates + "; edifici nei riquadri dei centri: " + houses);
		assertTrue(gates.size() >= 16, "towns with a gate: " + gates);
		assertTrue(gates.values().stream().allMatch(n -> n <= 12 * 4), "too many gates: " + gates);
	}

	@Test
	void theCityKeepsItsData() {
		CityRepository.Loaded city = CityRepository.get();
		assertSame(city, CityRepository.at(0, 100));
		assertSame(city, CityRepository.over(-4, 96, 19, 119));
		assertTrue(city.data().city());
		// a rectangle that comes out of the region belongs to the square, which knows what is on both sides
		int edge = city.data().regionMaxX();
		CityRepository.Loaded beside = CityRepository.over(edge - 10, 2000, edge + 13, 2023);
		assertTrue(beside != null && !beside.data().city());
		assertNull(CityRepository.at(-40_000, 40_000), "the open sea has no data");
	}

	@Test
	void theGroundHasNoSteps() {
		TerrainModel t = TerrainModel.get();
		CityRepository.Loaded city = CityRepository.get();
		// across the border of the city region, all round it: the ground may slope, never jump
		double worst = 0;
		for (int k = 0; k <= 400; k++) {
			double x = city.data().regionMinX() + (city.data().regionMaxX() - city.data().regionMinX()) * k / 400.0, z = city.data().regionMinZ() + (city.data().regionMaxZ() - city.data().regionMinZ()) * k / 400.0;
			for (double[] p : new double[][] {{x, city.data().regionMaxZ() + 200, 0, -1}, {city.data().regionMaxX() + 200, z, -1, 0}}) {
				double before = Double.NaN;
				for (int s = 0; s <= 400; s += 2) {
					double h = t.heightAt(p[0] + p[2] * s, p[1] + p[3] * s);
					worst = Double.isNaN(before) ? worst : Math.max(worst, Math.abs(h - before));
					before = h;
				}
			}
		}
		System.out.printf("salto più grande in due metri attraverso il bordo della città: %.1f m%n", worst);
		assertTrue(worst < 7, "a step of " + worst + " m");
		// the peaks fit under the ceiling of the world, in their order
		double inici = t.heightAt(31_400, 6_200), sparagio = 0;
		for (int x = 15_000; x < 27_000; x += 60) {
			for (int z = -9_000; z < -1_000; z += 60) {
				sparagio = Math.max(sparagio, t.heightAt(x, z));
			}
		}
		System.out.printf("Monte Sparagio %.0f m, verso Monte Inici %.0f m%n", sparagio, inici);
		assertTrue(sparagio > 700 && sparagio < 815, "Monte Sparagio: " + sparagio);
	}

	@Test
	void theCountryIsThere() {
		Mappa.Confini castelvetrano = Mappa.get().confini(Comuni.of("castelvetrano").istat());
		CityRepository.Loaded here = CityRepository.at(castelvetrano.x(), castelvetrano.z());
		Map<AreaKind, Integer> areas = new HashMap<>();
		here.data().areas().forEach(a -> areas.merge(a.kind(), 1, Integer::sum));
		assertTrue(areas.getOrDefault(AreaKind.OLIVE_GROVE, 0) > 400 && areas.getOrDefault(AreaKind.VINEYARD, 0) > 400, "the olives of Castelvetrano: " + areas);
		Abitato lived = Abitato.of(here.data());
		assertTrue(lived.town(castelvetrano.x(), castelvetrano.z()) && !lived.hamlet(castelvetrano.x() - 6000, castelvetrano.z()), "the town and the fields");
		assertEquals(Suolo.Classe.NULLA, Suolo.at(200_000, 0));
		assertTrue(CityRepository.square(-7, 16).data().buildings().stream().filter(b -> b.kind() != BuildingKind.CHURCH && b.roof() == it.trapanimafia.world.city.CityEnums.RoofShape.DOME).count() > 1500, "the dammusi");
	}

	@Test
	void everyTownHasAStyle() {
		for (Comuni.Profilo town : Comuni.all()) {
			Stili.Stile s = Stili.all().get(town.stile());
			assertNotNull(s, town.nome() + ": " + town.stile());
			for (List<String> walls : List.of(s.old(), s.recent(), List.of(s.plinth()))) {
				for (String w : walls) {
					assertNotNull(RiquadriTest.class.getResource("/assets/trapani_mafia/blockstates/" + w + ".json"), s.id() + ": " + w);
				}
			}
		}
	}
}
