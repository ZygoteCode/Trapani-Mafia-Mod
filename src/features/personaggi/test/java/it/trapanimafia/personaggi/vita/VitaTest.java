package it.trapanimafia.personaggi.vita;

import it.trapanimafia.world.CityPlaces;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.gen.HarbourWorks;
import it.trapanimafia.world.gen.SaltWorks.Heap;
import it.trapanimafia.world.signals.Incroci;
import it.trapanimafia.world.signals.Incroci.Incrocio;
import it.trapanimafia.world.signals.Premises;
import it.trapanimafia.world.signals.Premises.Spot;
import it.trapanimafia.world.signals.SignalPlan;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The figures of the life of the town at their places: where, when, and what the traffic does. */
class VitaTest {
	private static final CityRepository.Loaded CITY = CityRepository.get();

	@Test
	void theOfficersAreWhereThereAreNoLights() {
		List<Incrocio> all = Incroci.of(CITY.data(), CITY.index());
		assertEquals(4, all.size());
		for (Incrocio c : all) {
			System.out.println("vigile: " + c.streets() + " (" + c.x() + ", " + c.z() + ") " + CityPlaces.describe(CITY, c.x(), c.z()).quarter());
			assertTrue(c.streets().size() >= 2);
			assertTrue(SignalPlan.of(CITY.data(), CITY.index()).stream().noneMatch(s -> Math.hypot(s.x() - c.x(), s.z() - c.z()) < 55));
			assertTrue(CityTerrain.land(CITY.data(), c.x(), c.z()));
		}
	}

	@Test
	void theTrafficDoesAsTheOfficerSays() {
		Incrocio c = new Incrocio(100, 200, 1, 0, java.util.Set.of("a", "b"));
		int main = 0, across = 0, both = 0;
		for (long s = 0; s < 2L * Incroci.PHASE; s++) {
			boolean mainWaits = c.stops(90.5, 200.5, 1, 0, s), otherWaits = c.stops(100.5, 190.5, 0, 1, s);
			assertTrue(mainWaits || otherWaits, "never both at once, at " + s);
			main += mainWaits ? 0 : 1;
			across += otherWaits ? 0 : 1;
			both += mainWaits && otherWaits ? 1 : 0;
		}
		assertEquals(Incroci.PHASE - Incroci.CHANGE, main);
		assertEquals(Incroci.PHASE - Incroci.CHANGE, across);
		assertEquals(2 * Incroci.CHANGE, both);
		for (long s = 0; s < 2L * Incroci.PHASE; s++) {
			assertFalse(c.stops(99, 200.5, 1, 0, s), "who is in the middle goes on");
			assertFalse(c.stops(110.5, 200.5, 1, 0, s), "who has passed goes on");
			assertFalse(c.stops(70, 200.5, 1, 0, s), "who is far away does not see him");
		}
		assertTrue(Vigili.hours(1, 8) && !Vigili.hours(1, 11) && !Vigili.hours(6, 8), "at the busy hours, not on Sunday");
	}

	@Test
	void theirOfficesAreFurnished() {
		// the maresciallo at the station of the Compagnia: a desk at the back, not the counter of the door
		Poi station = CITY.data().pois().stream().filter(p -> "Comando Compagnia Carabinieri".equals(CITY.data().string(p.name()))).findFirst().orElseThrow();
		Premises.Place inside = Premises.plan(CITY.data(), CITY.index(), station);
		Spot desk = Maresciallo.last(inside);
		assertTrue(desk != null && !desk.equals(inside.posts().getFirst()), "his own desk");
		assertTrue(Maresciallo.hours(1, 10) && !Maresciallo.hours(1, 14.5) && Maresciallo.hours(1, 17) && !Maresciallo.hours(6, 17) && Maresciallo.hours(6, 10));
		// the antiracket desk: room for two, open when its shutter is
		var office = Sportello.place();
		assertTrue(office != null, "the antiracket desk is somewhere");
		Premises.Place room = null;
		for (int k = 0; k < 400 && room == null; k++) {
			room = Premises.at(office.doorX(), office.doorZ(), Runnable::run);
		}
		assertTrue(room != null && room.posts().size() >= 2, "two can work there: " + room);
		assertTrue(Sportello.hours(1, 10) && !Sportello.hours(1, 14) && !Sportello.hours(5, 10));
	}

	@Test
	void theNetsAreMendedOnTheQuay() {
		List<Spot> spots = Reti.spots(CITY.data(), CITY.index());
		assertTrue(spots.size() >= 4, "chairs: " + spots.size());
		for (Spot s : spots) {
			System.out.println("reti: " + s);
			assertTrue(HarbourWorks.fishermen(s.x(), s.z()) && s.seat());
			assertFalse(CITY.data().landMask().isLand(s.x() + s.dx() * 5, s.z() + s.dz() * 5), "the water before him");
		}
	}

	/** The yard of the gozzi (phase 16 [NC-40]): a flat corner of a quay with the water before the bow, a boat that grows and goes, the shipwright between his bench and the boat. */
	@Test
	void theBoatOnTheStocks() {
		Scalo.Posto p = Scalo.cerca(CITY.data(), CITY.index());
		assertTrue(p != null, "no room for the yard");
		System.out.println("scalo: " + p + " " + CityPlaces.describe(CITY, p.x(), p.z()).quarter());
		int[] far = p.cella(0, 13);
		assertFalse(CITY.data().landMask().isLand(far[0], far[1]), "the water before the bow");
		Spot s = Scalo.banco(p);
		assertTrue(CITY.data().landMask().isLand(s.x(), s.z()) && CityTerrain.standY(s.x(), s.z()) == p.y(), "on the same ground");
		int empty = 0, days = 0;
		for (long day = 0; day < 160; day++) {
			empty += Scalo.fase(day) == Scalo.Fase.VUOTO ? 1 : 0;
			Scalo.Fase before = Scalo.fase(day), after = Scalo.fase(day + 1);
			assertTrue(after == before || after.ordinal() == (before.ordinal() + 1) % 4, "one thing after the other");
			days += Scalo.hours(day, 10) ? 1 : 0;
		}
		assertEquals(10, empty, "a boat goes into the water every sixteen days");
		assertTrue(days > 84, "days of work: " + days); // not on the first of January either
	}

	/** The old men with the rod (phase 15): on the quays, the rod a step before them and then the water; not when it blows. */
	@Test
	void theRodFishesByItself() {
		List<Spot> all = Lenze.spots(CITY.data(), CITY.index());
		assertTrue(all.size() >= 4, "rods: " + all.size());
		for (Spot s : all) {
			System.out.println("lenza: " + s);
			assertTrue(CITY.data().landMask().isLand(s.x() + s.dx(), s.z() + s.dz()) && !CITY.data().landMask().isLand(s.x() + s.dx() * 3, s.z() + s.dz() * 3), s.toString());
		}
		int days = 0;
		for (long day = 0; day < 56; day++) {
			days += Lenze.hours(day, 8) || Lenze.hours(day, 10) ? 1 : 0;
			assertFalse(Lenze.hours(day, 14), "at lunch they are at home");
		}
		assertTrue(days > 20, "days: " + days);
	}

	@Test
	void theSaltIsGatheredInTheSummer() {
		int days = 0;
		for (long day = 0; day < 28; day++) {
			days += Raccolta.season(day) ? 1 : 0;
		}
		assertTrue(days >= 2 && days <= 8, "days of harvest in the cycle: " + days);
		List<Heap> heaps = Raccolta.heaps(CITY);
		assertTrue(heaps.size() >= 5, "heaps still growing: " + heaps.size());
		for (Heap h : heaps.subList(0, 5)) {
			assertFalse(h.covered());
			List<Spot> team = Raccolta.team(h);
			assertEquals(3, team.size());
			for (Spot s : team) {
				int u = h.alongX() ? s.x() - h.x() : s.z() - h.z(), v = h.alongX() ? s.z() - h.z() : s.x() - h.x();
				assertTrue(Math.abs(u) > h.half() || Math.abs(v) > 2, "beside the heap, not in it: " + h + " " + s);
				// one step ahead is nearer to the middle of the heap
				int nu = u + (h.alongX() ? s.dx() : s.dz()), nv = v + (h.alongX() ? s.dz() : s.dx());
				assertTrue(Math.abs(nu) + Math.abs(nv) < Math.abs(u) + Math.abs(v), "looking at the salt: " + h + " " + s);
			}
		}
	}

	@Test
	void thePriestGreetsWhenMassIsOver() {
		assertTrue(Sagrato.after(6, 12) && Sagrato.after(2, 19) && !Sagrato.after(2, 12) && !Sagrato.after(6, 10));
	}
}
