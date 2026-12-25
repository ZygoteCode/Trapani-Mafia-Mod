package it.trapanimafia.world;

import it.trapanimafia.core.DailyEvents;
import it.trapanimafia.world.live.mare.Nave;
import it.trapanimafia.world.live.mare.Navigazione;
import it.trapanimafia.world.live.mare.Viaggio;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The ships of the harbour: they keep to the water, they do not jump, they lie along the quay when it is time. */
class NavigazioneTest {
	private static CityRepository.Loaded city;

	@BeforeAll
	static void load() {
		city = CityRepository.get();
		assertNotNull(city);
	}

	/** Whether the hull of a ship is over the land somewhere: its sides, its ends, its middle line. */
	private static String aground(Viaggio.Stato s, double room) {
		Nave n = s.ship();
		for (double a = -0.5; a <= 0.5; a += 0.05) {
			// the bow is narrow
			double half = (n.beam / 2 + room) * Math.min(1, 0.15 + (0.5 - a) * 4);
			for (double b : new double[] {-half, 0, half}) {
				double[] p = s.point(a * n.length, b);
				int x = (int) Math.floor(p[0]), z = (int) Math.floor(p[1]);
				if (city.data().inRegion(x, z) && city.data().landMask().isLand(x, z)) {
					return n.id + " aground at " + x + ", " + z + " (" + s.phase() + ", middle " + (int) s.x() + ", " + (int) s.z() + ")";
				}
			}
		}
		return null;
	}

	private static void sails(Viaggio v) {
		Viaggio.Stato before = null;
		for (double t = v.from(); t <= v.to(); t += 10) {
			Viaggio.Stato s = v.at(t);
			assertNotNull(s);
			assertNull(aground(s, s.phase() == Viaggio.Fase.ARRIVA || s.phase() == Viaggio.Fase.PARTE ? 4 : 0));
			if (before != null) {
				double moved = Math.hypot(s.x() - before.x(), s.z() - before.z()), turned = Math.abs(s.yaw() - before.yaw());
				assertTrue(moved <= v.ship.cruise * 10 + 0.5, v.ship + " jumps " + moved + " blocks at " + s);
				assertTrue(turned < (v.ship == Nave.ALISCAFO ? 12 : 6), v.ship + " turns " + turned + " degrees in half a second, at " + s); // a hydrofoil is short and turns quicker
			}
			before = s;
		}
		assertNull(v.at(v.from() - 1));
		assertNull(v.at(v.to() + 1));
		assertEquals(Viaggio.Fase.FERMA, v.at((v.arrives + v.leaves) / 2).phase());
		assertEquals(v.berth.x(), v.at(v.leaves).x(), 1e-6);
	}

	/** The barge of the restoration of the Colombaia goes twice a day, only while there is work, and touches no shore. */
	@Test
	void theBargeOfTheColombaia() {
		var before = Navigazione.CANTIERE;
		try {
			Navigazione.CANTIERE = d -> d == 33;
			assertEquals(2, Navigazione.chiatta(33).size());
			assertTrue(Navigazione.chiatta(34).isEmpty());
			Navigazione.chiatta(33).forEach(NavigazioneTest::sails);
		} finally {
			Navigazione.CANTIERE = before;
		}
	}

	@Test
	void theCruiseShipComesAndGoes() {
		long day = 0;
		while (Navigazione.cruise(++day) == null) {
			assertTrue(day < 100, "no cruise in a hundred days");
		}
		assertEquals(DailyEvents.Event.CROCIERA, DailyEvents.of(day));
		Viaggio v = Navigazione.cruise(day);
		System.out.printf("crociera: si vede da %.1f ore prima dell'attracco, arriva alle 8, parte alle 17:45, sparisce dopo %.1f ore%n", (v.arrives - v.from()) / 1000, (v.to() - v.leaves) / 1000);
		sails(v);
		// the foot of the gangway is on the quay, the ship is beside it
		double[] foot = Navigazione.gangway();
		assertTrue(city.data().landMask().isLand((int) Math.floor(foot[0]), (int) Math.floor(foot[1])), "the gangway at " + foot[0] + ", " + foot[1]);
		double across = Math.abs((foot[0] - v.berth.x()) * v.berth.nx() + (foot[1] - v.berth.z()) * v.berth.nz());
		assertEquals(Nave.CROCIERA.beam / 2 + 4.3, across, 0.01);
		assertTrue(Navigazione.at(Navigazione.clock(day, 12)).stream().anyMatch(s -> s.ship() == Nave.CROCIERA && s.phase() == Viaggio.Fase.FERMA));
	}
	@Test
	void theHydrofoilsComeAndGoAllDay() {
		long day = 0;
		while (it.trapanimafia.core.CityWeather.of(++day) == it.trapanimafia.core.CityWeather.Wind.MAESTRALE) {
			assertTrue(day < 20);
		}
		java.util.List<Viaggio> all = Navigazione.hydrofoils(day);
		assertEquals(7, all.size());
		for (Viaggio v : all) {
			sails(v);
		}
		Viaggio first = all.getFirst();
		System.out.printf("aliscafi: %d al giorno, si vedono da %.1f ore prima dell'ormeggio e fino a %.1f ore dopo la partenza%n", all.size(), (first.arrives - first.from()) / 1000, (first.to() - first.leaves) / 1000);
		// two at the berths at once never in the same place
		for (int a = 0; a < all.size(); a++) {
			for (int b = a + 1; b < all.size(); b++) {
				Viaggio x = all.get(a), y = all.get(b);
				boolean together = x.arrives - 500 < y.leaves + 500 && y.arrives - 500 < x.leaves + 500;
				assertTrue(!together || x.berth != y.berth, "two hydrofoils at " + x.berth.name());
			}
		}
		long windy = 0;
		while (it.trapanimafia.core.CityWeather.of(++windy) != it.trapanimafia.core.CityWeather.Wind.MAESTRALE) {
			assertTrue(windy < 40);
		}
		assertTrue(Navigazione.hydrofoils(windy).isEmpty(), "no hydrofoil with the maestrale");
	}
}
