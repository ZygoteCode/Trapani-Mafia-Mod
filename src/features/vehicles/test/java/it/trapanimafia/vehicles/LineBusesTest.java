package it.trapanimafia.vehicles;

import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityDataIO;
import it.trapanimafia.world.route.Closures;
import it.trapanimafia.world.route.RouteFinder;
import it.trapanimafia.world.signals.Linee;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The real lines ready to drive: whole, with their stops, and round the streets that are closed. */
class LineBusesTest {
	private static CityRepository.Loaded city;

	@BeforeAll
	static void load() throws Exception {
		try (InputStream in = LineBusesTest.class.getResourceAsStream("/data/trapani_mafia/city/trapani_city.tpcd")) {
			assertNotNull(in);
			CityData data = CityDataIO.read(in);
			city = new CityRepository.Loaded(data, new CityIndex(data));
		}
	}

	@Test
	void everyLineHasItsWayAndItsStops() {
		List<LineBuses.Line> lines = LineBuses.build(city);
		assertEquals(Linee.all().size(), lines.size());
		int drawsUp = 0, all = 0;
		for (LineBuses.Line l : lines) {
			assertEquals(l.linea().length, l.length(), 1, l.label());
			assertEquals(l.linea().stops.size(), l.stops().size(), l.label());
			double before = -1;
			int onTheMap = 0;
			for (LineBuses.Stop s : l.stops()) {
				assertTrue(s.way() > before, l.label() + ": " + s.name());
				before = s.way();
				double[] p = l.at(s.way());
				assertTrue(Math.hypot(p[0] - s.x(), p[1] - s.z()) < 26, l.label() + ": " + s.name());
				assertEquals(s.way(), l.scheduled(s.way()), 0.5);
				drawsUp += s.lane() != PathDriver.LANE ? 1 : 0;
				all++;
				assertTrue(s.lane() > 0 && s.lane() < 12, l.label() + ": " + s.name() + " " + s.lane());
			}
			for (int i = 0; i < l.legs().length - 1; i++) {
				onTheMap += l.legs()[i] >= 0 ? 1 : 0;
			}
			// the stretches of the map are known, or nobody could say where a procession is going by
			assertTrue(onTheMap > 0.75 * (l.legs().length - 1), l.label() + ": " + onTheMap + " of " + (l.legs().length - 1));
		}
		System.out.println("fermate con il posto al marciapiede: " + drawsUp + " di " + all);
		assertTrue(drawsUp > all / 2, "stops with their box: " + drawsUp + " of " + all);
	}

	@Test
	void aLineGoesRoundAStreetThatIsClosed() {
		Linee.Linea linea = Linee.of("23");
		LineBuses.Line open = LineBuses.line(city, linea, null);
		// the stretch of five points of one street in the middle of the line, where the street has a way round
		int round = 0, tried = 0;
		Map<Integer, int[]> streets = new HashMap<>();
		for (int i = 40; i < open.legs().length - 40; i++) {
			if (open.legs()[i] >= 0) {
				int point = (int) (open.legs()[i] & 0xFFFFF);
				streets.merge((int) (open.legs()[i] >> 20), new int[] {point, point + 1}, (a, b) -> new int[] {Math.min(a[0], b[0]), Math.max(a[1], b[1])});
			}
		}
		for (Map.Entry<Integer, int[]> street : streets.entrySet()) {
			Closures.Stretch shut = new Closures.Stretch(street.getKey(), street.getValue()[0], Math.min(street.getValue()[1], street.getValue()[0] + 5));
			Closures.shut(shut);
			try {
				LineBuses.Line l = LineBuses.line(city, linea, shut);
				tried++;
				for (long leg : l.legs()) {
					int point = (int) (leg & 0xFFFFF);
					assertTrue(leg < 0 || !shut.leg((int) (leg >> 20), point, point + 1), "through a closed street");
				}
				double[] plain = l.plain();
				for (int i = 1; i < plain.length; i++) {
					assertTrue(plain[i] >= plain[i - 1] - 1e-6, "the timetable goes back");
				}
				if (Math.abs(plain[plain.length - 1] - linea.length) < 1) {
					round++;
					assertEquals(RouteFinder.length(l.route()), l.length(), 0.01);
				}
			} finally {
				Closures.shut(null);
			}
		}
		System.out.println("a way round " + round + " of " + tried + " closed streets");
		assertTrue(tried >= 10, "streets of the line: " + tried);
		assertTrue(round > tried * 0.8, "a way round " + round + " of " + tried + " closed streets");
	}

	@Test
	void theBusesOfTheBaysJoinTheirLine() {
		for (LineBuses.Line l : LineBuses.build(city)) {
			// the way out of the terminal joins the line at its beginning, and the line ends before the way in
			List<double[]> passes = l.passes(1192.6, 448.3, 6);
			assertTrue(passes.getFirst()[0] < 60, l.label() + " goes by the way out at " + passes.getFirst()[0]);
			double[] end = l.route().getLast();
			assertTrue(Math.hypot(end[0] - 1192.6, end[1] - 448.3) < 40, l.label() + " ends at " + end[0] + ", " + end[1]);
		}
		for (int a = 0; a < LineBuses.BAYS.length; a++) {
			for (int b = a + 1; b < LineBuses.BAYS.length; b++) {
				assertTrue(Math.abs(LineBuses.BAYS[a][0] - LineBuses.BAYS[b][0]) > VehicleType.AUTOBUS.width() + 1.5, "two buses in the same place");
			}
		}
	}

	@Test
	void theBusesAreFullWhenPeopleGoToWork() {
		assertTrue(Passeggeri.crowd(8, false) > Passeggeri.crowd(10, false) && Passeggeri.crowd(10, false) > Passeggeri.crowd(23, false));
		assertTrue(Passeggeri.crowd(8, true) < Passeggeri.crowd(8, false));
	}
}
