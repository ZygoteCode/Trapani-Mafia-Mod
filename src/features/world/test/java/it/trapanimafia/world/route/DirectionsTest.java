package it.trapanimafia.world.route;

import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.CityPlaces;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums.RoadKind;
import it.trapanimafia.world.route.Directions.Step;
import it.trapanimafia.world.route.Directions.Turn;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The directions of the navigator (NC-12) on the real streets. */
class DirectionsTest {
	private static CityRepository.Loaded city;
	private static CityData data;
	private static StreetGraph graph;

	@BeforeAll
	static void load() {
		city = CityRepository.get();
		assertNotNull(city, "city data");
		data = city.data();
		CityIndex index = city.index();
		long t = System.nanoTime();
		graph = StreetGraph.of(data, index);
		System.out.printf("network of %d points, %d walked, made in %d ms%n", graph.nodes(), graph.walked(), (System.nanoTime() - t) / 1_000_000);
	}

	@Test
	void theNetworkHoldsTogether() {
		assertTrue(graph.walked() > graph.nodes() * 0.93, graph.walked() + " of " + graph.nodes());
	}

	/** Any two places of the city are joined by a walk along the streets, not much longer than the streets allow. */
	@Test
	void fromAnywhereToAnywhere() {
		Random rng = new Random(7);
		List<int[]> doors = new ArrayList<>();
		for (var b : data.buildings()) {
			for (var l : b.lots()) {
				if (l.doorX() != Integer.MIN_VALUE && rng.nextInt(120) == 0) {
					doors.add(new int[] {l.doorX(), l.doorZ()});
				}
			}
		}
		long worst = 0, total = 0;
		int none = 0, walks = 0, odd = 0, far = 0;
		List<String> wrong = new ArrayList<>();
		for (int k = 0; k < 400; k++) {
			int[] a = doors.get(rng.nextInt(doors.size())), b = doors.get(rng.nextInt(doors.size()));
			double line = Math.hypot(a[0] - b[0], a[1] - b[1]);
			if (line < 5) {
				continue;
			}
			long t = System.nanoTime();
			StreetGraph.Path path = graph.walk(a[0], a[1], b[0], b[1]);
			long dt = System.nanoTime() - t;
			walks++;
			worst = Math.max(worst, dt);
			total += dt;
			if (path == null) {
				none++;
				continue;
			}
			assertTrue(path.metres() >= line - 1, "a walk is never shorter than the straight line");
			far += path.metres() > line * 2.2 + 200 ? 1 : 0;
			List<Step> steps = Directions.of(path, data, null);
			double told = 0;
			for (Step s : steps) {
				assertTrue(s.metres() >= -1e-6, "a stretch of " + s.metres());
				told += s.metres();
			}
			assertEquals(path.metres(), told, 0.5, "the stretches are the whole walk");
			assertEquals(Turn.START, steps.getFirst().turn());
			assertTrue(steps.getLast().turn().arrival());
			// nobody is told to do two things in the same spot
			for (int i = 1; i < steps.size() - 1; i++) {
				if (steps.get(i + 1).at() - steps.get(i).at() < 3) {
					odd++;
					if (wrong.size() < 12) {
						wrong.add(steps.get(i).turn() + " " + steps.get(i).way() + " then " + steps.get(i + 1).turn() + " " + steps.get(i + 1).way() + " at "
								+ (int) steps.get(i).x() + "," + (int) steps.get(i).z());
					}
				}
			}
		}
		System.out.printf("%d walks: %.2f ms on average, %.1f the slowest; %d without a way, %d much longer than the line, %d pairs of steps in one spot %s%n", walks,
				total / 1e6 / walks, worst / 1e6, none, far, odd, wrong);
		assertTrue(none <= walks / 50, none + " walks without a way");
		assertTrue(far <= walks / 10, far + " walks go a long way round");
		assertTrue(odd <= walks / 10, "two things to do in one spot: " + wrong);
	}

	/** Nobody is sent along the motorway or the railway, and a street that keeps its name is told once. */
	@Test
	void fromTheCorsoToViaFardella() {
		CityPlaces.Target from = CityPlaces.street(city, "Corso Vittorio Emanuele 1"), to = CityPlaces.street(city, "Via Giovanbattista Fardella 200");
		assertNotNull(from);
		assertNotNull(to);
		StreetGraph.Path path = graph.walk(from.x(), from.z(), to.x(), to.z());
		assertNotNull(path);
		List<Step> steps = Directions.of(path, data, null);
		StringBuilder told = new StringBuilder();
		for (Step s : steps) {
			told.append(String.format("%n  %-13s %-40s %5.0f m", s.turn(), s.way().name() == null ? s.way().kind() : s.way().name(), s.metres()));
		}
		System.out.println(from.label() + " -> " + to.label() + ", " + (int) path.metres() + " m:" + told);
		for (int w : path.way()) {
			if (w >= 0) {
				RoadKind kind = data.roads().get(w).kind();
				assertTrue(kind != RoadKind.MOTORWAY && kind != RoadKind.RAIL, "along a " + kind);
			}
		}
		assertTrue(steps.stream().anyMatch(s -> "Corso Vittorio Emanuele".equals(s.way().name())), "along the Corso");
		assertTrue(steps.stream().anyMatch(s -> "Via Giuseppe Garibaldi".equals(s.way().name())), "along Via Garibaldi");
		assertEquals(1, steps.stream().filter(s -> "Via Libertà".equals(s.way().name())).count(), "Via Libertà goes on beyond Piazza Matteotti");
		assertTrue(steps.size() <= 14, steps.size() + " things to do from the Corso to Via Fardella");
		Set<String> twice = new HashSet<>();
		for (int i = 1; i < steps.size() - 1; i++) {
			String name = steps.get(i).way().name();
			if (name != null && steps.get(i).turn() == Turn.STRAIGHT && name.equals(steps.get(i - 1).way().name())) {
				twice.add(name);
			}
		}
		assertTrue(twice.isEmpty(), "told twice: " + twice);
	}

	/** Those who drive keep to the carriageways and go down the one-way streets the right way. */
	@Test
	void byCar() {
		StreetGraph cars = StreetGraph.driving(data, city.index());
		Random rng = new Random(11);
		int none = 0, wrong = 0, n = 150;
		List<int[]> doors = new ArrayList<>();
		for (var b : data.buildings()) {
			if (!b.lots().isEmpty() && b.lots().getFirst().doorX() != Integer.MIN_VALUE && (b.flags() & it.trapanimafia.world.city.CityEnums.FLAG_IN_COMUNE) != 0
					&& rng.nextInt(60) == 0) {
				doors.add(new int[] {b.lots().getFirst().doorX(), b.lots().getFirst().doorZ()});
			}
		}
		for (int k = 0; k < n; k++) {
			int[] a = doors.get(rng.nextInt(doors.size())), b = doors.get(rng.nextInt(doors.size()));
			StreetGraph.Path path = cars.walk(a[0], a[1], b[0], b[1]);
			if (path == null) {
				none++;
				continue;
			}
			for (int i = 0; i < path.way().length; i++) {
				if (path.way()[i] < 0) {
					continue;
				}
				var road = data.roads().get(path.way()[i]);
				assertTrue(road.kind().carriesCars(), "by car along a " + road.kind());
				var l = road.line();
				double back = along(road, path.x()[i], path.z()[i]) - along(road, path.x()[i + 1], path.z()[i + 1]);
				// round a roundabout the end of the line is its beginning
				boolean ring = l.x(0) == l.x(l.size() - 1) && l.z(0) == l.z(l.size() - 1);
				if (road.hasFlag(it.trapanimafia.world.city.CityEnums.FLAG_ONEWAY) && back > 0.5 && !(ring && back > l.lengthMetres() * 5)) {
					wrong++;
					System.out.println("the wrong way along " + data.string(road.name()) + " " + road.kind() + " ring " + ring + " back " + back + " of " + l.lengthMetres() * 10);
				}
			}
		}
		System.out.println(n + " drives, " + none + " without a way, " + wrong + " legs the wrong way");
		assertEquals(0, wrong, "legs down a one-way street the wrong way");
		assertTrue(none <= n / 12, none + " drives without a way");
	}

	/** How far along a street a point of it is, in decimetres. */
	private static double along(it.trapanimafia.world.city.CityFeatures.Road road, double x, double z) {
		double s = 0, best = 0, bestD = Double.MAX_VALUE;
		var l = road.line();
		for (int v = 1; v < l.size(); v++) {
			double ax = l.x(v - 1), az = l.z(v - 1), dx = l.x(v) - ax, dz = l.z(v) - az, len = Math.hypot(dx, dz);
			double t = len == 0 ? 0 : Math.clamp(((x * 10 - ax) * dx + (z * 10 - az) * dz) / (len * len), 0, 1);
			double d = Math.hypot(ax + t * dx - x * 10, az + t * dz - z * 10);
			if (d < bestD) {
				bestD = d;
				best = s + t * len;
			}
			s += len;
		}
		return best;
	}

	/** A cross of four streets: the turns are to the side they look like on a map with the north up. */
	@Test
	void leftAndRight() {
		// towards the south (z grows), then to the west: to the right
		assertEquals(Turn.RIGHT, only(new double[][] {{0, 0}, {0, 50}, {-50, 50}}));
		assertEquals(Turn.LEFT, only(new double[][] {{0, 0}, {0, 50}, {50, 50}}));
		assertEquals(Turn.STRAIGHT, only(new double[][] {{0, 0}, {0, 50}, {2, 100}}));
		assertEquals(Turn.SLIGHT_LEFT, only(new double[][] {{0, 0}, {0, 50}, {35, 100}}));
		assertEquals(Turn.SHARP_RIGHT, only(new double[][] {{0, 0}, {0, 50}, {-20, 5}}));
	}

	/** The turn between two streets of the dataset put along the line by hand. */
	private static Turn only(double[][] line) {
		int a = -1, b = -1;
		for (int r = 0; r < data.roads().size() && b < 0; r++) {
			if (data.string(data.roads().get(r).name()) == null || data.roads().get(r).kind() != RoadKind.RESIDENTIAL) {
				continue;
			}
			if (a < 0) {
				a = r;
			} else if (!data.string(data.roads().get(a).name()).equals(data.string(data.roads().get(r).name()))) {
				b = r;
			}
		}
		double[] x = new double[line.length], z = new double[line.length];
		for (int i = 0; i < line.length; i++) {
			x[i] = line[i][0];
			z[i] = line[i][1];
		}
		StreetGraph.Path path = new StreetGraph.Path(x, z, new int[] {a, b}, new boolean[] {false, true, false}, 0);
		return Directions.of(path, data, null).get(1).turn();
	}

	/** One follows the path: what is next changes at the crossings, going back does not jump ahead. */
	@Test
	void followingTheWalk() {
		CityPlaces.Target from = CityPlaces.street(city, "Via Torrearsa"), to = CityPlaces.street(city, "Via Giuseppe Garibaldi");
		StreetGraph.Path path = graph.walk(from.x(), from.z(), to.x(), to.z());
		assertNotNull(path);
		double[] s = Directions.along(path);
		List<Step> steps = Directions.of(path, data, null);
		double at = -1;
		int next = 0;
		for (double m = 0; m < path.metres(); m += 3) {
			double[] p = Directions.at(path, s, m);
			Directions.Progress here = Directions.progress(path, s, p[0] + 1, p[1], at);
			assertTrue(here.off() <= 1.01 && Math.abs(here.at() - m) < 4, "at " + m + ": " + here);
			at = here.at();
			int k = Directions.next(steps, at);
			assertTrue(k >= next, "the next thing to do never goes back");
			next = k;
		}
		assertEquals(steps.size() - 1, next);
		assertFalse(steps.isEmpty());
	}

	@Test
	void distancesAsOneSaysThem() {
		assertEquals(4, Directions.round(4.2));
		assertEquals(30, Directions.round(31.6));
		assertEquals(130, Directions.round(127));
		assertEquals(1400, Directions.round(1370));
	}

	@Test
	void everyStreetHasItsPreposition() {
		assertEquals("in", DirectionsText.preposition("Via Torrearsa"));
		assertEquals("sul", DirectionsText.preposition("Corso Vittorio Emanuele"));
		assertEquals("nel", DirectionsText.preposition("Vicolo San Rocco"));
		assertEquals("sulla", DirectionsText.preposition("Str. Piatta"));
		assertEquals("sotto", DirectionsText.preposition("Arco dei Pescatori"));
	}
}
