package it.trapanimafia.world.signals;

import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.signals.StreetThings.Thing;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * What stands along the streets (E-13…E-19, E-31, E-37, E-41): the things of OpenStreetMap find their place, the signs stand on the
 * pavement, on the right of those who must read them, and look at them.
 */
class StreetThingsTest {
	private static final int[] DX = {0, 1, 0, -1}, DZ = {-1, 0, 1, 0};
	private static CityData data;
	private static CityIndex index;
	private static List<Thing> all;

	@BeforeAll
	static void load() {
		CityRepository.Loaded city = CityRepository.get();
		assertNotNull(city, "city data");
		data = city.data();
		index = city.index();
		all = StreetThings.of(data, index);
	}

	private static long count(String piece) {
		return all.stream().filter(t -> t.piece().startsWith(piece)).count();
	}

	@Test
	void whatTheMapHasIsInTheStreets() {
		Map<String, Integer> wanted = new TreeMap<>(), missing = new TreeMap<>();
		Map<String, String> pieces = Map.ofEntries(Map.entry("fontanella", "fontanella"), Map.entry("stop", "cartello_stop"), Map.entry("precedenza", "cartello_precedenza"),
				Map.entry("citta", "cartello_citta"), Map.entry("miliare", "pietra_miliare"), Map.entry("cassetta_lettere", "cassetta_lettere"), Map.entry("parchimetro", "parchimetro"),
				Map.entry("ricarica", "colonnina_ricarica"), Map.entry("sos", "colonnina_sos"), Map.entry("bacheca", "bacheca"), Map.entry("defibrillatore", "defibrillatore"),
				Map.entry("votiva", "edicola_votiva"), Map.entry("meridiana", "meridiana"), Map.entry("limite", "cartello_limite_"));
		for (var f : data.fixtures()) {
			String piece = pieces.get(data.string(f.what()));
			if (piece == null) {
				continue;
			}
			wanted.merge(piece, 1, Integer::sum);
			if (all.stream().noneMatch(t -> t.piece().startsWith(piece) && Math.hypot(t.x() - f.blockX(), t.z() - f.blockZ()) < 18)) {
				missing.merge(piece, 1, Integer::sum);
			}
		}
		System.out.println("street things: " + all.size() + "; wanted " + wanted + ", missing " + missing);
		int all = wanted.values().stream().mapToInt(Integer::intValue).sum(), lost = missing.values().stream().mapToInt(Integer::intValue).sum();
		assertTrue(lost <= all / 8, "of the map: " + all + ", without a place " + missing);
		assertTrue(StreetThingsTest.all.stream().anyMatch(t -> t.piece().equals("fontanella") && t.state().equals("turni=true")), "a tap with water every other day");
	}

	/** The lamps the photographs show: crooks along Via Fardella, masts and candelabra on the quays, each at its distance from the next; the bollards of the crossings. */
	@Test
	void theLampsOfThePhotographs() {
		System.out.println("lamps: " + count("lampione_pastorale") + " crooks, " + count("torre_faro") + " masts, " + count("lampione_grande") + " candelabra; " + count("paletto") + " bollards, " + count("fioriera_tonda")
				+ " round planters, " + (count("fioriera") - count("fioriera_tonda")) + " square");
		assertTrue(count("lampione_pastorale") >= 90, "Via Fardella, both sides");
		assertTrue(count("torre_faro") >= 9, "a mast every forty-five metres of Via Ammiraglio Staiti");
		assertTrue(count("lampione_grande") >= 14, "candelabra along Viale Regina Elena");
		for (String piece : List.of("torre_faro", "lampione_grande")) {
			List<Thing> row = all.stream().filter(t -> t.piece().equals(piece)).toList();
			for (Thing t : row) {
				assertTrue(row.stream().allMatch(o -> o == t || Math.hypot(o.x() - t.x(), o.z() - t.z()) > 20), "two lamps together at " + t);
			}
		}
		assertTrue(all.stream().filter(t -> t.piece().equals("fioriera_tonda")).allMatch(t -> it.trapanimafia.world.gen.Piazzali.oldTown(t.x(), t.z())), "the round planters are of the old town");
	}

	@Test
	void nothingStandsInAHouseOnAnotherOrInTheTraffic() {
		Set<Long> cells = new HashSet<>();
		for (Thing t : all) {
			assertTrue(cells.add((long) t.x() << 32 | t.z() & 0xFFFFFFFFL), "two things at " + t);
			assertFalse(CityTerrain.built(data, index, t.x(), t.z()), "in a house: " + t);
			assertTrue(CityTerrain.land(data, t.x(), t.z()), "in the sea: " + t);
			boolean mapped = t.piece().equals("paletto") || t.piece().equals("dissuasore") || t.y() > 1;
			assertTrue(mapped || BusStops.offCarriageway(data, index, t.x() + 0.5, t.z() + 0.5), "in the traffic: " + t);
			if (t.y() > 1) {
				assertTrue(CityTerrain.built(data, index, t.x() - DX[t.way()], t.z() - DZ[t.way()]), "on a wall: " + t);
			}
			assertTrue(t.words() == null || !t.words().isEmpty() && t.words().size() <= 3 && t.words().stream().noneMatch(String::isBlank), "words: " + t);
		}
	}

	/** Along every street with houses there is a hydrant (phase 26 [VF-8]): from almost every door one gets to it in a minute, and no two stand together. */
	@Test
	void theHydrants() {
		List<Thing> red = all.stream().filter(t -> t.piece().equals("idrante_colonna")).toList();
		Map<Long, List<Thing>> near = new java.util.HashMap<>();
		red.forEach(t -> near.computeIfAbsent((long) Math.floorDiv(t.x(), 150) << 32 | Math.floorDiv(t.z(), 150) & 0xFFFFFFFFL, k -> new java.util.ArrayList<>()).add(t));
		int doors = 0, served = 0;
		for (var b : data.buildings()) {
			for (var l : b.lots()) {
				if (l.doorX() == Integer.MIN_VALUE || Math.floorMod(l.doorX() * 31 + l.doorZ(), 7) != 0) {
					continue;
				}
				doors++;
				boolean one = false;
				for (int i = -1; i <= 1 && !one; i++) {
					for (int j = -1; j <= 1 && !one; j++) {
						one = near.getOrDefault((long) (Math.floorDiv(l.doorX(), 150) + i) << 32 | (Math.floorDiv(l.doorZ(), 150) + j) & 0xFFFFFFFFL, List.of()).stream().anyMatch(t -> Math.hypot(t.x() - l.doorX(), t.z() - l.doorZ()) < 150);
					}
				}
				served += one ? 1 : 0;
			}
		}
		System.out.println("idranti: " + red.size() + "; porte entro 150 blocchi: " + served + " su " + doors);
		assertTrue(red.size() > 800 && served > doors * 0.9, served + " of " + doors);
		for (Thing t : red) {
			assertTrue(near.getOrDefault((long) Math.floorDiv(t.x(), 150) << 32 | Math.floorDiv(t.z(), 150) & 0xFFFFFFFFL, List.of()).stream().allMatch(o -> o == t || Math.hypot(o.x() - t.x(), o.z() - t.z()) > 60), "two together at " + t);
		}
	}

	/** A planter leaves the way free: one never finds two of them, or a bench, at less than two steps. */
	@Test
	void onePassesBesideThePlanters() {
		for (Thing t : all) {
			if (!t.piece().equals("fioriera")) {
				continue;
			}
			for (Thing o : all) {
				assertTrue(o == t || Math.max(Math.abs(o.x() - t.x()), Math.abs(o.z() - t.z())) > 1, t + " and " + o);
			}
			for (Benches.Bench b : Benches.of(data, index)) {
				assertTrue(Math.max(Math.abs(b.ax() - t.x()), Math.abs(b.az() - t.z())) >= 2, t + " and " + b);
			}
		}
	}

	@Test
	void theSignsAreOnTheRightOfThoseWhoReadThem() {
		int right = 0, signs = 0;
		for (Thing t : all) {
			if (!t.piece().startsWith("cartello_") || t.piece().equals("cartello_area_pedonale") || t.piece().equals("cartello_citta")) {
				continue;
			}
			Road r = SignalPlan.nearestCarRoad(data, index, t.x() + 0.5, t.z() + 0.5);
			if (r == null) {
				continue;
			}
			double[] axis = SignalPlan.tangent(r.line(), t.x() + 0.5, t.z() + 0.5), q = BusStops.nearestPoint(r, t.x() + 0.5, t.z() + 0.5);
			// who reads it goes against the way it looks
			double hx = -DX[t.way()], hz = -DZ[t.way()];
			if (Math.abs(hx * axis[0] + hz * axis[1]) < 0.75) {
				continue; // a street askew, or at a corner where another is nearer
			}
			double s = (t.x() + 0.5 - q[0]) * -hz + (t.z() + 0.5 - q[1]) * hx;
			signs++;
			right += s > 0 ? 1 : 0;
		}
		System.out.println("signs along their streets: " + signs + ", on the right " + right);
		assertTrue(signs > 600 && right >= signs * 0.95, right + " of " + signs);
	}

	@Test
	void everyKindOfStreetHasItsSigns() {
		Map<String, Integer> kinds = new TreeMap<>();
		all.forEach(t -> kinds.merge(t.piece(), 1, Integer::sum));
		System.out.println(kinds);
		assertTrue(count("cartello_senso_unico") > 300 && count("cartello_divieto_accesso") > 300, "the one-way streets");
		assertTrue(count("cartello_attraversamento") > 100, "the crossings");
		assertTrue(count("cartello_area_pedonale") > 40 && count("paletto") > 100, "the pedestrian streets");
		assertTrue(count("passaggio_livello") >= 12 && count("cartello_passaggio_livello") >= 10, "the railway");
		assertTrue(count("altalena") >= 8 && count("scivolo") >= 6, "the playgrounds");
		assertTrue(count("fioriera") >= 30, "planters in the pedestrian streets: " + count("fioriera"));
		assertEquals(all, StreetThings.plan(data, index), "deterministic");
	}
	@org.junit.jupiter.api.Test
	void misiliscemiHasItsSigns() {
		var data = it.trapanimafia.world.CityRepository.get().data();
		var index = it.trapanimafia.world.CityRepository.get().index();
		long signs = StreetThings.of(data, index).stream().filter(t -> t.piece().equals("cartello_citta") && String.join(" ", t.words()).contains("Misiliscemi")).count();
		System.out.println("cartelli di Misiliscemi: " + signs);
		org.junit.jupiter.api.Assertions.assertTrue(signs >= 2, "signs where the roads go into Misiliscemi: " + signs);
		org.junit.jupiter.api.Assertions.assertEquals("Misiliscemi", it.trapanimafia.world.CityPlaces.comuneOf("Salinagrande"));
		org.junit.jupiter.api.Assertions.assertEquals("Erice", it.trapanimafia.world.CityPlaces.comuneOf("Casa Santa"));
	}
}
