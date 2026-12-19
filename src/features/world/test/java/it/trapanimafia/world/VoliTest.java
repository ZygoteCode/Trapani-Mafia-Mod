package it.trapanimafia.world;

import it.trapanimafia.core.CityWeather;
import it.trapanimafia.core.DailyEvents;
import it.trapanimafia.world.live.cielo.Voli;
import it.trapanimafia.world.live.cielo.Volo;
import it.trapanimafia.world.live.mare.Navigazione;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The flights of Birgi over the town: they land when they should, they do not jump, they are over the sea and not through the mountain. */
class VoliTest {
	@Test
	void theyLandAtTheirHour() {
		long day = 1;
		while (Voli.arrivals(day).length == 0) {
			day++;
		}
		double land = Navigazione.clock(day, Voli.arrivals(day)[0]);
		List<Volo> before = Voli.at(land - 40);
		assertTrue(before.stream().anyMatch(v -> v.kind == Volo.Aereo.LINEA && v.at(land - 40).y() < 250 && Math.hypot(v.at(land - 40).x() + 2529, v.at(land - 40).z() - 11740) < 400), "on the runway at its hour");
		int seen = 0;
		for (double t = Navigazione.clock(day, 6.5); t < Navigazione.clock(day, 22); t += 5) {
			for (Volo v : Voli.at(t)) {
				Volo.Punto a = v.at(t), b = v.at(t + 1);
				assertNotNull(a);
				seen++;
				assertTrue(Math.abs(a.bank()) <= 38 && Math.abs(a.climb()) < 30, v.kind + " " + a);
				if (b != null) {
					double moved = Math.sqrt(Math.pow(b.x() - a.x(), 2) + Math.pow(b.y() - a.y(), 2) + Math.pow(b.z() - a.z(), 2));
					assertTrue(moved < v.kind.speed * 1.4, v.kind + " jumps " + moved);
					// over the town and over Erice there is room
					assertTrue(Math.abs(a.x()) > 4000 || Math.abs(a.z()) > 3000 || a.y() > 500, "too low over the town: " + a);
				}
			}
		}
		assertTrue(seen > 500, "points: " + seen);
	}

	@Test
	void fewerInWinterAndNoneInTheMaestrale() {
		int summer = 0, winter = 0, jets = 0;
		for (long d = 1; d < 600; d++) {
			int n = Voli.arrivals(d).length;
			if (CityWeather.of(d) == CityWeather.Wind.MAESTRALE) {
				assertEquals(0, n);
			} else if (DailyEvents.summer(d)) {
				summer = Math.max(summer, n);
			} else {
				winter = Math.max(winter, n);
			}
			jets += Voli.at(Navigazione.clock(d, 11)).stream().anyMatch(v -> v.kind == Volo.Aereo.CACCIA) ? 1 : 0;
		}
		assertTrue(summer > winter && winter >= 4, summer + " in summer, " + winter + " in winter");
		assertTrue(jets > 10 && jets < 200, "mornings with the fighters: " + jets);
	}
}
