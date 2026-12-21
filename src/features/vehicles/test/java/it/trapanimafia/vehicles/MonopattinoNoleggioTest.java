package it.trapanimafia.vehicles;

import it.trapanimafia.vehicles.MonopattinoNoleggio.Stallo;
import it.trapanimafia.vehicles.MonopattinoNoleggio.Suolo;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityEnums.RoadKind;
import it.trapanimafia.world.city.CityFeatures.Road;
import org.junit.jupiter.api.Test;

import java.util.Comparator;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The electric scooters for hire (phase 19 [UL-25]): the fare, the ground, the stalls on the real pavements. */
class MonopattinoNoleggioTest {
	@Test
	void theFare() {
		assertEquals(MonopattinoNoleggio.UNLOCK + 5 * MonopattinoNoleggio.PER_MINUTE, MonopattinoNoleggio.cost(5, false, 0));
		assertEquals(MonopattinoNoleggio.DAY_CAP, MonopattinoNoleggio.cost(10_000, false, 0), "never more than the ceiling");
		assertEquals(0, MonopattinoNoleggio.cost(30, false, MonopattinoNoleggio.DAY_CAP));
		assertEquals(MonopattinoNoleggio.OUTSIDE, MonopattinoNoleggio.cost(30, true, MonopattinoNoleggio.DAY_CAP), "the fetching is paid all the same");
	}

	@Test
	void theGround() {
		assertEquals(Suolo.LISCIO, MonopattinoNoleggio.ground("asfalto"));
		assertEquals(Suolo.LISCIO, MonopattinoNoleggio.ground("pista_ciclabile"));
		assertEquals(Suolo.LISCIO, MonopattinoNoleggio.ground("riga_bianca"));
		assertEquals(Suolo.ACCIOTTOLATO, MonopattinoNoleggio.ground("basole_diagonale"));
		assertEquals(Suolo.ACCIOTTOLATO, MonopattinoNoleggio.ground("ciottoli"));
		assertEquals(Suolo.LASTRICATO, MonopattinoNoleggio.ground("marciapiede"));
		assertEquals(0, MonopattinoNoleggio.fall(Suolo.LISCIO, 1, true), "nobody falls on the asphalt");
		assertEquals(0, MonopattinoNoleggio.fall(Suolo.ACCIOTTOLATO, 0.4, true), "nor who goes slowly");
		assertTrue(MonopattinoNoleggio.fall(Suolo.ACCIOTTOLATO, 1, false) > MonopattinoNoleggio.fall(Suolo.ACCIOTTOLATO, 0.7, false), "the faster the worse");
		assertTrue(MonopattinoNoleggio.fall(Suolo.ACCIOTTOLATO, 1, true) > MonopattinoNoleggio.fall(Suolo.ACCIOTTOLATO, 1, false), "and worse in the rain");
		assertTrue(MonopattinoNoleggio.onFoot(RoadKind.PEDESTRIAN) && !MonopattinoNoleggio.onFoot(RoadKind.SECONDARY));
	}

	@Test
	void theStallsOfTheTown() {
		CityRepository.Loaded city = CityRepository.get();
		assertNotNull(city, "city data");
		List<Stallo> stalls = MonopattinoNoleggio.stalls(city.data(), city.index());
		for (Stallo s : stalls) {
			System.out.printf("stallo monopattini: %s %.0f %.0f verso %.2f %.2f%n", s.street(), s.x(), s.z(), s.sx(), s.sz());
			// the nearest carriageway of its own street: an avenue has more than one
			Road road = city.data().roads().stream().filter(r -> r.name() >= 0 && s.street().equals(city.data().string(r.name())))
					.min(Comparator.comparingDouble(r -> r.line().distance(s.x() * 10, s.z() * 10))).orElseThrow();
			double off = road.line().distance(s.x() * 10, s.z() * 10) / 10 - road.widthDm() / 20.0;
			assertTrue(off > 0.5 && off < 2.2, "on the pavement of " + s.street() + ": " + off);
			assertEquals(1, Math.hypot(s.sx(), s.sz()), 1e-6);
			// towards the carriageway one gets nearer to its axis
			assertTrue(road.line().distance((s.x() + s.sx()) * 10, (s.z() + s.sz()) * 10) < road.line().distance(s.x() * 10, s.z() * 10), "looking at the street");
			assertEquals(stalls.indexOf(s), MonopattinoNoleggio.at(stalls, s.x() + s.dx() * 2, s.z() + s.dz() * 2), "left in the row it is at its stall");
			assertEquals(-1, MonopattinoNoleggio.at(stalls, s.x() + s.dx() * 30, s.z() + s.dz() * 30));
			for (Stallo o : stalls) {
				assertFalse(o != s && Math.hypot(o.x() - s.x(), o.z() - s.z()) < 80, "far from each other");
			}
		}
		assertTrue(stalls.size() >= 11, "stalls: " + stalls.size());
	}
}
