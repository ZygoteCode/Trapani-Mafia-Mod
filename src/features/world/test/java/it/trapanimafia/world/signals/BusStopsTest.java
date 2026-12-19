package it.trapanimafia.world.signals;

import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityDataIO;
import it.trapanimafia.world.city.CityFeatures.Building;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BusStopsTest {
	@Test
	void realStopsGetAPoleOnTheSidewalkAndTheirLines() throws Exception {
		CityData data;
		try (InputStream in = BusStopsTest.class.getResourceAsStream("/data/trapani_mafia/city/trapani_city.tpcd")) {
			assertNotNull(in);
			data = CityDataIO.read(in);
		}
		CityIndex index = new CityIndex(data);
		List<BusStops.Stop> stops = BusStops.plan(data, index);
		assertTrue(stops.size() >= 40, "bus stops with a pole: " + stops.size());
		int withLines = 0;
		for (BusStops.Stop s : stops) {
			assertTrue(Math.abs(s.signX() - s.x()) <= 3 && Math.abs(s.signZ() - s.z()) <= 3, "pole next to the stop");
			assertTrue(s.rotation() >= 0 && s.rotation() < 16);
			for (int b : index.buildings(s.signX(), s.signZ(), s.signX(), s.signZ())) {
				Building bd = data.buildings().get(b);
				assertFalse(bd.shape().containsBlock(s.signX(), s.signZ()), "pole inside a building");
			}
			if (!s.lines().isEmpty()) {
				withLines++;
			}
			// on the sign the numbers read in order: 2 10 23, not 10 2 23
			for (int i = 1; i < s.lines().size(); i++) {
				String a = s.lines().get(i - 1), b = s.lines().get(i);
				if (a.chars().allMatch(Character::isDigit) && b.chars().allMatch(Character::isDigit)) {
					assertTrue(Integer.parseInt(a) <= Integer.parseInt(b), "lines in numeric order: " + s.lines());
				}
			}
		}
		assertTrue(withLines >= 200, "stops showing the numbers of real lines: " + withLines);
		// wherever a line stops there is a pole, with its number
		int all = 0, with = 0;
		for (Linee.Linea l : Linee.all()) {
			for (Linee.Fermata f : l.stops) {
				all++;
				with += stops.stream().anyMatch(s -> Math.hypot(s.x() - f.x(), s.z() - f.z()) < 34 && s.lines().contains(l.label)) ? 1 : 0;
			}
		}
		System.out.println("poles: " + stops.size() + ", with lines " + withLines + "; stops of the lines with a pole: " + with + " of " + all);
		assertTrue(with > all * 0.95, "stops of the lines with a pole: " + with + " of " + all);
		assertTrue(stops.stream().anyMatch(s -> Linee.terminal(s.x(), s.z())), "the board of the terminal");
	}
}
