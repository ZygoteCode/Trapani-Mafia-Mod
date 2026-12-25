package it.trapanimafia.events.autisti;

import it.trapanimafia.arredi.GameBlocks;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.live.cielo.Voli;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The shuttle of the airport with the player at the wheel (phase 19 [UL-41]): the places of its road are on real streets, looking the way one drives; the run of each flight, the pay. */
class NavettaBirgiTest {
	@BeforeAll
	static void load() throws Exception {
		GameBlocks.containers();
	}

	/** How far a place is from the middle of the nearest street for cars, named or not, and which way that goes: {blocks, dx, dz}. */
	private static double[] street(CityRepository.Loaded here, double x, double z) {
		double[] best = {Double.MAX_VALUE, 0, 0};
		for (int k : here.index().roads((int) x - 14, (int) z - 14, (int) x + 14, (int) z + 14)) {
			var r = here.data().roads().get(k);
			for (int i = 1; r.kind().carriesCars() && i < r.line().size(); i++) {
				double ax = r.line().x(i - 1) / 10.0, az = r.line().z(i - 1) / 10.0, dx = r.line().x(i) / 10.0 - ax, dz = r.line().z(i) / 10.0 - az, len = Math.max(1e-6, Math.hypot(dx, dz));
				double t = Math.clamp(((x - ax) * dx + (z - az) * dz) / len, 0, len), d = Math.hypot(ax + dx / len * t - x, az + dz / len * t - z);
				if (d < best[0]) {
					best = new double[] {d, dx / len, dz / len};
				}
			}
		}
		return best;
	}

	private static void onTheStreet(String what, double[] at, double near, boolean looks) {
		CityRepository.Loaded here = CityRepository.at((int) Math.floor(at[0]), (int) Math.floor(at[1]));
		double[] s = street(here, at[0], at[1]);
		System.out.printf(java.util.Locale.ROOT, "navetta: %s a %.1f dalla strada, che va (%.2f, %.2f)%n", what, s[0], s[1], s[2]);
		assertTrue(s[0] < near, what + " is not on a street: " + s[0]);
		assertFalse(CityTerrain.built(here.data(), here.index(), (int) Math.floor(at[0]), (int) Math.floor(at[1])), what + " is in a building");
		if (looks) {
			// a coach is ten metres long: it looks along the street, the way its cars go, and the ground before and behind it is free
			double yaw = Math.toRadians(at[2]), hx = -Math.sin(yaw), hz = Math.cos(yaw);
			assertTrue(hx * s[1] + hz * s[2] > 0.9, what + " does not look along the street");
			for (double d : new double[] {-5, 5, 9}) {
				int x = (int) Math.floor(at[0] + hx * d), z = (int) Math.floor(at[1] + hz * d);
				assertFalse(CityTerrain.built(here.data(), here.index(), x, z), what + ": a wall at " + d);
			}
		}
	}

	@Test
	void theRoad() {
		onTheStreet("the end of the town", NavettaBirgi.CONFINE, 6, false);
		onTheStreet("the way in", NavettaBirgi.INGRESSO, 2.5, true);
		onTheStreet("the stop", NavettaBirgi.FERMATA, 12, false);
		onTheStreet("the way out", NavettaBirgi.USCITA, 6, false);
		onTheStreet("the way back", NavettaBirgi.RIENTRO, 2.6, false);
		assertTrue(Math.hypot(NavettaBirgi.RIENTRO[0] - NavettaBirgi.CONFINE[0], NavettaBirgi.RIENTRO[1] - NavettaBirgi.CONFINE[1]) > 60, "coming back one does not jump again");
	}

	@Test
	void theRunsAndThePay() {
		double[] flights = {9.2, 15.0};
		assertEquals(420, NavettaBirgi.prossima(flights, 400), "at seven for the flight of twelve minutes past nine");
		assertEquals(-1, NavettaBirgi.prossima(flights, 418), "too late to be given it");
		assertEquals(-1, NavettaBirgi.prossima(flights, 500));
		assertEquals(NavettaBirgi.ANDATA + NavettaBirgi.PUNTUALE, NavettaBirgi.paga(0));
		assertEquals(NavettaBirgi.ANDATA, NavettaBirgi.paga(10));
		assertEquals(NavettaBirgi.ANDATA / 2, NavettaBirgi.paga(90));
		int days = 0;
		for (long day = 0; day < 28; day++) {
			boolean any = false;
			for (int now = 5 * 60; now < 21 * 60; now += 10) {
				any |= NavettaBirgi.prossima(Voli.departures(day), now) >= 0;
			}
			days += any ? 1 : 0;
			assertEquals(Voli.departures(day).length > 0, any, "a run for every day with a flight: " + day);
		}
		assertTrue(days >= 20, "one can drive it on most days: " + days);
	}
}
