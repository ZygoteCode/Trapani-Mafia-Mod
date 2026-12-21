package it.trapanimafia.events.porto;

import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.route.Pesanti;
import it.trapanimafia.world.route.RouteFinder;
import it.trapanimafia.world.route.StreetGraph;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The way of the heavy vehicles on the real map (phase 19 [UL-27]): port, motorway, industrial zone, never the old town nor the seafront. */
class MezziPesantiTest {
	/** About where the depot of the wholesaler is, along Via Francesco Culcasi: which building it is, only the game says. */
	private static final int[] DEPOT = {2240, 1590};
	private static CityRepository.Loaded city;

	@BeforeAll
	static void load() {
		city = CityRepository.get();
		assertNotNull(city, "city data");
	}

	/** The names of the streets a way goes along, and the check that it may. */
	private static Set<String> streets(int[] a, int[] b) {
		CityData data = city.data();
		StreetGraph.Path p = StreetGraph.heavy(data, city.index()).walk(a[0], a[1], b[0], b[1]);
		assertNotNull(p, "a way from " + a[0] + "," + a[1] + " to " + b[0] + "," + b[1]);
		Set<String> out = new LinkedHashSet<>();
		for (int i = 0; i < p.way().length; i++) {
			int w = p.way()[i];
			if (w < 0) {
				continue;
			}
			Road r = data.roads().get(w);
			assertTrue(Pesanti.allowed(data, r), "not by " + (r.name() < 0 ? r.kind() : data.string(r.name())));
			if (r.name() >= 0) {
				out.add(data.string(r.name()));
			}
		}
		return out;
	}

	@Test
	void thePortTheMotorwayAndTheIndustrialZone() {
		for (int[][] ends : new int[][][] {{Pesanti.MOTORWAY, Pesanti.QUAY}, {Pesanti.QUAY, Pesanti.MOTORWAY}, {DEPOT, Pesanti.QUAY}, {Pesanti.QUAY, DEPOT}}) {
			Set<String> names = streets(ends[0], ends[1]);
			double heavy = StreetGraph.heavy(city.data(), city.index()).walk(ends[0][0], ends[0][1], ends[1][0], ends[1][1]).metres();
			double car = StreetGraph.driving(city.data(), city.index()).walk(ends[0][0], ends[0][1], ends[1][0], ends[1][1]).metres();
			System.out.printf("mezzi pesanti: %.0f m (un'auto %.0f m) per %s%n", heavy, car, names);
			assertTrue(names.contains("Via Ammiraglio Staiti"), "along the port");
			assertTrue(!names.contains("Lungomare Dante Alighieri") && !names.contains("Via Giovanbattista Fardella"), "neither the seafront nor the avenue of the shops: " + names);
			assertTrue(heavy <= car * 1.6, "not too long a way round: " + heavy + " against " + car);
		}
		// what is closed to them is really the old town
		long shut = city.data().roads().stream().filter(r -> r.hasFlag(CityEnums.FLAG_HISTORIC_CENTRE) && r.kind().carriesCars() && !Pesanti.allowed(city.data(), r)).count();
		assertTrue(shut > 100, "streets of the old town without lorries: " + shut);
	}

	@Test
	void theSigns() throws Exception {
		List<double[]> way = Pesanti.route(city.data(), city.index(), Pesanti.MOTORWAY, Pesanti.QUAY);
		List<Pesanti.Cartello> signs = Pesanti.signs(way);
		double total = RouteFinder.length(way);
		System.out.printf("cartelli: %d su %.0f m%n", signs.size(), total);
		assertTrue(signs.size() >= 8 && signs.size() <= total / 60, "signs: " + signs.size());
		assertTrue(signs.stream().anyMatch(c -> c.verso() == Pesanti.Verso.DESTRA) && signs.stream().anyMatch(c -> c.verso() == Pesanti.Verso.SINISTRA), "both turns");
		// a corner to the right on the map is a sign to the right: east, then south
		List<Pesanti.Cartello> corner = Pesanti.signs(List.of(new double[] {0, 0}, new double[] {200, 0}, new double[] {200, 200}));
		assertEquals(Pesanti.Verso.DESTRA, corner.stream().filter(c -> c.verso() != Pesanti.Verso.DRITTO).findFirst().orElseThrow().verso());
		for (Pesanti.Cartello c : signs) {
			assertTrue(Pesanti.nearest(way, c.x(), c.z())[1] < 0.5, "on the way");
		}
		List<Pesanti.Cartello> closed = Pesanti.closed(city.data(), city.index(), way);
		System.out.printf("divieti: %d%n", closed.size());
		assertTrue(closed.size() >= 4 && closed.size() <= 30, "signs at the mouth of the streets without lorries: " + closed.size());
		if (System.getenv("TRAPANI_PESANTI") != null) {
			StringBuilder json = new StringBuilder("{\"vie\":[");
			for (int[] end : new int[][] {Pesanti.MOTORWAY, DEPOT}) {
				json.append(json.length() > 9 ? "," : "").append("[");
				int k = 0;
				for (double[] p : Pesanti.route(city.data(), city.index(), end, Pesanti.QUAY)) {
					json.append(k++ == 0 ? "" : ",").append(String.format(Locale.ROOT, "[%.1f,%.1f]", p[0], p[1]));
				}
				json.append("]");
			}
			json.append("],\"cartelli\":[");
			int k = 0;
			for (Pesanti.Cartello c : java.util.stream.Stream.concat(signs.stream(), closed.stream()).toList()) {
				json.append(k++ == 0 ? "" : ",").append(String.format(Locale.ROOT, "[%.1f,%.1f,%.2f,%.2f,\"%s\"]", c.x(), c.z(), c.dx(), c.dz(), c.verso()));
			}
			Path out = Path.of(System.getenv("TRAPANI_PESANTI"));
			Files.createDirectories(out.getParent());
			Files.writeString(out, json.append("]}").toString());
		}
	}

	@Test
	void theHours() {
		assertTrue(MezziPesanti.wanted(17, 2) > 0, "to the evening ferry");
		assertTrue(MezziPesanti.wanted(6, 2) < 0, "from the morning one");
		assertEquals(0, MezziPesanti.wanted(23, 2), "none at night");
		assertTrue(Math.abs(MezziPesanti.wanted(17, 6)) < Math.abs(MezziPesanti.wanted(17, 2)), "fewer on Sunday");
		assertEquals(0, MezziPesanti.wanted(11, 6), "nothing in between on Sunday");
	}
}
